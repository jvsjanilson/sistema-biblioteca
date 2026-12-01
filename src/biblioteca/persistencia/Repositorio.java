package biblioteca.persistencia;

import biblioteca.excecao.EntidadeNaoEncontradaException;
import biblioteca.modelo.Identificavel;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Coleção genérica de entidades com ID sequencial. Uma única implementação atende usuários,
 * obras, empréstimos, reservas etc., graças ao parâmetro de tipo T.
 */
public class Repositorio<T extends Identificavel & Serializable> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String nomeEntidade;
    private final List<T> itens;
    private int proximoId;

    public Repositorio(String nomeEntidade) {
        this.nomeEntidade = nomeEntidade;
        this.itens = new ArrayList<>();
        this.proximoId = 1;
    }

    public int gerarId() {
        return proximoId++;
    }

    public void adicionar(T item) {
        itens.add(item);
    }

    public T buscar(int id) throws EntidadeNaoEncontradaException {
        return buscarOpcional(id).orElseThrow(() -> new EntidadeNaoEncontradaException(nomeEntidade, id));
    }

    public Optional<T> buscarOpcional(int id) {
        return itens.stream().filter(item -> item.getId() == id).findFirst();
    }

    public List<T> listar() {
        return Collections.unmodifiableList(itens);
    }

    public List<T> filtrar(Predicate<T> criterio) {
        return itens.stream().filter(criterio).collect(Collectors.toList());
    }

    public Stream<T> stream() {
        return itens.stream();
    }
}
