package biblioteca.servico;

import biblioteca.excecao.BibliotecaException;
import biblioteca.excecao.PersistenciaException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.penalidade.Multa;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;
import biblioteca.util.Texto;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;


public class RelatorioServico extends ServicoBase {

    private static final Path PASTA_RELATORIOS = Paths.get("relatorios");
    private static final int MAXIMO_RECOMENDACOES = 5;

    public RelatorioServico(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        super(dados, sessao, arquivo);
    }

    public List<Emprestimo> emprestimosAtrasados() throws BibliotecaException {
        exigirAtendimento();
        LocalDate hoje = hoje();
        return dados.emprestimos().stream().filter(e -> e.estaAtrasado(hoje))
                .sorted(Comparator.comparing((Emprestimo e) -> e.diasAtraso(hoje)).reversed())
                .collect(Collectors.toList());
    }

    public static class IndicadorDemanda {
        private final Obra obra;
        private final long emprestimosNoPeriodo;
        private final int leitoresNaFila;

        IndicadorDemanda(Obra obra, long emprestimosNoPeriodo, int leitoresNaFila) {
            this.obra = obra;
            this.emprestimosNoPeriodo = emprestimosNoPeriodo;
            this.leitoresNaFila = leitoresNaFila;
        }

        public Obra getObra() {
            return obra;
        }

        public long getEmprestimosNoPeriodo() {
            return emprestimosNoPeriodo;
        }

        public int getLeitoresNaFila() {
            return leitoresNaFila;
        }

        /** Regra de sugestão: a fila é pelo menos do tamanho do acervo circulante da obra. */
        public boolean sugereCompra() {
            return leitoresNaFila > 0 && leitoresNaFila >= obra.contarEmCirculacao();
        }
    }

    public List<IndicadorDemanda> altaDemanda(int diasPeriodo) throws BibliotecaException {
        exigirAtendimento();
        LocalDate inicio = hoje().minusDays(diasPeriodo);
        Map<Obra, Long> emprestimosPorObra = dados.emprestimos().stream()
                .filter(e -> !e.getDataEmprestimo().isBefore(inicio))
                .collect(Collectors.groupingBy(Emprestimo::getObra, Collectors.counting()));
        return dados.obras().stream()
                .filter(Obra::isAtiva)
                .map(o -> new IndicadorDemanda(o, emprestimosPorObra.getOrDefault(o, 0L), filaDe(o).size()))
                .filter(i -> i.getEmprestimosNoPeriodo() > 0 || i.getLeitoresNaFila() > 0)
                .sorted(Comparator.comparing(IndicadorDemanda::getLeitoresNaFila)
                        .thenComparing(IndicadorDemanda::getEmprestimosNoPeriodo).reversed())
                .limit(10)
                .collect(Collectors.toList());
    }

    public static class Recomendacao {
        private final Obra obra;
        private final String motivo;

        Recomendacao(Obra obra, String motivo) {
            this.obra = obra;
            this.motivo = motivo;
        }

        public Obra getObra() {
            return obra;
        }

        public String getMotivo() {
            return motivo;
        }
    }

    public List<Recomendacao> recomendacoes() throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        LocalDate hoje = hoje();
        List<Emprestimo> historico = dados.emprestimos().filtrar(e -> e.getLeitor().equals(leitor));
        Set<Obra> jaLidas = historico.stream().map(Emprestimo::getObra).collect(Collectors.toSet());
        Map<AreaConhecimento, Long> leiturasPorArea = historico.stream()
                .collect(Collectors.groupingBy(e -> e.getObra().getArea(), Collectors.counting()));
        Optional<AreaConhecimento> areaDoVinculo = leitor.getVinculo().getAreaInteresse();

        List<Obra> candidatas = dados.obras().stream()
                .filter(o -> o.isAtiva() && o.podeCircular(hoje) && o.contarEmCirculacao() > 0)
                .filter(o -> leitor.getVinculo().permiteLevar(o))
                .filter(o -> !jaLidas.contains(o))
                .collect(Collectors.toList());

