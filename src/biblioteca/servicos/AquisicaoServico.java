package biblioteca.servico;

import biblioteca.excecao.BibliotecaException;
import biblioteca.excecao.LimiteExcedidoException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.aquisicao.SolicitacaoAquisicao;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;
import biblioteca.util.Texto;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;


public class AquisicaoServico extends ServicoBase {

    public AquisicaoServico(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        super(dados, sessao, arquivo);
    }

    public String solicitar(String titulo, String autor, AreaConhecimento area, String justificativa)
            throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        exigirVinculoVigente(leitor);

        Optional<Obra> noAcervo = dados.obras().stream()
                .filter(o -> o.isAtiva() && Texto.mesmoTexto(o.getTitulo(), titulo)).findFirst();
        if (noAcervo.isPresent()) {
            throw new RegraNegocioException("\"" + noAcervo.get().getTitulo() + "\" já faz parte do acervo (ID "
                    + noAcervo.get().getId() + "). Consulte o acervo ou entre na fila de reserva.");
        }

        Optional<SolicitacaoAquisicao> emAberto = dados.solicitacoes().stream()
                .filter(s -> s.isEmAberto() && s.referenteA(titulo)).findFirst();
        if (emAberto.isPresent()) {
            SolicitacaoAquisicao existente = emAberto.get();
            existente.registrarInteresse(leitor);
            salvarAposAlteracao();
            return "Já existia a solicitação #" + existente.getId() + " para este título (" + existente.getStatus()
                    + "). Você foi registrado(a) como interessado(a); agora são "
                    + existente.getInteressados().size() + " interessados.";
        }

        int limite = leitor.getVinculo().getLimiteSolicitacoesAquisicao();
        long minhasEmAberto = dados.solicitacoes().stream()
                .filter(s -> s.isEmAberto() && s.getSolicitante().equals(leitor)).count();
        if (minhasEmAberto >= limite) {
            throw new LimiteExcedidoException("Seu vínculo permite " + limite
                    + " solicitação(ões) de compra em aberto ao mesmo tempo.");
        }
        SolicitacaoAquisicao nova = new SolicitacaoAquisicao(dados.solicitacoes().gerarId(), titulo, autor, area,
                justificativa, leitor, hoje());
        dados.solicitacoes().adicionar(nova);
        salvarAposAlteracao();
        return "Solicitação #" + nova.getId() + " registrada. Acompanhe o andamento em \"Minhas solicitações\".";
    }

    public List<SolicitacaoAquisicao> minhasSolicitacoes() throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        return dados.solicitacoes().stream().filter(s -> s.getInteressados().contains(leitor))
                .sorted(Comparator.comparing(SolicitacaoAquisicao::getDataSolicitacao).reversed())
                .collect(Collectors.toList());
    }

    public List<SolicitacaoAquisicao> emAberto() throws BibliotecaException {
        exigirAtendimento();
        return dados.solicitacoes().stream().filter(SolicitacaoAquisicao::isEmAberto)
                .sorted(Comparator.comparing((SolicitacaoAquisicao s) -> s.getInteressados().size()).reversed()
                        .thenComparing(SolicitacaoAquisicao::getDataSolicitacao))
                .collect(Collectors.toList());
    }

    public List<SolicitacaoAquisicao> todas() throws BibliotecaException {
        exigirAtendimento();
        return dados.solicitacoes().stream()
                .sorted(Comparator.comparing(SolicitacaoAquisicao::getDataSolicitacao).reversed())
                .collect(Collectors.toList());
    }

    public void aprovar(int id) throws BibliotecaException {
        Usuario atendente = exigirAtendimento();
        dados.solicitacoes().buscar(id).aprovar(atendente);
        salvarAposAlteracao();
    }

    public void recusar(int id, String motivo) throws BibliotecaException {
        Usuario atendente = exigirAtendimento();
        dados.solicitacoes().buscar(id).recusar(atendente, motivo);
        salvarAposAlteracao();
    }

    public void registrarAquisicao(int idSolicitacao, int idObra) throws BibliotecaException {
        exigirAtendimento();
        Obra obra = dados.obras().buscar(idObra);
        dados.solicitacoes().buscar(idSolicitacao).registrarAquisicao(obra);
        salvarAposAlteracao();
    }
}
