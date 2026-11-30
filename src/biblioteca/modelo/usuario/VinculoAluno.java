package biblioteca.modelo.usuario;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import biblioteca.excecao.ExemplarIndisponivelException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Obra;
import biblioteca.util.Validacao;

public class VinculoAluno extends Vinculo {
    private static final long serialVersionUID = 1L;

    private String curso;
    private NivelEnsino nivel;
    private AreaConhecimento area;
    private LocalDate dataPrevistaConclusao;
    private boolean bolsistaBiblioteca;

    public VinculoAluno(String matricula, String curso, NivelEnsino nivel, AreaConhecimento area,
                        LocalDate dataPrevistaConclusao, boolean bolsistaBiblioteca) throws ValidacaoException {
        super(Validacao.exigirDigitos(matricula, 11, "Matrícula"));
        this.nivel = Validacao.exigirInformado(nivel, "Nível");
        atualizarCurso(curso, area, dataPrevistaConclusao);
        this.bolsistaBiblioteca = bolsistaBiblioteca;
    }

    public void atualizarCurso(String curso, AreaConhecimento area, LocalDate dataPrevistaConclusao)
            throws ValidacaoException {
        String cursoValidado = Validacao.exigirTexto(curso, "Curso");
        AreaConhecimento areaValidada = Validacao.exigirInformado(area, "Área do curso");
        LocalDate conclusaoValidada = Validacao.exigirInformado(dataPrevistaConclusao, "Conclusão prevista");
        this.curso = cursoValidado;
        this.area = areaValidada;
        this.dataPrevistaConclusao = conclusaoValidada;
    }

    public void definirBolsista(boolean bolsistaBiblioteca) {
        this.bolsistaBiblioteca = bolsistaBiblioteca;
    }

    @Override
    public boolean estaVigente(LocalDate hoje) {
        return super.estaVigente(hoje) && !hoje.isAfter(dataPrevistaConclusao);
    }

    @Override
    protected String motivoForaDeVigencia(LocalDate hoje) {
        if (hoje.isAfter(dataPrevistaConclusao)) {
            return "Vínculo de aluno expirado: a conclusão do curso estava prevista para "
                    + dataPrevistaConclusao.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + ". Procure a coordenação para atualizar a matrícula.";
        }
        return super.motivoForaDeVigencia(hoje);
    }

    @Override
    protected void validarRegrasEspecificas(Obra obra) throws RegraNegocioException {
        if (nivel == NivelEnsino.GRADUACAO && obra.isMaterialDePesquisa()) {
            throw new ExemplarIndisponivelException("Alunos de graduação consultam "
                    + obra.getTipo().toLowerCase() + "s apenas no salão de leitura.");
        }
    }

    @Override
    public int getLimiteEmprestimos() {
        return nivel == NivelEnsino.GRADUACAO ? 3 : 6;
    }

    @Override
    protected int getPrazoEmprestimoDias() {
        return nivel == NivelEnsino.GRADUACAO ? 7 : 15;
    }

    @Override
    public boolean podeReceberPerfilAtendimento() {
        return bolsistaBiblioteca;
    }

    @Override
    public int getLimiteSolicitacoesAquisicao() {
        return nivel == NivelEnsino.GRADUACAO ? 2 : 4;
    }

    @Override
    public Optional<AreaConhecimento> getAreaInteresse() {
        return Optional.of(area);
    }

    @Override
    public String getTipoIdentificador() {
        return "Matrícula";
    }

    @Override
    public String getDescricaoTipo() {
        return "Aluno de " + nivel.getDescricao();
    }

    @Override
    public String getDetalhes() {
        return curso + " | conclusão prevista: "
                + dataPrevistaConclusao.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + (bolsistaBiblioteca ? " | bolsista da biblioteca" : "");
    }

    public String getCurso() {
        return curso;
    }

    public NivelEnsino getNivel() {
        return nivel;
    }

    public AreaConhecimento getArea() {
        return area;
    }

    public LocalDate getDataPrevistaConclusao() {
        return dataPrevistaConclusao;
    }

    public boolean isBolsistaBiblioteca() {
        return bolsistaBiblioteca;
    }
}

