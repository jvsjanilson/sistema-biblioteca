package biblioteca.modelo.circulacao;

public enum StatusEmprestimo {
    ATIVO("ativo"),
    DEVOLVIDO("devolvido"),
    EXTRAVIADO("extraviado");

    private final String descricao;

    StatusEmprestimo(String descricao) {
        this.descricao = descricao;
    }

    public boolean podeMudarPara(StatusEmprestimo destino) {
        return this == ATIVO && (destino == DEVOLVIDO || destino == EXTRAVIADO);
    }

    @Override
    public String toString() {
        return descricao;
    }
}
