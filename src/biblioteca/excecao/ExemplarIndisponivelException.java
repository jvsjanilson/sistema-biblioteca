package biblioteca.excecao;

public class ExemplarIndisponivelException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public ExemplarIndisponivelException(String mensagem) {
        super(mensagem);
    }
}