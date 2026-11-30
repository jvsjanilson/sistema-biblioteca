package biblioteca.modelo.sala;

public enum StatusAgendamento {
    AGENDADO("agendado"),
    EM_USO("em uso"),
    CONCLUIDO("concluído"),
    CANCELADO("cancelado"),
    NAO_COMPARECEU("não compareceu");

    private final String descricao;

    StatusAgendamento(String descricao) {
        this.descricao = descricao;
    }

    public boolean podeMudarPara(StatusAgendamento destino) {
        switch (this) {
            case AGENDADO:
                return destino == EM_USO || destino == CANCELADO || destino == NAO_COMPARECEU;
            case EM_USO:
                return destino == CONCLUIDO;
            default:
                return false;
        }
    }

    /** Estados em que o horário continua ocupado. */
    public boolean ocupaHorario() {
        return this == AGENDADO || this == EM_USO;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
