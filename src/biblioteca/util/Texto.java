package biblioteca.util;

import java.text.Normalizer;
import java.util.Locale;

public class Texto {
    private Texto() {
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    public static boolean contem(String texto, String termo) {
        return vazio(termo) || normalizar(texto).contains(normalizar(termo));
    }

    public static boolean mesmoTexto(String a, String b) {
        return normalizar(a).equals(normalizar(b));
    }

    public static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
}
