package biblioteca.servico;

import biblioteca.excecao.AcessoNegadoException;
import biblioteca.excecao.LeitorBloqueadoException;
import biblioteca.excecao.PersistenciaException;
import biblioteca.excecao.TransicaoInvalidaException;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.acervo.SituacaoExemplar;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.circulacao.Reserva;
import biblioteca.modelo.circulacao.StatusReserva;
import biblioteca.modelo.penalidade.Penalidade;
import biblioteca.modelo.penalidade.Suspensao;
import biblioteca.modelo.usuario.Perfil;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public abstract class ServicoBase {

    protected static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    protected final BaseDados dados;
    protected final Sessao sessao;
    private final ArquivoDados arquivo;

    protected ServicoBase(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        this.dados = dados;
        this.sessao = sessao;
        this.arquivo = arquivo;
    }

    protected LocalDate hoje() {
        return LocalDate.now();
    }

    protected LocalDateTime agora() {
        return LocalDateTime.now();
    }

    protected void salvarAposAlteracao() throws PersistenciaException {
        arquivo.salvar(dados);
    }

    protected Usuario exigirLogin() throws AcessoNegadoException {
        if (!sessao.isAtiva()) {
            throw new AcessoNegadoException("É necessário entrar no sistema.");
        }
        return sessao.getUsuario();
    }

    protected Usuario exigirAtendimento() throws AcessoNegadoException {
        Usuario usuario = exigirLogin();
        if (sessao.getPerfil() != Perfil.BIBLIOTECARIO) {
            throw new AcessoNegadoException("Operação exclusiva do perfil de atendimento.");
        }
        return usuario;
    }

    protected Usuario exigirLeitor() throws AcessoNegadoException {
        Usuario usuario = exigirLogin();
        if (sessao.getPerfil() != Perfil.LEITOR) {
            throw new AcessoNegadoException("Operação disponível apenas no perfil de leitor.");
        }
        return usuario;
    }

    protected boolean emAtendimento() {
        return sessao.isAtiva() && sessao.getPerfil() == Perfil.BIBLIOTECARIO;
    }

    /** No perfil de leitor, só é possível agir sobre os próprios registros. */
    protected void exigirDonoOuAtendimento(Usuario dono) throws AcessoNegadoException {
        Usuario usuario = exigirLogin();
        if (!emAtendimento() && !usuario.equals(dono)) {
            throw new AcessoNegadoException("Este registro pertence a outro leitor.");
        }
    }

    protected List<Penalidade> penalidadesAtivas(Usuario leitor) {
        LocalDate hoje = hoje();
        return dados.penalidades().filtrar(p -> p.getLeitor().equals(leitor) && p.estaAtiva(hoje));
    }

    protected void exigirVinculoVigente(Usuario leitor) throws LeitorBloqueadoException {
        if (!leitor.temVinculoVigente(hoje())) {
            throw new LeitorBloqueadoException("O vínculo de " + leitor.getNome()
                    + " não está vigente. Procure a coordenação do curso ou o setor de pessoal.");
        }
    }

    protected void exigirSemBloqueioDeEmprestimo(Usuario leitor) throws LeitorBloqueadoException {
        Optional<Penalidade> bloqueio = penalidadesAtivas(leitor).stream()
                .filter(p -> p.bloqueiaEmprestimo(hoje())).findFirst();
        if (bloqueio.isPresent()) {
            throw new LeitorBloqueadoException(leitor.getNome() + " possui " + bloqueio.get().getTipo().toLowerCase()
                    + " pendente (" + bloqueio.get().getMotivo() + "). Empréstimos e renovações estão bloqueados.");
        }
    }

    protected void exigirSemBloqueioDeReservas(Usuario leitor) throws LeitorBloqueadoException {
        Optional<Penalidade> bloqueio = penalidadesAtivas(leitor).stream()
                .filter(p -> p.bloqueiaReservas(hoje())).findFirst();
        if (bloqueio.isPresent()) {
            throw new LeitorBloqueadoException(leitor.getNome() + " está com "
                    + bloqueio.get().getTipo().toLowerCase() + " " + bloqueio.get().descreverSituacao(hoje()) + ".");
        }
    }

    protected List<Emprestimo> emprestimosAtivosDe(Usuario leitor) {
        return dados.emprestimos().filtrar(e -> e.isAtivo() && e.getLeitor().equals(leitor));
    }

    protected List<Reserva> filaDe(Obra obra) {
        return dados.reservas().stream()
                .filter(r -> r.getObra().equals(obra) && r.getStatus() == StatusReserva.NA_FILA)
                .sorted(Comparator.comparing(Reserva::getId))
                .collect(Collectors.toList());
    }

    protected String destinarExemplar(Exemplar exemplar) throws TransicaoInvalidaException {
        List<Reserva> fila = filaDe(exemplar.getObra());
        if (!fila.isEmpty() && exemplar.getObra().isAtiva()) {
            Reserva proxima = fila.get(0);
            if (exemplar.getSituacao() != SituacaoExemplar.AGUARDANDO_RETIRADA) {
                exemplar.separarParaReserva();
            }
            proxima.disponibilizar(exemplar, hoje());
            return "Exemplar " + exemplar.getTombo() + " separado para " + proxima.getLeitor().getNome()
                    + " (primeiro da fila), com retirada até " + proxima.getPrazoRetirada().format(DATA) + ".";
        }
        if (exemplar.getSituacao() != SituacaoExemplar.DISPONIVEL) {
            exemplar.disponibilizar();
        }
        return "Exemplar " + exemplar.getTombo() + " voltou para a estante.";
    }

    protected Suspensao aplicarSuspensao(Usuario leitor, int dias, String motivo) {
        LocalDate hoje = hoje();
        LocalDate inicio = dados.penalidades().stream()
                .filter(Suspensao.class::isInstance)
                .map(Suspensao.class::cast)
                .filter(s -> s.getLeitor().equals(leitor) && s.estaAtiva(hoje))
                .map(s -> s.getDataFim().plusDays(1))
                .max(Comparator.naturalOrder())
                .orElse(hoje);
        Suspensao suspensao = new Suspensao(dados.penalidades().gerarId(), leitor, hoje, inicio, dias, motivo);
        dados.penalidades().adicionar(suspensao);
        return suspensao;
    }
}
