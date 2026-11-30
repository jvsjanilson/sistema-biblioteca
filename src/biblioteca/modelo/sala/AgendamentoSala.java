package biblioteca.modelo.sala;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.TransicaoInvalidaException;
import biblioteca.modelo.Identificavel;
import biblioteca.modelo.usuario.Usuario;

public class AgendamentoSala implements Identificavel, Serializable {
    private static final long serialVersionUID = 1L;

    public static final int TOLERANCIA_MINUTOS = 15;

    private final int id;
    private final Sala sala;
    private final Usuario responsavel;
    private final LocalDate data;
    private final LocalTime inicio;
    private final LocalTime fim;
    private final int participantes;
    private StatusAgendamento status;

    public AgendamentoSala(int id, Sala sala, Usuario responsavel, LocalDate data,
                           LocalTime inicio, LocalTime fim, int participantes) {
        this.id = id;
        this.sala = sala;
        this.responsavel = responsavel;
        this.data = data;
        this.inicio = inicio;
        this.fim = fim;
        this.participantes = participantes;
        this.status = StatusAgendamento.AGENDADO;
    }

    public boolean conflitaCom(Sala outraSala, LocalDate outraData, LocalTime outroInicio, LocalTime outroFim) {
        return status.ocupaHorario()
                && sala.equals(outraSala)
                && data.equals(outraData)
                && inicio.isBefore(outroFim)
                && outroInicio.isBefore(fim);
    }

    public void registrarEntrada(LocalDateTime agora) throws RegraNegocioException {
        LocalDateTime abreEntrada = getInicioPrevisto().minusMinutes(TOLERANCIA_MINUTOS);
        LocalDateTime fechaEntrada = getInicioPrevisto().plusMinutes(TOLERANCIA_MINUTOS);
        if (status == StatusAgendamento.AGENDADO && (agora.isBefore(abreEntrada) || agora.isAfter(fechaEntrada))) {
            throw new RegraNegocioException("A entrada só pode ser registrada entre " + abreEntrada.toLocalTime()
                    + " e " + fechaEntrada.toLocalTime() + " do dia do agendamento.");
        }
        mudarPara(StatusAgendamento.EM_USO);
    }

    public void registrarSaida() throws TransicaoInvalidaException {
        mudarPara(StatusAgendamento.CONCLUIDO);
    }

    public void cancelar(LocalDateTime agora) throws RegraNegocioException {
        if (status == StatusAgendamento.AGENDADO && !agora.isBefore(getInicioPrevisto())) {
            throw new RegraNegocioException("O horário já começou; não é mais possível cancelar.");
        }
        mudarPara(StatusAgendamento.CANCELADO);
    }

    public void registrarNaoComparecimento(LocalDateTime agora) throws RegraNegocioException {
        if (status == StatusAgendamento.AGENDADO
                && !agora.isAfter(getInicioPrevisto().plusMinutes(TOLERANCIA_MINUTOS))) {
            throw new RegraNegocioException("Aguarde a tolerância de " + TOLERANCIA_MINUTOS
                    + " minutos após o início para registrar a ausência.");
        }
        mudarPara(StatusAgendamento.NAO_COMPARECEU);
    }

    private void mudarPara(StatusAgendamento destino) throws TransicaoInvalidaException {
        if (!status.podeMudarPara(destino)) {
            throw new TransicaoInvalidaException("o agendamento " + id, status, destino);
        }
        status = destino;
    }

    public LocalDateTime getInicioPrevisto() {
        return LocalDateTime.of(data, inicio);
    }

    @Override
    public int getId() {
        return id;
    }

    public Sala getSala() {
        return sala;
    }

    public Usuario getResponsavel() {
        return responsavel;
    }

    public LocalDate getData() {
        return data;
    }

    public LocalTime getInicio() {
        return inicio;
    }

    public LocalTime getFim() {
        return fim;
    }

    public int getParticipantes() {
        return participantes;
    }

    public StatusAgendamento getStatus() {
        return status;
    }
}
