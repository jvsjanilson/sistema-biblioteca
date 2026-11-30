package biblioteca.modelo.acervo;

public enum AreaConhecimento {
    CIENCIAS_EXATAS("Ciências Exatas e da Terra"),
    TECNOLOGIA("Engenharias e Computação"),
    CIENCIAS_BIOLOGICAS("Ciências Biológicas"),
    CIENCIAS_DA_SAUDE("Ciências da Saúde"),
    CIENCIAS_HUMANAS("Ciências Humanas"),
    CIENCIAS_SOCIAIS_APLICADAS("Ciências Sociais Aplicadas"),
    LETRAS_E_ARTES("Linguística, Letras e Artes");

    private final String descricao;

    AreaConhecimento(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}

