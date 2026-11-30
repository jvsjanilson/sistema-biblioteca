package biblioteca.modelo.acervo;

import java.math.BigDecimal;
import java.time.LocalDate;

import biblioteca.excecao.ValidacaoException;
import biblioteca.util.Validacao;

public class Livro extends Obra {
    private static final long serialVersionUID = 1L;

    private static final BigDecimal MULTA_DIARIA = new BigDecimal("1.00");

    private String editora;
    private boolean obraReferencia;

    public Livro(int id, String titulo, String autor, int ano, AreaConhecimento area,
                 BigDecimal valorReposicao, String editora, boolean obraReferencia) throws ValidacaoException {
        super(id, titulo, autor, ano, area, valorReposicao);
        this.editora = Validacao.exigirTexto(editora, "Editora");
        this.obraReferencia = obraReferencia;
    }

    public void alterarEditora(String editora) throws ValidacaoException {
        this.editora = Validacao.exigirTexto(editora, "Editora");
    }

    @Override
    public String getTipo() {
        return obraReferencia ? "Livro (referência)" : "Livro";
    }

    @Override
    public BigDecimal getMultaDiaria() {
        return MULTA_DIARIA;
    }

    @Override
    public int getLimiteRenovacoes() {
        return 2;
    }

    @Override
    public int getPrazoMaximoDias() {
        return 30;
    }

    @Override
    public boolean podeCircular(LocalDate hoje) {
        return !obraReferencia;
    }

    @Override
    public String getRestricaoCirculacao() {
        return "Obra de referência: disponível apenas para consulta no salão de leitura.";
    }

    @Override
    public boolean isMaterialDePesquisa() {
        return false;
    }

    @Override
    public String getDetalhes() {
        return "Editora: " + editora + (obraReferencia ? " | obra de referência (consulta local)" : "");
    }

    public String getEditora() {
        return editora;
    }

    public boolean isObraReferencia() {
        return obraReferencia;
    }
}
