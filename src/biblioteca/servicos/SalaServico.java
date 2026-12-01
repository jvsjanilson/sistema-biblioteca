package biblioteca.servico;

import biblioteca.excecao.BibliotecaException;
import biblioteca.excecao.HorarioIndisponivelException;
import biblioteca.excecao.LeitorBloqueadoException;
import biblioteca.excecao.LimiteExcedidoException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.sala.AgendamentoSala;
import biblioteca.modelo.sala.Sala;
import biblioteca.modelo.sala.StatusAgendamento;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;


public class SalaServico extends ServicoBase {

    public static final int ANTECEDENCIA_MAXIMA_DIAS = 7;
    public static final int DURACAO_MAXIMA_HORAS = 3;
    public static final int JANELA_FALTAS_DIAS = 60;
    public static final int LIMITE_FALTAS = 2;

    public SalaServico(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        super(dados, sessao, arquivo);
    }


    public List<Sala> salasAtivas() throws BibliotecaException {
        exigirLogin();
        return dados.salas().filtrar(Sala::isAtiva);
    }

    public List<AgendamentoSala> ocupacao(int idSala, LocalDate data) throws BibliotecaException {
        exigirLogin();
        Sala sala = dados.salas().buscar(idSala);
        return dados.agendamentos().stream()
                .filter(a -> a.getSala().equals(sala) && a.getData().equals(data) && a.getStatus().ocupaHorario())
                .sorted(Comparator.comparing(AgendamentoSala::getInicio))
                .collect(Collectors.toList());
    }

