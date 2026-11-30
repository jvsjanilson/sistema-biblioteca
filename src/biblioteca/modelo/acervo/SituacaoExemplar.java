package biblioteca.modelo.acervo;

public enum SituacaoExemplar {
    DISPONIVEL("disponível"),
    EMPRESTADO("emprestado"),
    AGUARDANDO_RETIRADA("separado para reserva"),
    EM_MANUTENCAO("em manutenção"),
    EXTRAVIADO("extraviado"),
    BAIXADO("baixado");

    private final String descricao;

    SituacaoExemplar(String descricao) {
        this.descricao = descricao;
    }

    public boolean podeMudarPara(SituacaoExemplar destino) {
        switch (this) {
            case DISPONIVEL:
                return destino == EMPRESTADO || destino == AGUARDANDO_RETIRADA
                        || destino == EM_MANUTENCAO || destino == BAIXADO;
            case EMPRESTADO:
                return destino == DISPONIVEL || destino == AGUARDANDO_RETIRADA || destino == EXTRAVIADO;
            case AGUARDANDO_RETIRADA:
                return destino == EMPRESTADO || destino == DISPONIVEL;
            case EM_MANUTENCAO:
                return destino == DISPONIVEL || destino == BAIXADO;
            case EXTRAVIADO:
                return destino == BAIXADO;
            default:
                return false;
        }
    }

    /** Exemplares extraviados ou baixados não fazem mais parte do acervo circulante. */
    public boolean emCirculacao() {
        return this != EXTRAVIADO && this != BAIXADO;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
