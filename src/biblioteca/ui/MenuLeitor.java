package biblioteca.ui;

import biblioteca.excecao.BibliotecaException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.circulacao.Reserva;
import biblioteca.modelo.circulacao.StatusReserva;
import biblioteca.modelo.penalidade.Multa;
import biblioteca.modelo.penalidade.Penalidade;
import biblioteca.modelo.penalidade.StatusMulta;
import biblioteca.modelo.sala.AgendamentoSala;
import biblioteca.modelo.sala.Sala;
import biblioteca.modelo.sala.StatusAgendamento;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.servico.RelatorioServico.Recomendacao;
import biblioteca.servico.Servicos;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

class MenuLeitor extends MenuBase {

    MenuLeitor(Servicos servicos, Entrada entrada) {
        super(servicos, entrada);
    }

    Saida executar() {
        mostrarAvisos();
        while (true) {
            Usuario usuario = servicos.sessao().getUsuario();
            titulo("ÁREA DO LEITOR - " + usuario.getNome());
            System.out.println("1 - Consultar acervo");
            System.out.println("2 - Meus empréstimos");
            System.out.println("3 - Minhas reservas");
            System.out.println("4 - Minhas pendências");
            System.out.println("5 - Salas de Estudo Multimídia");
            System.out.println("6 - Recomendações para você");
            System.out.println("7 - Solicitar compra de material");
            System.out.println("0 - Encerrar sessão");
            System.out.println("99 - Encerrar sistema");
            switch (entrada.lerOpcao()) {
                case 1:
                    titulo("CONSULTAR ACERVO");
                    consultarAcervo(ModoConsulta.LEITOR);
                    break;
                case 2:
                    menuEmprestimos();
                    break;
                case 3:
                    menuReservas();
                    break;
                case 4:
                    menuPendencias();
                    break;
                case 5:
                    menuSalas();
                    break;
                case 6:
                    recomendacoes();
                    break;
                case 7:
                    menuSolicitacoes();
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
            for (Reserva reserva : servicos.circulacao().minhasReservas()) {
                if (reserva.getStatus() == StatusReserva.AGUARDANDO_RETIRADA) {
                    System.out.println("AVISO: \"" + reserva.getObra().getTitulo() + "\" está separado para você. "
                            + "Retire no balcão até " + Formatador.data(reserva.getPrazoRetirada()) + ".");
                }
            }
            int atrasos = servicos.penalidades().meusAtrasos().size();
            if (atrasos > 0) {
                System.out.println("AVISO: você tem " + atrasos + " empréstimo(s) em atraso. Veja em \"Minhas pendências\".");
            }
        });
    }