    public List<AgendamentoSala> meusAgendamentos() throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        return dados.agendamentos().stream().filter(a -> a.getResponsavel().equals(leitor))
                .sorted(Comparator.comparing(AgendamentoSala::getInicioPrevisto).reversed())
                .collect(Collectors.toList());
    }

    public List<AgendamentoSala> agendaDoDia(LocalDate data) throws BibliotecaException {
        exigirAtendimento();
        return dados.agendamentos().stream().filter(a -> a.getData().equals(data))
                .sorted(Comparator.comparing(AgendamentoSala::getInicio))
                .collect(Collectors.toList());
    }

    public List<AgendamentoSala> agendamentosEmAberto() throws BibliotecaException {
        exigirAtendimento();
        return dados.agendamentos().stream().filter(a -> a.getStatus().ocupaHorario())
                .sorted(Comparator.comparing(AgendamentoSala::getInicioPrevisto))
                .collect(Collectors.toList());
    }

    public AgendamentoSala agendar(int idSala, LocalDate data, LocalTime inicio, LocalTime fim, int participantes)
            throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        Sala sala = dados.salas().buscar(idSala);
        LocalDateTime agora = agora();

        if (!fim.isAfter(inicio)) {
            throw new ValidacaoException("O horário final deve ser posterior ao inicial.");
        }
        if (!LocalDateTime.of(data, inicio).isAfter(agora)) {
            throw new RegraNegocioException("Não é possível agendar um horário que já passou.");
        }
        if (data.isAfter(agora.toLocalDate().plusDays(ANTECEDENCIA_MAXIMA_DIAS))) {
            throw new RegraNegocioException("Os agendamentos são abertos com até " + ANTECEDENCIA_MAXIMA_DIAS
                    + " dias de antecedência.");
        }
        if (Duration.between(inicio, fim).toMinutes() > DURACAO_MAXIMA_HORAS * 60L) {
            throw new RegraNegocioException("Cada agendamento pode durar no máximo " + DURACAO_MAXIMA_HORAS + " horas.");
        }
        sala.validarUso(inicio, fim, participantes);
        exigirVinculoVigente(leitor);
        exigirSemBloqueioDeReservas(leitor);
        exigirPoucasFaltas(leitor);

        Optional<AgendamentoSala> futuro = dados.agendamentos().stream()
                .filter(a -> a.getResponsavel().equals(leitor) && a.getStatus() == StatusAgendamento.AGENDADO
                        && a.getInicioPrevisto().isAfter(agora))
                .findFirst();
        if (futuro.isPresent()) {
            throw new LimiteExcedidoException("Você já tem um agendamento ativo (" + futuro.get().getSala().getNome()
                    + ", " + futuro.get().getData().format(DATA) + " às " + futuro.get().getInicio()
                    + "). Cancele-o ou aguarde ele acontecer.");
        }
        Optional<AgendamentoSala> conflito = dados.agendamentos().stream()
                .filter(a -> a.conflitaCom(sala, data, inicio, fim)).findFirst();
        if (conflito.isPresent()) {
            throw new HorarioIndisponivelException(sala.getNome() + " já está reservada das "
                    + conflito.get().getInicio() + " às " + conflito.get().getFim() + " nesse dia.");
        }
        AgendamentoSala agendamento = new AgendamentoSala(dados.agendamentos().gerarId(), sala, leitor, data,
                inicio, fim, participantes);
        dados.agendamentos().adicionar(agendamento);
        salvarAposAlteracao();
        return agendamento;
    }

    private void exigirPoucasFaltas(Usuario leitor) throws LeitorBloqueadoException {
        LocalDate limite = hoje().minusDays(JANELA_FALTAS_DIAS);
        List<AgendamentoSala> faltas = dados.agendamentos().stream()
                .filter(a -> a.getResponsavel().equals(leitor) && a.getStatus() == StatusAgendamento.NAO_COMPARECEU
                        && !a.getData().isBefore(limite))
                .sorted(Comparator.comparing(AgendamentoSala::getData).reversed())
                .collect(Collectors.toList());
        if (faltas.size() >= LIMITE_FALTAS) {
            LocalDate liberacao = faltas.get(LIMITE_FALTAS - 1).getData().plusDays(JANELA_FALTAS_DIAS + 1L);
            throw new LeitorBloqueadoException("Você não compareceu a " + faltas.size() + " agendamentos nos últimos "
                    + JANELA_FALTAS_DIAS + " dias. Novos agendamentos liberados a partir de "
                    + liberacao.format(DATA) + ".");
        }
    }

    public void cancelar(int idAgendamento) throws BibliotecaException {
        exigirLogin();
        AgendamentoSala agendamento = dados.agendamentos().buscar(idAgendamento);
        exigirDonoOuAtendimento(agendamento.getResponsavel());
        agendamento.cancelar(agora());
        salvarAposAlteracao();
    }

    public void registrarEntrada(int idAgendamento) throws BibliotecaException {
        exigirAtendimento();
        dados.agendamentos().buscar(idAgendamento).registrarEntrada(agora());
        salvarAposAlteracao();
    }

    public void registrarSaida(int idAgendamento) throws BibliotecaException {
        exigirAtendimento();
        dados.agendamentos().buscar(idAgendamento).registrarSaida();
        salvarAposAlteracao();
    }

    public void registrarNaoComparecimento(int idAgendamento) throws BibliotecaException {
        exigirAtendimento();
        dados.agendamentos().buscar(idAgendamento).registrarNaoComparecimento(agora());
        salvarAposAlteracao();
    }


    public Sala cadastrarSala(String nome, int minimo, int maximo, String recursos, LocalTime abertura,
                              LocalTime fechamento) throws BibliotecaException {
        exigirAtendimento();
        Sala sala = new Sala(dados.salas().gerarId(), nome, minimo, maximo, recursos, abertura, fechamento);
        dados.salas().adicionar(sala);
        salvarAposAlteracao();
        return sala;
    }

    public void desativarSala(int idSala) throws BibliotecaException {
        exigirAtendimento();
        Sala sala = dados.salas().buscar(idSala);
        LocalDateTime agora = agora();
        long futuros = dados.agendamentos().stream()
                .filter(a -> a.getSala().equals(sala) && a.getStatus() == StatusAgendamento.AGENDADO
                        && a.getInicioPrevisto().isAfter(agora))
                .count();
        if (futuros > 0) {
            throw new RegraNegocioException("A sala tem " + futuros + " agendamento(s) futuro(s). Cancele-os antes.");
        }
        sala.desativar();
        salvarAposAlteracao();
    }
}
