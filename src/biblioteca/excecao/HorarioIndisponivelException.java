package biblioteca.excecao;

public class HorarioIndisponivelException extends RegraNegocioException {
    private static final long serialVersionUID = 1L;

    public HorarioIndisponivelException(String mensagem) {
        super(mensagem);
    }
}