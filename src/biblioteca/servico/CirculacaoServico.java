package biblioteca.servico;

import biblioteca.excecao.AcessoNegadoException;
import biblioteca.excecao.BibliotecaException;
import biblioteca.excecao.DuplicidadeException;
import biblioteca.excecao.ExemplarIndisponivelException;
import biblioteca.excecao.LeitorBloqueadoException;
import biblioteca.excecao.LimiteExcedidoException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.circulacao.Reserva;
import biblioteca.modelo.circulacao.StatusReserva;
import biblioteca.modelo.penalidade.Multa;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.modelo.usuario.Vinculo;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class CirculacaoServico extends ServicoBase {

    public static final int LIMITE_RESERVAS_PENDENTES = 3;
    public static final int DIAS_SUSPENSAO_RESERVA_NAO_RETIRADA = 7;

    public CirculacaoServico(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        super(dados, sessao, arquivo);
    }

    public Emprestimo realizarEmprestimo(int idLeitor, int idObra) throws BibliotecaException {
        Usuario atendente = exigirAtendimento();
        Usuario leitor = dados.usuarios().buscar(idLeitor);
        Obra obra = dados.obras().buscar(idObra);
        LocalDate hoje = hoje();

        if (leitor.equals(atendente)) {
            throw new AcessoNegadoException("Conflito de interesse: o empréstimo para a própria conta "
                    + "deve ser registrado por outro atendente.");
        }
        if (!leitor.isAtivo()) {
            throw new LeitorBloqueadoException("A conta de " + leitor.getNome() + " está desativada.");
        }
        if (!obra.isAtiva() || !obra.podeCircular(hoje)) {
            throw new ExemplarIndisponivelException(obra.isAtiva() ? obra.getRestricaoCirculacao()
                    : "A obra foi retirada do catálogo.");
        }
        exigirSemBloqueioDeEmprestimo(leitor);
        List<Emprestimo> ativos = emprestimosAtivosDe(leitor);
        Optional<Emprestimo> atrasado = ativos.stream().filter(e -> e.estaAtrasado(hoje)).findFirst();
        if (atrasado.isPresent()) {
            throw new LeitorBloqueadoException(leitor.getNome() + " tem \"" + atrasado.get().getObra().getTitulo()
                    + "\" em atraso. Regularize a devolução antes de novo empréstimo.");
        }
        if (ativos.stream().anyMatch(e -> e.getObra().equals(obra))) {
            throw new DuplicidadeException(leitor.getNome() + " já está com um exemplar desta obra.");
        }
        Vinculo vinculoUsado = leitor.escolherVinculoParaEmprestimo(obra, ativos.size(), hoje);

        Optional<Reserva> reservaDoLeitor = reservaPendente(leitor, obra);
        Exemplar exemplar;
        if (reservaDoLeitor.isPresent() && reservaDoLeitor.get().getStatus() == StatusReserva.AGUARDANDO_RETIRADA) {
            exemplar = reservaDoLeitor.get().getExemplarSeparado();
        } else {
            exemplar = obra.buscarExemplarDisponivel().orElseThrow(() -> new ExemplarIndisponivelException(
                    "Nenhum exemplar de \"" + obra.getTitulo() + "\" está na estante (emprestados ou separados "
                            + "para reservas). O leitor pode entrar na fila de reserva."));
        }

        exemplar.emprestar();
        if (reservaDoLeitor.isPresent()) {
            if (reservaDoLeitor.get().getStatus() == StatusReserva.AGUARDANDO_RETIRADA) {
                reservaDoLeitor.get().registrarRetirada();
            } else {
                reservaDoLeitor.get().cancelar();
            }
        }
        Emprestimo emprestimo = new Emprestimo(dados.emprestimos().gerarId(), leitor, exemplar, atendente, hoje,
                vinculoUsado.calcularDataDevolucao(obra, hoje));
        dados.emprestimos().adicionar(emprestimo);
        salvarAposAlteracao();
        return emprestimo;
    }

    public String registrarDevolucao(int idEmprestimo) throws BibliotecaException {
        exigirAtendimento();
        Emprestimo emprestimo = dados.emprestimos().buscar(idEmprestimo);
        LocalDate hoje = hoje();
        long diasAtraso = emprestimo.registrarDevolucao(hoje);

        StringBuilder resumo = new StringBuilder("Devolução registrada.");
        if (diasAtraso > 0) {
            BigDecimal valor = emprestimo.getObra().calcularMulta(diasAtraso);
            Multa multa = new Multa(dados.penalidades().gerarId(), emprestimo, valor, hoje,
                    "Devolução com " + diasAtraso + " dia(s) de atraso");
            dados.penalidades().adicionar(multa);
            resumo.append(System.lineSeparator()).append("Atraso de ").append(diasAtraso)
                    .append(" dia(s): multa #").append(multa.getId()).append(" de ")
                    .append(multa.getResumo()).append(" lançada para ")
                    .append(emprestimo.getLeitor().getNome()).append('.');
        }
        resumo.append(System.lineSeparator()).append(destinarExemplar(emprestimo.getExemplar()));
        salvarAposAlteracao();
        return resumo.toString();
    }

    public Emprestimo renovar(int idEmprestimo) throws BibliotecaException {
        exigirLogin();
        Emprestimo emprestimo = dados.emprestimos().buscar(idEmprestimo);
        exigirDonoOuAtendimento(emprestimo.getLeitor());
        Usuario leitor = emprestimo.getLeitor();
        exigirVinculoVigente(leitor);
        exigirSemBloqueioDeEmprestimo(leitor);
        int fila = filaDe(emprestimo.getObra()).size();
        if (fila > 0) {
            throw new RegraNegocioException("Há " + fila + " leitor(es) na fila de reserva desta obra; "
                    + "a renovação não é permitida.");
        }
        LocalDate hoje = hoje();
        emprestimo.renovar(leitor.calcularDataDevolucao(emprestimo.getObra(), hoje), hoje);
        salvarAposAlteracao();
        return emprestimo;
    }

    public Reserva reservar(int idObra) throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        Obra obra = dados.obras().buscar(idObra);
        LocalDate hoje = hoje();

        if (!obra.isAtiva() || !obra.podeCircular(hoje)) {
            throw new ExemplarIndisponivelException(obra.isAtiva() ? obra.getRestricaoCirculacao()
                    : "A obra foi retirada do catálogo.");
        }
        if (obra.contarEmCirculacao() == 0) {
            throw new ExemplarIndisponivelException("A obra não tem exemplares em circulação. "
                    + "Você pode solicitar a compra pelo menu de solicitações.");
        }
        if (obra.contarDisponiveis() > 0) {
            throw new RegraNegocioException("Há " + obra.contarDisponiveis() + " exemplar(es) na estante: "
                    + "não é preciso reservar, basta retirar no balcão.");
        }
        exigirVinculoVigente(leitor);
        exigirSemBloqueioDeReservas(leitor);
        if (emprestimosAtivosDe(leitor).stream().anyMatch(e -> e.getObra().equals(obra))) {
            throw new DuplicidadeException("Você já está com um exemplar desta obra.");
        }
        if (reservaPendente(leitor, obra).isPresent()) {
            throw new DuplicidadeException("Você já tem uma reserva pendente desta obra.");
        }
        long pendentes = dados.reservas().stream().filter(r -> r.getLeitor().equals(leitor) && r.isPendente()).count();
        if (pendentes >= LIMITE_RESERVAS_PENDENTES) {
            throw new LimiteExcedidoException(
                    "Limite de " + LIMITE_RESERVAS_PENDENTES + " reservas pendentes atingido.");
        }
        Reserva reserva = new Reserva(dados.reservas().gerarId(), leitor, obra, hoje);
        dados.reservas().adicionar(reserva);
        salvarAposAlteracao();
        return reserva;
    }

    public String cancelarReserva(int idReserva) throws BibliotecaException {
        exigirLogin();
        Reserva reserva = dados.reservas().buscar(idReserva);
        exigirDonoOuAtendimento(reserva.getLeitor());
        Exemplar liberado = reserva.cancelar();
        String resumo = "Reserva cancelada.";
        if (liberado != null) {
            resumo += " " + destinarExemplar(liberado);
        }
        salvarAposAlteracao();
        return resumo;
    }

    public int processarReservasVencidas() throws BibliotecaException {
        LocalDate hoje = hoje();
        List<Reserva> vencidas = dados.reservas().filtrar(r -> r.prazoVencido(hoje));
        for (Reserva reserva : vencidas) {
            Exemplar exemplar = reserva.expirar(hoje);
            aplicarSuspensao(reserva.getLeitor(), DIAS_SUSPENSAO_RESERVA_NAO_RETIRADA,
                    "Reserva de \"" + reserva.getObra().getTitulo() + "\" não retirada no prazo");
            destinarExemplar(exemplar);
        }
        if (!vencidas.isEmpty()) {
            salvarAposAlteracao();
        }
        return vencidas.size();
    }

    public int posicaoNaFila(Reserva reserva) {
        if (reserva.getStatus() != StatusReserva.NA_FILA) {
            return 0;
        }
        return filaDe(reserva.getObra()).indexOf(reserva) + 1;
    }

    private Optional<Reserva> reservaPendente(Usuario leitor, Obra obra) {
        return dados.reservas().stream()
                .filter(r -> r.getLeitor().equals(leitor) && r.getObra().equals(obra) && r.isPendente())
                .findFirst();
    }

    public String comunicarPerda(int idEmprestimo) throws BibliotecaException {
        exigirLogin();
        Emprestimo emprestimo = dados.emprestimos().buscar(idEmprestimo);
        exigirDonoOuAtendimento(emprestimo.getLeitor());
        LocalDate hoje = hoje();
        emprestimo.registrarExtravio(hoje);
        emprestimo.getExemplar().registrarExtravio();
        Obra obra = emprestimo.getObra();
        Multa multa = new Multa(dados.penalidades().gerarId(), emprestimo, obra.getValorReposicao(), hoje,
                "Reposição do exemplar extraviado " + emprestimo.getExemplar().getTombo());
        dados.penalidades().adicionar(multa);
        salvarAposAlteracao();
        String aviso = obra.contarEmCirculacao() == 0 && !filaDe(obra).isEmpty()
                ? " Atenção: a obra ficou sem exemplares em circulação e há leitores na fila."
                : "";
        return "Extravio registrado. Multa de reposição #" + multa.getId() + " no valor de "
                + multa.getResumo() + "." + aviso;
    }

    public List<Emprestimo> emprestimosAtivos() throws BibliotecaException {
        exigirAtendimento();
        return dados.emprestimos().stream().filter(Emprestimo::isAtivo)
                .sorted(Comparator.comparing(Emprestimo::getDataPrevistaDevolucao))
                .collect(Collectors.toList());
    }

    public List<Emprestimo> meusEmprestimos() throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        return dados.emprestimos().stream().filter(e -> e.getLeitor().equals(leitor))
                .sorted(Comparator.comparing(Emprestimo::isAtivo).reversed()
                        .thenComparing(Emprestimo::getDataEmprestimo, Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }

    public List<Reserva> minhasReservas() throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        return dados.reservas().stream().filter(r -> r.getLeitor().equals(leitor))
                .sorted(Comparator.comparing(Reserva::isPendente).reversed()
                        .thenComparing(Reserva::getId, Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }

    public List<Reserva> reservasAguardandoRetirada() throws BibliotecaException {
        exigirAtendimento();
        return dados.reservas().filtrar(r -> r.getStatus() == StatusReserva.AGUARDANDO_RETIRADA);
    }

    public List<Reserva> reservasPendentes() throws BibliotecaException {
        exigirAtendimento();
        return dados.reservas().stream().filter(Reserva::isPendente)
                .sorted(Comparator.comparing((Reserva r) -> r.getObra().getTitulo()).thenComparing(Reserva::getId))
                .collect(Collectors.toList());
    }
}
