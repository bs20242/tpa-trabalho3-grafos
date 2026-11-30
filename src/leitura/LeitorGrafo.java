package leitura;

import grafos.Grafo;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Le e valida arquivos CSV de locais e ligacoes, montando um Grafo<String>.
 *
 * Camada de leitura: conhece o formato do arquivo, mas nao o menu. Formato esperado
 * (UTF-8, separador ";" e ponto decimal), com os vertices declarados antes das arestas:
 * <pre>
 * VERTICE;nome
 * ARESTA;origem;destino;peso
 * </pre>
 * Qualquer problema interrompe a leitura com ArquivoInvalidoException, informando
 * o numero da linha. Como o grafo so e devolvido no final, um arquivo invalido
 * nunca produz um grafo parcialmente carregado.
 */
public class LeitorGrafo {
    private static final String SEPARADOR = ";";
    private static final String TIPO_VERTICE = "VERTICE";
    private static final String TIPO_ARESTA = "ARESTA";

    /** Carrega um grafo a partir de um arquivo CSV codificado em UTF-8. */
    public static Grafo<String> carregar(String caminhoArquivo) throws IOException, ArquivoInvalidoException {
        if (caminhoArquivo == null || caminhoArquivo.trim().isEmpty()) {
            throw new ArquivoInvalidoException("Informe o caminho de um arquivo CSV valido.");
        }

        Path caminho;
        try {
            caminho = Paths.get(caminhoArquivo.trim());
        } catch (InvalidPathException e) {
            throw new ArquivoInvalidoException("Caminho de arquivo invalido: '" + caminhoArquivo + "'.");
        }

        if (!Files.exists(caminho)) {
            throw new FileNotFoundException("Arquivo nao encontrado: " + caminhoArquivo);
        }
        if (Files.isDirectory(caminho)) {
            throw new ArquivoInvalidoException("O caminho informado e uma pasta, nao um arquivo: " + caminhoArquivo);
        }

        try (BufferedReader leitor = Files.newBufferedReader(caminho, StandardCharsets.UTF_8)) {
            return carregar(leitor);
        }
    }

    /** Carrega um grafo a partir de um fluxo de leitura textual no formato CSV do projeto. */
    public static Grafo<String> carregar(BufferedReader leitor) throws IOException, ArquivoInvalidoException {
        if (leitor == null) {
            throw new IllegalArgumentException("Informe um leitor valido.");
        }

        // Nomes iguais com diferenca apenas de maiusculas/minusculas representam o mesmo local.
        Grafo<String> grafo = new Grafo<>(String.CASE_INSENSITIVE_ORDER);
        String linha;
        int numeroLinha = 0;

        while ((linha = leitor.readLine()) != null) {
            numeroLinha++;
            // Editores do Windows podem gravar o marcador BOM no inicio de arquivos UTF-8.
            if (numeroLinha == 1 && linha.startsWith("\uFEFF")) {
                linha = linha.substring(1);
            }
            if (linha.trim().isEmpty()) {
                continue;
            }

            // O limite -1 preserva colunas vazias no final, para que sejam rejeitadas na validacao.
            String[] partes = linha.split(SEPARADOR, -1);
            String tipo = partes[0].trim();

            if (TIPO_VERTICE.equalsIgnoreCase(tipo)) {
                processarVertice(grafo, partes, numeroLinha);
            } else if (TIPO_ARESTA.equalsIgnoreCase(tipo)) {
                processarAresta(grafo, partes, numeroLinha);
            } else {
                throw new ArquivoInvalidoException(
                    numeroLinha,
                    "tipo de registro invalido '" + tipo + "'. Use VERTICE;nome ou ARESTA;origem;destino;peso."
                );
            }
        }

        if (grafo.quantidadeVertices() == 0) {
            throw new ArquivoInvalidoException("O arquivo nao contem nenhum local cadastrado.");
        }

        return grafo;
    }

    /** Valida uma linha VERTICE;nome e cadastra o local, rejeitando nome vazio ou repetido. */
    private static void processarVertice(Grafo<String> grafo, String[] partes, int numeroLinha)
            throws ArquivoInvalidoException {
        if (partes.length != 2) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "formato invalido para VERTICE. Use VERTICE;nome (sem ponto e virgula no nome)."
            );
        }

        String nome = partes[1].trim();
        if (nome.isEmpty()) {
            throw new ArquivoInvalidoException(numeroLinha, "o nome do local nao pode ser vazio.");
        }
        if (!grafo.adicionarVertice(nome)) {
            throw new ArquivoInvalidoException(numeroLinha, "local duplicado: '" + nome + "'.");
        }
    }

    /**
     * Valida uma linha ARESTA;origem;destino;peso e cadastra a ligacao.
     * As verificacoes sao feitas antes de chamar o grafo para que cada erro
     * tenha uma mensagem especifica (laco, local nao declarado, ligacao repetida).
     */
    private static void processarAresta(Grafo<String> grafo, String[] partes, int numeroLinha)
            throws ArquivoInvalidoException {
        if (partes.length != 4) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "formato invalido para ARESTA. Use ARESTA;origem;destino;peso."
            );
        }

        String origem = partes[1].trim();
        String destino = partes[2].trim();
        String pesoTexto = partes[3].trim();

        if (origem.isEmpty() || destino.isEmpty()) {
            throw new ArquivoInvalidoException(numeroLinha, "origem e destino da ligacao nao podem ser vazios.");
        }
        if (pesoTexto.isEmpty()) {
            throw new ArquivoInvalidoException(numeroLinha, "a distancia da ligacao nao pode ser vazia.");
        }

        float peso = converterPeso(pesoTexto, numeroLinha);

        if (String.CASE_INSENSITIVE_ORDER.compare(origem, destino) == 0) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "uma ligacao nao pode ligar um local a ele mesmo ('" + origem + "')."
            );
        }
        if (!localExiste(grafo, origem)) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "local de origem nao cadastrado: '" + origem + "'. Declare os vertices antes das arestas."
            );
        }
        if (!localExiste(grafo, destino)) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "local de destino nao cadastrado: '" + destino + "'. Declare os vertices antes das arestas."
            );
        }
        if (!grafo.adicionarAresta(origem, destino, peso)) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "ligacao repetida entre '" + origem + "' e '" + destino + "'."
            );
        }
    }

    /** Converte o texto da distancia em float finito e nao negativo, exigindo ponto decimal. */
    private static float converterPeso(String pesoTexto, int numeroLinha) throws ArquivoInvalidoException {
        // A virgula e rejeitada com uma mensagem propria, pois e o erro mais comum em planilhas em portugues.
        if (pesoTexto.indexOf(',') >= 0) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "distancia invalida '" + pesoTexto + "'. Use ponto decimal (ex.: 12.5)."
            );
        }
        float peso;
        try {
            peso = Float.parseFloat(pesoTexto);
        } catch (NumberFormatException e) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "distancia invalida '" + pesoTexto + "'. Informe um numero real nao negativo."
            );
        }
        if (!Float.isFinite(peso) || peso < 0) {
            throw new ArquivoInvalidoException(
                numeroLinha,
                "a distancia deve ser um numero finito e nao negativo: '" + pesoTexto + "'."
            );
        }
        return peso;
    }

    /** @return true se o local ja foi declarado (comparacao sem diferenciar maiusculas e minusculas) */
    private static boolean localExiste(Grafo<String> grafo, String nome) {
        return grafo.obterVertices().pesquisar(nome) != null;
    }
}
