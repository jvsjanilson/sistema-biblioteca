package biblioteca.excecao;

public class EntidadeNaoEncontradaException extends BibliotecaException {
    private static final long serialVersionUID = 1L;

    public EntidadeNaoEncontradaException(String entidade, Object chave) {
        super(entidade + " " + chave + " não encontrado(a).");
    }
}