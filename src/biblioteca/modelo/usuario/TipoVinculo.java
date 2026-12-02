package biblioteca.modelo.usuario;

public enum TipoVinculo {
    ALUNO_GRADUACAO("Aluno de graduação", "Alunos de graduação", "Matrícula", 11, "Curso",
            "Área do curso", "Conclusão prevista", "Bolsista da biblioteca", 3, 7, 2, AcessoPesquisa.NAO),
    ALUNO_POS("Aluno de pós-graduação", "Alunos de pós-graduação", "Matrícula", 11, "Curso",
            "Área do curso", "Conclusão prevista", "Bolsista da biblioteca", 6, 15, 4, AcessoPesquisa.SIM),
    DOCENTE("Docente", "Docentes", "SIAPE", 7, "Departamento",
            "Área do departamento", "Fim do contrato", null, 10, 30, 10, AcessoPesquisa.SIM),
    SERVIDOR("Servidor técnico", "Servidores técnicos", "SIAPE", 7, "Setor",
            null, "Fim do contrato", "Lotado na biblioteca", 4, 14, 3, AcessoPesquisa.SE_ATUA_NA_BIBLIOTECA);

    private enum AcessoPesquisa {
        SIM, NAO, SE_ATUA_NA_BIBLIOTECA
    }

    private final String descricao;
    private final String descricaoPlural;
    private final String rotuloIdentificador;
    private final int digitosIdentificador;
    private final String rotuloUnidade;
    private final String rotuloArea;
    private final String rotuloFimVigencia;
    private final String rotuloAtuacao;
    private final int limiteEmprestimos;
    private final int prazoEmprestimoDias;
    private final int limiteSolicitacoesAquisicao;
    private final AcessoPesquisa acessoPesquisa;

    TipoVinculo(String descricao, String descricaoPlural, String rotuloIdentificador, int digitosIdentificador,
            String rotuloUnidade, String rotuloArea, String rotuloFimVigencia, String rotuloAtuacao,
            int limiteEmprestimos, int prazoEmprestimoDias, int limiteSolicitacoesAquisicao,
            AcessoPesquisa acessoPesquisa) {
        this.descricao = descricao;
        this.descricaoPlural = descricaoPlural;
        this.rotuloIdentificador = rotuloIdentificador;
        this.digitosIdentificador = digitosIdentificador;
        this.rotuloUnidade = rotuloUnidade;
        this.rotuloArea = rotuloArea;
        this.rotuloFimVigencia = rotuloFimVigencia;
        this.rotuloAtuacao = rotuloAtuacao;
        this.limiteEmprestimos = limiteEmprestimos;
        this.prazoEmprestimoDias = prazoEmprestimoDias;
        this.limiteSolicitacoesAquisicao = limiteSolicitacoesAquisicao;
        this.acessoPesquisa = acessoPesquisa;
    }

    public boolean isAluno() {
        return this == ALUNO_GRADUACAO || this == ALUNO_POS;
    }

    public boolean exigeFimVigencia() {
        return isAluno();
    }

    public boolean temArea() {
        return rotuloArea != null;
    }

    public boolean podeAtuarNaBiblioteca() {
        return rotuloAtuacao != null;
    }

    public boolean permiteMaterialDePesquisa(boolean atuaNaBiblioteca) {
        return acessoPesquisa == AcessoPesquisa.SIM
                || (acessoPesquisa == AcessoPesquisa.SE_ATUA_NA_BIBLIOTECA && atuaNaBiblioteca);
    }

    public String getDescricao() {
        return descricao;
    }

    public String getDescricaoPlural() {
        return descricaoPlural;
    }

    public String getRotuloIdentificador() {
        return rotuloIdentificador;
    }

    public int getDigitosIdentificador() {
        return digitosIdentificador;
    }

    public String getRotuloUnidade() {
        return rotuloUnidade;
    }

    public String getRotuloArea() {
        return rotuloArea;
    }

    public String getRotuloFimVigencia() {
        return rotuloFimVigencia;
    }

    public String getRotuloAtuacao() {
        return rotuloAtuacao;
    }

    public int getLimiteEmprestimos() {
        return limiteEmprestimos;
    }

    public int getPrazoEmprestimoDias() {
        return prazoEmprestimoDias;
    }

    public int getLimiteSolicitacoesAquisicao() {
        return limiteSolicitacoesAquisicao;
    }
}
