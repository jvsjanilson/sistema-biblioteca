package biblioteca.modelo.acervo;

import java.io.Serializable;
import java.util.Objects;

import biblioteca.excecao.TransicaoInvalidaException;

public class Exemplar implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String tombo;
    private final Obra obra;
    private SituacaoExemplar situacao;

    Exemplar(String tombo, Obra obra) {
        this.tombo = tombo;
        this.obra = obra;
        this.situacao = SituacaoExemplar.DISPONIVEL;
    }

    public void emprestar() throws TransicaoInvalidaException {
        mudarPara(SituacaoExemplar.EMPRESTADO);
    }

    /** Volta para a estante (após devolução, fim de manutenção ou reserva não retirada). */
    public void disponibilizar() throws TransicaoInvalidaException {
        mudarPara(SituacaoExemplar.DISPONIVEL);
    }

    public void separarParaReserva() throws TransicaoInvalidaException {
        mudarPara(SituacaoExemplar.AGUARDANDO_RETIRADA);
    }

    public void enviarParaManutencao() throws TransicaoInvalidaException {
        mudarPara(SituacaoExemplar.EM_MANUTENCAO);
    }

    public void registrarExtravio() throws TransicaoInvalidaException {
        mudarPara(SituacaoExemplar.EXTRAVIADO);
    }

    public void baixar() throws TransicaoInvalidaException {
        mudarPara(SituacaoExemplar.BAIXADO);
    }

    private void mudarPara(SituacaoExemplar destino) throws TransicaoInvalidaException {
        if (!situacao.podeMudarPara(destino)) {
            throw new TransicaoInvalidaException("o exemplar " + tombo, situacao, destino);
        }
        situacao = destino;
    }

    public String getTombo() {
        return tombo;
    }

    public Obra getObra() {
        return obra;
    }

    public SituacaoExemplar getSituacao() {
        return situacao;
    }

    public boolean isDisponivel() {
        return situacao == SituacaoExemplar.DISPONIVEL;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Exemplar)) {
            return false;
        }
        return tombo.equals(((Exemplar) outro).tombo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tombo);
    }

    @Override
    public String toString() {
        return tombo + " (" + situacao + ")";
    }
}
