package biblioteca.excecao;

public class LeitorBloqueadoException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public LeitorBloqueadoException(String mensagem) {
        super(mensagem);
    }
}
