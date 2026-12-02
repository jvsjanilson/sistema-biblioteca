package biblioteca.modelo.usuario;

import biblioteca.excecao.ExemplarIndisponivelException;
import biblioteca.excecao.LeitorBloqueadoException;
import biblioteca.excecao.LimiteExcedidoException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Obra;
import biblioteca.util.Validacao;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class Vinculo implements Serializable {
    private static final long serialVersionUID = 2L;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TipoVinculo tipo;
    private final String identificador;
    private String unidade;
    private AreaConhecimento area;
    private LocalDate fimVigencia;
    private boolean atuaNaBiblioteca;
    private boolean ativo;

    public Vinculo(TipoVinculo tipo, String identificador, String unidade, AreaConhecimento area,
            LocalDate fimVigencia, boolean atuaNaBiblioteca) throws ValidacaoException {
        this.tipo = Validacao.exigirInformado(tipo, "Tipo de vínculo");
        this.identificador = Validacao.exigirDigitos(identificador, tipo.getDigitosIdentificador(),
                tipo.getRotuloIdentificador());
        atualizar(unidade, area, fimVigencia, atuaNaBiblioteca);
        this.ativo = true;
    }

    public void atualizar(String unidade, AreaConhecimento area, LocalDate fimVigencia, boolean atuaNaBiblioteca)
            throws ValidacaoException {
        String unidadeValidada = Validacao.exigirTexto(unidade, tipo.getRotuloUnidade());
        if (tipo.temArea()) {
            Validacao.exigirInformado(area, tipo.getRotuloArea());
        } else if (area != null) {
            throw new ValidacaoException(tipo.getDescricao() + " não tem área de conhecimento.");
        }
        if (tipo.exigeFimVigencia()) {
            Validacao.exigirInformado(fimVigencia, tipo.getRotuloFimVigencia());
        }
        if (atuaNaBiblioteca && !tipo.podeAtuarNaBiblioteca()) {
            throw new ValidacaoException(tipo.getDescricao() + " não pode atuar no atendimento da biblioteca.");
        }
        this.unidade = unidadeValidada;
        this.area = area;
        this.fimVigencia = fimVigencia;
        this.atuaNaBiblioteca = atuaNaBiblioteca;
    }

    public void validarEmprestimo(Obra obra, long emprestimosAtivos, LocalDate hoje) throws RegraNegocioException {
        if (!estaVigente(hoje)) {
            throw new LeitorBloqueadoException(motivoForaDeVigencia(hoje));
        }
        if (emprestimosAtivos >= getLimiteEmprestimos()) {
            throw new LimiteExcedidoException("Limite de " + getLimiteEmprestimos()
                    + " empréstimos simultâneos atingido para " + getDescricaoTipo() + ".");
        }
        if (!permiteLevar(obra)) {
            throw new ExemplarIndisponivelException(tipo.getDescricaoPlural() + " consultam "
                    + obra.getTipo().toLowerCase() + "s apenas no salão de leitura.");
        }
    }

    public LocalDate calcularDataDevolucao(Obra obra, LocalDate hoje) {
        int dias = Math.min(tipo.getPrazoEmprestimoDias(), obra.getPrazoMaximoDias());
        return hoje.plusDays(dias);
    }

    public boolean estaVigente(LocalDate hoje) {
        return ativo && (fimVigencia == null || !hoje.isAfter(fimVigencia));
    }

    private String motivoForaDeVigencia(LocalDate hoje) {
        if (fimVigencia != null && hoje.isAfter(fimVigencia)) {
            if (tipo.isAluno()) {
                return "Vínculo de aluno expirado: a conclusão do curso estava prevista para "
                        + fimVigencia.format(DATA) + ". Procure a coordenação para atualizar a matrícula.";
            }
            return "Vínculo de " + tipo.getDescricao().toLowerCase() + " expirado: o contrato terminou em "
                    + fimVigencia.format(DATA) + ".";
        }
        return "O vínculo " + getTipoIdentificador() + " " + identificador + " está inativo.";
    }

    public boolean permiteLevar(Obra obra) {
        return !obra.isMaterialDePesquisa() || tipo.permiteMaterialDePesquisa(atuaNaBiblioteca);
    }

    public void encerrar() {
        ativo = false;
    }

    public boolean podeReceberPerfilAtendimento() {
        return atuaNaBiblioteca;
    }

    public int getLimiteEmprestimos() {
        return tipo.getLimiteEmprestimos();
    }

    public int getPrazoEmprestimoDias() {
        return tipo.getPrazoEmprestimoDias();
    }

    public int getLimiteSolicitacoesAquisicao() {
        return tipo.getLimiteSolicitacoesAquisicao();
    }

    public Optional<AreaConhecimento> getAreaInteresse() {
        return Optional.ofNullable(area);
    }

    public String getTipoIdentificador() {
        return tipo.getRotuloIdentificador();
    }

    public String getDescricaoTipo() {
        return tipo.getDescricao();
    }

    public String getDetalhes() {
        StringBuilder texto = new StringBuilder(unidade);
        if (fimVigencia != null) {
            texto.append(" | ").append(tipo.getRotuloFimVigencia().toLowerCase()).append(": ")
                    .append(fimVigencia.format(DATA));
        }
        if (atuaNaBiblioteca) {
            texto.append(" | ").append(tipo.getRotuloAtuacao().toLowerCase());
        }
        return texto.toString();
    }

    public TipoVinculo getTipo() {
        return tipo;
    }

    public String getIdentificador() {
        return identificador;
    }

    public String getUnidade() {
        return unidade;
    }

    public AreaConhecimento getArea() {
        return area;
    }

    public LocalDate getFimVigencia() {
        return fimVigencia;
    }

    public boolean isAtuaNaBiblioteca() {
        return atuaNaBiblioteca;
    }

    public boolean isAtivo() {
        return ativo;
    }

    @Override
    public String toString() {
        return getDescricaoTipo() + " (" + getTipoIdentificador() + " " + identificador + ")";
    }
}
