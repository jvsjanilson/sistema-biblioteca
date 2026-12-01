package biblioteca.servico;

import biblioteca.excecao.BibliotecaException;
import biblioteca.excecao.DuplicidadeException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.penalidade.Multa;
import biblioteca.modelo.sala.StatusAgendamento;
import biblioteca.modelo.usuario.NivelEnsino;
import biblioteca.modelo.usuario.Perfil;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.modelo.usuario.Vinculo;
import biblioteca.modelo.usuario.VinculoAluno;
import biblioteca.modelo.usuario.VinculoDocente;
import biblioteca.modelo.usuario.VinculoServidor;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;
import biblioteca.util.Texto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class UsuarioServico extends ServicoBase {

    public UsuarioServico(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        super(dados, sessao, arquivo);
    }

    public Usuario cadastrarAluno(String nome, String login, String senha, String matricula, String curso,
                                  NivelEnsino nivel, AreaConhecimento area, LocalDate conclusao, boolean bolsista)
            throws BibliotecaException {
        exigirAtendimento();
        return registrar(nome, login, senha, new VinculoAluno(matricula, curso, nivel, area, conclusao, bolsista));
    }

    public Usuario cadastrarDocente(String nome, String login, String senha, String siape, String departamento,
                                    AreaConhecimento area) throws BibliotecaException {
        exigirAtendimento();
        return registrar(nome, login, senha, new VinculoDocente(siape, departamento, area));
    }

    public Usuario cadastrarServidor(String nome, String login, String senha, String siape, String setor,
                                     boolean lotadoNaBiblioteca) throws BibliotecaException {
        exigirAtendimento();
        return registrar(nome, login, senha, new VinculoServidor(siape, setor, lotadoNaBiblioteca));
    }

    private Usuario registrar(String nome, String login, String senha, Vinculo vinculo) throws BibliotecaException {
        if (dados.usuarios().stream().anyMatch(u -> u.getLogin().equalsIgnoreCase(login.trim()))) {
            throw new DuplicidadeException("O login \"" + login.trim() + "\" já está em uso.");
        }
        for (Usuario existente : dados.usuarios().listar()) {
            Vinculo outro = existente.getVinculo();
            if (outro.getTipoIdentificador().equals(vinculo.getTipoIdentificador())
                    && outro.getIdentificador().equals(vinculo.getIdentificador())) {
                throw new DuplicidadeException(vinculo.getTipoIdentificador() + " " + vinculo.getIdentificador()
                        + " já pertence a " + existente.getNome() + ".");
            }
        }
        if (!vinculo.estaVigente(hoje())) {
            throw new RegraNegocioException("O vínculo informado já não está vigente; o cadastro não foi feito.");
        }
        Usuario usuario = new Usuario(dados.usuarios().gerarId(), nome, login, senha, vinculo);
        dados.usuarios().adicionar(usuario);
        salvarAposAlteracao();
        return usuario;
    }

    
    public List<Usuario> buscar(String termo) throws BibliotecaException {
        exigirAtendimento();
        return dados.usuarios().stream()
                .filter(u -> Texto.contem(u.getNome(), termo) || Texto.contem(u.getLogin(), termo)
                        || Texto.contem(u.getVinculo().getIdentificador(), termo))
                .sorted(Comparator.comparing(u -> Texto.normalizar(u.getNome())))
                .collect(Collectors.toList());
    }

    public Usuario buscarPorId(int id) throws BibliotecaException {
        exigirAtendimento();
        return dados.usuarios().buscar(id);
    }

   
    public void atualizarDados(int id, String nome, String novaSenha) throws BibliotecaException {
        exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        usuario.alterarNome(nome);
        if (!Texto.vazio(novaSenha)) {
            usuario.alterarSenha(novaSenha);
        }
        salvarAposAlteracao();
    }

    public void atualizarAluno(int id, String curso, AreaConhecimento area, LocalDate conclusao, boolean bolsista)
            throws BibliotecaException {
        exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        if (!(usuario.getVinculo() instanceof VinculoAluno)) {
            throw new RegraNegocioException(usuario.getNome() + " não possui vínculo de aluno.");
        }
        VinculoAluno aluno = (VinculoAluno) usuario.getVinculo();
        if (!bolsista && usuario.possuiPerfil(Perfil.BIBLIOTECARIO)) {
            throw new RegraNegocioException("Revogue o perfil de atendimento antes de retirar a condição de bolsista.");
        }
        aluno.atualizarCurso(curso, area, conclusao);
        aluno.definirBolsista(bolsista);
        salvarAposAlteracao();
    }

    public void atualizarDocente(int id, String departamento, AreaConhecimento area) throws BibliotecaException {
        exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        if (!(usuario.getVinculo() instanceof VinculoDocente)) {
            throw new RegraNegocioException(usuario.getNome() + " não possui vínculo de docente.");
        }
        ((VinculoDocente) usuario.getVinculo()).atualizarLotacao(departamento, area);
        salvarAposAlteracao();
    }

    public void atualizarServidor(int id, String setor, boolean lotadoNaBiblioteca) throws BibliotecaException {
        exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        if (!(usuario.getVinculo() instanceof VinculoServidor)) {
            throw new RegraNegocioException(usuario.getNome() + " não possui vínculo de servidor técnico.");
        }
        if (!lotadoNaBiblioteca && usuario.possuiPerfil(Perfil.BIBLIOTECARIO)) {
            throw new RegraNegocioException("Revogue o perfil de atendimento antes de mudar a lotação.");
        }
        ((VinculoServidor) usuario.getVinculo()).atualizarLotacao(setor, lotadoNaBiblioteca);
        salvarAposAlteracao();
    }


    public void concederAtendimento(int id) throws BibliotecaException {
        exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        exigirVinculoVigente(usuario);
        usuario.concederAtendimento();
        salvarAposAlteracao();
    }

    public void revogarAtendimento(int id) throws BibliotecaException {
        Usuario atendente = exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        if (usuario.equals(atendente)) {
            throw new RegraNegocioException("Ninguém revoga o próprio perfil de atendimento: peça a outro atendente.");
        }
        usuario.revogarAtendimento();
        salvarAposAlteracao();
    }

    
    public void desativar(int id) throws BibliotecaException {
        Usuario atendente = exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        if (usuario.equals(atendente)) {
            throw new RegraNegocioException("Você não pode desativar a própria conta.");
        }
        List<String> pendencias = pendenciasImpeditivas(usuario);
        if (!pendencias.isEmpty()) {
            throw new RegraNegocioException("Não é possível desativar " + usuario.getNome() + ": "
                    + String.join("; ", pendencias) + ".");
        }
        usuario.desativar();
        salvarAposAlteracao();
    }

    private List<String> pendenciasImpeditivas(Usuario usuario) {
        List<String> pendencias = new ArrayList<>();
        long emprestimos = emprestimosAtivosDe(usuario).size();
        long multas = dados.penalidades().stream()
                .filter(p -> p instanceof Multa && p.getLeitor().equals(usuario) && p.estaAtiva(hoje())).count();
        long reservas = dados.reservas().stream()
                .filter(r -> r.getLeitor().equals(usuario) && r.isPendente()).count();
        long agendamentos = dados.agendamentos().stream()
                .filter(a -> a.getResponsavel().equals(usuario) && a.getStatus() == StatusAgendamento.AGENDADO
                        && a.getInicioPrevisto().isAfter(agora())).count();
        if (emprestimos > 0) {
            pendencias.add(emprestimos + " empréstimo(s) ativo(s)");
        }
        if (multas > 0) {
            pendencias.add(multas + " multa(s) pendente(s)");
        }
        if (reservas > 0) {
            pendencias.add(reservas + " reserva(s) pendente(s)");
        }
        if (agendamentos > 0) {
            pendencias.add(agendamentos + " agendamento(s) de sala futuro(s)");
        }
        return pendencias;
    }
}
