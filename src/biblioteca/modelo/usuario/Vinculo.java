package biblioteca.modelo.usuario;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Optional;

import biblioteca.excecao.LeitorBloqueadoException;
import biblioteca.excecao.LimiteExcedidoException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Obra;

public abstract class Vinculo implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String identificador;
    private boolean ativo;

    protected Vinculo(String identificador) {
        this.identificador = identificador;
        this.ativo = true;
    }

    /** Sequência fixa de verificações de um empréstimo; os passos variam por tipo de vínculo. */
    public final void validarEmprestimo(Obra obra, long emprestimosAtivos, LocalDate hoje)
            throws RegraNegocioException {
        if (!estaVigente(hoje)) {
            throw new LeitorBloqueadoException(motivoForaDeVigencia(hoje));
        }
        if (emprestimosAtivos >= getLimiteEmprestimos()) {
            throw new LimiteExcedidoException("Limite de " + getLimiteEmprestimos()
                    + " empréstimos simultâneos atingido para " + getDescricaoTipo() + ".");
        }
        validarRegrasEspecificas(obra);
    }

    /**
     * Data de devolução: o menor prazo entre o que o vínculo concede e o teto do material.
     * Ex.: docente tem 30 dias, mas um periódico nunca passa de 7.
     */
    public LocalDate calcularDataDevolucao(Obra obra, LocalDate hoje) {
        int dias = Math.min(getPrazoEmprestimoDias(), obra.getPrazoMaximoDias());
        return hoje.plusDays(dias);
    }

    /** Vínculo apto a usar os serviços na data informada. */
    public boolean estaVigente(LocalDate hoje) {
        return ativo;
    }

    protected String motivoForaDeVigencia(LocalDate hoje) {
        return "O vínculo " + getTipoIdentificador() + " " + identificador + " está inativo.";
    }

    /** Consulta sem exceção: o tipo de material é permitido para este vínculo? (usado nas recomendações) */
    public boolean permiteLevar(Obra obra) {
        try {
            validarRegrasEspecificas(obra);
            return true;
        } catch (RegraNegocioException e) {
            return false;
        }
    }

    /** Ponto de extensão do Template Method: por padrão não há restrição adicional. */
    protected void validarRegrasEspecificas(Obra obra) throws RegraNegocioException {
    }

    public void encerrar() {
        ativo = false;
    }

    // ---------- partes que cada tipo de vínculo define ----------

    public abstract String getTipoIdentificador();

    public abstract String getDescricaoTipo();

    public abstract String getDetalhes();

    public abstract int getLimiteEmprestimos();

    protected abstract int getPrazoEmprestimoDias();

    /** Se a pessoa pode receber o perfil de atendimento da biblioteca. */
    public abstract boolean podeReceberPerfilAtendimento();

    /** Quantas solicitações de compra a pessoa pode ter em aberto ao mesmo tempo. */
    public abstract int getLimiteSolicitacoesAquisicao();

    /** Área usada nas recomendações; servidores técnicos não têm área definida. */
    public Optional<AreaConhecimento> getAreaInteresse() {
        return Optional.empty();
    }

    public String getIdentificador() {
        return identificador;
    }

    public boolean isAtivo() {
        return ativo;
    }

    @Override
    public String toString() {
        return getDescricaoTipo() + " (" + getTipoIdentificador() + " " + identificador + ")";
    }
}
