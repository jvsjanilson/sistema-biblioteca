package biblioteca.modelo.sala;

import java.io.Serializable;
import java.time.LocalTime;
import java.util.Objects;

import biblioteca.excecao.HorarioIndisponivelException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.Identificavel;
import biblioteca.util.Validacao;

public class Sala implements Identificavel, Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private String nome;
    private int capacidadeMinima;
    private int capacidadeMaxima;
    private String recursos;
    private LocalTime abertura;
    private LocalTime fechamento;
    private boolean ativa;

    public Sala(int id, String nome, int capacidadeMinima, int capacidadeMaxima, String recursos,
                LocalTime abertura, LocalTime fechamento) throws ValidacaoException {
        this.id = id;
        this.ativa = true;
        atualizar(nome, capacidadeMinima, capacidadeMaxima, recursos, abertura, fechamento);
    }

    public final void atualizar(String nome, int capacidadeMinima, int capacidadeMaxima, String recursos,
                                LocalTime abertura, LocalTime fechamento) throws ValidacaoException {
        String nomeValidado = Validacao.exigirTexto(nome, "Nome da sala");
        String recursosValidados = Validacao.exigirTexto(recursos, "Recursos");
        Validacao.exigirPositivo(capacidadeMinima, "Capacidade mínima");
        if (capacidadeMaxima < capacidadeMinima) {
            throw new ValidacaoException("A capacidade máxima não pode ser menor que a mínima.");
        }
        Validacao.exigirInformado(abertura, "Abertura");
        Validacao.exigirInformado(fechamento, "Fechamento");
        if (!fechamento.isAfter(abertura)) {
            throw new ValidacaoException("O horário de fechamento deve ser posterior ao de abertura.");
        }
        this.nome = nomeValidado;
        this.recursos = recursosValidados;
        this.capacidadeMinima = capacidadeMinima;
        this.capacidadeMaxima = capacidadeMaxima;
        this.abertura = abertura;
        this.fechamento = fechamento;
    }

    /** Regras próprias da sala: horário de funcionamento e lotação. */
    public void validarUso(LocalTime inicio, LocalTime fim, int participantes) throws RegraNegocioException {
        if (!ativa) {
            throw new RegraNegocioException("A sala " + nome + " está desativada.");
        }
        if (inicio.isBefore(abertura) || fim.isAfter(fechamento)) {
            throw new HorarioIndisponivelException("A sala " + nome + " funciona das " + abertura
                    + " às " + fechamento + ".");
        }
        if (participantes < capacidadeMinima || participantes > capacidadeMaxima) {
            throw new RegraNegocioException("A sala " + nome + " aceita de " + capacidadeMinima
                    + " a " + capacidadeMaxima + " participantes.");
        }
    }

    public void desativar() throws RegraNegocioException {
        if (!ativa) {
            throw new RegraNegocioException("A sala já está desativada.");
        }
        ativa = false;
    }

    @Override
    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public int getCapacidadeMinima() {
        return capacidadeMinima;
    }

    public int getCapacidadeMaxima() {
        return capacidadeMaxima;
    }

    public String getRecursos() {
        return recursos;
    }

    public LocalTime getAbertura() {
        return abertura;
    }

    public LocalTime getFechamento() {
        return fechamento;
    }

    public boolean isAtiva() {
        return ativa;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Sala)) {
            return false;
        }
        return id == ((Sala) outro).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return nome;
    }
}
