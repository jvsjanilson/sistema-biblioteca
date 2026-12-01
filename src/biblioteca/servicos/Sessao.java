package biblioteca.servico;

import biblioteca.modelo.usuario.Perfil;
import biblioteca.modelo.usuario.Usuario;

public class Sessao {

    private Usuario usuario;
    private Perfil perfil;

    void iniciar(Usuario usuario, Perfil perfil) {
        this.usuario = usuario;
        this.perfil = perfil;
    }

    void encerrar() {
        usuario = null;
        perfil = null;
    }

    public boolean isAtiva() {
        return usuario != null;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Perfil getPerfil() {
        return perfil;
    }
}
