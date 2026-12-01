package biblioteca.persistencia;

import biblioteca.excecao.EntidadeNaoEncontradaException;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.aquisicao.SolicitacaoAquisicao;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.circulacao.Reserva;
import biblioteca.modelo.penalidade.Penalidade;
import biblioteca.modelo.sala.AgendamentoSala;
import biblioteca.modelo.sala.Sala;
import biblioteca.modelo.usuario.Usuario;

import java.io.Serializable;

public class BaseDados implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Repositorio<Usuario> usuarios = new Repositorio<>("Usuário");
    private final Repositorio<Obra> obras = new Repositorio<>("Obra");
    private final Repositorio<Emprestimo> emprestimos = new Repositorio<>("Empréstimo");
    private final Repositorio<Reserva> reservas = new Repositorio<>("Reserva");
    private final Repositorio<Penalidade> penalidades = new Repositorio<>("Penalidade");
    private final Repositorio<Sala> salas = new Repositorio<>("Sala");
    private final Repositorio<AgendamentoSala> agendamentos = new Repositorio<>("Agendamento");
    private final Repositorio<SolicitacaoAquisicao> solicitacoes = new Repositorio<>("Solicitação");
    private int proximoTombo = 1;

    public String gerarTombo() {
        return String.format("T%05d", proximoTombo++);
    }

    public Exemplar buscarExemplar(String tombo) throws EntidadeNaoEncontradaException {
        return obras.stream()
                .flatMap(obra -> obra.getExemplares().stream())
                .filter(exemplar -> exemplar.getTombo().equalsIgnoreCase(tombo.trim()))
                .findFirst()
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Exemplar", tombo));
    }

    public Repositorio<Usuario> usuarios() {
        return usuarios;
    }

    public Repositorio<Obra> obras() {
        return obras;
    }

    public Repositorio<Emprestimo> emprestimos() {
        return emprestimos;
    }

    public Repositorio<Reserva> reservas() {
        return reservas;
    }

    public Repositorio<Penalidade> penalidades() {
        return penalidades;
    }

    public Repositorio<Sala> salas() {
        return salas;
    }

    public Repositorio<AgendamentoSala> agendamentos() {
        return agendamentos;
    }

    public Repositorio<SolicitacaoAquisicao> solicitacoes() {
        return solicitacoes;
    }
}
