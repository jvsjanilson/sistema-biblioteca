package biblioteca.servico;

import biblioteca.excecao.BibliotecaException;
import biblioteca.excecao.DuplicidadeException;
import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Exemplar;
import biblioteca.modelo.acervo.Livro;
import biblioteca.modelo.acervo.Obra;
import biblioteca.modelo.acervo.Periodico;
import biblioteca.modelo.aquisicao.SolicitacaoAquisicao;
import biblioteca.modelo.aquisicao.StatusSolicitacao;
import biblioteca.persistencia.ArquivoDados;
import biblioteca.persistencia.BaseDados;
import biblioteca.util.Texto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AcervoServico extends ServicoBase {

    private static final int MAXIMO_EXEMPLARES_POR_OPERACAO = 20;

    public AcervoServico(BaseDados dados, Sessao sessao, ArquivoDados arquivo) {
        super(dados, sessao, arquivo);
    }

    public List<Obra> pesquisar(String titulo, String autor, AreaConhecimento area) {
        return dados.obras().stream()
                .filter(Obra::isAtiva)
                .filter(o -> Texto.contem(o.getTitulo(), titulo))
                .filter(o -> Texto.contem(o.getAutor(), autor))
                .filter(o -> area == null || o.getArea() == area)
                .sorted(Comparator.comparing((Obra o) -> Texto.normalizar(o.getTitulo())).thenComparing(Obra::getAno))
                .collect(Collectors.toList());
    }

    public Obra buscarObra(int id) throws BibliotecaException {
        return dados.obras().buscar(id);
    }

    public int tamanhoDaFila(Obra obra) {
        return filaDe(obra).size();
    }

    public String cadastrarLivro(String titulo, String autor, int ano, AreaConhecimento area, BigDecimal valor,
                                 String editora, boolean referencia, int exemplares) throws BibliotecaException {
        exigirAtendimento();
        Livro livro = new Livro(dados.obras().gerarId(), titulo, autor, ano, area, valor, editora, referencia);
        return registrarObra(livro, exemplares);
    }

    public String cadastrarPeriodico(String titulo, String instituicao, int ano, AreaConhecimento area,
                                     BigDecimal valor, int volume, int numero, int exemplares)
            throws BibliotecaException {
        exigirAtendimento();
        Periodico periodico = new Periodico(dados.obras().gerarId(), titulo, instituicao, ano, area, valor,
                volume, numero);
        return registrarObra(periodico, exemplares);
    }

    private String registrarObra(Obra nova, int exemplares) throws BibliotecaException {
        validarQuantidade(exemplares);
        for (Obra existente : dados.obras().filtrar(Obra::isAtiva)) {
            if (existente.getTipo().equals(nova.getTipo())
                    && Texto.mesmoTexto(existente.getTitulo(), nova.getTitulo())
                    && Texto.mesmoTexto(existente.getAutor(), nova.getAutor())
                    && existente.getAno() == nova.getAno()
                    && existente.getDetalhes().equals(nova.getDetalhes())) {
                throw new DuplicidadeException("Esta obra já está cadastrada (ID " + existente.getId()
                        + "). Use \"Adicionar exemplares\".");
            }
        }
        List<String> tombos = new ArrayList<>();
        for (int i = 0; i < exemplares; i++) {
            tombos.add(nova.adicionarExemplar(dados.gerarTombo()).getTombo());
        }
        dados.obras().adicionar(nova);

        StringBuilder resumo = new StringBuilder("Obra cadastrada com ID " + nova.getId()
                + ". Tombos: " + String.join(", ", tombos) + ".");
        for (SolicitacaoAquisicao solicitacao : dados.solicitacoes().listar()) {
            if (solicitacao.getStatus() == StatusSolicitacao.APROVADA && solicitacao.referenteA(nova.getTitulo())) {
                solicitacao.registrarAquisicao(nova);
                resumo.append(System.lineSeparator()).append("Solicitação de compra #").append(solicitacao.getId())
                        .append(" marcada como adquirida (").append(solicitacao.getInteressados().size())
                        .append(" interessado(s) poderão ver na área do leitor).");
            }
        }
        salvarAposAlteracao();
        return resumo.toString();
    }

    public String adicionarExemplares(int idObra, int quantidade) throws BibliotecaException {
        exigirAtendimento();
        validarQuantidade(quantidade);
        Obra obra = dados.obras().buscar(idObra);
        StringBuilder resumo = new StringBuilder();
        for (int i = 0; i < quantidade; i++) {
            Exemplar exemplar = obra.adicionarExemplar(dados.gerarTombo());
            resumo.append("Novo tombo ").append(exemplar.getTombo()).append(": ")
                    .append(destinarExemplar(exemplar)).append(System.lineSeparator());
        }
        salvarAposAlteracao();
        return resumo.toString().trim();
    }

    private void validarQuantidade(int quantidade) throws ValidacaoException {
        if (quantidade < 1 || quantidade > MAXIMO_EXEMPLARES_POR_OPERACAO) {
            throw new ValidacaoException("Informe de 1 a " + MAXIMO_EXEMPLARES_POR_OPERACAO + " exemplares.");
        }
    }

    public void atualizarLivro(int id, String titulo, String autor, int ano, AreaConhecimento area,
                               BigDecimal valor, String editora) throws BibliotecaException {
        exigirAtendimento();
        Obra obra = dados.obras().buscar(id);
        if (!(obra instanceof Livro)) {
            throw new RegraNegocioException("A obra " + id + " não é um livro.");
        }
        obra.atualizarDados(titulo, autor, ano, area, valor);
        ((Livro) obra).alterarEditora(editora);
        salvarAposAlteracao();
    }

    public void atualizarPeriodico(int id, String titulo, String instituicao, int ano, AreaConhecimento area,
                                   BigDecimal valor, int volume, int numero) throws BibliotecaException {
        exigirAtendimento();
        Obra obra = dados.obras().buscar(id);
        if (!(obra instanceof Periodico)) {
            throw new RegraNegocioException("A obra " + id + " não é um periódico.");
        }
        obra.atualizarDados(titulo, instituicao, ano, area, valor);
        ((Periodico) obra).alterarFasciculo(volume, numero);
        salvarAposAlteracao();
    }

    public Exemplar buscarExemplar(String tombo) throws BibliotecaException {
        exigirAtendimento();
        return dados.buscarExemplar(tombo);
    }

    public void enviarParaManutencao(String tombo) throws BibliotecaException {
        exigirAtendimento();
        dados.buscarExemplar(tombo).enviarParaManutencao();
        salvarAposAlteracao();
    }

    public String retornarDaManutencao(String tombo) throws BibliotecaException {
        exigirAtendimento();
        Exemplar exemplar = dados.buscarExemplar(tombo);
        exemplar.disponibilizar();
        String destino = destinarExemplar(exemplar);
        salvarAposAlteracao();
        return destino;
    }

    public void baixarExemplar(String tombo) throws BibliotecaException {
        exigirAtendimento();
        dados.buscarExemplar(tombo).baixar();
        salvarAposAlteracao();
    }

    public void desativarObra(int id) throws BibliotecaException {
        exigirAtendimento();
        Obra obra = dados.obras().buscar(id);
        int fila = filaDe(obra).size();
        if (fila > 0) {
            throw new RegraNegocioException("Há " + fila + " leitor(es) na fila de reserva desta obra. "
                    + "Cancele as reservas antes de desativá-la.");
        }
        obra.desativar();
        salvarAposAlteracao();
    }
}
