package biblioteca.excecao;

public class DuplicidadeException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public DuplicidadeException(String mensagem) {
        super(mensagem);
    }
}

