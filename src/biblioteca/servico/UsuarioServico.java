package biblioteca.servico;

import biblioteca.excecao.BibliotecaException;
import biblioteca.excecao.DuplicidadeException;
import biblioteca.excecao.EntidadeNaoEncontradaException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.penalidade.Multa;
import biblioteca.modelo.sala.StatusAgendamento;
import biblioteca.modelo.usuario.TipoVinculo;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.modelo.usuario.Vinculo;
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

    public Usuario cadastrar(String nome, String login, String senha, TipoVinculo tipo, String identificador,
            String unidade, AreaConhecimento area, LocalDate fimVigencia, boolean atuaNaBiblioteca)
            throws BibliotecaException {
        exigirAtendimento();
        return registrar(nome, login, senha,
                new Vinculo(tipo, identificador, unidade, area, fimVigencia, atuaNaBiblioteca));
    }

    private Usuario registrar(String nome, String login, String senha, Vinculo vinculo) throws BibliotecaException {
        if (dados.usuarios().stream().anyMatch(u -> u.getLogin().equalsIgnoreCase(login.trim()))) {
            throw new DuplicidadeException("O login \"" + login.trim() + "\" já está em uso.");
        }
        validarNovoVinculo(vinculo, "o cadastro não foi feito");
        Usuario usuario = new Usuario(dados.usuarios().gerarId(), nome, login, senha, vinculo);
        dados.usuarios().adicionar(usuario);
        salvarAposAlteracao();
        return usuario;
    }

    private void validarNovoVinculo(Vinculo vinculo, String consequencia) throws BibliotecaException {
        for (Usuario existente : dados.usuarios().listar()) {
            for (Vinculo outro : existente.getVinculos()) {
                if (outro.getTipoIdentificador().equals(vinculo.getTipoIdentificador())
                        && outro.getIdentificador().equals(vinculo.getIdentificador())) {
                    throw new DuplicidadeException(vinculo.getTipoIdentificador() + " " + vinculo.getIdentificador()
                            + " já pertence a " + existente.getNome() + ".");
                }
            }
        }
        if (!vinculo.estaVigente(hoje())) {
            throw new RegraNegocioException("O vínculo informado já não está vigente; " + consequencia + ".");
        }
    }

    public Vinculo adicionarVinculo(int id, TipoVinculo tipo, String identificador, String unidade,
            AreaConhecimento area, LocalDate fimVigencia, boolean atuaNaBiblioteca)
            throws BibliotecaException {
        exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        Vinculo vinculo = new Vinculo(tipo, identificador, unidade, area, fimVigencia, atuaNaBiblioteca);
        validarNovoVinculo(vinculo, "o vínculo não foi adicionado");
        usuario.adicionarVinculo(vinculo);
        salvarAposAlteracao();
        return vinculo;
    }

    public void encerrarVinculo(int id, String identificador) throws BibliotecaException {
        exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        usuario.encerrarVinculo(vinculoDe(usuario, identificador));
        salvarAposAlteracao();
    }

    private Vinculo vinculoDe(Usuario usuario, String identificador) throws EntidadeNaoEncontradaException {
        return usuario.buscarVinculo(identificador)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Vínculo", identificador));
    }

    public List<Usuario> buscar(String termo) throws BibliotecaException {
        exigirAtendimento();
        return dados.usuarios().stream()
                .filter(u -> Texto.contem(u.getNome(), termo) || Texto.contem(u.getLogin(), termo)
                        || u.getVinculos().stream().anyMatch(v -> Texto.contem(v.getIdentificador(), termo)))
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

    public void atualizarVinculo(int id, String identificador, String unidade, AreaConhecimento area,
            LocalDate fimVigencia, boolean atuaNaBiblioteca) throws BibliotecaException {
        exigirAtendimento();
        Usuario usuario = dados.usuarios().buscar(id);
        usuario.atualizarVinculo(vinculoDe(usuario, identificador), unidade, area, fimVigencia, atuaNaBiblioteca);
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
                        && a.getInicioPrevisto().isAfter(agora()))
                .count();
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
