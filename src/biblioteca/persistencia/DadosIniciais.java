package biblioteca.persistencia;

import biblioteca.excecao.BibliotecaException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Livro;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.acervo.Periodico;
import biblioteca.modelo.aquisicao.SolicitacaoAquisicao;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.circulacao.Reserva;
import biblioteca.modelo.penalidade.Multa;
import biblioteca.modelo.penalidade.Suspensao;
import biblioteca.modelo.sala.AgendamentoSala;
import biblioteca.modelo.sala.Sala;
import biblioteca.modelo.usuario.TipoVinculo;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.modelo.usuario.Vinculo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

final class DadosIniciais {

        private final BaseDados dados = new BaseDados();
        private final LocalDate hoje = LocalDate.now();

        private DadosIniciais() {
        }

        static BaseDados criar() {
                try {
                        return new DadosIniciais().montar();
                } catch (BibliotecaException e) {
                        throw new IllegalStateException("Dados de demonstração inconsistentes: " + e.getMessage(), e);
                }
        }

        private BaseDados montar() throws BibliotecaException {
                AreaConhecimento tec = AreaConhecimento.TECNOLOGIA;
                AreaConhecimento exa = AreaConhecimento.CIENCIAS_EXATAS;
                AreaConhecimento sau = AreaConhecimento.CIENCIAS_DA_SAUDE;
                AreaConhecimento bio = AreaConhecimento.CIENCIAS_BIOLOGICAS;
                AreaConhecimento hum = AreaConhecimento.CIENCIAS_HUMANAS;
                AreaConhecimento soc = AreaConhecimento.CIENCIAS_SOCIAIS_APLICADAS;
                AreaConhecimento let = AreaConhecimento.LETRAS_E_ARTES;

                Usuario marta = usuario("Marta Lopes", "admin", "admin123",
                                new Vinculo(TipoVinculo.SERVIDOR, "1000001", "Biblioteca Central", null, null, true));
                marta.concederAtendimento();
                Usuario lia = usuario("Lia Fernandes", "lia", "lia123",
                                new Vinculo(TipoVinculo.ALUNO_GRADUACAO, "20230012345", "Ciência da Computação", tec,
                                                hoje.plusYears(2), true));
                lia.concederAtendimento();
                Usuario rui = usuario("Rui Campos", "rui", "rui123",
                                new Vinculo(TipoVinculo.DOCENTE, "2000002", "Departamento de Matemática", exa, null,
                                                false));
                Usuario ana = usuario("Ana Souza", "ana", "ana123",
                                new Vinculo(TipoVinculo.ALUNO_POS, "20240054321", "Mestrado em Ciências da Saúde", sau,
                                                hoje.plusYears(1), false));
                Usuario pedro = usuario("Pedro Alves", "pedro", "pedro123",
                                new Vinculo(TipoVinculo.ALUNO_GRADUACAO, "20210011111", "Direito", soc,
                                                hoje.plusMonths(8), false));
                Usuario carla = usuario("Carla Dias", "carla", "carla123",
                                new Vinculo(TipoVinculo.SERVIDOR, "3000003", "Pró-Reitoria de Graduação", null, null,
                                                false));
                usuario("Davi Nunes", "davi", "davi123",
                                new Vinculo(TipoVinculo.ALUNO_GRADUACAO, "20190022222", "Engenharia Civil", tec,
                                                hoje.minusDays(20), false));
                Usuario julia = usuario("Júlia Rocha", "julia", "julia123",
                                new Vinculo(TipoVinculo.ALUNO_POS, "20250077777", "Mestrado em Educação", hum,
                                                hoje.plusYears(2), false));
                julia.adicionarVinculo(new Vinculo(TipoVinculo.SERVIDOR, "4000004", "Pró-Reitoria de Extensão",
                                null, null, false));

                Obra algoritmos = livro("Algoritmos: Teoria e Prática", "Thomas H. Cormen et al.", 2012, tec, "280.00",
                                "Elsevier", false, 2);
                Obra java = livro("Java: Como Programar", "Paul Deitel e Harvey Deitel", 2016, tec, "320.00", "Pearson",
                                false, 2);
                Obra codigoLimpo = livro("Código Limpo", "Robert C. Martin", 2009, tec, "95.00", "Alta Books", false,
                                1);
                Obra sistemasOp = livro("Sistemas Operacionais Modernos", "Andrew S. Tanenbaum", 2016, tec, "250.00",
                                "Pearson", false, 1);
                livro("Cálculo, Volume 1", "James Stewart", 2013, exa, "300.00", "Cengage Learning", false, 3);
                livro("Física Básica 1: Mecânica", "H. Moysés Nussenzveig", 2013, exa, "150.00", "Blucher", false, 2);
                livro("Álgebra Linear", "José Luiz Boldrini et al.", 1980, exa, "120.00", "Harbra", false, 1);
                livro("Anatomia Orientada para a Clínica", "Keith L. Moore", 2014, sau, "450.00", "Guanabara Koogan",
                                false, 2);
                Obra fisiologia = livro("Tratado de Fisiologia Médica", "Arthur C. Guyton e John E. Hall", 2017, sau,
                                "420.00", "Elsevier", false, 2);
                livro("Biologia Celular e Molecular", "L. C. Junqueira e José Carneiro", 2012, bio, "220.00",
                                "Guanabara Koogan", false, 1);
                livro("A Origem das Espécies", "Charles Darwin", 2014, bio, "70.00", "Martin Claret", false, 1);
                livro("Pedagogia da Autonomia", "Paulo Freire", 1996, hum, "45.00", "Paz e Terra", false, 2);
                Obra raizes = livro("Raízes do Brasil", "Sérgio Buarque de Holanda", 1995, hum, "60.00",
                                "Companhia das Letras", false, 1);
                livro("Princípios de Economia", "N. Gregory Mankiw", 2013, soc, "260.00", "Cengage Learning", false, 1);
                Obra direito = livro("Curso de Direito Constitucional",
                                "Gilmar Ferreira Mendes e Paulo Gustavo Gonet Branco", 2020, soc, "280.00", "Saraiva",
                                false, 2);
                Obra domCasmurro = livro("Dom Casmurro", "Machado de Assis", 2016, let, "30.00", "Penguin-Companhia",
                                false, 1);
                livro("Vidas Secas", "Graciliano Ramos", 2019, let, "40.00", "Record", false, 1);
                livro("Dicionário Houaiss da Língua Portuguesa", "Antônio Houaiss e Mauro de Salles Villar", 2009, let,
                                "400.00", "Objetiva", true, 1);
                int ano = hoje.getYear();
                periodico("Revista Brasileira de Ensino de Física", "Sociedade Brasileira de Física", ano, exa, "60.00",
                                ano - 1978, 1, 1);
                periodico("Revista Brasileira de Ensino de Física", "Sociedade Brasileira de Física", ano - 1, exa,
                                "60.00", ano - 1979, 4, 1);
                periodico("Ciência Hoje", "Instituto Ciência Hoje", ano - 2, bio, "25.00", 70, 380, 2);

                emprestimoDevolvido(lia, algoritmos, marta, hoje.minusDays(60), hoje.minusDays(53), hoje.minusDays(55));
                emprestimoDevolvido(lia, sistemasOp, marta, hoje.minusDays(40), hoje.minusDays(33), hoje.minusDays(35));
                emprestimo(lia, java, marta, hoje.minusDays(10), hoje.minusDays(3));

                emprestimo(rui, codigoLimpo, marta, hoje.minusDays(5), hoje.plusDays(25));
                dados.reservas().adicionar(
                                new Reserva(dados.reservas().gerarId(), ana, codigoLimpo, hoje.minusDays(3)));

                emprestimo(ana, fisiologia, lia, hoje.minusDays(2), hoje.plusDays(13));
                Emprestimo atrasadoPedro = emprestimoDevolvido(pedro, direito, marta,
                                hoje.minusDays(50), hoje.minusDays(43), hoje.minusDays(39));
                dados.penalidades().adicionar(new Multa(dados.penalidades().gerarId(), atrasadoPedro,
                                direito.calcularMulta(4), hoje.minusDays(39), "Devolução com 4 dia(s) de atraso"));
                Reserva expirada = new Reserva(dados.reservas().gerarId(), pedro, raizes, hoje.minusDays(8));
                Exemplar exemplarRaizes = raizes.getExemplares().get(0);
                exemplarRaizes.separarParaReserva();
                expirada.disponibilizar(exemplarRaizes, hoje.minusDays(5));
                expirada.expirar(hoje.minusDays(2));
                exemplarRaizes.disponibilizar();
                dados.reservas().adicionar(expirada);
                dados.penalidades().adicionar(new Suspensao(dados.penalidades().gerarId(), pedro, hoje.minusDays(2),
                                hoje.minusDays(2), 7, "Reserva de \"Raízes do Brasil\" não retirada no prazo"));

                Reserva aguardando = new Reserva(dados.reservas().gerarId(), carla, domCasmurro, hoje.minusDays(6));
                Exemplar exemplarDom = domCasmurro.getExemplares().get(0);
                exemplarDom.separarParaReserva();
                aguardando.disponibilizar(exemplarDom, hoje);
                dados.reservas().adicionar(aguardando);

                Sala sala1 = sala("Sala Multimídia 1", 2, 8, "TV 55 polegadas, computador, quadro branco");
                Sala sala2 = sala("Sala Multimídia 2", 2, 4, "Projetor, quadro branco, webcam para videoconferência");
                agendamento(sala1, lia, hoje.plusDays(1), "14:00", "16:00", 4);
                agendamento(sala2, rui, hoje.minusDays(1), "10:00", "11:00", 3);
                AgendamentoSala faltaCarla = agendamento(sala1, carla, hoje.minusDays(10), "09:00", "10:00", 2);
                faltaCarla.registrarNaoComparecimento(LocalDateTime.of(hoje.minusDays(10), LocalTime.of(10, 0)));

                SolicitacaoAquisicao engSoft = solicitacao("Engenharia de Software", "Ian Sommerville", tec,
                                "Bibliografia básica da disciplina de Engenharia de Software", lia, hoje.minusDays(6));
                engSoft.registrarInteresse(rui);
                SolicitacaoAquisicao bioestat = solicitacao("Fundamentos de Bioestatística", "Bernard Rosner", sau,
                                "Necessário para as análises da dissertação", ana, hoje.minusDays(15));
                bioestat.aprovar(marta);
                SolicitacaoAquisicao recusada = solicitacao("Harry Potter e a Pedra Filosofal", "J. K. Rowling", let,
                                "Leitura de lazer", carla, hoje.minusDays(20));
                recusada.recusar(marta, "Fora da política de desenvolvimento de coleções (acervo acadêmico).");

                return dados;
        }

