package grafos;

import colecao.ListaEncadeada;
import colecao.No;
import java.util.Comparator;

/**
 * Grafo nao direcionado: cada ligacao pode ser percorrida nos dois sentidos.
 *
 * Representacao: listas de adjacencia. O grafo guarda uma lista de vertices e cada
 * vertice guarda a lista das arestas que saem dele (destino + peso). Uma ligacao
 * nao direcionada e gravada nas listas dos dois extremos. Assim o espaco ocupado e
 * O(V + E) e percorrer os vizinhos de um vertice custa O(grau do vertice).
 *
 * Cada vertice armazena um objeto do tipo generico T. O Comparator recebido no
 * construtor define quando dois valores representam o mesmo vertice (por exemplo,
 * nomes de locais comparados sem diferenciar maiusculas e minusculas).
 *
 * Cada vertice tambem recebe um indice sequencial (0, 1, 2, ...) no momento da
 * insercao. Esse indice permite usar vetores comuns para marcar visitados,
 * montar a matriz de pesos usada pelo Caixeiro Viajante e copiar as listas de
 * adjacencia para os vetores usados pelo Dijkstra.
 *
 * @param <T> tipo do valor armazenado em cada vertice
 */
public class Grafo<T> {
    /** Vertice interno: valor do usuario, indice sequencial e lista de adjacencia. */
    private static class Vertice<T> {
        private final T valor;
        private final int indice;
        private final ListaEncadeada<Aresta<T>> vizinhos;

        private Vertice(T valor, int indice, Comparator<T> comparador) {
            this.valor = valor;
            this.indice = indice;
            // A lista de adjacencia compara arestas pelo valor do vertice de destino.
            this.vizinhos = new ListaEncadeada<>(
                (a, b) -> comparador.compare(a.destino.valor, b.destino.valor), false);
        }
    }

    /** Aresta interna: referencia direta ao vertice de destino e o peso da ligacao. */
    private static class Aresta<T> {
        private final Vertice<T> destino;
        private final float peso;

        private Aresta(Vertice<T> destino, float peso) {
            this.destino = destino;
            this.peso = peso;
        }
    }

    private final Comparator<T> comparador;
    private final ListaEncadeada<Vertice<T>> vertices;
    private int totalArestas;   // cada ligacao nao direcionada conta uma unica vez

    /**
     * Cria um grafo vazio.
     * @param comparador define quando dois valores identificam o mesmo vertice
     */
    public Grafo(Comparator<T> comparador) {
        if (comparador == null) throw new IllegalArgumentException("Informe um comparador.");
        this.comparador = comparador;
        // Lista nao ordenada: a insercao de um vertice e O(1) depois da verificacao de repeticao.
        this.vertices = new ListaEncadeada<>(
            (a, b) -> comparador.compare(a.valor, b.valor), false);
    }

    /**
     * (i) Adiciona um vertice contendo o valor, caso ainda nao exista um vertice com esse valor.
     * Custo O(V), dominado pela busca que evita repeticao.
     * O comparador define quando dois valores representam o mesmo local.
     * @return false para valor nulo ou ja cadastrado
     */
    public boolean adicionarVertice(T valor) {
        if (valor == null || localizarVertice(valor) != null) return false;
        // O indice do novo vertice e a quantidade atual (0, 1, 2, ...), pois vertices nao sao removidos.
        vertices.adicionar(new Vertice<>(valor, vertices.quantidadeNos(), comparador));
        return true;
    }

