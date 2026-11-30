package testes;

import grafos.CaixeiroViajante;
import grafos.Dijkstra;
import grafos.Grafo;
import grafos.Rota;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.StringReader;
import leitura.ArquivoInvalidoException;
import leitura.LeitorGrafo;

/**
 * Testes da camada de leitura: arquivo de exemplo, BOM e linhas em branco,
 * arquivo inexistente ou caminho invalido e cada formato invalido com o numero da linha.
 * Execute a partir da raiz do projeto: java -ea -cp bin testes.TesteLeitorGrafo
 */
public class TesteLeitorGrafo {
    public static void main(String[] args) throws Exception {
        boolean habilitadas = false;
        assert habilitadas = true;
        if (!habilitadas) throw new IllegalStateException("Execute com -ea.");

        testarArquivoExemplo();
        testarBomELinhasEmBranco();
        testarArquivoInexistenteECaminhoInvalido();
        testarFormatosInvalidos();
        System.out.println("TesteLeitorGrafo: todos os testes passaram.");
    }

    private static void testarArquivoExemplo() throws Exception {
        Grafo<String> grafo = LeitorGrafo.carregar("dados/exemplo_entregas.csv");
        assert grafo.quantidadeVertices() == 4;
        assert grafo.quantidadeArestas() == 6;
        assert grafo.pesoEntre("Loja", "A") == 10f;
        assert grafo.pesoEntre("a", "loja") == 10f;
        assert grafo.pesoEntre("B", "C") == 30f;

        Rota<String> completa = CaixeiroViajante.calcular(grafo, "Loja");
        assert completa != null && completa.getDistanciaTotal() == 80;

        Rota<String> expressa = Dijkstra.calcular(grafo, "A", "B");
        assert expressa != null && expressa.getDistanciaTotal() == 25;
        assert expressa.toString().equals("[A, Loja, B]");
    }

    private static void testarBomELinhasEmBranco() throws Exception {
        String conteudo = "\uFEFFvertice;Loja\n\n  VERTICE ; Cliente 1  \n\nARESTA;loja;cliente 1;4.5\n";
        Grafo<String> grafo = LeitorGrafo.carregar(new BufferedReader(new StringReader(conteudo)));
        assert grafo.quantidadeVertices() == 2;
        assert grafo.quantidadeArestas() == 1;
        assert grafo.pesoEntre("Loja", "Cliente 1") == 4.5f;
    }

    private static void testarArquivoInexistenteECaminhoInvalido() {
        boolean naoEncontrado = false;
        try {
            LeitorGrafo.carregar("dados/arquivo_que_nao_existe.csv");
        } catch (FileNotFoundException e) {
            naoEncontrado = true;
        } catch (Exception e) {
            throw new AssertionError("Esperava FileNotFoundException", e);
        }
        assert naoEncontrado;

        assert rejeitaCaminhoInvalido("");
        assert rejeitaCaminhoInvalido("   ");
        assert rejeitaCaminhoInvalido(null);
        assert rejeitaCaminhoInvalido("dados");
    }

    private static void testarFormatosInvalidos() {
        // Arquivo vazio
        assert rejeitaConteudo("   \n\n", -1);
        // Tipo desconhecido
        assert rejeitaConteudo("LOCAL;Loja\n", 1);
        // Colunas extras ou faltantes em VERTICE
        assert rejeitaConteudo("VERTICE;Loja;Extra\n", 1);
        assert rejeitaConteudo("VERTICE\n", 1);
        assert rejeitaConteudo("VERTICE;   \n", 1);
        // Vertice duplicado (ignorando maiusculas/minusculas)
        assert rejeitaConteudo("VERTICE;Loja\nVERTICE;loja\n", 2);
        // Colunas invalidas em ARESTA
        assert rejeitaConteudo("VERTICE;Loja\nVERTICE;A\nARESTA;Loja;A\n", 3);
        // Origem ou destino nao cadastrados antes da aresta
        assert rejeitaConteudo("VERTICE;Loja\nARESTA;Loja;A;10\n", 2);
        assert rejeitaConteudo("ARESTA;Loja;A;10\nVERTICE;Loja\nVERTICE;A\n", 1);
        // Laco
        assert rejeitaConteudo("VERTICE;Loja\nARESTA;Loja;loja;5\n", 2);
        // Aresta duplicada (nos dois sentidos)
        assert rejeitaConteudo("VERTICE;Loja\nVERTICE;A\nARESTA;Loja;A;10\nARESTA;A;Loja;12\n", 4);
        // Pesos invalidos (virgula, negativo, texto, NaN, Infinity)
        assert rejeitaConteudo("VERTICE;Loja\nVERTICE;A\nARESTA;Loja;A;10,5\n", 3);
        assert rejeitaConteudo("VERTICE;Loja\nVERTICE;A\nARESTA;Loja;A;-1\n", 3);
        assert rejeitaConteudo("VERTICE;Loja\nVERTICE;A\nARESTA;Loja;A;abc\n", 3);
        assert rejeitaConteudo("VERTICE;Loja\nVERTICE;A\nARESTA;Loja;A;NaN\n", 3);
        assert rejeitaConteudo("VERTICE;Loja\nVERTICE;A\nARESTA;Loja;A;Infinity\n", 3);
    }

    private static boolean rejeitaCaminhoInvalido(String caminho) {
        try {
            LeitorGrafo.carregar(caminho);
            return false;
        } catch (ArquivoInvalidoException e) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean rejeitaConteudo(String conteudo, int linhaEsperada) {
        try {
            LeitorGrafo.carregar(new BufferedReader(new StringReader(conteudo)));
            return false;
        } catch (ArquivoInvalidoException e) {
            assert linhaEsperada == -1 || e.getNumeroLinha() == linhaEsperada
                : "Esperava linha " + linhaEsperada + ", recebeu " + e.getNumeroLinha();
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
