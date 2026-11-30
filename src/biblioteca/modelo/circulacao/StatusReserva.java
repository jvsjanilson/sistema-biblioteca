package biblioteca.modelo.circulacao;

public enum StatusReserva {
    NA_FILA("na fila"),
    AGUARDANDO_RETIRADA("aguardando retirada"),
    ATENDIDA("atendida"),
    EXPIRADA("expirada"),
    CANCELADA("cancelada");

    private final String descricao;

    StatusReserva(String descricao) {
        this.descricao = descricao;
    }

    public boolean podeMudarPara(StatusReserva destino) {
        switch (this) {
            case NA_FILA:
                return destino == AGUARDANDO_RETIRADA || destino == CANCELADA;
            case AGUARDANDO_RETIRADA:
                return destino == ATENDIDA || destino == EXPIRADA || destino == CANCELADA;
            default:
                return false;
        }
    }

    public boolean isPendente() {
        return this == NA_FILA || this == AGUARDANDO_RETIRADA;
    }

    @Override
    public String toString() {
        return descricao;
    }    
}
