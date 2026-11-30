package colecao;

import java.util.Comparator;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Lista simplesmente encadeada generica, reaproveitada dos trabalhos anteriores do grupo.
 *
 * Pode funcionar de dois modos, escolhidos no construtor:
 * - nao ordenada: insere sempre no inicio, em O(1). E o modo usado pelo grafo
 *   (lista de vertices e listas de adjacencia), pois a ordem nao importa;
 * - ordenada: insere na posicao definida pelo comparador, em O(n).
 *
 * O comparador tambem define quando dois valores sao "iguais" nas buscas e remocoes.
 * O contador total permite consultar o tamanho em O(1), sem percorrer a lista.
 * A interface Iterable permite usar a lista em lacos for sem expor os nos.
 *
 * @param <T> tipo dos valores armazenados
 */
public class ListaEncadeada<T> implements IColecao<T>, Iterable<T> {
    private No<T> primeiro;   // primeiro no da lista (null quando vazia)
    private int total;        // quantidade de nos, atualizada em cada insercao e remocao
    private final Comparator<T> comparador;
    private final boolean ordenada;

    /**
     * Cria uma lista vazia.
     * @param comparador criterio de igualdade (e de ordem, se a lista for ordenada)
     * @param ordenada true para manter os elementos em ordem crescente
     */
    public ListaEncadeada(Comparator<T> comparador, boolean ordenada) {
        this.primeiro = null;
        this.comparador = comparador;
        this.ordenada = ordenada;
    }

    /**
     * Insere um valor. Na lista nao ordenada a insercao e no inicio, em O(1);
     * na ordenada, percorre ate achar a posicao correta, em O(n).
     * @return false apenas quando o valor e null
     */
    @Override
    public boolean adicionar(T novoValor) {
        if (novoValor == null) {
            return false;
        }

        No<T> novoNo = new No<>(novoValor);

        // Lista nao ordenada: o novo no passa a ser o primeiro.
        if (!ordenada) {
            novoNo.setProximo(primeiro);
            primeiro = novoNo;
            total++;
            return true;
        }

        // Lista ordenada: o valor vai para o inicio se for menor ou igual ao primeiro.
        if (primeiro == null || comparador.compare(novoValor, primeiro.getValor()) <= 0) {
            novoNo.setProximo(primeiro);
            primeiro = novoNo;
            total++;
            return true;
        }

        // Avanca ate o ultimo no cujo sucessor ainda e menor que o novo valor.
        No<T> atual = primeiro;
        while (atual.getProximo() != null && comparador.compare(novoValor, atual.getProximo().getValor()) > 0) {
            atual = atual.getProximo();
        }

        // Encaixa o novo no entre "atual" e o seu sucessor.
        novoNo.setProximo(atual.getProximo());
        atual.setProximo(novoNo);
        total++;
        return true;
    }

    /**
     * Busca sequencial pelo valor equivalente segundo o comparador, em O(n).
     * @return o valor armazenado na lista, ou null se nao existir
     */
    @Override
    public T pesquisar(T valor) {
        if (valor == null || primeiro == null) {
            return null;
        }

        No<T> atual = primeiro;

        if (ordenada) {
            while (atual != null) {
                int comp = comparador.compare(atual.getValor(), valor);
                if (comp == 0) {
                    return atual.getValor();
                }
                // Na lista ordenada, ao passar do valor procurado a busca pode parar.
                if (comp > 0) {
                    return null;
                }
                atual = atual.getProximo();
            }
        } else {
            while (atual != null) {
                if (comparador.compare(atual.getValor(), valor) == 0) {
                    return atual.getValor();
                }
                atual = atual.getProximo();
            }
        }

        return null;
    }

    /**
     * Remove o primeiro valor equivalente segundo o comparador, em O(n).
     * @return true se algum elemento foi removido
     */
    @Override
    public boolean remover(T valor) {
        if (valor == null || primeiro == null) {
            return false;
        }

        // Remocao do primeiro no: basta avancar o inicio da lista.
        if (comparador.compare(primeiro.getValor(), valor) == 0) {
            primeiro = primeiro.getProximo();
            total--;
            return true;
        }

        if (ordenada && comparador.compare(primeiro.getValor(), valor) > 0) {
            return false;
        }

        // Percorre mantendo o no anterior, necessario para religar a lista.
        No<T> anterior = primeiro;
        No<T> atual = primeiro.getProximo();

        while (atual != null) {
            int comp = comparador.compare(atual.getValor(), valor);
            if (comp == 0) {
                anterior.setProximo(atual.getProximo());
                total--;
                return true;
            }
            if (ordenada && comp > 0) {
                return false;
            }
            anterior = atual;
            atual = atual.getProximo();
        }

        return false;
    }

    /** @return quantidade de elementos, em O(1) gracas ao contador */
    @Override
    public int quantidadeNos() {
        return total;
    }

    /** Representacao no formato [a, b, c], seguindo a ordem dos nos. */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        No<T> atual = primeiro;
        while (atual != null) {
            sb.append(atual.getValor());
            if (atual.getProximo() != null) {
                sb.append(", ");
            }
            atual = atual.getProximo();
        }
        sb.append("]");
        return sb.toString();
    }

    // Remove a mesma instancia, mesmo quando o comparador considera outros valores iguais.
    public boolean removerReferencia(T valor) {
        No<T> anterior = null;
        No<T> atual = primeiro;
        while (atual != null) {
            if (atual.getValor() == valor) {
                if (anterior == null) {
                    primeiro = atual.getProximo();
                } else {
                    anterior.setProximo(atual.getProximo());
                }
                total--;
                return true;
            }
            anterior = atual;
            atual = atual.getProximo();
        }
        return false;
    }

    /** @return o valor do ultimo no (O(n), pois a lista nao guarda referencia para o fim), ou null se vazia */
    public T obterUltimo() {
        if (primeiro == null) {
            return null;
        }
        No<T> atual = primeiro;
        while (atual.getProximo() != null) {
            atual = atual.getProximo();
        }
        return atual.getValor();
    }

    @Override
    public Iterator<T> iterator() {
        // Permite percorrer a lista sem expor seus nos. Nao altere a lista durante o percurso.
        return new Iterator<T>() {
            private No<T> atual = primeiro;

            @Override
            public boolean hasNext() {
                return atual != null;
            }

            @Override
            public T next() {
                if (atual == null) throw new NoSuchElementException();
                T valor = atual.getValor();
                atual = atual.getProximo();
                return valor;
            }
        };
    }
}
