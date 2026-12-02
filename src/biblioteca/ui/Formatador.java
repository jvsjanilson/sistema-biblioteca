package biblioteca.ui;

import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.aquisicao.SolicitacaoAquisicao;
import biblioteca.modelo.aquisicao.StatusSolicitacao;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.circulacao.Reserva;
import biblioteca.modelo.circulacao.StatusReserva;
import biblioteca.modelo.penalidade.Penalidade;
import biblioteca.modelo.sala.AgendamentoSala;
import biblioteca.modelo.sala.Sala;
import biblioteca.modelo.usuario.Perfil;
import biblioteca.modelo.usuario.Usuario;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

final class Formatador {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");

    private Formatador() {
    }

    static String data(LocalDate data) {
        return data == null ? "-" : data.format(DATA);
    }

    static String moeda(BigDecimal valor) {
        return String.format(BRASIL, "R$ %,.2f", valor);
    }

    static String obra(Obra obra, LocalDate hoje, int fila) {
        String disponibilidade;
        if (!obra.podeCircular(hoje)) {
            disponibilidade = "consulta local";
        } else {
            disponibilidade = obra.contarDisponiveis() + " de " + obra.contarEmCirculacao() + " na estante"
                    + (fila > 0 ? ", " + fila + " na fila" : "");
        }
        return "[" + obra.getId() + "] " + obra.getTipo() + " | " + obra.getTitulo() + " - " + obra.getAutor()
                + " (" + obra.getAno() + ") | " + obra.getArea().getDescricao() + " | " + disponibilidade;
    }

    static String usuario(Usuario usuario) {
        String perfis = usuario.getPerfis().stream().map(Perfil::getDescricao).collect(Collectors.joining(" + "));
        return "[" + usuario.getId() + "] " + usuario.getNome() + " (" + usuario.getLogin() + ") | "
                + usuario.descreverVinculos() + " | " + perfis + (usuario.isAtivo() ? "" : " | DESATIVADO");
    }

    static String emprestimo(Emprestimo e, LocalDate hoje, boolean mostrarLeitor) {
        StringBuilder texto = new StringBuilder("[" + e.getId() + "] " + e.getObra().getTitulo()
                + " (" + e.getExemplar().getTombo() + ")");
        if (mostrarLeitor) {
            texto.append(" | leitor: ").append(e.getLeitor().getNome());
        }
        texto.append(" | retirado em ").append(data(e.getDataEmprestimo()));
        if (e.isAtivo()) {
            texto.append(" | devolver até ").append(data(e.getDataPrevistaDevolucao()))
                    .append(" | renovações ").append(e.getRenovacoes()).append('/')
                    .append(e.getObra().getLimiteRenovacoes());
            if (e.estaAtrasado(hoje)) {
                texto.append(" | ATRASADO ").append(e.diasAtraso(hoje)).append(" dia(s), multa estimada ")
                        .append(moeda(e.calcularMultaEstimada(hoje)));
            }
        } else {
            texto.append(" | ").append(e.getStatus()).append(" em ").append(data(e.getDataEncerramento()));
        }
        return texto.toString();
    }

    static String reserva(Reserva r, int posicao, boolean mostrarLeitor) {
        StringBuilder texto = new StringBuilder("[" + r.getId() + "] " + r.getObra().getTitulo());
        if (mostrarLeitor) {
            texto.append(" | leitor: ").append(r.getLeitor().getNome());
        }
        texto.append(" | desde ").append(data(r.getDataReserva())).append(" | ").append(r.getStatus());
        if (r.getStatus() == StatusReserva.NA_FILA) {
            texto.append(" (posição ").append(posicao).append(')');
        } else if (r.getStatus() == StatusReserva.AGUARDANDO_RETIRADA) {
            texto.append(": exemplar ").append(r.getExemplarSeparado().getTombo())
                    .append(", retirar até ").append(data(r.getPrazoRetirada()));
        }
        return texto.toString();
    }

    static String penalidade(Penalidade p, LocalDate hoje, boolean mostrarLeitor) {
        return "[" + p.getId() + "] " + p.getTipo() + " " + p.getResumo()
                + (mostrarLeitor ? " | leitor: " + p.getLeitor().getNome() : "")
                + " | " + p.getMotivo() + " | " + p.descreverSituacao(hoje);
    }

    static String sala(Sala s) {
        return "[" + s.getId() + "] " + s.getNome() + " | " + s.getCapacidadeMinima() + " a " + s.getCapacidadeMaxima()
                + " pessoas | " + s.getRecursos() + " | " + s.getAbertura() + "-" + s.getFechamento()
                + (s.isAtiva() ? "" : " | DESATIVADA");
    }

    static String agendamento(AgendamentoSala a, boolean mostrarResponsavel) {
        return "[" + a.getId() + "] " + a.getSala().getNome() + " | " + data(a.getData()) + " " + a.getInicio()
                + "-" + a.getFim() + " | " + a.getParticipantes() + " pessoa(s)"
                + (mostrarResponsavel ? " | " + a.getResponsavel().getNome() : "") + " | " + a.getStatus();
    }

    static String solicitacao(SolicitacaoAquisicao s) {
        StringBuilder texto = new StringBuilder("[" + s.getId() + "] " + s.getTitulo() + " - " + s.getAutor()
                + " | " + s.getArea().getDescricao() + " | " + s.getInteressados().size() + " interessado(s) | "
                + s.getStatus());
        if (s.getStatus() == StatusSolicitacao.RECUSADA) {
            texto.append(": ").append(s.getMotivoRecusa());
        } else if (s.getStatus() == StatusSolicitacao.ADQUIRIDA) {
            texto.append(": disponível no acervo (ID ").append(s.getObraAdquirida().getId()).append(')');
        }
        return texto.toString();
    }
}
