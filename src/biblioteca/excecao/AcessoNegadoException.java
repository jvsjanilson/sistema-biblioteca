package biblioteca.excecao;

/** Perfil sem permissão, credenciais inválidas ou tentativa de agir sobre registro alheio. */
public class AcessoNegadoException extends BibliotecaException {
    private static final long serialVersionUID = 1L;

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}