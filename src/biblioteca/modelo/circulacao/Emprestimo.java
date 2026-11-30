package biblioteca.modelo.circulacao;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import biblioteca.excecao.LimiteExcedidoException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.TransicaoInvalidaException;
import biblioteca.modelo.Identificavel;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.usuario.Usuario;

public class Emprestimo implements Identificavel, Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final Usuario leitor;
    private final Exemplar exemplar;
    private final Usuario atendente;
    private final LocalDate dataEmprestimo;
    private LocalDate dataPrevistaDevolucao;
    private LocalDate dataEncerramento;
    private int renovacoes;
    private StatusEmprestimo status;

    public Emprestimo(int id, Usuario leitor, Exemplar exemplar, Usuario atendente,
                      LocalDate dataEmprestimo, LocalDate dataPrevistaDevolucao) {
        this.id = id;
        this.leitor = leitor;
        this.exemplar = exemplar;
        this.atendente = atendente;
        this.dataEmprestimo = dataEmprestimo;
        this.dataPrevistaDevolucao = dataPrevistaDevolucao;
        this.renovacoes = 0;
        this.status = StatusEmprestimo.ATIVO;
    }

    /**
     * Renova o empréstimo. Não renova atrasado, além do limite do material,
     * nem quando a renovação não estenderia o prazo (evita gastar renovações à toa).
     */
    public void renovar(LocalDate novaDataPrevista, LocalDate hoje) throws RegraNegocioException {
        if (status != StatusEmprestimo.ATIVO) {
            throw new TransicaoInvalidaException("o empréstimo " + id, status, "renovado");
        }
        if (estaAtrasado(hoje)) {
            throw new RegraNegocioException("Empréstimo atrasado não pode ser renovado. Devolva o exemplar.");
        }
        int limite = getObra().getLimiteRenovacoes();
        if (renovacoes >= limite) {
            throw new LimiteExcedidoException(limite == 0
                    ? getObra().getTipo() + " não pode ser renovado."
                    : "Limite de " + limite + " renovações atingido para este material.");
        }
        if (!novaDataPrevista.isAfter(dataPrevistaDevolucao)) {
            throw new RegraNegocioException("Renovar hoje não estenderia o prazo (devolução já prevista para "
                    + dataPrevistaDevolucao.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + "). Renove mais perto da data de devolução.");
        }
        dataPrevistaDevolucao = novaDataPrevista;
        renovacoes++;
    }

    /** Encerra o empréstimo e devolve quantos dias de atraso houve (0 se no prazo). */
    public long registrarDevolucao(LocalDate data) throws RegraNegocioException {
        validarDataEncerramento(data);
        mudarPara(StatusEmprestimo.DEVOLVIDO);
        dataEncerramento = data;
        return diasAtraso(data);
    }

    public void registrarExtravio(LocalDate data) throws RegraNegocioException {
        validarDataEncerramento(data);
        mudarPara(StatusEmprestimo.EXTRAVIADO);
        dataEncerramento = data;
    }

    private void validarDataEncerramento(LocalDate data) throws RegraNegocioException {
        if (data.isBefore(dataEmprestimo)) {
            throw new RegraNegocioException("A data informada é anterior à data do empréstimo.");
        }
    }

    private void mudarPara(StatusEmprestimo destino) throws TransicaoInvalidaException {
        if (!status.podeMudarPara(destino)) {
            throw new TransicaoInvalidaException("o empréstimo " + id, status, destino);
        }
        status = destino;
    }

    public boolean isAtivo() {
        return status == StatusEmprestimo.ATIVO;
    }

    public boolean estaAtrasado(LocalDate hoje) {
        return isAtivo() && hoje.isAfter(dataPrevistaDevolucao);
    }

    public long diasAtraso(LocalDate referencia) {
        return Math.max(0, ChronoUnit.DAYS.between(dataPrevistaDevolucao, referencia));
    }

    /** Multa que seria lançada se o exemplar fosse devolvido hoje (somente informativo). */
    public BigDecimal calcularMultaEstimada(LocalDate hoje) {
        return getObra().calcularMulta(isAtivo() ? diasAtraso(hoje) : 0);
    }

    public Obra getObra() {
        return exemplar.getObra();
    }

    @Override
    public int getId() {
        return id;
    }

    public Usuario getLeitor() {
        return leitor;
    }

    public Exemplar getExemplar() {
        return exemplar;
    }

    public Usuario getAtendente() {
        return atendente;
    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public LocalDate getDataPrevistaDevolucao() {
        return dataPrevistaDevolucao;
    }

    public LocalDate getDataEncerramento() {
        return dataEncerramento;
    }

    public int getRenovacoes() {
        return renovacoes;
    }

    public StatusEmprestimo getStatus() {
        return status;
    }
}