        private Usuario usuario(String nome, String login, String senha, Vinculo vinculo) throws BibliotecaException {
                Usuario usuario = new Usuario(dados.usuarios().gerarId(), nome, login, senha, vinculo);
                dados.usuarios().adicionar(usuario);
                return usuario;
        }

        private Obra livro(String titulo, String autor, int ano, AreaConhecimento area, String valor,
                        String editora, boolean referencia, int exemplares) throws BibliotecaException {
                Livro livro = new Livro(dados.obras().gerarId(), titulo, autor, ano, area, new BigDecimal(valor),
                                editora, referencia);
                return registrarObra(livro, exemplares);
        }

        private Obra periodico(String titulo, String instituicao, int ano, AreaConhecimento area, String valor,
                        int volume, int numero, int exemplares) throws BibliotecaException {
                Periodico periodico = new Periodico(dados.obras().gerarId(), titulo, instituicao, ano, area,
                                new BigDecimal(valor), volume, numero);
                return registrarObra(periodico, exemplares);
        }

        private Obra registrarObra(Obra obra, int exemplares) throws BibliotecaException {
                for (int i = 0; i < exemplares; i++) {
                        obra.adicionarExemplar(dados.gerarTombo());
                }
                dados.obras().adicionar(obra);
                return obra;
        }

