package biblioteca.modelo.penallidade;

public enum StatusMulta {
    PENDENTE("pendente"),
    PAGA("paga"),
    ABONADA("abonada");

    private final String descricao;

    StatusMulta(String descricao) {
        this.descricao = descricao;
    }

    public boolean podeMudarPara(StatusMulta destino) {
        return this == PENDENTE && (destino == PAGA || destino == ABONADA);
    }

    @Override
    public String toString() {
        return descricao;
    }
}
