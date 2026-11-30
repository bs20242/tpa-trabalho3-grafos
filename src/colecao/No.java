package colecao;

/**
 * No de uma lista simplesmente encadeada.
 *
 * Guarda um valor e a referencia para o proximo no. Alem da ListaEncadeada,
 * esta classe tambem e usada diretamente pela fila do caminhamento em largura
 * do Grafo, que mantem referencias para o primeiro e o ultimo no.
 *
 * @param <T> tipo do valor armazenado
 */
public class No<T> {
    private T valor;
    private No<T> proximo;

    /** Cria um no isolado (sem proximo) contendo o valor informado. */
    public No(T valor) {
        this.valor = valor;
        this.proximo = null;
    }

    /** @return o valor armazenado neste no */
    public T getValor() {
        return valor;
    }

    /** Substitui o valor armazenado neste no. */
    public void setValor(T valor) {
        this.valor = valor;
    }

    /** @return o proximo no da sequencia, ou null se este for o ultimo */
    public No<T> getProximo() {
        return proximo;
    }

    /** Liga este no ao no seguinte (null encerra a sequencia). */
    public void setProximo(No<T> proximo) {
        this.proximo = proximo;
    }
}
