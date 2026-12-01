package biblioteca.servico;

import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;

public class Servicos {

    private final Sessao sessao = new Sessao();
    private final AutenticacaoServico autenticacao;
    private final UsuarioServico usuarios;
    private final AcervoServico acervo;
    private final CirculacaoServico circulacao;
    private final PenalidadeServico penalidades;
    private final SalaServico salas;
    private final AquisicaoServico aquisicoes;
    private final RelatorioServico relatorios;

    public Servicos(BaseDados dados, ArquivoDados arquivo) {
        autenticacao = new AutenticacaoServico(dados, sessao, arquivo);
        usuarios = new UsuarioServico(dados, sessao, arquivo);
        acervo = new AcervoServico(dados, sessao, arquivo);
        circulacao = new CirculacaoServico(dados, sessao, arquivo);
        penalidades = new PenalidadeServico(dados, sessao, arquivo);
        salas = new SalaServico(dados, sessao, arquivo);
        aquisicoes = new AquisicaoServico(dados, sessao, arquivo);
        relatorios = new RelatorioServico(dados, sessao, arquivo);
    }

    public Sessao sessao() {
        return sessao;
    }

    public AutenticacaoServico autenticacao() {
        return autenticacao;
    }

    public UsuarioServico usuarios() {
        return usuarios;
    }

    public AcervoServico acervo() {
        return acervo;
    }

    public CirculacaoServico circulacao() {
        return circulacao;
    }

    public PenalidadeServico penalidades() {
        return penalidades;
    }

    public SalaServico salas() {
        return salas;
    }

    public AquisicaoServico aquisicoes() {
        return aquisicoes;
    }

    public RelatorioServico relatorios() {
        return relatorios;
    }
}
