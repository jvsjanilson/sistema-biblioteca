package biblioteca.ui;

import java.io.Console;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;

public class Entrada {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final Scanner scanner = new Scanner(System.in);

    public static class EntradaEncerradaException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        EntradaEncerradaException() {
            super("Entrada encerrada.");
        }
    }

    public String lerLinha(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new EntradaEncerradaException();
        }
        return scanner.nextLine().trim();
    }

    public int lerOpcao() {
        String texto = lerLinha("Opção: ");
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public String lerObrigatorio(String rotulo) {
        while (true) {
            String valor = lerLinha(rotulo + "*: ");
            if (!valor.isEmpty()) {
                return valor;
            }
            System.out.println("  Campo obrigatório.");
        }
    }

    public String lerOpcional(String rotulo, String atual) {
        String valor = lerLinha(rotulo + " [" + atual + "]: ");
        return valor.isEmpty() ? atual : valor;
    }

    public String lerFiltro(String rotulo) {
        return lerLinha(rotulo + " (Enter para ignorar): ");
    }

    public String lerSenha(String rotulo) {
        Console console = System.console();
        if (console == null) {
            return lerLinha(rotulo + ": ");
        }
        char[] senha = console.readPassword("%s (não aparece ao digitar): ", rotulo);
        if (senha == null) {
            throw new EntradaEncerradaException();
        }
        return new String(senha);
    }

    public int lerInteiroObrigatorio(String rotulo) {
        while (true) {
            String valor = lerObrigatorio(rotulo);
            try {
                return Integer.parseInt(valor);
            } catch (NumberFormatException e) {
                System.out.println("  Informe um número inteiro.");
            }
        }
    }

    public int lerInteiroOpcional(String rotulo, int atual) {
        while (true) {
            String valor = lerLinha(rotulo + " [" + atual + "]: ");
            if (valor.isEmpty()) {
                return atual;
            }
            try {
                return Integer.parseInt(valor);
            } catch (NumberFormatException e) {
                System.out.println("  Informe um número inteiro.");
            }
        }
    }

    public BigDecimal lerValorObrigatorio(String rotulo) {
        while (true) {
            BigDecimal valor = converterValor(lerObrigatorio(rotulo + " (R$)"));
            if (valor != null) {
                return valor;
            }
        }
    }

    public BigDecimal lerValorOpcional(String rotulo, BigDecimal atual) {
        while (true) {
            String texto = lerLinha(rotulo + " (R$) [" + atual + "]: ");
            if (texto.isEmpty()) {
                return atual;
            }
            BigDecimal valor = converterValor(texto);
            if (valor != null) {
                return valor;
            }
        }
    }

    private BigDecimal converterValor(String texto) {
        try {
            String normalizado = texto.contains(",") ? texto.replace(".", "").replace(',', '.') : texto;
            return new BigDecimal(normalizado);
        } catch (NumberFormatException e) {
            System.out.println("  Valor inválido. Exemplo: 129,90");
            return null;
        }
    }

    public LocalDate lerDataObrigatoria(String rotulo) {
        while (true) {
            LocalDate data = converterData(lerObrigatorio(rotulo + " (dd/mm/aaaa)"));
            if (data != null) {
                return data;
            }
        }
    }

    public LocalDate lerDataOpcional(String rotulo, LocalDate atual) {
        while (true) {
            String texto = lerLinha(rotulo + " (dd/mm/aaaa) [" + atual.format(DATA) + "]: ");
            if (texto.isEmpty()) {
                return atual;
            }
            LocalDate data = converterData(texto);
            if (data != null) {
                return data;
            }
        }
    }

    public LocalDate lerDataOuNenhuma(String rotulo, LocalDate atual) {
        String valorAtual = atual == null ? "sem data" : atual.format(DATA);
        while (true) {
            String texto = lerLinha(rotulo + " (dd/mm/aaaa, - para nenhuma) [" + valorAtual + "]: ");
            if (texto.isEmpty()) {
                return atual;
            }
            if (texto.equals("-")) {
                return null;
            }
            LocalDate data = converterData(texto);
            if (data != null) {
                return data;
            }
        }
    }

    private LocalDate converterData(String texto) {
        try {
            return LocalDate.parse(texto, DATA);
        } catch (DateTimeParseException e) {
            System.out.println("  Data inválida. Use o formato dd/mm/aaaa.");
            return null;
        }
    }

    public LocalTime lerHoraObrigatoria(String rotulo) {
        while (true) {
            String texto = lerObrigatorio(rotulo + " (hh:mm)");
            try {
                return LocalTime.parse(texto.length() == 4 ? "0" + texto : texto, HORA);
            } catch (DateTimeParseException e) {
                System.out.println("  Hora inválida. Use o formato hh:mm, por exemplo 14:30.");
            }
        }
    }

    public boolean lerSimNao(String pergunta) {
        while (true) {
            String valor = lerLinha(pergunta + " (s/n)*: ").toLowerCase();
            if (valor.equals("s") || valor.equals("sim")) {
                return true;
            }
            if (valor.equals("n") || valor.equals("nao") || valor.equals("não")) {
                return false;
            }
            System.out.println("  Responda s ou n.");
        }
    }

    public boolean lerSimNaoOpcional(String pergunta, boolean atual) {
        while (true) {
            String valor = lerLinha(pergunta + " (s/n) [" + (atual ? "s" : "n") + "]: ").toLowerCase();
            if (valor.isEmpty()) {
                return atual;
            }
            if (valor.equals("s") || valor.equals("n")) {
                return valor.equals("s");
            }
            System.out.println("  Responda s ou n.");
        }
    }

    public <E extends Enum<E>> E escolher(String rotulo, E[] opcoes, Function<E, String> descricao,
            E atual, boolean permiteNenhum) {
        System.out.println(rotulo + ":");
        for (int i = 0; i < opcoes.length; i++) {
            System.out.println("  " + (i + 1) + " - " + descricao.apply(opcoes[i]));
        }
        String complemento = atual != null ? " [" + descricao.apply(atual) + "]"
                : permiteNenhum ? " (Enter para todas)" : "*";
        while (true) {
            String valor = lerLinha("Escolha" + complemento + ": ");
            if (valor.isEmpty() && (atual != null || permiteNenhum)) {
                return atual;
            }
            try {
                int indice = Integer.parseInt(valor);
                if (indice >= 1 && indice <= opcoes.length) {
                    return opcoes[indice - 1];
                }
            } catch (NumberFormatException e) {

            }
            System.out.println("  Opção inválida.");
        }
    }

    public <T> T selecionar(String titulo, List<T> itens, Function<T, String> chave, Function<T, String> descricao) {
        System.out.println();
        System.out.println(titulo + ":");
        if (itens.isEmpty()) {
            System.out.println("  Nenhum registro elegível para esta operação.");
            return null;
        }
        for (T item : itens) {
            System.out.println("  " + descricao.apply(item));
        }
        while (true) {
            String valor = lerLinha("Informe o ID (0 para voltar): ");
            if (valor.equals("0")) {
                return null;
            }
            for (T item : itens) {
                if (chave.apply(item).equalsIgnoreCase(valor)) {
                    return item;
                }
            }
            System.out.println("  ID fora da lista. Escolha um dos registros acima.");
        }
    }
}
