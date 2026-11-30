package biblioteca.modelo.acervo;

import java.math.BigDecimal;
import java.time.LocalDate;

import biblioteca.excecao.ValidacaoException;
import biblioteca.util.Validacao;

public class Periodico extends Obra {
    private static final long serialVersionUID = 1L;

    private static final BigDecimal MULTA_DIARIA = new BigDecimal("0.50");

    private int volume;
    private int numero;

    public Periodico(int id, String titulo, String instituicaoEditora, int ano, AreaConhecimento area,
                     BigDecimal valorReposicao, int volume, int numero) throws ValidacaoException {
        super(id, titulo, instituicaoEditora, ano, area, valorReposicao);
        this.volume = Validacao.exigirPositivo(volume, "Volume");
        this.numero = Validacao.exigirPositivo(numero, "Número");
    }

    public void alterarFasciculo(int volume, int numero) throws ValidacaoException {
        this.volume = Validacao.exigirPositivo(volume, "Volume");
        this.numero = Validacao.exigirPositivo(numero, "Número");
    }

    @Override
    public String getTipo() {
        return "Periódico";
    }

    @Override
    public BigDecimal getMultaDiaria() {
        return MULTA_DIARIA;
    }

    @Override
    public int getLimiteRenovacoes() {
        return 0;
    }

    @Override
    public int getPrazoMaximoDias() {
        return 7;
    }

    @Override
    public boolean podeCircular(LocalDate hoje) {
        return getAno() < hoje.getYear();
    }

    @Override
    public String getRestricaoCirculacao() {
        return "Edição corrente de periódico: disponível apenas para consulta local até o fim do ano.";
    }

    @Override
    public boolean isMaterialDePesquisa() {
        return true;
    }

    @Override
    public String getDetalhes() {
        return "v. " + volume + ", n. " + numero;
    }

    public int getVolume() {
        return volume;
    }

    public int getNumero() {
        return numero;
    }
}

