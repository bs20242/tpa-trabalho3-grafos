package grafos;

import colecao.ListaEncadeada;

/**
 * Busca exata por ordens de visita. Indicada apenas para conjuntos pequenos.
 *
 * Resolve o problema do Caixeiro Viajante: sair da origem (loja), visitar cada
 * vertice uma unica vez e voltar a origem com a menor distancia total.
 *
 * Estrategia: backtracking com poda (branch and bound). A origem fica fixa e a
 * busca recursiva escolhe, a cada nivel, um vertice ainda nao visitado e ligado
 * ao atual. Como os pesos sao nao negativos, um caminho parcial cuja distancia ja
 * alcancou a melhor rota conhecida nunca vai melhora-la e e descartado.
 *
 * Complexidade: O(V!) no pior caso, pois enumera as (V - 1)! ordens dos demais
 * vertices. Por isso a busca aceita no maximo LIMITE_LOCAIS vertices.
 */
public class CaixeiroViajante {
    /** Quantidade maxima de vertices (incluindo a origem) aceita pela busca exata. */
    public static final int LIMITE_LOCAIS = 10;

    /**
     * Calcula a menor rota que sai da origem, passa por todos os vertices e volta a origem.
     * Retorna null se nao houver uma rota que visite todos e volte a origem.
     * @return a rota (com a origem no inicio e no fim) ou null se nao houver percurso possivel
     * @throws IllegalArgumentException para grafo nulo, origem ausente ou mais de LIMITE_LOCAIS vertices
     */
    public static <T> Rota<T> calcular(Grafo<T> grafo, T origem) {
        if (grafo == null) throw new IllegalArgumentException("Informe um grafo.");
        if (grafo.quantidadeVertices() > LIMITE_LOCAIS) {
            throw new IllegalArgumentException("A busca exata aceita ate 10 locais, incluindo a loja.");
        }
        int indiceOrigem = grafo.indiceDe(origem);
        if (indiceOrigem < 0) throw new IllegalArgumentException("A origem nao esta no grafo.");

        // Matriz auxiliar: cada consulta de peso durante a busca passa a custar O(1).
        float[][] pesos = grafo.matrizPesos();
        Busca busca = new Busca(pesos, indiceOrigem);
        busca.visitar(indiceOrigem, 1, 0);
        if (busca.melhorCaminho == null) return null;

        // melhorCaminho tem V + 1 posicoes: a origem aparece no inicio e no fim.
        ListaEncadeada<T> percurso = grafo.montarSequencia(busca.melhorCaminho, pesos.length + 1);
        return new Rota<>(percurso, busca.menorDistancia);
    }

    /** Estado da busca recursiva, compartilhado entre as chamadas. */
    private static class Busca {
        private final float[][] pesos;
        private final int origem;
        private final boolean[] visitados;   // vertices ja presentes no caminho atual
        private final int[] caminho;         // caminho atual, em indices
        private int[] melhorCaminho;         // copia do melhor caminho completo encontrado
        private double menorDistancia = Double.POSITIVE_INFINITY;

        private Busca(float[][] pesos, int origem) {
            this.pesos = pesos;
            this.origem = origem;
            this.visitados = new boolean[pesos.length];
            this.caminho = new int[pesos.length + 1];
            caminho[0] = origem;
            visitados[origem] = true;
        }

        /**
         * Estende o caminho atual a partir do vertice "atual".
         * @param atual ultimo vertice do caminho
         * @param quantidade quantos vertices o caminho ja contem
         * @param distancia soma dos pesos do caminho ate aqui
         */
        private void visitar(int atual, int quantidade, double distancia) {
            // Caso base: todos os vertices foram visitados; falta apenas voltar a origem.
            if (quantidade == pesos.length) {
                // Com apenas a loja, nao existe deslocamento a fazer.
                double volta = pesos.length == 1 ? 0 : pesos[atual][origem];
                // Se nao houver ligacao de volta, volta e infinito e a rota e descartada.
                double total = distancia + volta;
                if (total < menorDistancia) {
                    menorDistancia = total;
                    caminho[quantidade] = origem;
                    melhorCaminho = caminho.clone();
                }
                return;
            }

            // Tenta cada vizinho ainda nao visitado como proximo local da rota.
            for (int proximo = 0; proximo < pesos.length; proximo++) {
                if (!visitados[proximo] && Float.isFinite(pesos[atual][proximo])) {
                    double novaDistancia = distancia + pesos[atual][proximo];
                    // Como os pesos sao nao negativos, um caminho parcial ja maior ou igual nao melhora a resposta.
                    if (novaDistancia >= menorDistancia) continue;
                    visitados[proximo] = true;
                    caminho[quantidade] = proximo;
                    visitar(proximo, quantidade + 1, novaDistancia);
                    // Desfaz a escolha para tentar outra ordem de visita.
                    visitados[proximo] = false;
                }
            }
        }
    }
}
