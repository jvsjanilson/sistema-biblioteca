package biblioteca.modelo.usuario;

public enum Perfil {
    LEITOR("Leitor"),
    BIBLIOTECARIO("Atendimento da biblioteca");

    private final String descricao;

    Perfil(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
