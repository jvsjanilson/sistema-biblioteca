package biblioteca.modelo.acervo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.Identificavel;
import biblioteca.util.Validacao;

public abstract class Obra implements Identificavel, Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private String titulo;
    private String autor;
    private int ano;
    private AreaConhecimento area;
    private BigDecimal valorReposicao;
    private final List<Exemplar> exemplares;
    private boolean ativa;

    protected Obra(int id, String titulo, String autor, int ano, AreaConhecimento area,
                   BigDecimal valorReposicao) throws ValidacaoException {
        this.id = id;
        this.exemplares = new ArrayList<>();
        this.ativa = true;
        atualizarDados(titulo, autor, ano, area, valorReposicao);
    }

    public final void atualizarDados(String titulo, String autor, int ano, AreaConhecimento area,
                                     BigDecimal valorReposicao) throws ValidacaoException {
        int anoAtual = LocalDate.now().getYear();
        if (ano < 1450 || ano > anoAtual) {
            throw new ValidacaoException("Ano de publicação deve estar entre 1450 e " + anoAtual + ".");
        }
        String tituloValidado = Validacao.exigirTexto(titulo, "Título");
        String autorValidado = Validacao.exigirTexto(autor, "Autor");
        AreaConhecimento areaValidada = Validacao.exigirInformado(area, "Área de conhecimento");
        BigDecimal valorValidado = Validacao.exigirValorPositivo(valorReposicao, "Valor de reposição");
        this.titulo = tituloValidado;
        this.autor = autorValidado;
        this.ano = ano;
        this.area = areaValidada;
        this.valorReposicao = valorValidado.setScale(2, RoundingMode.HALF_EVEN);
    }

    public Exemplar adicionarExemplar(String tombo) throws RegraNegocioException {
        if (!ativa) {
            throw new RegraNegocioException("Não é possível adicionar exemplares a uma obra desativada.");
        }
        Exemplar exemplar = new Exemplar(tombo, this);
        exemplares.add(exemplar);
        return exemplar;
    }

    /**
     * Retira a obra do catálogo. Exemplares disponíveis ou em manutenção são baixados;
     * se algum estiver com leitor ou separado para reserva, a desativação é recusada.
     */
    public void desativar() throws RegraNegocioException {
        if (!ativa) {
            throw new RegraNegocioException("A obra já está desativada.");
        }
        for (Exemplar exemplar : exemplares) {
            SituacaoExemplar s = exemplar.getSituacao();
            if (s == SituacaoExemplar.EMPRESTADO || s == SituacaoExemplar.AGUARDANDO_RETIRADA) {
                throw new RegraNegocioException("O exemplar " + exemplar.getTombo()
                        + " está " + s + ". Aguarde o retorno antes de desativar a obra.");
            }
        }
        for (Exemplar exemplar : exemplares) {
            if (exemplar.getSituacao() == SituacaoExemplar.DISPONIVEL
                    || exemplar.getSituacao() == SituacaoExemplar.EM_MANUTENCAO) {
                exemplar.baixar();
            }
        }
        ativa = false;
    }

    /** Multa por atraso: valor diário do tipo de material, limitada ao valor de reposição. */
    public BigDecimal calcularMulta(long diasAtraso) {
        if (diasAtraso <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);
        }
        BigDecimal multa = getMultaDiaria().multiply(BigDecimal.valueOf(diasAtraso));
        return multa.min(valorReposicao).setScale(2, RoundingMode.HALF_EVEN);
    }

    public Optional<Exemplar> buscarExemplarDisponivel() {
        return exemplares.stream().filter(Exemplar::isDisponivel).findFirst();
    }

    public Optional<Exemplar> buscarExemplar(String tombo) {
        return exemplares.stream().filter(e -> e.getTombo().equalsIgnoreCase(tombo)).findFirst();
    }

    public long contarDisponiveis() {
        return exemplares.stream().filter(Exemplar::isDisponivel).count();
    }

    public long contarEmCirculacao() {
        return exemplares.stream().filter(e -> e.getSituacao().emCirculacao()).count();
    }

    // ---------- comportamento que varia conforme o tipo de material ----------

    public abstract String getTipo();

    /** Valor cobrado por dia de atraso. */
    public abstract BigDecimal getMultaDiaria();

    /** Quantas vezes um empréstimo desse material pode ser renovado. */
    public abstract int getLimiteRenovacoes();

    /** Teto de dias de empréstimo imposto pelo material, independentemente do vínculo do leitor. */
    public abstract int getPrazoMaximoDias();

    /** Se o material pode sair da biblioteca na data informada. */
    public abstract boolean podeCircular(LocalDate hoje);

    /** Explica por que o material é apenas de consulta local. */
    public abstract String getRestricaoCirculacao();

    /** Material voltado à pesquisa (restrito para alunos de graduação). */
    public abstract boolean isMaterialDePesquisa();

    public abstract String getDetalhes();

    // ---------- getters ----------

    @Override
    public int getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getAutor() {
        return autor;
    }

    public int getAno() {
        return ano;
    }

    public AreaConhecimento getArea() {
        return area;
    }

    public BigDecimal getValorReposicao() {
        return valorReposicao;
    }

    public List<Exemplar> getExemplares() {
        return Collections.unmodifiableList(exemplares);
    }

    public boolean isAtiva() {
        return ativa;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Obra)) {
            return false;
        }
        return id == ((Obra) outro).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return titulo + " (" + autor + ", " + ano + ")";
    }
}