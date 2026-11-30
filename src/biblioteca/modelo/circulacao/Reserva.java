package biblioteca.modelo.circulacao;

import java.io.Serializable;
import java.time.LocalDate;

import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.TransicaoInvalidaException;
import biblioteca.modelo.Identificavel;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.usuario.Usuario;

public class Reserva implements Identificavel, Serializable {
    private static final long serialVersionUID = 1L;

    public static final int DIAS_PARA_RETIRADA = 2;

    private final int id;
    private final Usuario leitor;
    private final Obra obra;
    private final LocalDate dataReserva;
    private StatusReserva status;
    private Exemplar exemplarSeparado;
    private LocalDate prazoRetirada;

    public Reserva(int id, Usuario leitor, Obra obra, LocalDate dataReserva) {
        this.id = id;
        this.leitor = leitor;
        this.obra = obra;
        this.dataReserva = dataReserva;
        this.status = StatusReserva.NA_FILA;
    }

    /** Vincula o exemplar separado e inicia o prazo de retirada. */
    public void disponibilizar(Exemplar exemplar, LocalDate hoje) throws TransicaoInvalidaException {
        mudarPara(StatusReserva.AGUARDANDO_RETIRADA);
        this.exemplarSeparado = exemplar;
        this.prazoRetirada = hoje.plusDays(DIAS_PARA_RETIRADA);
    }

    public void registrarRetirada() throws TransicaoInvalidaException {
        mudarPara(StatusReserva.ATENDIDA);
    }

    /** Só expira depois do prazo; devolve o exemplar que estava separado. */
    public Exemplar expirar(LocalDate hoje) throws RegraNegocioException {
        if (!prazoVencido(hoje)) {
            throw new RegraNegocioException("A reserva " + id + " ainda está dentro do prazo de retirada.");
        }
        mudarPara(StatusReserva.EXPIRADA);
        return exemplarSeparado;
    }

    /** Cancela; se havia exemplar separado, ele é devolvido para ser repassado. */
    public Exemplar cancelar() throws TransicaoInvalidaException {
        boolean tinhaExemplar = status == StatusReserva.AGUARDANDO_RETIRADA;
        mudarPara(StatusReserva.CANCELADA);
        return tinhaExemplar ? exemplarSeparado : null;
    }

    private void mudarPara(StatusReserva destino) throws TransicaoInvalidaException {
        if (!status.podeMudarPara(destino)) {
            throw new TransicaoInvalidaException("a reserva " + id, status, destino);
        }
        status = destino;
    }

    public boolean prazoVencido(LocalDate hoje) {
        return status == StatusReserva.AGUARDANDO_RETIRADA && hoje.isAfter(prazoRetirada);
    }

    public boolean isPendente() {
        return status.isPendente();
    }

    @Override
    public int getId() {
        return id;
    }

    public Usuario getLeitor() {
        return leitor;
    }

    public Obra getObra() {
        return obra;
    }

    public LocalDate getDataReserva() {
        return dataReserva;
    }

    public StatusReserva getStatus() {
        return status;
    }

    public Exemplar getExemplarSeparado() {
        return exemplarSeparado;
    }

    public LocalDate getPrazoRetirada() {
        return prazoRetirada;
    }
}
