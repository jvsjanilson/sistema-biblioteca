package biblioteca.servico;

import biblioteca.excecao.AcessoNegadoException;
import biblioteca.modelo.usuario.Perfil;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;

public class AutenticacaoServico extends ServicoBase {

    public AutenticacaoServico(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        super(dados, sessao, arquivo);
    }

    public Usuario autenticar(String login, String senha) throws AcessoNegadoException {
        Usuario usuario = dados.usuarios().stream()
                .filter(u -> u.getLogin().equalsIgnoreCase(login == null ? "" : login.trim()))
                .findFirst()
                .orElse(null);
        if (usuario == null || senha == null || !usuario.autenticar(senha)) {
            throw new AcessoNegadoException("Login ou senha inválidos.");
        }
        if (!usuario.isAtivo()) {
            throw new AcessoNegadoException("Conta desativada. Procure o atendimento da biblioteca.");
        }
        return usuario;
    }

    public void iniciarSessao(Usuario usuario, Perfil perfil) throws AcessoNegadoException {
        if (!usuario.possuiPerfil(perfil)) {
            throw new AcessoNegadoException(usuario.getNome() + " não possui o perfil " + perfil.getDescricao() + ".");
        }
        if (perfil == Perfil.BIBLIOTECARIO && !usuario.podeAtuarNoAtendimento(hoje())) {
            throw new AcessoNegadoException(
                    "O perfil de atendimento exige um vínculo vigente de bolsista da biblioteca ou de servidor lotado nela.");
        }
        sessao.iniciar(usuario, perfil);
    }

    public void encerrarSessao() {
        sessao.encerrar();
    }
}
