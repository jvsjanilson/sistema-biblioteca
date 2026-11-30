package biblioteca.excecao;

public class ValidacaoException extends BibliotecaException {
    private static final long serialVersionUID = 1L;

    public ValidacaoException(String mensagem) {
        super(mensagem);
    }
}