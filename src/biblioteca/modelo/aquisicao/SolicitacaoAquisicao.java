package biblioteca.modelo.aquisicao;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import biblioteca.excecao.DuplicidadeException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.TransicaoInvalidaException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.Identificavel;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.util.Texto;
import biblioteca.util.Validacao;


public class SolicitacaoAquisicao implements Identificavel, Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final String titulo;
    private final String autor;
    private final AreaConhecimento area;
    private final String justificativa;
    private final Usuario solicitante;
    private final Set<Usuario> interessados;
    private final LocalDate dataSolicitacao;
    private StatusSolicitacao status;
    private Usuario avaliador;
    private String motivoRecusa;
    private Obra obraAdquirida;

    public SolicitacaoAquisicao(int id, String titulo, String autor, AreaConhecimento area,
                                String justificativa, Usuario solicitante, LocalDate dataSolicitacao)
            throws ValidacaoException {
        this.id = id;
        this.titulo = Validacao.exigirTexto(titulo, "Título");
        this.autor = Validacao.exigirTexto(autor, "Autor");
        this.area = Validacao.exigirInformado(area, "Área");
        this.justificativa = Validacao.exigirTexto(justificativa, "Justificativa");
        this.solicitante = solicitante;
        this.dataSolicitacao = dataSolicitacao;
        this.interessados = new LinkedHashSet<>();
        this.interessados.add(solicitante);
        this.status = StatusSolicitacao.PENDENTE;
    }

    public void registrarInteresse(Usuario leitor) throws RegraNegocioException {
        if (!status.isEmAberto()) {
            throw new RegraNegocioException("A solicitação " + id + " já foi encerrada (" + status + ").");
        }
        if (!interessados.add(leitor)) {
            throw new DuplicidadeException("Você já está registrado como interessado neste material.");
        }
    }

    public void aprovar(Usuario atendente) throws TransicaoInvalidaException {
        mudarPara(StatusSolicitacao.APROVADA);
        avaliador = atendente;
    }

    public void recusar(Usuario atendente, String motivo) throws ValidacaoException, TransicaoInvalidaException {
        String texto = Validacao.exigirTexto(motivo, "Motivo da recusa");
        mudarPara(StatusSolicitacao.RECUSADA);
        avaliador = atendente;
        motivoRecusa = texto;
    }

    public void registrarAquisicao(Obra obra) throws TransicaoInvalidaException {
        mudarPara(StatusSolicitacao.ADQUIRIDA);
        obraAdquirida = obra;
    }

    private void mudarPara(StatusSolicitacao destino) throws TransicaoInvalidaException {
        if (!status.podeMudarPara(destino)) {
            throw new TransicaoInvalidaException("a solicitação " + id, status, destino);
        }
        status = destino;
    }

    public boolean referenteA(String outroTitulo) {
        return Texto.mesmoTexto(titulo, outroTitulo);
    }

    public boolean isEmAberto() {
        return status.isEmAberto();
    }

    @Override
    public int getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getAutor() {
        return autor;
    }

    public AreaConhecimento getArea() {
        return area;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public Usuario getSolicitante() {
        return solicitante;
    }

    public Set<Usuario> getInteressados() {
        return Collections.unmodifiableSet(interessados);
    }

    public LocalDate getDataSolicitacao() {
        return dataSolicitacao;
    }

    public StatusSolicitacao getStatus() {
        return status;
    }

    public Usuario getAvaliador() {
        return avaliador;
    }

    public String getMotivoRecusa() {
        return motivoRecusa;
    }

    public Obra getObraAdquirida() {
        return obraAdquirida;
    }
}
