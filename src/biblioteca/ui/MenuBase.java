package biblioteca.ui;

import biblioteca.excecao.BibliotecaException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.circulacao.Reserva;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.servico.Servicos;

import java.time.LocalDate;
import java.util.List;

abstract class MenuBase {

    enum Saida {
        ENCERRAR_SESSAO, ENCERRAR_SISTEMA
    }

  
    enum ModoConsulta {
        PUBLICO, LEITOR, ATENDIMENTO
    }

    @FunctionalInterface
    interface Acao {
        void executar() throws BibliotecaException;
    }

    protected final Servicos servicos;
    protected final Entrada entrada;

    protected MenuBase(Servicos servicos, Entrada entrada) {
        this.servicos = servicos;
        this.entrada = entrada;
    }

    protected void executar(Acao acao) {
        try {
            acao.executar();
        } catch (BibliotecaException e) {
            System.out.println("[!] " + e.getMessage());
        }
    }

    protected void titulo(String texto) {
        System.out.println();
        System.out.println("=== " + texto + " ===");
    }

    protected void sucesso(String mensagem) {
        System.out.println("[OK] " + mensagem);
    }

    protected void opcaoInvalida() {
        System.out.println("Opção inválida.");
    }

    protected LocalDate hoje() {
        return LocalDate.now();
    }

    protected List<Obra> pesquisarAcervo() {
        System.out.println("Pesquisa no acervo. Combine os filtros que quiser.");
        String titulo = entrada.lerFiltro("Título contém");
        String autor = entrada.lerFiltro("Autor contém");
        AreaConhecimento area = entrada.escolher("Área de conhecimento", AreaConhecimento.values(),
                AreaConhecimento::getDescricao, null, true);
        List<Obra> resultados = servicos.acervo().pesquisar(titulo, autor, area);
        System.out.println();
        System.out.println("Resultados encontrados (" + resultados.size() + "):");
        for (Obra obra : resultados) {
            System.out.println("  " + Formatador.obra(obra, hoje(), servicos.acervo().tamanhoDaFila(obra)));
        }
        return resultados;
    }

    protected void consultarAcervo(ModoConsulta modo) {
        List<Obra> resultados = pesquisarAcervo();
        if (resultados.isEmpty()) {
            return;
        }
        while (true) {
            String valor = entrada.lerLinha("Informe o ID para ver detalhes (0 para voltar): ");
            if (valor.equals("0")) {
                return;
            }
            Obra escolhida = resultados.stream().filter(o -> String.valueOf(o.getId()).equals(valor))
                    .findFirst().orElse(null);
            if (escolhida == null) {
                System.out.println("  ID fora da lista.");
                continue;
            }
            mostrarDetalhes(escolhida, modo);
            if (modo == ModoConsulta.LEITOR) {
                oferecerReserva(escolhida);
            }
        }
    }

    protected Obra selecionarObra() {
        List<Obra> resultados = pesquisarAcervo();
        if (resultados.isEmpty()) {
            return null;
        }
        while (true) {
            String valor = entrada.lerLinha("Informe o ID da obra (0 para voltar): ");
            if (valor.equals("0")) {
                return null;
            }
            for (Obra obra : resultados) {
                if (String.valueOf(obra.getId()).equals(valor)) {
                    return obra;
                }
            }
            System.out.println("  ID fora da lista.");
        }
    }

    protected void mostrarDetalhes(Obra obra, ModoConsulta modo) {
        LocalDate hoje = hoje();
        System.out.println();
        System.out.println(obra.getTitulo().toUpperCase());
        System.out.println("  " + obra.getTipo() + " | " + obra.getAutor() + " | " + obra.getAno() + " | "
                + obra.getDetalhes());
        System.out.println("  Área: " + obra.getArea().getDescricao());
        if (!obra.podeCircular(hoje)) {
            System.out.println("  " + obra.getRestricaoCirculacao());
        } else {
            System.out.println("  Empréstimo de até " + obra.getPrazoMaximoDias() + " dias, "
                    + obra.getLimiteRenovacoes() + " renovação(ões), multa de "
                    + Formatador.moeda(obra.getMultaDiaria()) + " por dia de atraso.");
            System.out.println("  Na estante: " + obra.contarDisponiveis() + " de " + obra.contarEmCirculacao()
                    + " exemplar(es) | fila de reserva: " + servicos.acervo().tamanhoDaFila(obra) + " leitor(es)");
        }
        if (modo == ModoConsulta.ATENDIMENTO) {
            System.out.println("  Valor de reposição: " + Formatador.moeda(obra.getValorReposicao()));
            for (Exemplar exemplar : obra.getExemplares()) {
                System.out.println("    " + exemplar);
            }
        }
    }

    protected void oferecerReserva(Obra obra) {
        if (!obra.podeCircular(hoje())) {
            return;
        }
        if (obra.contarDisponiveis() > 0) {
            System.out.println("  Disponível: retire no balcão de atendimento.");
            return;
        }
        if (obra.contarEmCirculacao() > 0
                && entrada.lerSimNao("  Nenhum exemplar na estante. Entrar na fila de reserva?")) {
            executar(() -> {
                Reserva reserva = servicos.circulacao().reservar(obra.getId());
                sucesso("Reserva #" + reserva.getId() + " registrada. Sua posição na fila: "
                        + servicos.circulacao().posicaoNaFila(reserva) + ".");
            });
        }
    }

    protected Usuario selecionarUsuario(String titulo) throws BibliotecaException {
        titulo(titulo);
        while (true) {
            String termo = entrada.lerLinha("Digite parte do nome, matrícula/SIAPE ou Enter para listar todos "
                    + "(0 para voltar): ");
            if (termo.equals("0")) {
                return null;
            }
            List<Usuario> resultados = servicos.usuarios().buscar(termo);
            if (resultados.isEmpty()) {
                System.out.println("  Nenhum usuário encontrado.");
                continue;
            }
            System.out.println("Resultados encontrados (" + resultados.size() + "):");
            for (Usuario usuario : resultados) {
                System.out.println("  " + Formatador.usuario(usuario));
            }
            String valor = entrada.lerLinha("Informe o ID desejado (0 para nova busca): ");
            for (Usuario usuario : resultados) {
                if (String.valueOf(usuario.getId()).equals(valor)) {
                    return usuario;
                }
            }
            if (!valor.equals("0")) {
                System.out.println("  ID fora da lista.");
            }
        }
    }
}
