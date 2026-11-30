package biblioteca.modelo.usuario;

import java.util.Optional;

import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.util.Validacao;

public class VinculoDocente extends Vinculo {
    private static final long serialVersionUID = 1L;

    private String departamento;
    private AreaConhecimento area;

    public VinculoDocente(String siape, String departamento, AreaConhecimento area) throws ValidacaoException {
        super(Validacao.exigirDigitos(siape, 7, "SIAPE"));
        atualizarLotacao(departamento, area);
    }

    public void atualizarLotacao(String departamento, AreaConhecimento area) throws ValidacaoException {
        String departamentoValidado = Validacao.exigirTexto(departamento, "Departamento");
        AreaConhecimento areaValidada = Validacao.exigirInformado(area, "Área do departamento");
        this.departamento = departamentoValidado;
        this.area = areaValidada;
    }

    @Override
    public int getLimiteEmprestimos() {
        return 10;
    }

    @Override
    protected int getPrazoEmprestimoDias() {
        return 30;
    }

    @Override
    public boolean podeReceberPerfilAtendimento() {
        return false;
    }

    @Override
    public int getLimiteSolicitacoesAquisicao() {
        return 10;
    }

    @Override
    public Optional<AreaConhecimento> getAreaInteresse() {
        return Optional.of(area);
    }

    @Override
    public String getTipoIdentificador() {
        return "SIAPE";
    }

    @Override
    public String getDescricaoTipo() {
        return "Docente";
    }

    @Override
    public String getDetalhes() {
        return departamento;
    }

    public String getDepartamento() {
        return departamento;
    }

    public AreaConhecimento getArea() {
        return area;
    }
}
