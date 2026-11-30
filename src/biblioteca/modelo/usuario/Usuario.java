package biblioteca.modelo.usuario;

import java.io.Serializable;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.Identificavel;
import biblioteca.util.Validacao;

public class Usuario implements Identificavel, Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private String nome;
    private final String login;
    private String senha;
    private final Vinculo vinculo;
    private final EnumSet<Perfil> perfis;
    private boolean ativo;

    public Usuario(int id, String nome, String login, String senha, Vinculo vinculo) throws ValidacaoException {
        String loginValidado = Validacao.exigirTexto(login, "Login").toLowerCase();
        if (!loginValidado.matches("[a-z0-9._]{3,20}")) {
            throw new ValidacaoException("O login deve ter de 3 a 20 caracteres: letras, números, ponto ou _.");
        }
        this.id = id;
        this.login = loginValidado;
        this.vinculo = Validacao.exigirInformado(vinculo, "Vínculo");
        alterarNome(nome);
        alterarSenha(senha);
        this.perfis = EnumSet.of(Perfil.LEITOR);
        this.ativo = true;
    }

    public boolean autenticar(String senhaInformada) {
        return senha.equals(senhaInformada);
    }

    public final void alterarNome(String nome) throws ValidacaoException {
        this.nome = Validacao.exigirTexto(nome, "Nome");
    }

    public final void alterarSenha(String novaSenha) throws ValidacaoException {
        String senhaValidada = Validacao.exigirTexto(novaSenha, "Senha");
        if (senhaValidada.length() < 6) {
            throw new ValidacaoException("A senha deve ter pelo menos 6 caracteres.");
        }
        this.senha = senhaValidada;
    }

    /** Concede o perfil de atendimento, se o vínculo permitir (bolsista ou servidor lotado). */
    public void concederAtendimento() throws RegraNegocioException {
        if (!ativo) {
            throw new RegraNegocioException("Conta desativada não pode receber perfis.");
        }
        if (perfis.contains(Perfil.BIBLIOTECARIO)) {
            throw new RegraNegocioException(nome + " já possui o perfil de atendimento.");
        }
        if (!vinculo.podeReceberPerfilAtendimento()) {
            throw new RegraNegocioException("O vínculo de " + vinculo.getDescricaoTipo()
                    + " não permite atendimento. Apenas bolsistas da biblioteca e servidores lotados nela.");
        }
        perfis.add(Perfil.BIBLIOTECARIO);
    }

    public void revogarAtendimento() throws RegraNegocioException {
        if (!perfis.remove(Perfil.BIBLIOTECARIO)) {
            throw new RegraNegocioException(nome + " não possui o perfil de atendimento.");
        }
    }

    public void desativar() throws RegraNegocioException {
        if (!ativo) {
            throw new RegraNegocioException("A conta já está desativada.");
        }
        ativo = false;
        perfis.remove(Perfil.BIBLIOTECARIO);
    }

    public boolean possuiPerfil(Perfil perfil) {
        return perfis.contains(perfil);
    }

    public Set<Perfil> getPerfis() {
        return Collections.unmodifiableSet(perfis);
    }

    @Override
    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getLogin() {
        return login;
    }

    public Vinculo getVinculo() {
        return vinculo;
    }

    public boolean isAtivo() {
        return ativo;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Usuario)) {
            return false;
        }
        return id == ((Usuario) outro).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return nome;
    }
}
