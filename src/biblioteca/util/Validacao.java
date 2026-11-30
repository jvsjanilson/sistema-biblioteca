package biblioteca.util;

import java.math.BigDecimal;

import biblioteca.excecao.ValidacaoException;

public final class Validacao {

    private Validacao() {
    }

    public static String exigirTexto(String valor, String campo) throws ValidacaoException {
        if (Texto.vazio(valor)) {
            throw new ValidacaoException("O campo \"" + campo + "\" é obrigatório.");
        }
        return valor.trim();
    }

    public static String exigirDigitos(String valor, int quantidade, String campo) throws ValidacaoException {
        String texto = exigirTexto(valor, campo);
        if (!texto.matches("\\d{" + quantidade + "}")) {
            throw new ValidacaoException(campo + " deve conter exatamente " + quantidade + " dígitos.");
        }
        return texto;
    }

    public static int exigirPositivo(int valor, String campo) throws ValidacaoException {
        if (valor <= 0) {
            throw new ValidacaoException("O campo \"" + campo + "\" deve ser maior que zero.");
        }
        return valor;
    }

    public static BigDecimal exigirValorPositivo(BigDecimal valor, String campo) throws ValidacaoException {
        if (valor == null || valor.signum() <= 0) {
            throw new ValidacaoException("O campo \"" + campo + "\" deve ser maior que zero.");
        }
        return valor;
    }

    public static <T> T exigirInformado(T valor, String campo) throws ValidacaoException {
        if (valor == null) {
            throw new ValidacaoException("O campo \"" + campo + "\" é obrigatório.");
        }
        return valor;
    }
}
