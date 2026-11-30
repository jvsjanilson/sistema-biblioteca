package biblioteca.modelo.usuario;

import biblioteca.excecao.ExemplarIndisponivelException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.acervo.Obra;
import biblioteca.util.Validacao;

public class VinculoServidor extends Vinculo {
    private static final long serialVersionUID = 1L;

    private String setor;
    private boolean lotadoNaBiblioteca;

    public VinculoServidor(String siape, String setor, boolean lotadoNaBiblioteca) throws ValidacaoException {
        super(Validacao.exigirDigitos(siape, 7, "SIAPE"));
        atualizarLotacao(setor, lotadoNaBiblioteca);
    }

    public void atualizarLotacao(String setor, boolean lotadoNaBiblioteca) throws ValidacaoException {
        this.setor = Validacao.exigirTexto(setor, "Setor");
        this.lotadoNaBiblioteca = lotadoNaBiblioteca;
    }

    @Override
    protected void validarRegrasEspecificas(Obra obra) throws RegraNegocioException {
        if (!lotadoNaBiblioteca && obra.isMaterialDePesquisa()) {
            throw new ExemplarIndisponivelException("Servidores técnicos consultam "
                    + obra.getTipo().toLowerCase() + "s apenas no salão de leitura.");
        }
    }

    @Override
    public int getLimiteEmprestimos() {
        return 4;
    }

    @Override
    protected int getPrazoEmprestimoDias() {
        return 14;
    }

    @Override
    public boolean podeReceberPerfilAtendimento() {
        return lotadoNaBiblioteca;
    }

    @Override
    public int getLimiteSolicitacoesAquisicao() {
        return 3;
    }

    @Override
    public String getTipoIdentificador() {
        return "SIAPE";
    }

    @Override
    public String getDescricaoTipo() {
        return "Servidor técnico";
    }

    @Override
    public String getDetalhes() {
        return setor + (lotadoNaBiblioteca ? " (lotado na biblioteca)" : "");
    }

    public String getSetor() {
        return setor;
    }

    public boolean isLotadoNaBiblioteca() {
        return lotadoNaBiblioteca;
    }
}

