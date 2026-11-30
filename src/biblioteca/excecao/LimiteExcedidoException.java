package biblioteca.excecao;

public class LimiteExcedidoException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public LimiteExcedidoException(String mensagem) {
        super(mensagem);
    }
}
