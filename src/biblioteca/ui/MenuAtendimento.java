package biblioteca.ui;

import biblioteca.excecao.BibliotecaException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Livro;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.acervo.Periodico;
import biblioteca.modelo.acervo.SituacaoExemplar;
import biblioteca.modelo.aquisicao.SolicitacaoAquisicao;
import biblioteca.modelo.aquisicao.StatusSolicitacao;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.circulacao.Reserva;
import biblioteca.modelo.penalidade.Multa;
import biblioteca.modelo.penalidade.Penalidade;
import biblioteca.modelo.sala.AgendamentoSala;
import biblioteca.modelo.sala.Sala;
import biblioteca.modelo.sala.StatusAgendamento;
import biblioteca.modelo.usuario.Perfil;
import biblioteca.modelo.usuario.TipoVinculo;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.modelo.usuario.Vinculo;
import biblioteca.servico.RelatorioServico.IndicadorDemanda;
import biblioteca.servico.Servicos;
import biblioteca.util.Texto;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

class MenuAtendimento extends MenuBase {

    MenuAtendimento(Servicos servicos, Entrada entrada) {
        super(servicos, entrada);
    }

    Saida executar() {
        mostrarAvisos();
        while (true) {
            titulo("MENU DE ATENDIMENTO - " + servicos.sessao().getUsuario().getNome());
            System.out.println("1 - Usuários");
            System.out.println("2 - Acervo");
            System.out.println("3 - Circulação");
            System.out.println("4 - Pendências (multas e suspensões)");
            System.out.println("5 - Salas de Estudo Multimídia");
            System.out.println("6 - Solicitações de compra");
            System.out.println("7 - Relatórios");
            System.out.println("0 - Encerrar sessão");
            System.out.println("99 - Encerrar sistema");
            switch (entrada.lerOpcao()) {
                case 1:
                    menuUsuarios();
                    break;
                case 2:
                    menuAcervo();
                    break;
                case 3:
                    menuCirculacao();
                    break;
                case 4:
                    menuPendencias();
                    break;
                case 5:
                    menuSalas();
                    break;
                case 6:
                    menuSolicitacoes();
                    break;
                case 7:
                    menuRelatorios();
                    break;
                case 0:
                    return Saida.ENCERRAR_SESSAO;
                case 99:
                    return Saida.ENCERRAR_SISTEMA;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void mostrarAvisos() {
        executar(() -> {
            int retiradas = servicos.circulacao().reservasAguardandoRetirada().size();
            int atrasados = servicos.relatorios().emprestimosAtrasados().size();
            long solicitacoes = servicos.aquisicoes().emAberto().stream()
                    .filter(s -> s.getStatus() == StatusSolicitacao.PENDENTE).count();
            System.out.println("Hoje: " + retiradas + " reserva(s) aguardando retirada | " + atrasados
                    + " empréstimo(s) em atraso | " + solicitacoes + " solicitação(ões) de compra para avaliar.");
        });
    }

    // =====================================================================
    // USUÁRIOS
    // =====================================================================

    private void menuUsuarios() {
        while (true) {
            titulo("USUÁRIOS");
            System.out.println("1 - Novo cadastro");
            System.out.println("2 - Consultar usuários");
            System.out.println("3 - Editar cadastro");
            System.out.println("4 - Conceder perfil de atendimento");
            System.out.println("5 - Revogar perfil de atendimento");
            System.out.println("6 - Desativar usuário");
            System.out.println("7 - Adicionar vínculo");
            System.out.println("8 - Encerrar vínculo");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    menuNovoCadastro();
                    break;
                case 2:
                    executar(this::consultarUsuario);
                    break;
                case 3:
                    executar(this::editarUsuario);
                    break;
                case 4:
                    executar(() -> {
                        Usuario u = selecionarUsuario("CONCEDER PERFIL DE ATENDIMENTO");
                        if (u != null) {
                            servicos.usuarios().concederAtendimento(u.getId());
                            sucesso(u.getNome() + " agora pode entrar como atendimento da biblioteca.");
                        }
                    });
                    break;
                case 5:
                    executar(this::revogarAtendimento);
                    break;
                case 6:
                    executar(() -> {
                        Usuario u = selecionarUsuario("DESATIVAR USUÁRIO");
                        if (u != null && entrada.lerSimNao("Desativar a conta de " + u.getNome() + "?")) {
                            servicos.usuarios().desativar(u.getId());
                            sucesso("Conta desativada. O histórico foi preservado.");
                        }
                    });
                    break;
                case 7:
                    executar(this::adicionarVinculo);
                    break;
                case 8:
                    executar(this::encerrarVinculo);
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void menuNovoCadastro() {
        while (true) {
            titulo("NOVO CADASTRO");
            TipoVinculo[] tipos = TipoVinculo.values();
            for (int i = 0; i < tipos.length; i++) {
                System.out.println((i + 1) + " - " + tipos[i].getDescricao());
            }
            System.out.println("0 - Voltar");
            int opcao = entrada.lerOpcao();
            if (opcao == 0) {
                return;
            }
            if (opcao < 1 || opcao > tipos.length) {
                opcaoInvalida();
                continue;
            }
            executar(() -> cadastrar(tipos[opcao - 1]));
        }
    }

    /** Um único formulário para todos os tipos: só aparecem os campos que o tipo usa. */
    private void cadastrar(TipoVinculo tipo) throws BibliotecaException {
        System.out.println("Campos com * são obrigatórios.");
        String nome = entrada.lerObrigatorio("Nome completo");
        String login = entrada.lerObrigatorio("Login");
        String senha = entrada.lerObrigatorio("Senha inicial (mínimo 6 caracteres)");
        DadosVinculo v = lerNovoVinculo(tipo);
        Usuario usuario = servicos.usuarios().cadastrar(nome, login, senha, tipo, v.identificador, v.unidade,
                v.area, v.fimVigencia, v.atuaNaBiblioteca);
        sucesso("Cadastro realizado: " + Formatador.usuario(usuario));
    }

    /** Campos de um vínculo, lidos conforme o tipo. */
    private static final class DadosVinculo {
        private String identificador;
        private String unidade;
        private AreaConhecimento area;
        private LocalDate fimVigencia;
        private boolean atuaNaBiblioteca;
    }

    private DadosVinculo lerNovoVinculo(TipoVinculo tipo) {
        DadosVinculo v = new DadosVinculo();
        v.identificador = entrada.lerObrigatorio(tipo.getRotuloIdentificador()
                + " (" + tipo.getDigitosIdentificador() + " dígitos)");
        v.unidade = entrada.lerObrigatorio(tipo.getRotuloUnidade());
        v.area = tipo.temArea()
                ? entrada.escolher(tipo.getRotuloArea(), AreaConhecimento.values(), AreaConhecimento::getDescricao,
                        null, false)
                : null;
        v.fimVigencia = tipo.exigeFimVigencia()
                ? entrada.lerDataObrigatoria(tipo.getRotuloFimVigencia())
                : entrada.lerDataOuNenhuma(tipo.getRotuloFimVigencia(), null);
        v.atuaNaBiblioteca = tipo.podeAtuarNaBiblioteca() && entrada.lerSimNao(tipo.getRotuloAtuacao() + "?");
        return v;
    }

    private void adicionarVinculo() throws BibliotecaException {
        Usuario u = selecionarUsuario("ADICIONAR VÍNCULO");
        if (u == null) {
            return;
        }
        System.out.println("Vínculos atuais: " + u.descreverVinculos());
        TipoVinculo tipo = entrada.escolher("Tipo do novo vínculo", TipoVinculo.values(), TipoVinculo::getDescricao,
                null, false);
        DadosVinculo v = lerNovoVinculo(tipo);
        servicos.usuarios().adicionarVinculo(u.getId(), tipo, v.identificador, v.unidade, v.area, v.fimVigencia,
                v.atuaNaBiblioteca);
        sucesso("Vínculo adicionado. " + u.getNome() + ": " + u.descreverVinculos());
    }

    private void encerrarVinculo() throws BibliotecaException {
        Usuario u = selecionarUsuario("ENCERRAR VÍNCULO");
        if (u == null) {
            return;
        }
        Vinculo vinculo = escolherVinculoAtivo(u);
        if (vinculo != null && entrada.lerSimNao("Encerrar o vínculo " + vinculo + "?")) {
            servicos.usuarios().encerrarVinculo(u.getId(), vinculo.getIdentificador());
            sucesso("Vínculo encerrado. " + u.getNome() + ": " + u.descreverVinculos());
        }
    }

    /** Com um só vínculo ativo, usa ele direto; com mais de um, pede para escolher. */
    private Vinculo escolherVinculoAtivo(Usuario u) {
        List<Vinculo> ativos = u.getVinculos().stream().filter(Vinculo::isAtivo).collect(Collectors.toList());
        if (ativos.size() == 1) {
            return ativos.get(0);
        }
        return entrada.selecionar("Vínculos de " + u.getNome(), ativos,
                v -> String.valueOf(ativos.indexOf(v) + 1), v -> v + " | " + v.getDetalhes());
    }

    private void consultarUsuario() throws BibliotecaException {
        Usuario u = selecionarUsuario("CONSULTAR USUÁRIOS");
        if (u == null) {
            return;
        }
        System.out.println();
        System.out.println(u.getNome().toUpperCase() + " (login: " + u.getLogin() + ")");
        for (Vinculo v : u.getVinculos()) {
            String situacao = !v.isAtivo() ? "encerrado" : v.estaVigente(hoje()) ? "vigente" : "fora de vigência";
            System.out.println("  Vínculo: " + v + " | " + v.getDetalhes());
            System.out.println("           " + situacao + " | limite de " + v.getLimiteEmprestimos()
                    + " empréstimos, prazo de " + v.getPrazoEmprestimoDias() + " dias");
        }
        System.out.println("  Perfis: " + u.getPerfis().stream().map(Perfil::getDescricao).collect(Collectors.joining(", ")));
        System.out.println("  Situação da conta: " + (u.isAtivo() ? "ativa" : "desativada"));
    }

    private void editarUsuario() throws BibliotecaException {
        Usuario u = selecionarUsuario("EDITAR CADASTRO");
        if (u == null) {
            return;
        }
        System.out.println("Enter mantém o valor atual.");
        String nome = entrada.lerOpcional("Nome", u.getNome());
        String senha = entrada.lerLinha("Nova senha (Enter para manter): ");
        servicos.usuarios().atualizarDados(u.getId(), nome, senha);

        Vinculo vinculo = escolherVinculoAtivo(u);
        if (vinculo == null) {
            sucesso("Dados pessoais atualizados.");
            return;
        }
        TipoVinculo tipo = vinculo.getTipo();
        String unidade = entrada.lerOpcional(tipo.getRotuloUnidade(), vinculo.getUnidade());
        AreaConhecimento area = tipo.temArea()
                ? entrada.escolher(tipo.getRotuloArea(), AreaConhecimento.values(), AreaConhecimento::getDescricao,
                        vinculo.getArea(), false)
                : null;
        LocalDate fimVigencia = tipo.exigeFimVigencia()
                ? entrada.lerDataOpcional(tipo.getRotuloFimVigencia(), vinculo.getFimVigencia())
                : entrada.lerDataOuNenhuma(tipo.getRotuloFimVigencia(), vinculo.getFimVigencia());
        boolean atuaNaBiblioteca = tipo.podeAtuarNaBiblioteca()
                && entrada.lerSimNaoOpcional(tipo.getRotuloAtuacao() + "?", vinculo.isAtuaNaBiblioteca());
        servicos.usuarios().atualizarVinculo(u.getId(), vinculo.getIdentificador(), unidade, area, fimVigencia,
                atuaNaBiblioteca);
        sucesso("Cadastro atualizado.");
    }

    private void revogarAtendimento() throws BibliotecaException {
        List<Usuario> atendentes = servicos.usuarios().buscar("").stream()
                .filter(u -> u.possuiPerfil(Perfil.BIBLIOTECARIO)).collect(Collectors.toList());
        Usuario u = entrada.selecionar("Usuários com perfil de atendimento", atendentes,
                x -> String.valueOf(x.getId()), Formatador::usuario);
        if (u != null) {
            servicos.usuarios().revogarAtendimento(u.getId());
            sucesso("Perfil de atendimento revogado de " + u.getNome() + ".");
        }
    }

    // =====================================================================
    // ACERVO
    // =====================================================================

    private void menuAcervo() {
        while (true) {
            titulo("ACERVO");
            System.out.println("1 - Consultar acervo");
            System.out.println("2 - Cadastrar obra");
            System.out.println("3 - Adicionar exemplares");
            System.out.println("4 - Editar obra");
            System.out.println("5 - Situação de exemplar (manutenção / baixa)");
            System.out.println("6 - Desativar obra");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    titulo("CONSULTAR ACERVO");
                    consultarAcervo(ModoConsulta.ATENDIMENTO);
                    break;
                case 2:
                    menuCadastroObra();
                    break;
                case 3:
                    executar(() -> {
                        Obra obra = selecionarObra();
                        if (obra != null) {
                            int quantidade = entrada.lerInteiroObrigatorio("Quantidade de exemplares");
                            sucesso(servicos.acervo().adicionarExemplares(obra.getId(), quantidade));
                        }
                    });
                    break;
                case 4:
                    executar(this::editarObra);
                    break;
                case 5:
                    menuSituacaoExemplar();
                    break;
                case 6:
                    executar(() -> {
                        Obra obra = selecionarObra();
                        if (obra != null && entrada.lerSimNao("Desativar \"" + obra.getTitulo()
                                + "\"? Os exemplares na estante serão baixados.")) {
                            servicos.acervo().desativarObra(obra.getId());
                            sucesso("Obra desativada.");
                        }
                    });
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void menuCadastroObra() {
        while (true) {
            titulo("CADASTRAR OBRA");
            System.out.println("1 - Livro");
            System.out.println("2 - Periódico");
            System.out.println("0 - Voltar");
            int opcao = entrada.lerOpcao();
            if (opcao == 0) {
                return;
            }
            if (opcao != 1 && opcao != 2) {
                opcaoInvalida();
                continue;
            }
            executar(() -> {
                System.out.println("Campos com * são obrigatórios.");
                String titulo = entrada.lerObrigatorio("Título");
                String autor = entrada.lerObrigatorio(opcao == 1 ? "Autor(es)" : "Instituição editora");
                int ano = entrada.lerInteiroObrigatorio("Ano de publicação");
                AreaConhecimento area = entrada.escolher("Área de conhecimento", AreaConhecimento.values(),
                        AreaConhecimento::getDescricao, null, false);
                BigDecimal valor = entrada.lerValorObrigatorio("Valor de reposição");
                String resultado;
                if (opcao == 1) {
                    String editora = entrada.lerObrigatorio("Editora");
                    boolean referencia = entrada.lerSimNao("Obra de referência (somente consulta local)?");
                    int exemplares = entrada.lerInteiroObrigatorio("Quantidade de exemplares");
                    resultado = servicos.acervo().cadastrarLivro(titulo, autor, ano, area, valor, editora,
                            referencia, exemplares);
                } else {
                    int volume = entrada.lerInteiroObrigatorio("Volume");
                    int numero = entrada.lerInteiroObrigatorio("Número");
                    int exemplares = entrada.lerInteiroObrigatorio("Quantidade de exemplares");
                    resultado = servicos.acervo().cadastrarPeriodico(titulo, autor, ano, area, valor, volume,
                            numero, exemplares);
                }
                sucesso(resultado);
            });
        }
    }

    private void editarObra() throws BibliotecaException {
        Obra obra = selecionarObra();
        if (obra == null) {
            return;
        }
        System.out.println("Enter mantém o valor atual.");
        String titulo = entrada.lerOpcional("Título", obra.getTitulo());
        String autor = entrada.lerOpcional("Autor", obra.getAutor());
        int ano = entrada.lerInteiroOpcional("Ano", obra.getAno());
        AreaConhecimento area = entrada.escolher("Área", AreaConhecimento.values(), AreaConhecimento::getDescricao,
                obra.getArea(), false);
        BigDecimal valor = entrada.lerValorOpcional("Valor de reposição", obra.getValorReposicao());
        if (obra instanceof Livro) {
            String editora = entrada.lerOpcional("Editora", ((Livro) obra).getEditora());
            servicos.acervo().atualizarLivro(obra.getId(), titulo, autor, ano, area, valor, editora);
        } else if (obra instanceof Periodico) {
            Periodico periodico = (Periodico) obra;
            int volume = entrada.lerInteiroOpcional("Volume", periodico.getVolume());
            int numero = entrada.lerInteiroOpcional("Número", periodico.getNumero());
            servicos.acervo().atualizarPeriodico(obra.getId(), titulo, autor, ano, area, valor, volume, numero);
        }
        sucesso("Obra atualizada.");
    }

    private void menuSituacaoExemplar() {
        while (true) {
            titulo("SITUAÇÃO DE EXEMPLAR");
            System.out.println("1 - Enviar para manutenção");
            System.out.println("2 - Retornar da manutenção");
            System.out.println("3 - Dar baixa (descarte definitivo)");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(() -> {
                        Exemplar e = selecionarExemplar(x -> x.getSituacao() == SituacaoExemplar.DISPONIVEL);
                        if (e != null) {
                            servicos.acervo().enviarParaManutencao(e.getTombo());
                            sucesso("Exemplar " + e.getTombo() + " em manutenção.");
                        }
                    });
                    break;
                case 2:
                    executar(() -> {
                        Exemplar e = selecionarExemplar(x -> x.getSituacao() == SituacaoExemplar.EM_MANUTENCAO);
                        if (e != null) {
                            sucesso(servicos.acervo().retornarDaManutencao(e.getTombo()));
                        }
                    });
                    break;
                case 3:
                    executar(() -> {
                        Exemplar e = selecionarExemplar(x -> x.getSituacao() == SituacaoExemplar.DISPONIVEL
                                || x.getSituacao() == SituacaoExemplar.EM_MANUTENCAO
                                || x.getSituacao() == SituacaoExemplar.EXTRAVIADO);
                        if (e != null && entrada.lerSimNao("A baixa é definitiva. Confirmar baixa de " + e.getTombo() + "?")) {
                            servicos.acervo().baixarExemplar(e.getTombo());
                            sucesso("Exemplar " + e.getTombo() + " baixado.");
                        }
                    });
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private Exemplar selecionarExemplar(Predicate<Exemplar> elegivel) {
        Obra obra = selecionarObra();
        if (obra == null) {
            return null;
        }
        List<Exemplar> exemplares = obra.getExemplares().stream().filter(elegivel).collect(Collectors.toList());
        return entrada.selecionar("Exemplares elegíveis de \"" + obra.getTitulo() + "\" (use o tombo)", exemplares,
                Exemplar::getTombo, Exemplar::toString);
    }

    // =====================================================================
    // CIRCULAÇÃO
    // =====================================================================

    private void menuCirculacao() {
        while (true) {
            titulo("CIRCULAÇÃO");
            System.out.println("1 - Registrar empréstimo");
            System.out.println("2 - Registrar devolução");
            System.out.println("3 - Retirada de reserva");
            System.out.println("4 - Renovar empréstimo");
            System.out.println("5 - Filas de reserva");
            System.out.println("6 - Cancelar reserva");
            System.out.println("7 - Comunicar perda de exemplar");
            System.out.println("8 - Empréstimos ativos");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(this::registrarEmprestimo);
                    break;
                case 2:
                    executar(this::registrarDevolucao);
                    break;
                case 3:
                    executar(this::retiradaDeReserva);
                    break;
                case 4:
                    executar(() -> {
                        Emprestimo e = selecionarEmprestimoAtivo(x -> !x.estaAtrasado(hoje()));
                        if (e != null) {
                            Emprestimo renovado = servicos.circulacao().renovar(e.getId());
                            sucesso("Renovado até " + Formatador.data(renovado.getDataPrevistaDevolucao()) + ".");
                        }
                    });
                    break;
                case 5:
                    executar(this::listarFilas);
                    break;
                case 6:
                    executar(() -> {
                        Reserva r = entrada.selecionar("Reservas pendentes", servicos.circulacao().reservasPendentes(),
                                x -> String.valueOf(x.getId()),
                                x -> Formatador.reserva(x, servicos.circulacao().posicaoNaFila(x), true));
                        if (r != null) {
                            sucesso(servicos.circulacao().cancelarReserva(r.getId()));
                        }
                    });
                    break;
                case 7:
                    executar(() -> {
                        Emprestimo e = selecionarEmprestimoAtivo(x -> true);
                        if (e != null && entrada.lerSimNao("Registrar extravio e lançar multa de reposição de "
                                + Formatador.moeda(e.getObra().getValorReposicao()) + "?")) {
                            sucesso(servicos.circulacao().comunicarPerda(e.getId()));
                        }
                    });
                    break;
                case 8:
                    executar(() -> {
                        List<Emprestimo> ativos = servicos.circulacao().emprestimosAtivos();
                        System.out.println();
                        System.out.println("Empréstimos ativos (" + ativos.size() + "):");
                        ativos.forEach(e -> System.out.println("  " + Formatador.emprestimo(e, hoje(), true)));
                    });
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void registrarEmprestimo() throws BibliotecaException {
        Usuario leitor = selecionarUsuario("REGISTRAR EMPRÉSTIMO - escolha o leitor");
        if (leitor == null) {
            return;
        }
        System.out.println("Leitor: " + Formatador.usuario(leitor));
        Obra obra = selecionarObra();
        if (obra == null) {
            return;
        }
        Emprestimo emprestimo = servicos.circulacao().realizarEmprestimo(leitor.getId(), obra.getId());
        sucesso("Empréstimo #" + emprestimo.getId() + ": exemplar " + emprestimo.getExemplar().getTombo()
                + " para " + leitor.getNome() + ". Devolver até "
                + Formatador.data(emprestimo.getDataPrevistaDevolucao()) + ".");
    }

    /** Lista os empréstimos ativos, opcionalmente filtrados pelo nome do leitor. */
    private Emprestimo selecionarEmprestimoAtivo(Predicate<Emprestimo> elegivel) throws BibliotecaException {
        String termo = entrada.lerFiltro("Nome do leitor contém");
        List<Emprestimo> lista = servicos.circulacao().emprestimosAtivos().stream()
                .filter(e -> Texto.contem(e.getLeitor().getNome(), termo))
                .filter(elegivel)
                .collect(Collectors.toList());
        return entrada.selecionar("Empréstimos elegíveis", lista, e -> String.valueOf(e.getId()),
                e -> Formatador.emprestimo(e, hoje(), true));
    }

    private void registrarDevolucao() throws BibliotecaException {
        Emprestimo e = selecionarEmprestimoAtivo(x -> true);
        if (e != null) {
            sucesso(servicos.circulacao().registrarDevolucao(e.getId()));
        }
    }

    private void retiradaDeReserva() throws BibliotecaException {
        Reserva r = entrada.selecionar("Reservas aguardando retirada", servicos.circulacao().reservasAguardandoRetirada(),
                x -> String.valueOf(x.getId()), x -> Formatador.reserva(x, 0, true));
        if (r != null) {
            Emprestimo emprestimo = servicos.circulacao().realizarEmprestimo(r.getLeitor().getId(), r.getObra().getId());
            sucesso("Reserva atendida. Empréstimo #" + emprestimo.getId() + " do exemplar "
                    + emprestimo.getExemplar().getTombo() + ", devolver até "
                    + Formatador.data(emprestimo.getDataPrevistaDevolucao()) + ".");
        }
    }

    private void listarFilas() throws BibliotecaException {
        List<Reserva> pendentes = servicos.circulacao().reservasPendentes();
        System.out.println();
        System.out.println("Reservas pendentes (" + pendentes.size() + "):");
        for (Reserva r : pendentes) {
            System.out.println("  " + Formatador.reserva(r, servicos.circulacao().posicaoNaFila(r), true));
        }
    }

    // =====================================================================
    // PENDÊNCIAS
    // =====================================================================

    private void menuPendencias() {
        while (true) {
            titulo("PENDÊNCIAS");
            System.out.println("1 - Multas pendentes");
            System.out.println("2 - Abonar multa");
            System.out.println("3 - Suspensões ativas");
            System.out.println("4 - Histórico de penalidades");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(() -> listarPenalidades("Multas pendentes", servicos.penalidades().multasPendentes()));
                    break;
                case 2:
                    executar(this::abonarMulta);
                    break;
                case 3:
                    executar(() -> listarPenalidades("Suspensões ativas", servicos.penalidades().suspensoesAtivas()));
                    break;
                case 4:
                    executar(() -> listarPenalidades("Histórico", servicos.penalidades().historico()));
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void listarPenalidades(String titulo, List<? extends Penalidade> penalidades) {
        System.out.println();
        System.out.println(titulo + " (" + penalidades.size() + "):");
        penalidades.forEach(p -> System.out.println("  " + Formatador.penalidade(p, hoje(), true)));
    }

    private void abonarMulta() throws BibliotecaException {
        List<Multa> pendentes = servicos.penalidades().multasPendentes();
        Multa multa = entrada.selecionar("Multas pendentes", pendentes, m -> String.valueOf(m.getId()),
                m -> Formatador.penalidade(m, hoje(), true));
        if (multa != null) {
            String justificativa = entrada.lerObrigatorio("Justificativa do abono");
            servicos.penalidades().abonarMulta(multa.getId(), justificativa);
            sucesso("Multa abonada.");
        }
    }

    // =====================================================================
    // SALAS
    // =====================================================================

    private void menuSalas() {
        while (true) {
            titulo("SALAS DE ESTUDO MULTIMÍDIA");
            System.out.println("1 - Agenda do dia");
            System.out.println("2 - Registrar entrada");
            System.out.println("3 - Registrar saída");
            System.out.println("4 - Registrar não comparecimento");
            System.out.println("5 - Cancelar agendamento");
            System.out.println("6 - Cadastrar sala");
            System.out.println("7 - Salas cadastradas");
            System.out.println("8 - Desativar sala");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(() -> {
                        LocalDate data = entrada.lerDataOpcional("Data", hoje());
                        List<AgendamentoSala> agenda = servicos.salas().agendaDoDia(data);
                        System.out.println("Agenda de " + Formatador.data(data) + " (" + agenda.size() + "):");
                        agenda.forEach(a -> System.out.println("  " + Formatador.agendamento(a, true)));
                    });
                    break;
                case 2:
                    executar(() -> {
                        AgendamentoSala a = selecionarAgendamento(x -> x.getStatus() == StatusAgendamento.AGENDADO);
                        if (a != null) {
                            servicos.salas().registrarEntrada(a.getId());
                            sucesso("Entrada registrada. Sala em uso.");
                        }
                    });
                    break;
                case 3:
                    executar(() -> {
                        AgendamentoSala a = selecionarAgendamento(x -> x.getStatus() == StatusAgendamento.EM_USO);
                        if (a != null) {
                            servicos.salas().registrarSaida(a.getId());
                            sucesso("Saída registrada.");
                        }
                    });
                    break;
                case 4:
                    executar(() -> {
                        LocalDateTime limite = LocalDateTime.now().minusMinutes(AgendamentoSala.TOLERANCIA_MINUTOS);
                        AgendamentoSala a = selecionarAgendamento(x -> x.getStatus() == StatusAgendamento.AGENDADO
                                && x.getInicioPrevisto().isBefore(limite));
                        if (a != null) {
                            servicos.salas().registrarNaoComparecimento(a.getId());
                            sucesso("Ausência registrada no histórico de " + a.getResponsavel().getNome() + ".");
                        }
                    });
                    break;
                case 5:
                    executar(() -> {
                        LocalDateTime agora = LocalDateTime.now();
                        AgendamentoSala a = selecionarAgendamento(x -> x.getStatus() == StatusAgendamento.AGENDADO
                                && x.getInicioPrevisto().isAfter(agora));
                        if (a != null) {
                            servicos.salas().cancelar(a.getId());
                            sucesso("Agendamento cancelado.");
                        }
                    });
                    break;
                case 6:
                    executar(this::cadastrarSala);
                    break;
                case 7:
                    executar(() -> servicos.salas().salasAtivas()
                            .forEach(s -> System.out.println("  " + Formatador.sala(s))));
                    break;
                case 8:
                    executar(() -> {
                        Sala s = entrada.selecionar("Salas ativas", servicos.salas().salasAtivas(),
                                x -> String.valueOf(x.getId()), Formatador::sala);
                        if (s != null) {
                            servicos.salas().desativarSala(s.getId());
                            sucesso("Sala desativada.");
                        }
                    });
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private AgendamentoSala selecionarAgendamento(Predicate<AgendamentoSala> elegivel) throws BibliotecaException {
        List<AgendamentoSala> lista = servicos.salas().agendamentosEmAberto().stream()
                .filter(elegivel).collect(Collectors.toList());
        return entrada.selecionar("Agendamentos elegíveis", lista, a -> String.valueOf(a.getId()),
                a -> Formatador.agendamento(a, true));
    }

    private void cadastrarSala() throws BibliotecaException {
        System.out.println("Campos com * são obrigatórios.");
        String nome = entrada.lerObrigatorio("Nome");
        int minimo = entrada.lerInteiroObrigatorio("Capacidade mínima");
        int maximo = entrada.lerInteiroObrigatorio("Capacidade máxima");
        String recursos = entrada.lerObrigatorio("Recursos (TV, projetor, computador...)");
        LocalTime abertura = entrada.lerHoraObrigatoria("Abertura");
        LocalTime fechamento = entrada.lerHoraObrigatoria("Fechamento");
        Sala sala = servicos.salas().cadastrarSala(nome, minimo, maximo, recursos, abertura, fechamento);
        sucesso("Sala cadastrada: " + Formatador.sala(sala));
    }

    // =====================================================================
    // SOLICITAÇÕES DE COMPRA
    // =====================================================================

    private void menuSolicitacoes() {
        while (true) {
            titulo("SOLICITAÇÕES DE COMPRA");
            System.out.println("1 - Solicitações em aberto (mais pedidas primeiro)");
            System.out.println("2 - Aprovar solicitação");
            System.out.println("3 - Recusar solicitação");
            System.out.println("4 - Vincular obra adquirida");
            System.out.println("5 - Histórico de solicitações");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(() -> listarSolicitacoes("Em aberto", servicos.aquisicoes().emAberto()));
                    break;
                case 2:
                    executar(() -> {
                        SolicitacaoAquisicao s = selecionarSolicitacao(StatusSolicitacao.PENDENTE);
                        if (s != null) {
                            servicos.aquisicoes().aprovar(s.getId());
                            sucesso("Solicitação aprovada. Ao cadastrar a obra com o mesmo título, ela será marcada como adquirida.");
                        }
                    });
                    break;
                case 3:
                    executar(() -> {
                        SolicitacaoAquisicao s = selecionarSolicitacao(StatusSolicitacao.PENDENTE);
                        if (s != null) {
                            servicos.aquisicoes().recusar(s.getId(), entrada.lerObrigatorio("Motivo da recusa"));
                            sucesso("Solicitação recusada.");
                        }
                    });
                    break;
                case 4:
                    executar(() -> {
                        SolicitacaoAquisicao s = selecionarSolicitacao(StatusSolicitacao.APROVADA);
                        if (s != null) {
                            Obra obra = selecionarObra();
                            if (obra != null) {
                                servicos.aquisicoes().registrarAquisicao(s.getId(), obra.getId());
                                sucesso("Solicitação marcada como adquirida.");
                            }
                        }
                    });
                    break;
                case 5:
                    executar(() -> listarSolicitacoes("Histórico", servicos.aquisicoes().todas()));
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void listarSolicitacoes(String titulo, List<SolicitacaoAquisicao> lista) {
        System.out.println();
        System.out.println(titulo + " (" + lista.size() + "):");
        for (SolicitacaoAquisicao s : lista) {
            System.out.println("  " + Formatador.solicitacao(s));
            System.out.println("      Pedido por " + s.getSolicitante().getNome() + " em "
                    + Formatador.data(s.getDataSolicitacao()) + ": " + s.getJustificativa());
        }
    }

    private SolicitacaoAquisicao selecionarSolicitacao(StatusSolicitacao status) throws BibliotecaException {
        List<SolicitacaoAquisicao> lista = servicos.aquisicoes().emAberto().stream()
                .filter(s -> s.getStatus() == status).collect(Collectors.toList());
        return entrada.selecionar("Solicitações " + status, lista, s -> String.valueOf(s.getId()),
                Formatador::solicitacao);
    }

    // =====================================================================
    // RELATÓRIOS
    // =====================================================================

    private void menuRelatorios() {
        while (true) {
            titulo("RELATÓRIOS");
            System.out.println("1 - Empréstimos em atraso");
            System.out.println("2 - Obras em alta demanda");
            System.out.println("3 - Emitir nada consta");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(() -> {
                        List<Emprestimo> atrasados = servicos.relatorios().emprestimosAtrasados();
                        System.out.println();
                        System.out.println("Empréstimos em atraso (" + atrasados.size() + "):");
                        atrasados.forEach(e -> System.out.println("  " + Formatador.emprestimo(e, hoje(), true)));
                    });
                    break;
                case 2:
                    executar(this::altaDemanda);
                    break;
                case 3:
                    executar(() -> {
                        Usuario u = selecionarUsuario("EMITIR NADA CONSTA");
                        if (u != null) {
                            Path arquivo = servicos.relatorios().emitirNadaConsta(u.getId());
                            sucesso("Declaração gerada em: " + arquivo);
                        }
                    });
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void altaDemanda() throws BibliotecaException {
        int dias = entrada.lerInteiroOpcional("Período em dias", 30);
        List<IndicadorDemanda> indicadores = servicos.relatorios().altaDemanda(dias);
        System.out.println();
        System.out.println("Obras mais procuradas nos últimos " + dias + " dias:");
        if (indicadores.isEmpty()) {
            System.out.println("  Sem movimento no período.");
        }
        for (IndicadorDemanda i : indicadores) {
            System.out.println("  [" + i.getObra().getId() + "] " + i.getObra().getTitulo() + " | "
                    + i.getEmprestimosNoPeriodo() + " empréstimo(s) | " + i.getLeitoresNaFila() + " na fila | "
                    + i.getObra().contarEmCirculacao() + " exemplar(es)"
                    + (i.sugereCompra() ? " | SUGESTÃO: adquirir mais exemplares" : ""));
        }
        List<SolicitacaoAquisicao> pedidos = servicos.aquisicoes().emAberto();
        System.out.println();
        System.out.println("Solicitações de compra em aberto, por número de interessados:");
        if (pedidos.isEmpty()) {
            System.out.println("  Nenhuma.");
        }
        pedidos.forEach(s -> System.out.println("  " + Formatador.solicitacao(s)));
    }
}
