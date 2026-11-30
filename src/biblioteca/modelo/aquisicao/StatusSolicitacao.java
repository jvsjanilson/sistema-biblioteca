package biblioteca.modelo.aquisicao;

public enum StatusSolicitacao {
    PENDENTE("pendente"),
    APROVADA("aprovada (em compra)"),
    ADQUIRIDA("adquirida"),
    RECUSADA("recusada");

    private final String descricao;

    StatusSolicitacao(String descricao) {
        this.descricao = descricao;
    }

    public boolean podeMudarPara(StatusSolicitacao destino) {
        switch (this) {
            case PENDENTE:
                return destino == APROVADA || destino == RECUSADA;
            case APROVADA:
                return destino == ADQUIRIDA;
            default:
                return false;
        }
    }

    public boolean isEmAberto() {
        return this == PENDENTE || this == APROVADA;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