        Function<Obra, Long> pontuacao = o -> leiturasPorArea.getOrDefault(o.getArea(), 0L) * 2
                + (areaDoVinculo.isPresent() && areaDoVinculo.get() == o.getArea() ? 3 : 0);

        List<Recomendacao> sugestoes = candidatas.stream()
                .filter(o -> pontuacao.apply(o) > 0)
                .sorted(Comparator.comparing(pontuacao).reversed()
                        .thenComparing(Obra::contarDisponiveis, Comparator.reverseOrder())
                        .thenComparing(o -> Texto.normalizar(o.getTitulo())))
                .limit(MAXIMO_RECOMENDACOES)
                .map(o -> new Recomendacao(o, motivo(o, areaDoVinculo, leiturasPorArea)))
                .collect(Collectors.toList());
        if (!sugestoes.isEmpty()) {
            return sugestoes;
        }

        Map<Obra, Long> popularidade = dados.emprestimos().stream()
                .collect(Collectors.groupingBy(Emprestimo::getObra, Collectors.counting()));
        return candidatas.stream()
                .sorted(Comparator.comparing((Obra o) -> popularidade.getOrDefault(o, 0L)).reversed())
                .limit(MAXIMO_RECOMENDACOES)
                .map(o -> new Recomendacao(o, "entre as mais emprestadas da biblioteca"))
                .collect(Collectors.toList());
    }

    private String motivo(Obra obra, Optional<AreaConhecimento> areaDoVinculo, Map<AreaConhecimento, Long> leituras) {
        List<String> partes = new ArrayList<>();
        if (areaDoVinculo.isPresent() && areaDoVinculo.get() == obra.getArea()) {
            partes.add("é da área do seu curso/departamento");
        }
        long lidas = leituras.getOrDefault(obra.getArea(), 0L);
        if (lidas > 0) {
            partes.add("você já pegou " + lidas + " obra(s) de " + obra.getArea().getDescricao());
        }
        return String.join(" e ", partes);
    }

    public Path emitirNadaConsta(int idUsuario) throws BibliotecaException {
        exigirAtendimento();
        return gerarNadaConsta(dados.usuarios().buscar(idUsuario));
    }

    public Path emitirMeuNadaConsta() throws BibliotecaException {
        return gerarNadaConsta(exigirLeitor());
    }

    private Path gerarNadaConsta(Usuario usuario) throws BibliotecaException {
        LocalDate hoje = hoje();
        long emprestimos = emprestimosAtivosDe(usuario).size();
        long multas = penalidadesAtivas(usuario).stream().filter(p -> p instanceof Multa).count();
        if (emprestimos > 0 || multas > 0) {
            throw new RegraNegocioException("Nada consta não emitido para " + usuario.getNome() + ": "
                    + emprestimos + " empréstimo(s) ativo(s) e " + multas + " multa(s) pendente(s).");
        }
        Path arquivo = PASTA_RELATORIOS.resolve("nada-consta-" + usuario.getLogin() + "-"
                + hoje.format(DateTimeFormatter.BASIC_ISO_DATE) + ".txt");
        try {
            Files.createDirectories(PASTA_RELATORIOS);
            try (PrintWriter escritor = new PrintWriter(Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8))) {
                escritor.println("BIBLIOTECA UNIVERSITÁRIA - DECLARAÇÃO DE NADA CONSTA");
                escritor.println();
                escritor.println("Declaramos que " + usuario.getNome() + ", " + usuario.getVinculo().getDescricaoTipo()
                        + ", " + usuario.getVinculo().getTipoIdentificador() + " "
                        + usuario.getVinculo().getIdentificador() + ",");
                escritor.println("não possui empréstimos em aberto nem débitos com a biblioteca nesta data.");
                escritor.println();
                escritor.println("Emitida em " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            }
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível gravar a declaração: " + e.getMessage(), e);
        }
        return arquivo.toAbsolutePath();
    }
}
