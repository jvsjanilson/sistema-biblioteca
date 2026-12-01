package biblioteca.servico;

import biblioteca.excecao.BibliotecaException;
import biblioteca.excecao.EntidadeNaoEncontradaException;
import biblioteca.modelo.circulacao.Emprestimo;
import biblioteca.modelo.penalidade.Multa;
import biblioteca.modelo.penalidade.Penalidade;
import biblioteca.modelo.penalidade.StatusMulta;
import biblioteca.modelo.penalidade.Suspensao;
import biblioteca.modelo.usuario.Usuario;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class PenalidadeServico extends ServicoBase {

    public PenalidadeServico(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        super(dados, sessao, arquivo);
    }

    public List<Penalidade> minhasPenalidades() throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        LocalDate hoje = hoje();
        return dados.penalidades().stream().filter(p -> p.getLeitor().equals(leitor))
                .sorted(Comparator.comparing((Penalidade p) -> p.estaAtiva(hoje)).reversed()
                        .thenComparing(Penalidade::getDataRegistro, Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }

    public List<Emprestimo> meusAtrasos() throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        LocalDate hoje = hoje();
        return emprestimosAtivosDe(leitor).stream().filter(e -> e.estaAtrasado(hoje)).collect(Collectors.toList());
    }

    public Multa pagarMulta(int idMulta) throws BibliotecaException {
        Usuario leitor = exigirLeitor();
        Multa multa = buscarMulta(idMulta);
        if (!multa.getLeitor().equals(leitor)) {
            throw new EntidadeNaoEncontradaException("Multa", idMulta);
        }
        multa.pagar(hoje());
        salvarAposAlteracao();
        return multa;
    }

    public void abonarMulta(int idMulta, String justificativa) throws BibliotecaException {
        Usuario atendente = exigirAtendimento();
        Multa multa = buscarMulta(idMulta);
        multa.abonar(atendente, justificativa, hoje());
        salvarAposAlteracao();
    }

    public List<Multa> multasPendentes() throws BibliotecaException {
        exigirAtendimento();
        return dados.penalidades().stream()
                .filter(Multa.class::isInstance).map(Multa.class::cast)
                .filter(m -> m.getStatus() == StatusMulta.PENDENTE)
                .sorted(Comparator.comparing(Multa::getDataRegistro))
                .collect(Collectors.toList());
    }

    public List<Suspensao> suspensoesAtivas() throws BibliotecaException {
        exigirAtendimento();
        LocalDate hoje = hoje();
        return dados.penalidades().stream()
                .filter(Suspensao.class::isInstance).map(Suspensao.class::cast)
                .filter(s -> s.estaAtiva(hoje))
                .sorted(Comparator.comparing(Suspensao::getDataFim))
                .collect(Collectors.toList());
    }

    public List<Penalidade> historico() throws BibliotecaException {
        exigirAtendimento();
        return dados.penalidades().stream()
                .sorted(Comparator.comparing(Penalidade::getDataRegistro, Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }

    private Multa buscarMulta(int id) throws BibliotecaException {
        Penalidade penalidade = dados.penalidades().buscar(id);
        if (!(penalidade instanceof Multa)) {
            throw new EntidadeNaoEncontradaException("Multa", id);
        }
        return (Multa) penalidade;
    }
}
