package grafos;

import colecao.ListaEncadeada;

/**
 * Menor caminho entre dois locais usando pesos nao negativos (Dijkstra).
 *
 * Segue a formulacao dos slides da disciplina: a cada passo, o vertice ainda nao
 * rotulado com a menor distancia estimada e rotulado (sua distancia passa a ser
 * definitiva) e as estimativas dos seus vizinhos sao atualizadas (relaxamento).
 * Com pesos nao negativos, nenhum caminho que passe por um vertice ainda nao
 * rotulado pode ficar menor que a distancia ja fixada.
 *
 * Complexidade: O(V^2 + E) de tempo e O(V + E) de memoria. Sao ate V iteracoes;
 * em cada uma, a escolha do proximo vertice percorre o vetor de distancias (O(V)).
 * O relaxamento percorre apenas os vizinhos reais do vertice escolhido, copiados
 * das listas de adjacencia; somando todas as iteracoes, cada aresta e vista no
 * maximo duas vezes (O(E)). Nao e montada a matriz V x V de pesos.
 */
public class Dijkstra {
    /**
     * Calcula o menor caminho entre origem e destino.
     * Retorna null quando nao existe caminho ligando origem e destino.
     * @return a rota da origem ao destino ou null se o destino nao for alcancavel
     * @throws IllegalArgumentException para grafo nulo, origem ausente ou destino ausente
     */
    public static <T> Rota<T> calcular(Grafo<T> grafo, T origem, T destino) {
        if (grafo == null) throw new IllegalArgumentException("Informe um grafo.");
        int indiceOrigem = grafo.indiceDe(origem);
        if (indiceOrigem < 0) throw new IllegalArgumentException("A origem nao esta no grafo.");
        int indiceDestino = grafo.indiceDe(destino);
        if (indiceDestino < 0) throw new IllegalArgumentException("O destino nao esta no grafo.");

        // Vetores indexados pelo indice interno de cada vertice.
        // Usa as listas de adjacencia (O(V + E) de memoria) em vez da matriz V x V:
        // vizinhos[i] guarda os indices dos vizinhos de i e pesos[i] os pesos na mesma posicao.
        int n = grafo.quantidadeVertices();
        int[][] vizinhos = new int[n][];
        float[][] pesos = new float[n][];
        grafo.preencherAdjacencia(vizinhos, pesos);
        double[] distancias = new double[n];   // menor distancia conhecida desde a origem
        int[] predecessores = new int[n];      // vertice anterior no melhor caminho (-1 = nenhum)
        boolean[] rotulados = new boolean[n];  // true quando a distancia ja e definitiva

        // Inicializacao: apenas a origem tem distancia conhecida (zero).
        for (int i = 0; i < n; i++) {
            distancias[i] = Double.POSITIVE_INFINITY;
            predecessores[i] = -1;
        }
        distancias[indiceOrigem] = 0;

        for (int passo = 0; passo < n; passo++) {
            // Escolhe o vertice nao rotulado mais proximo da origem.
            int atual = proximoMaisProximo(distancias, rotulados);
            // -1: os vertices restantes sao inalcancaveis a partir da origem.
            if (atual == -1) break;
            rotulados[atual] = true;
            // A distancia do destino ja e definitiva; nao e preciso continuar.
            if (atual == indiceDestino) break;

            // Relaxamento: verifica se passar por "atual" encurta o caminho ate cada vizinho.
            // Percorre apenas os vizinhos reais de "atual" (grau do vertice, e nao V posicoes).
            for (int k = 0; k < vizinhos[atual].length; k++) {
                int vizinho = vizinhos[atual][k];
                if (!rotulados[vizinho]) {
                    double estimativa = distancias[atual] + pesos[atual][k];
                    if (estimativa < distancias[vizinho]) {
                        distancias[vizinho] = estimativa;
                        predecessores[vizinho] = atual;
                    }
                }
            }
        }

        if (!Double.isFinite(distancias[indiceDestino])) return null;

        // Reconstroi o caminho seguindo os predecessores do destino ate a origem (ordem invertida).
        int[] invertido = new int[n];
        int quantidade = 0;
        for (int cursor = indiceDestino; cursor != -1; cursor = predecessores[cursor]) {
            invertido[quantidade++] = cursor;
        }
        // Desinverte para obter a ordem origem -> destino.
        int[] caminho = new int[quantidade];
        for (int i = 0; i < quantidade; i++) {
            caminho[i] = invertido[quantidade - 1 - i];
        }

        ListaEncadeada<T> percurso = grafo.montarSequencia(caminho, quantidade);
        return new Rota<>(percurso, distancias[indiceDestino]);
    }

    /** @return indice do vertice nao rotulado com menor distancia finita, ou -1 se nao houver. O(V). */
    private static int proximoMaisProximo(double[] distancias, boolean[] rotulados) {
        int escolhido = -1;
        double menor = Double.POSITIVE_INFINITY;
        for (int i = 0; i < distancias.length; i++) {
            if (!rotulados[i] && distancias[i] < menor) {
                menor = distancias[i];
                escolhido = i;
            }
        }
        return escolhido;
    }
}