    /**
     * (ii) Localiza os vertices de origem e destino pelos valores e cria uma aresta
     * nao direcionada com o peso informado. Custo O(V + grau(origem)).
     * Retorna false para extremos ausentes, lacos ou ligacoes repetidas.
     * @throws IllegalArgumentException se o peso for negativo, infinito ou NaN
     */
    public boolean adicionarAresta(T origem, T destino, float peso) {
        // Pesos negativos invalidariam a poda do Caixeiro Viajante e o Dijkstra.
        if (!Float.isFinite(peso) || peso < 0) {
            throw new IllegalArgumentException("O peso deve ser finito e nao negativo.");
        }
        Vertice<T> inicio = localizarVertice(origem);
        Vertice<T> fim = localizarVertice(destino);
        if (inicio == null || fim == null || inicio == fim) return false;
        if (localizarAresta(inicio, fim) != null) return false;

        // A mesma ligacao aparece nas duas listas, mas conta como uma unica aresta.
        inicio.vizinhos.adicionar(new Aresta<>(fim, peso));
        fim.vizinhos.adicionar(new Aresta<>(inicio, peso));
        totalArestas++;
        return true;
    }

    /** @return quantidade de vertices, em O(1) */
    public int quantidadeVertices() {
        return vertices.quantidadeNos();
    }

    /** @return quantidade de ligacoes nao direcionadas, em O(1) */
    public int quantidadeArestas() {
        return totalArestas;
    }

    // Os metodos sem modificador abaixo sao de uso interno do pacote grafos
    // (CaixeiroViajante e Dijkstra) e nao expoem os vertices fora da biblioteca.

    Comparator<T> getComparador() {
        return comparador;
    }

    /** @return indice interno do vertice com o valor informado, ou -1 se nao existir. O(V). */
    int indiceDe(T valor) {
        Vertice<T> vertice = localizarVertice(valor);
        return vertice == null ? -1 : vertice.indice;
    }

