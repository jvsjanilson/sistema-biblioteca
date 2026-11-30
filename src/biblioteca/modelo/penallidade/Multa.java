package biblioteca.modelo.penallidade;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import biblioteca.excecao.AcessoNegadoException;
import biblioteca.excecao.TransicaoInvalidaException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.util.Validacao;

public class Multa extends Penalidade {
    private static final long serialVersionUID = 1L;

    private final BigDecimal valor;
    private final Emprestimo emprestimo;
    private StatusMulta status;
    private LocalDate dataQuitacao;
    private Usuario abonadaPor;
    private String justificativaAbono;

    public Multa(int id, Emprestimo emprestimo, BigDecimal valor, LocalDate dataRegistro, String motivo) {
        super(id, emprestimo.getLeitor(), dataRegistro, motivo);
        this.emprestimo = emprestimo;
        this.valor = valor;
        this.status = StatusMulta.PENDENTE;
    }

    public void pagar(LocalDate hoje) throws TransicaoInvalidaException {
        mudarPara(StatusMulta.PAGA);
        dataQuitacao = hoje;
    }

    /**
     * Perdão da multa por um atendente. Ninguém abona a própria multa (conflito de interesse),
     * e o abono exige justificativa registrada.
     */
    public void abonar(Usuario atendente, String justificativa, LocalDate hoje)
            throws AcessoNegadoException, ValidacaoException, TransicaoInvalidaException {
        if (atendente.equals(getLeitor())) {
            throw new AcessoNegadoException("Conflito de interesse: um atendente não pode abonar a própria multa. "
                    + "Solicite a outro atendente.");
        }
        String texto = Validacao.exigirTexto(justificativa, "Justificativa do abono");
        mudarPara(StatusMulta.ABONADA);
        abonadaPor = atendente;
        justificativaAbono = texto;
        dataQuitacao = hoje;
    }

    private void mudarPara(StatusMulta destino) throws TransicaoInvalidaException {
        if (!status.podeMudarPara(destino)) {
            throw new TransicaoInvalidaException("a multa " + getId(), status, destino);
        }
        status = destino;
    }

    @Override
    public String getTipo() {
        return "Multa";
    }

    @Override
    public boolean estaAtiva(LocalDate hoje) {
        return status == StatusMulta.PENDENTE;
    }

    @Override
    public boolean bloqueiaEmprestimo(LocalDate hoje) {
        return estaAtiva(hoje);
    }

    @Override
    public boolean bloqueiaReservas(LocalDate hoje) {
        return false;
    }

    @Override
    public String descreverSituacao(LocalDate hoje) {
        if (status == StatusMulta.PENDENTE) {
            return "pendente (bloqueia empréstimos e renovações)";
        }
        String data = dataQuitacao.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        if (status == StatusMulta.ABONADA) {
            return "abonada em " + data + " por " + abonadaPor.getNome() + " (" + justificativaAbono + ")";
        }
        return "paga em " + data;
    }

    @Override
    public String getResumo() {
        return String.format(Locale.forLanguageTag("pt-BR"), "R$ %,.2f", valor);
    }

    public BigDecimal getValor() {
        return valor;
    }

    public Emprestimo getEmprestimo() {
        return emprestimo;
    }

    public StatusMulta getStatus() {
        return status;
    }
}
