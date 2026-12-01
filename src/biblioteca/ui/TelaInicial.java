package biblioteca.ui;

import biblioteca.excecao.AcessoNegadoException;
import biblioteca.excecao.BibliotecaException;
import biblioteca.modelo.usuario.Perfil;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.servico.Servicos;

import java.util.ArrayList;
import java.util.List;

public class TelaInicial extends MenuBase {

    public TelaInicial(Servicos servicos, Entrada entrada) {
        super(servicos, entrada);
    }

    public void executar() {
        while (true) {
            titulo("SISTEMA DA BIBLIOTECA UNIVERSITÁRIA");
            System.out.println("1 - Entrar");
            System.out.println("2 - Consultar catálogo público");
            System.out.println("0 - Sair");
            switch (entrada.lerOpcao()) {
                case 1:
                    if (entrar() == Saida.ENCERRAR_SISTEMA) {
                        return;
                    }
                    break;
                case 2:
                    titulo("CATÁLOGO PÚBLICO");
                    System.out.println("Consulta aberta à comunidade externa. Visitantes podem ler as obras no salão");
                    System.out.println(
                            "de leitura; empréstimos, reservas e salas são exclusivos da comunidade universitária.");
                    consultarAcervo(ModoConsulta.PUBLICO);
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private Saida entrar() {
        titulo("ENTRAR");
        String login = entrada.lerObrigatorio("Login");
        String senha = entrada.lerSenha("Senha");
        try {
            Usuario usuario = servicos.autenticacao().autenticar(login, senha);
            Perfil perfil = escolherPerfil(usuario);
            if (perfil == null) {
                return Saida.ENCERRAR_SESSAO;
            }
            servicos.autenticacao().iniciarSessao(usuario, perfil);
            int expiradas = servicos.circulacao().processarReservasVencidas();
            if (expiradas > 0) {
                System.out.println("(" + expiradas + " reserva(s) com prazo de retirada vencido foram encerradas.)");
            }
        } catch (BibliotecaException e) {
            System.out.println("[!] " + e.getMessage());
            return Saida.ENCERRAR_SESSAO;
        }

        Saida saida = servicos.sessao().getPerfil() == Perfil.BIBLIOTECARIO
                ? new MenuAtendimento(servicos, entrada).executar()
                : new MenuLeitor(servicos, entrada).executar();
        servicos.autenticacao().encerrarSessao();
        System.out.println("Sessão encerrada.");
        return saida;
    }

    private Perfil escolherPerfil(Usuario usuario) throws AcessoNegadoException {
        List<Perfil> perfis = new ArrayList<>(usuario.getPerfis());
        if (perfis.size() == 1) {
            return perfis.get(0);
        }
        System.out.println("Olá, " + usuario.getNome() + ". Entrar como:");
        for (int i = 0; i < perfis.size(); i++) {
            System.out.println((i + 1) + " - " + perfis.get(i).getDescricao());
        }
        System.out.println("0 - Voltar");
        while (true) {
            int opcao = entrada.lerOpcao();
            if (opcao == 0) {
                return null;
            }
            if (opcao >= 1 && opcao <= perfis.size()) {
                return perfis.get(opcao - 1);
            }
            opcaoInvalida();
        }
    }
}
