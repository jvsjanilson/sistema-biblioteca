package biblioteca.modelo.usuario;

public enum NivelEnsino {
    GRADUACAO("graduação"),
    POS_GRADUACAO("pós-graduação");

    private final String descricao;

    NivelEnsino(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
