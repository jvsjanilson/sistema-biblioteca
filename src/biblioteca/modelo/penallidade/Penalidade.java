package biblioteca.modelo.penallidade;

import java.io.Serializable;
import java.time.LocalDate;

import biblioteca.modelo.Identificavel;
import biblioteca.modelo.usuario.Usuario;

public abstract class Penalidade implements Identificavel, Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final Usuario leitor;
    private final LocalDate dataRegistro;
    private final String motivo;

    protected Penalidade(int id, Usuario leitor, LocalDate dataRegistro, String motivo) {
        this.id = id;
        this.leitor = leitor;
        this.dataRegistro = dataRegistro;
        this.motivo = motivo;
    }

    public abstract String getTipo();

    public abstract boolean estaAtiva(LocalDate hoje);

    public abstract boolean bloqueiaEmprestimo(LocalDate hoje);

    public abstract boolean bloqueiaReservas(LocalDate hoje);

    public abstract String descreverSituacao(LocalDate hoje);

    /** Medida da penalidade: valor da multa ou duração da suspensão. */
    public abstract String getResumo();

    @Override
    public int getId() {
        return id;
    }

    public Usuario getLeitor() {
        return leitor;
    }

    public LocalDate getDataRegistro() {
        return dataRegistro;
    }

    public String getMotivo() {
        return motivo;
    }
}