    private void menuEmprestimos() {
        while (true) {
            titulo("MEUS EMPRÉSTIMOS");
            System.out.println("1 - Ver meus empréstimos");
            System.out.println("2 - Renovar empréstimo");
            System.out.println("3 - Comunicar perda de exemplar");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(this::listarEmprestimos);
                    break;
                case 2:
                    executar(this::renovar);
                    break;
                case 3:
                    executar(this::comunicarPerda);
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void listarEmprestimos() throws BibliotecaException {
        List<Emprestimo> emprestimos = servicos.circulacao().meusEmprestimos();
        System.out.println();
        System.out.println("Empréstimos (" + emprestimos.size() + "):");
        if (emprestimos.isEmpty()) {
            System.out.println("  Você ainda não pegou nenhum material emprestado.");
        }
        for (Emprestimo e : emprestimos) {
            System.out.println("  " + Formatador.emprestimo(e, hoje(), false));
        }
    }

    private void renovar() throws BibliotecaException {
        LocalDate hoje = hoje();
        List<Emprestimo> elegiveis = servicos.circulacao().meusEmprestimos().stream()
                .filter(e -> e.isAtivo() && !e.estaAtrasado(hoje)).collect(Collectors.toList());
        Emprestimo escolhido = entrada.selecionar("Empréstimos ativos e em dia", elegiveis,
                e -> String.valueOf(e.getId()), e -> Formatador.emprestimo(e, hoje, false));
        if (escolhido != null) {
            Emprestimo renovado = servicos.circulacao().renovar(escolhido.getId());
            sucesso("Renovado. Nova data de devolução: " + Formatador.data(renovado.getDataPrevistaDevolucao()) + ".");
        }
    }

    private void comunicarPerda() throws BibliotecaException {
        List<Emprestimo> ativos = servicos.circulacao().meusEmprestimos().stream()
                .filter(Emprestimo::isAtivo).collect(Collectors.toList());
        Emprestimo escolhido = entrada.selecionar("Empréstimos ativos", ativos,
                e -> String.valueOf(e.getId()), e -> Formatador.emprestimo(e, hoje(), false));
        if (escolhido != null && entrada.lerSimNao("Será lançada multa de reposição de "
                + Formatador.moeda(escolhido.getObra().getValorReposicao()) + ". Confirmar?")) {
            sucesso(servicos.circulacao().comunicarPerda(escolhido.getId()));
        }
    }


    private void menuReservas() {
        while (true) {
            titulo("MINHAS RESERVAS");
            System.out.println("1 - Ver minhas reservas e posição na fila");
            System.out.println("2 - Cancelar reserva");
            System.out.println("0 - Voltar");
            System.out.println("(Para reservar, use \"Consultar acervo\": a fila é oferecida quando não há exemplar na estante.)");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(this::listarReservas);
                    break;
                case 2:
                    executar(this::cancelarReserva);
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void listarReservas() throws BibliotecaException {
        List<Reserva> reservas = servicos.circulacao().minhasReservas();
        System.out.println();
        System.out.println("Reservas (" + reservas.size() + "):");
        for (Reserva r : reservas) {
            System.out.println("  " + Formatador.reserva(r, servicos.circulacao().posicaoNaFila(r), false));
        }
    }

    private void cancelarReserva() throws BibliotecaException {
        List<Reserva> pendentes = servicos.circulacao().minhasReservas().stream()
                .filter(Reserva::isPendente).collect(Collectors.toList());
        Reserva escolhida = entrada.selecionar("Reservas pendentes", pendentes, r -> String.valueOf(r.getId()),
                r -> Formatador.reserva(r, servicos.circulacao().posicaoNaFila(r), false));
        if (escolhida != null) {
            sucesso(servicos.circulacao().cancelarReserva(escolhida.getId()));
        }
    }


    private void menuPendencias() {
        while (true) {
            titulo("MINHAS PENDÊNCIAS");
            System.out.println("1 - Ver multas e suspensões");
            System.out.println("2 - Pagar multa");
            System.out.println("3 - Emitir declaração de nada consta");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(this::listarPendencias);
                    break;
                case 2:
                    executar(this::pagarMulta);
                    break;
                case 3:
                    executar(() -> {
                        Path arquivo = servicos.relatorios().emitirMeuNadaConsta();
                        sucesso("Declaração gerada em: " + arquivo);
                    });
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void listarPendencias() throws BibliotecaException {
        LocalDate hoje = hoje();
        List<Penalidade> penalidades = servicos.penalidades().minhasPenalidades();
        System.out.println();
        System.out.println("Multas e suspensões (" + penalidades.size() + "):");
        if (penalidades.isEmpty()) {
            System.out.println("  Nenhuma penalidade registrada.");
        }
        for (Penalidade p : penalidades) {
            System.out.println("  " + Formatador.penalidade(p, hoje, false));
        }
        // Aviso somente leitura: a multa do atraso só é lançada na devolução.
        List<Emprestimo> atrasos = servicos.penalidades().meusAtrasos();
        for (Emprestimo e : atrasos) {
            System.out.println("Aviso: \"" + e.getObra().getTitulo() + "\" está " + e.diasAtraso(hoje)
                    + " dia(s) em atraso. Multa estimada até hoje: " + Formatador.moeda(e.calcularMultaEstimada(hoje))
                    + " - será lançada na devolução e cresce a cada dia.");
        }
    }

    private void pagarMulta() throws BibliotecaException {
        List<Multa> pendentes = servicos.penalidades().minhasPenalidades().stream()
                .filter(Multa.class::isInstance).map(Multa.class::cast)
                .filter(m -> m.getStatus() == StatusMulta.PENDENTE).collect(Collectors.toList());
        Multa escolhida = entrada.selecionar("Multas pendentes", pendentes, m -> String.valueOf(m.getId()),
                m -> Formatador.penalidade(m, hoje(), false));
        if (escolhida != null && entrada.lerSimNao("Confirmar o pagamento de " + escolhida.getResumo() + "?")) {
            servicos.penalidades().pagarMulta(escolhida.getId());
            sucesso("Pagamento registrado.");
        }
    }


    private void menuSalas() {
        while (true) {
            titulo("SALAS DE ESTUDO MULTIMÍDIA");
            System.out.println("Cabines individuais e salas de grupo comuns são de uso livre, por ordem de chegada.");
            System.out.println("Apenas as Salas de Estudo Multimídia exigem agendamento.");
            System.out.println("1 - Ver salas e horários ocupados");
            System.out.println("2 - Agendar sala");
            System.out.println("3 - Meus agendamentos");
            System.out.println("4 - Cancelar agendamento");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(this::verOcupacao);
                    break;
                case 2:
                    executar(this::agendar);
                    break;
                case 3:
                    executar(this::listarAgendamentos);
                    break;
                case 4:
                    executar(this::cancelarAgendamento);
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private Sala escolherSala() throws BibliotecaException {
        return entrada.selecionar("Salas disponíveis para agendamento", servicos.salas().salasAtivas(),
                s -> String.valueOf(s.getId()), Formatador::sala);
    }

    private void mostrarOcupacao(Sala sala, LocalDate data) throws BibliotecaException {
        List<AgendamentoSala> ocupados = servicos.salas().ocupacao(sala.getId(), data);
        System.out.println("Horários ocupados em " + Formatador.data(data) + ": "
                + (ocupados.isEmpty() ? "nenhum" : ocupados.stream()
                .map(a -> a.getInicio() + "-" + a.getFim()).collect(Collectors.joining(", "))));
    }

    private void verOcupacao() throws BibliotecaException {
        Sala sala = escolherSala();
        if (sala != null) {
            mostrarOcupacao(sala, entrada.lerDataOpcional("Data", hoje()));
        }
    }

    private void agendar() throws BibliotecaException {
        Sala sala = escolherSala();
        if (sala == null) {
            return;
        }
        LocalDate data = entrada.lerDataObrigatoria("Data");
        mostrarOcupacao(sala, data);
        LocalTime inicio = entrada.lerHoraObrigatoria("Início");
        LocalTime fim = entrada.lerHoraObrigatoria("Fim");
        int participantes = entrada.lerInteiroObrigatorio("Número de participantes (incluindo você)");
        AgendamentoSala agendamento = servicos.salas().agendar(sala.getId(), data, inicio, fim, participantes);
        sucesso("Agendamento #" + agendamento.getId() + " confirmado. Apresente-se no balcão até "
                + inicio.plusMinutes(AgendamentoSala.TOLERANCIA_MINUTOS) + "; a ausência fica registrada no histórico.");
    }

    private void listarAgendamentos() throws BibliotecaException {
        List<AgendamentoSala> agendamentos = servicos.salas().meusAgendamentos();
        System.out.println();
        System.out.println("Agendamentos (" + agendamentos.size() + "):");
        for (AgendamentoSala a : agendamentos) {
            System.out.println("  " + Formatador.agendamento(a, false));
        }
    }

    private void cancelarAgendamento() throws BibliotecaException {
        LocalDateTime agora = LocalDateTime.now();
        List<AgendamentoSala> futuros = servicos.salas().meusAgendamentos().stream()
                .filter(a -> a.getStatus() == StatusAgendamento.AGENDADO && a.getInicioPrevisto().isAfter(agora))
                .collect(Collectors.toList());
        AgendamentoSala escolhido = entrada.selecionar("Agendamentos futuros", futuros,
                a -> String.valueOf(a.getId()), a -> Formatador.agendamento(a, false));
        if (escolhido != null) {
            servicos.salas().cancelar(escolhido.getId());
            sucesso("Agendamento cancelado.");
        }
    }


    private void recomendacoes() {
        executar(() -> {
            titulo("RECOMENDAÇÕES PARA VOCÊ");
            List<Recomendacao> recomendacoes = servicos.relatorios().recomendacoes();
            if (recomendacoes.isEmpty()) {
                System.out.println("Ainda não há sugestões para você.");
                return;
            }
            for (Recomendacao r : recomendacoes) {
                System.out.println("  " + Formatador.obra(r.getObra(), hoje(), servicos.acervo().tamanhoDaFila(r.getObra())));
                System.out.println("      Por quê: " + r.getMotivo() + ".");
            }
            Recomendacao escolhida = entrada.selecionar("Ver detalhes ou reservar", recomendacoes,
                    r -> String.valueOf(r.getObra().getId()), r -> r.getObra().getId() + " - " + r.getObra().getTitulo());
            if (escolhida != null) {
                mostrarDetalhes(escolhida.getObra(), ModoConsulta.LEITOR);
                oferecerReserva(escolhida.getObra());
            }
        });
    }

    private void menuSolicitacoes() {
        while (true) {
            titulo("SOLICITAR COMPRA DE MATERIAL");
            System.out.println("1 - Nova solicitação");
            System.out.println("2 - Minhas solicitações");
            System.out.println("0 - Voltar");
            switch (entrada.lerOpcao()) {
                case 1:
                    executar(this::novaSolicitacao);
                    break;
                case 2:
                    executar(() -> {
                        var solicitacoes = servicos.aquisicoes().minhasSolicitacoes();
                        System.out.println();
                        System.out.println("Solicitações em que você é interessado(a) (" + solicitacoes.size() + "):");
                        solicitacoes.forEach(s -> System.out.println("  " + Formatador.solicitacao(s)));
                    });
                    break;
                case 0:
                    return;
                default:
                    opcaoInvalida();
            }
        }
    }

    private void novaSolicitacao() throws BibliotecaException {
        System.out.println("Informe o material que a biblioteca ainda não possui. Campos com * são obrigatórios.");
        String titulo = entrada.lerObrigatorio("Título");
        String autor = entrada.lerObrigatorio("Autor");
        AreaConhecimento area = entrada.escolher("Área", AreaConhecimento.values(), AreaConhecimento::getDescricao,
                null, false);
        String justificativa = entrada.lerObrigatorio("Justificativa (uso em disciplina, pesquisa...)");
        sucesso(servicos.aquisicoes().solicitar(titulo, autor, area, justificativa));
    }
}
