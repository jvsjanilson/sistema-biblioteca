package biblioteca.modelo.usuario;

import biblioteca.excecao.RegraNegocioException;
import biblioteca.excecao.ValidacaoException;
import biblioteca.modelo.Identificavel;
import biblioteca.modelo.acervo.AreaConhecimento;
import biblioteca.modelo.acervo.Obra;
import biblioteca.util.Validacao;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class Usuario implements Identificavel, Serializable {
    private static final long serialVersionUID = 2L;

    private final int id;
    private String nome;
    private final String login;
    private String senha;
    private final List<Vinculo> vinculos;
    private final EnumSet<Perfil> perfis;
    private boolean ativo;

    public Usuario(int id, String nome, String login, String senha, Vinculo primeiroVinculo) throws ValidacaoException {
        String loginValidado = Validacao.exigirTexto(login, "Login").toLowerCase();
        if (!loginValidado.matches("[a-z0-9._]{3,20}")) {
            throw new ValidacaoException("O login deve ter de 3 a 20 caracteres: letras, números, ponto ou _.");
        }
        this.id = id;
        this.login = loginValidado;
        this.vinculos = new ArrayList<>();
        this.vinculos.add(Validacao.exigirInformado(primeiroVinculo, "Vínculo"));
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

    public void adicionarVinculo(Vinculo novo) throws RegraNegocioException, ValidacaoException {
        Validacao.exigirInformado(novo, "Vínculo");
        if (!ativo) {
            throw new RegraNegocioException("Conta desativada não pode receber vínculos.");
        }
        for (Vinculo existente : vinculos) {
            boolean mesmoTipo = existente.getTipo() == novo.getTipo()
                    || (existente.getTipo().isAluno() && novo.getTipo().isAluno());
            if (existente.isAtivo() && mesmoTipo) {
                throw new RegraNegocioException(nome + " já possui um vínculo ativo de "
                        + existente.getDescricaoTipo().toLowerCase() + " (" + existente.getTipoIdentificador() + " "
                        + existente.getIdentificador() + ").");
            }
        }
        vinculos.add(novo);
    }

    public void atualizarVinculo(Vinculo vinculo, String unidade, AreaConhecimento area, LocalDate fimVigencia,
            boolean atuaNaBiblioteca) throws RegraNegocioException, ValidacaoException {
        exigirProprio(vinculo);
        if (!atuaNaBiblioteca && vinculo.isAtuaNaBiblioteca() && perfis.contains(Perfil.BIBLIOTECARIO)
                && !outroVinculoAtuaNaBiblioteca(vinculo)) {
            throw new RegraNegocioException(vinculo.getTipo().isAluno()
                    ? "Revogue o perfil de atendimento antes de retirar a condição de bolsista."
                    : "Revogue o perfil de atendimento antes de mudar a lotação.");
        }
        vinculo.atualizar(unidade, area, fimVigencia, atuaNaBiblioteca);
    }

    public void encerrarVinculo(Vinculo vinculo) throws RegraNegocioException {
        exigirProprio(vinculo);
        if (!vinculo.isAtivo()) {
            throw new RegraNegocioException("Este vínculo já está encerrado.");
        }
        if (vinculos.stream().filter(Vinculo::isAtivo).count() == 1) {
            throw new RegraNegocioException("É o único vínculo ativo de " + nome
                    + ". Para encerrá-lo, desative a conta.");
        }
        if (vinculo.isAtuaNaBiblioteca() && perfis.contains(Perfil.BIBLIOTECARIO)
                && !outroVinculoAtuaNaBiblioteca(vinculo)) {
            throw new RegraNegocioException("Revogue o perfil de atendimento antes de encerrar este vínculo.");
        }
        vinculo.encerrar();
    }

    private void exigirProprio(Vinculo vinculo) throws RegraNegocioException {
        if (!vinculos.contains(vinculo)) {
            throw new RegraNegocioException("O vínculo informado não pertence a " + nome + ".");
        }
    }

    private boolean outroVinculoAtuaNaBiblioteca(Vinculo vinculo) {
        return vinculos.stream().anyMatch(v -> v != vinculo && v.isAtivo() && v.isAtuaNaBiblioteca());
    }

    public Optional<Vinculo> buscarVinculo(String identificador) {
        return vinculos.stream().filter(v -> v.getIdentificador().equals(identificador)).findFirst();
    }

    public boolean temVinculoVigente(LocalDate hoje) {
        return vinculos.stream().anyMatch(v -> v.estaVigente(hoje));
    }

    public boolean podeAtuarNoAtendimento(LocalDate hoje) {
        return vinculos.stream().anyMatch(v -> v.estaVigente(hoje) && v.isAtuaNaBiblioteca());
    }

    private List<Vinculo> vinculosPorVantagem(LocalDate hoje) {
        List<Vinculo> ordenados = new ArrayList<>(vinculos);
        ordenados.sort(Comparator.comparing((Vinculo v) -> !v.estaVigente(hoje))
                .thenComparing(Vinculo::getLimiteEmprestimos, Comparator.reverseOrder())
                .thenComparing(Vinculo::getPrazoEmprestimoDias, Comparator.reverseOrder()));
        return ordenados;
    }

    public Vinculo escolherVinculoParaEmprestimo(Obra obra, long emprestimosAtivos, LocalDate hoje)
            throws RegraNegocioException {
        RegraNegocioException primeiroMotivo = null;
        for (Vinculo vinculo : vinculosPorVantagem(hoje)) {
            try {
                vinculo.validarEmprestimo(obra, emprestimosAtivos, hoje);
                return vinculo;
            } catch (RegraNegocioException motivo) {
                if (primeiroMotivo == null) {
                    primeiroMotivo = motivo;
                }
            }
        }
        throw primeiroMotivo;
    }

    public LocalDate calcularDataDevolucao(Obra obra, LocalDate hoje) {
        List<Vinculo> ordenados = vinculosPorVantagem(hoje);
        Vinculo escolhido = ordenados.stream().filter(v -> v.estaVigente(hoje) && v.permiteLevar(obra))
                .findFirst().orElse(ordenados.get(0));
        return escolhido.calcularDataDevolucao(obra, hoje);
    }

    public boolean permiteLevar(Obra obra, LocalDate hoje) {
        return vinculos.stream().anyMatch(v -> v.estaVigente(hoje) && v.permiteLevar(obra));
    }

    public int getLimiteSolicitacoesAquisicao(LocalDate hoje) {
        return vinculos.stream().filter(v -> v.estaVigente(hoje))
                .mapToInt(Vinculo::getLimiteSolicitacoesAquisicao).max().orElse(0);
    }

    public Set<AreaConhecimento> getAreasDeInteresse(LocalDate hoje) {
        Set<AreaConhecimento> areas = EnumSet.noneOf(AreaConhecimento.class);
        vinculos.stream().filter(v -> v.estaVigente(hoje))
                .forEach(v -> v.getAreaInteresse().ifPresent(areas::add));
        return areas;
    }

    public String descreverVinculos() {
        String ativos = vinculos.stream().filter(Vinculo::isAtivo).map(Vinculo::toString)
                .collect(Collectors.joining(" + "));
        return ativos.isEmpty() ? "sem vínculo ativo" : ativos;
    }

    public void concederAtendimento() throws RegraNegocioException {
        if (!ativo) {
            throw new RegraNegocioException("Conta desativada não pode receber perfis.");
        }
        if (perfis.contains(Perfil.BIBLIOTECARIO)) {
            throw new RegraNegocioException(nome + " já possui o perfil de atendimento.");
        }
        boolean permite = vinculos.stream().anyMatch(v -> v.isAtivo() && v.podeReceberPerfilAtendimento());
        if (!permite) {
            String tipos = vinculos.stream().filter(Vinculo::isAtivo).map(Vinculo::getDescricaoTipo)
                    .collect(Collectors.joining(" e "));
            throw new RegraNegocioException("O vínculo de " + tipos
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

    public List<Vinculo> getVinculos() {
        return Collections.unmodifiableList(vinculos);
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
