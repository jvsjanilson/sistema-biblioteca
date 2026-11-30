package biblioteca.excecao;

public class RegraNegocioException extends BibliotecaException {
    private static final long serialVersionUID = 1L;

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