        private Emprestimo emprestimo(Usuario leitor, Obra obra, Usuario atendente, LocalDate data, LocalDate prevista)
                        throws BibliotecaException {
                Exemplar exemplar = obra.buscarExemplarDisponivel().orElseThrow();
                exemplar.emprestar();
                Emprestimo emprestimo = new Emprestimo(dados.emprestimos().gerarId(), leitor, exemplar, atendente, data,
                                prevista);
                dados.emprestimos().adicionar(emprestimo);
                return emprestimo;
        }

        private Emprestimo emprestimoDevolvido(Usuario leitor, Obra obra, Usuario atendente, LocalDate data,
                        LocalDate prevista, LocalDate devolucao) throws BibliotecaException {
                Emprestimo emprestimo = emprestimo(leitor, obra, atendente, data, prevista);
                emprestimo.registrarDevolucao(devolucao);
                emprestimo.getExemplar().disponibilizar();
                return emprestimo;
        }

        private Sala sala(String nome, int minimo, int maximo, String recursos) throws BibliotecaException {
                Sala sala = new Sala(dados.salas().gerarId(), nome, minimo, maximo, recursos,
                                LocalTime.of(8, 0), LocalTime.of(21, 0));
                dados.salas().adicionar(sala);
                return sala;
        }

        private AgendamentoSala agendamento(Sala sala, Usuario responsavel, LocalDate data, String inicio,
                        String fim, int participantes) {
                AgendamentoSala agendamento = new AgendamentoSala(dados.agendamentos().gerarId(), sala, responsavel,
                                data,
                                LocalTime.parse(inicio), LocalTime.parse(fim), participantes);
                dados.agendamentos().adicionar(agendamento);
                return agendamento;
        }

        private SolicitacaoAquisicao solicitacao(String titulo, String autor, AreaConhecimento area,
                        String justificativa,
                        Usuario solicitante, LocalDate data) throws BibliotecaException {
                SolicitacaoAquisicao solicitacao = new SolicitacaoAquisicao(dados.solicitacoes().gerarId(), titulo,
                                autor,
                                area, justificativa, solicitante, data);
                dados.solicitacoes().adicionar(solicitacao);
                return solicitacao;
        }
}
