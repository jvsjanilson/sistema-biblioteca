package biblioteca.app;

import biblioteca.excecao.BibliotecaException;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;
import biblioteca.servico.Servicos;
import biblioteca.ui.Entrada;
import biblioteca.ui.TelaInicial;

import java.nio.file.Paths;

public class Main {

    public static void main(String[] args) {
        ArquivoDados arquivo = new ArquivoDados(Paths.get("dados", "biblioteca.dat"));
        BaseDados dados = arquivo.carregar();
        System.out.println(arquivo.getMensagemCarregamento());

        Servicos servicos = new Servicos(dados, arquivo);
        try {
            int expiradas = servicos.circulacao().processarReservasVencidas();
            if (expiradas > 0) {
                System.out.println(expiradas + " reserva(s) com prazo de retirada vencido foram encerradas.");
            }
        } catch (BibliotecaException e) {
            System.out.println("Aviso: " + e.getMessage());
        }

        try {
            new TelaInicial(servicos, new Entrada()).executar();
        } catch (Entrada.EntradaEncerradaException e) {
            System.out.println();
        }
        System.out.println("Sistema encerrado. Os dados já estão salvos.");
    }
}
