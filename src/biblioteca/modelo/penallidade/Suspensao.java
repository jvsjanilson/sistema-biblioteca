package biblioteca.modelo.penallidade;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import biblioteca.modelo.usuario.Usuario;

public class Suspensao extends Penalidade {
    private static final long serialVersionUID = 1L;

    private final LocalDate dataInicio;
    private final LocalDate dataFim;

    public Suspensao(int id, Usuario leitor, LocalDate dataRegistro, LocalDate dataInicio, int dias, String motivo) {
        super(id, leitor, dataRegistro, motivo);
        this.dataInicio = dataInicio;
        this.dataFim = dataInicio.plusDays(dias - 1L);
    }

    @Override
    public String getTipo() {
        return "Suspensão";
    }

    @Override
    public boolean estaAtiva(LocalDate hoje) {
        return !hoje.isAfter(dataFim);
    }

    @Override
    public boolean bloqueiaEmprestimo(LocalDate hoje) {
        return false;
    }

    @Override
    public boolean bloqueiaReservas(LocalDate hoje) {
        return estaAtiva(hoje);
    }

    @Override
    public String descreverSituacao(LocalDate hoje) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String periodo = dataInicio.format(f) + " a " + dataFim.format(f);
        if (!estaAtiva(hoje)) {
            return "cumprida (" + periodo + ")";
        }
        return "ativa de " + periodo + ", faltam " + diasRestantes(hoje)
                + " dia(s) (bloqueia reservas e salas)";
    }

    @Override
    public String getResumo() {
        return (ChronoUnit.DAYS.between(dataInicio, dataFim) + 1) + " dia(s)";
    }

    public long diasRestantes(LocalDate hoje) {
        LocalDate inicioContagem = hoje.isBefore(dataInicio) ? dataInicio : hoje;
        return Math.max(0, ChronoUnit.DAYS.between(inicioContagem, dataFim) + 1);
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }
}

