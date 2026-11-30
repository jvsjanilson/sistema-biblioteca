package biblioteca.excecao;

public class TransicaoInvalidaException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public TransicaoInvalidaException(String objeto, Object estadoAtual, Object estadoDesejado) {
        super("Operação não permitida: " + objeto + " está \"" + estadoAtual
                + "\" e não pode passar para \"" + estadoDesejado + "\".");
    }
}
