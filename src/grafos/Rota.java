package grafos;

import colecao.ListaEncadeada;
import java.util.Iterator;

/**
 * Sequencia de locais de um percurso e sua distancia total.
 *
 * E o tipo de retorno comum dos dois algoritmos de rota:
 * - CaixeiroViajante: a sequencia comeca e termina na loja (a origem aparece duas vezes);
 * - Dijkstra: a sequencia vai da origem ao destino, sem repetir a origem no final.
 *
 * O construtor tem visibilidade de pacote: apenas os algoritmos de grafos criam rotas,
 * e quem usa a biblioteca so consegue ler a sequencia e a distancia.
 *
 * @param <T> tipo dos valores armazenados nos vertices
 */
public class Rota<T> implements Iterable<T> {
    private final ListaEncadeada<T> locais;
    private final double distanciaTotal;

    Rota(ListaEncadeada<T> locais, double distanciaTotal) {
        this.locais = locais;
        this.distanciaTotal = distanciaTotal;
    }

    /** @return soma dos pesos das arestas percorridas (acumulada em double para reduzir erros de arredondamento) */
    public double getDistanciaTotal() {
        return distanciaTotal;
    }

    /** Permite percorrer os locais na ordem da rota com um laco for. */
    @Override
    public Iterator<T> iterator() {
        return locais.iterator();
    }

    /** Sequencia no formato [Loja, A, B, Loja]. */
    @Override
    public String toString() {
        return locais.toString();
    }
}
