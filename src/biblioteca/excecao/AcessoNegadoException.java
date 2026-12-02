package biblioteca.excecao;

public class AcessoNegadoException extends BibliotecaException {
    private static final long serialVersionUID = 1L;

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}