    /**
     * Monta uma matriz auxiliar V x V com o peso de cada ligacao direta
     * (infinito positivo quando nao ha ligacao). Custo O(V^2): preenche a matriz
     * e percorre cada lista de adjacencia uma unica vez.
     * Usada pelo Caixeiro Viajante, que consulta o peso de pares quaisquer muitas
     * vezes; com a matriz cada consulta passa a custar O(1), em vez de percorrer a
     * lista de vizinhos. Como esse calculo e limitado a poucos locais, a matriz e pequena.
     * O grafo continua armazenado em listas; a matriz existe apenas durante o calculo.
     */
    float[][] matrizPesos() {
        int n = quantidadeVertices();
        float[][] matriz = new float[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                matriz[i][j] = Float.POSITIVE_INFINITY;
            }
        }
        for (Vertice<T> vertice : vertices) {
            for (Aresta<T> aresta : vertice.vizinhos) {
                matriz[vertice.indice][aresta.destino.indice] = aresta.peso;
            }
        }
        return matriz;
    }

    /**
     * Copia as listas de adjacencia para vetores indexados pelo indice interno:
     * vizinhos[i] recebe os indices dos vizinhos de i e pesos[i] os pesos na mesma posicao.
     * Usada pelo Dijkstra, que so precisa percorrer os vizinhos reais de cada vertice.
     * Custo O(V + E) de tempo e de memoria, contra O(V^2) da matriz de pesos.
     */
    void preencherAdjacencia(int[][] vizinhos, float[][] pesos) {
        for (Vertice<T> vertice : vertices) {
            int grau = vertice.vizinhos.quantidadeNos();
            vizinhos[vertice.indice] = new int[grau];
            pesos[vertice.indice] = new float[grau];
            int posicao = 0;
            for (Aresta<T> aresta : vertice.vizinhos) {
                vizinhos[vertice.indice][posicao] = aresta.destino.indice;
                pesos[vertice.indice][posicao] = aresta.peso;
                posicao++;
            }
        }
    }

    /** Converte uma sequencia de indices internos na lista dos valores correspondentes, na mesma ordem. */
    ListaEncadeada<T> montarSequencia(int[] indices, int tamanho) {
        ListaEncadeada<T> sequencia = new ListaEncadeada<>(comparador, false);
        // A lista insere no inicio: copiar de tras para frente preserva a ordem.
        for (int i = tamanho - 1; i >= 0; i--) {
            sequencia.adicionar(valorDoIndice(indices[i]));
        }
        return sequencia;
    }

    /** Busca linear do valor associado a um indice interno. O(V). */
    private T valorDoIndice(int indice) {
        for (Vertice<T> vertice : vertices) {
            if (vertice.indice == indice) return vertice.valor;
        }
        throw new IllegalArgumentException("Indice invalido: " + indice);
    }

    /** Retorna infinito positivo quando nao existe ligacao direta entre os valores. */
    public float pesoEntre(T origem, T destino) {
        Vertice<T> inicio = localizarVertice(origem);
        Vertice<T> fim = localizarVertice(destino);
        if (inicio == null || fim == null) return Float.POSITIVE_INFINITY;
        Aresta<T> aresta = localizarAresta(inicio, fim);
        return aresta == null ? Float.POSITIVE_INFINITY : aresta.peso;
    }

    /**
     * (iii) Caminhamento em largura (BFS) a partir da origem, em O(V + E).
     * Visita apenas os vertices alcancaveis a partir da origem; nao calcula a rota de entregas.
     * Usa uma fila encadeada (nos com referencias para o primeiro e o ultimo)
     * e um vetor de visitados indexado pelo indice interno de cada vertice.
     * @return valores visitados no formato [a, b, c]; "[]" se a origem nao existir
     */
    public String caminharEmLargura(T origem) {
        Vertice<T> inicio = localizarVertice(origem);
        if (inicio == null) return "[]";

        // Fila: "primeiro" e o proximo a ser atendido e "ultimo" recebe as insercoes, ambos em O(1).
        boolean[] visitados = new boolean[quantidadeVertices()];
        No<Vertice<T>> primeiro = new No<>(inicio);
        No<Vertice<T>> ultimo = primeiro;
        visitados[inicio.indice] = true;
        StringBuilder resultado = new StringBuilder("[");

        while (primeiro != null) {
            // Retira o vertice do inicio da fila e o registra no resultado.
            Vertice<T> atual = primeiro.getValor();
            primeiro = primeiro.getProximo();
            if (primeiro == null) ultimo = null;
            if (resultado.length() > 1) resultado.append(", ");
            resultado.append(atual.valor);

            // Coloca no fim da fila os vizinhos que ainda nao foram descobertos.
            for (Aresta<T> aresta : atual.vizinhos) {
                Vertice<T> vizinho = aresta.destino;
                if (!visitados[vizinho.indice]) {
                    // Marca ao entrar na fila para nao repetir vertices em ciclos.
                    visitados[vizinho.indice] = true;
                    No<Vertice<T>> novo = new No<>(vizinho);
                    if (ultimo == null) primeiro = novo;
                    else ultimo.setProximo(novo);
                    ultimo = novo;
                }
            }
        }
        return resultado.append("]").toString();
    }

    /** Copia a lista de valores, sem expor os nos internos. A ordem nao e uma rota. */
    public ListaEncadeada<T> obterVertices() {
        ListaEncadeada<T> copia = new ListaEncadeada<>(comparador, false);
        for (Vertice<T> vertice : vertices) copia.adicionar(vertice.valor);
        return copia;
    }

    /** Busca linear do vertice cujo valor e equivalente ao informado, em O(V). */
    private Vertice<T> localizarVertice(T valor) {
        if (valor == null) return null;
        for (Vertice<T> vertice : vertices) {
            if (comparador.compare(vertice.valor, valor) == 0) return vertice;
        }
        return null;
    }

    /** Procura a aresta origem -> destino na lista de adjacencia da origem, em O(grau(origem)). */
    private Aresta<T> localizarAresta(Vertice<T> origem, Vertice<T> destino) {
        for (Aresta<T> aresta : origem.vizinhos) {
            // Compara referencias: os vertices ja foram localizados pelo comparador.
            if (aresta.destino == destino) return aresta;
        }
        return null;
    }
}
