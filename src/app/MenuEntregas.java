package app;

import colecao.ListaEncadeada;
import grafos.CaixeiroViajante;
import grafos.Dijkstra;
import grafos.Grafo;
import grafos.Rota;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Locale;
import java.util.Scanner;
import leitura.ArquivoInvalidoException;
import leitura.LeitorGrafo;

/**
 * Interface de linha de comando (CMD) para gerenciar locais, ligacoes e calcular rotas de entrega.
 *
 * Camada de apresentacao: le as opcoes do usuario, valida o que foi digitado, aciona a
 * camada de leitura (LeitorGrafo) e a biblioteca de grafos e formata as respostas.
 * Nenhum algoritmo de grafos e implementado aqui.
 *
 * Entrada e saida sao recebidas no construtor (e nao usadas diretamente como System.in
 * e System.out) para que os testes possam simular um usuario digitando no menu.
 */
public class MenuEntregas {
    private final Scanner entrada;
    private final PrintStream saida;
    private Grafo<String> grafo;          // mapa atual (substituido apenas quando um arquivo e lido com sucesso)
    private String arquivoAtual;          // ultimo arquivo carregado, exibido no cabecalho do menu

    /**
     * Cria o menu com um mapa vazio.
     * @param entrada de onde as opcoes sao lidas (teclado ou texto simulado nos testes)
     * @param saida onde as mensagens sao impressas
     */
    public MenuEntregas(Scanner entrada, PrintStream saida) {
        if (entrada == null || saida == null) {
            throw new IllegalArgumentException("Informe fluxos de entrada e saida validos.");
        }
        this.entrada = entrada;
        this.saida = saida;
        this.grafo = new Grafo<>(String.CASE_INSENSITIVE_ORDER);
        this.arquivoAtual = null;
    }

    /** Tenta carregar um arquivo informado na inicializacao do aplicativo. */
    public void carregarArquivoInicial(String caminho) {
        carregarArquivo(limparAspas(caminho));
    }

    /** Executa o laco principal do menu ate o usuario sair ou encerrar a entrada. */
    public void executar() {
        saida.println("==============================================");
        saida.println("  SISTEMA DE ROTAS DE ENTREGA (TPA - GRAFOS)");
        saida.println("==============================================");

        while (true) {
            exibirMenu();
            String opcao = lerLinha("Opcao: ");
            if (opcao == null) {
                saida.println();
                saida.println("Entrada encerrada. Finalizando o aplicativo.");
                return;
            }

            saida.println();
            switch (opcao.trim()) {
                case "1":
                    opcaoCarregarArquivo();
                    break;
                case "2":
                    opcaoListarMapa();
                    break;
                case "3":
                    opcaoAdicionarLocal();
                    break;
                case "4":
                    opcaoAdicionarLigacao();
                    break;
                case "5":
                    opcaoCaminhamentoEmLargura();
                    break;
                case "6":
                    opcaoRotaCompleta();
                    break;
                case "7":
                    opcaoEntregaExpressa();
                    break;
                case "0":
                    saida.println("Encerrando o aplicativo.");
                    return;
                default:
                    saida.println("Opcao invalida. Informe um numero entre 0 e 7.");
                    break;
            }
        }
    }

    /** Mostra o resumo do mapa carregado e a lista de opcoes. */
    private void exibirMenu() {
        saida.println();
        saida.println("----------------------------------------------");
        if (grafo.quantidadeVertices() == 0) {
            saida.println("Mapa atual: vazio (nenhum local cadastrado)");
        } else {
            String origemArquivo = arquivoAtual == null ? "" : " | Arquivo: " + arquivoAtual;
            saida.println(
                "Mapa atual: " + grafo.quantidadeVertices() + " local(is), "
                + grafo.quantidadeArestas() + " ligacao(oes)" + origemArquivo
            );
        }
        saida.println("----------------------------------------------");
        saida.println("1 - Carregar arquivo CSV");
        saida.println("2 - Listar locais e ligacoes");
        saida.println("3 - Adicionar novo local");
        saida.println("4 - Adicionar nova ligacao");
        saida.println("5 - Exibir caminhamento em largura (BFS)");
        saida.println("6 - Calcular rota completa de entregas (Caixeiro Viajante)");
        saida.println("7 - Calcular entrega expressa entre dois locais (Dijkstra)");
        saida.println("0 - Sair");
    }

    /** Opcao 1: pede o caminho de um CSV e tenta carrega-lo. */
    private void opcaoCarregarArquivo() {
        String caminho = lerLinha("Caminho do arquivo CSV (ex.: dados/exemplo_entregas.csv): ");
        if (caminho == null) {
            return;
        }
        caminho = limparAspas(caminho);
        if (caminho.isEmpty()) {
            saida.println("Erro: informe o caminho do arquivo CSV.");
            return;
        }
        carregarArquivo(caminho);
    }

    /**
     * Le o arquivo em um grafo novo e so entao substitui o mapa atual.
     * Se a leitura falhar, o mapa anterior continua em uso.
     */
    private void carregarArquivo(String caminho) {
        try {
            Grafo<String> novoGrafo = LeitorGrafo.carregar(caminho);
            this.grafo = novoGrafo;
            this.arquivoAtual = caminho;
            saida.println("Arquivo carregado com sucesso: " + caminho);
            saida.println("Locais (" + grafo.quantidadeVertices() + "): " + grafo.obterVertices());
            saida.println("Ligacoes cadastradas: " + grafo.quantidadeArestas());
            if (grafo.quantidadeVertices() > CaixeiroViajante.LIMITE_LOCAIS) {
                saida.println(
                    "Aviso: o mapa possui " + grafo.quantidadeVertices()
                    + " locais. O limite de " + CaixeiroViajante.LIMITE_LOCAIS
                    + " locais vale apenas para a rota completa; a entrega expressa e o caminhamento em largura funcionam normalmente."
                );
            }
        } catch (ArquivoInvalidoException e) {
            saida.println("Erro: arquivo invalido - " + e.getMessage());
        } catch (IOException e) {
            saida.println("Erro ao abrir/ler o arquivo: " + e.getMessage());
        }
    }

    /** Opcao 2: lista os locais e cada ligacao uma unica vez (pares i < j), com sua distancia. */
    private void opcaoListarMapa() {
        if (grafo.quantidadeVertices() == 0) {
            saida.println("O mapa esta vazio. Carregue um arquivo CSV ou adicione locais primeiro.");
            return;
        }

        String[] locais = extrairVertices();
        saida.println("Locais cadastrados (" + locais.length + "):");
        for (int i = 0; i < locais.length; i++) {
            saida.println("  - " + locais[i]);
        }

        saida.println();
        saida.println("Ligacoes cadastradas (" + grafo.quantidadeArestas() + "):");
        if (grafo.quantidadeArestas() == 0) {
            saida.println("  Nenhuma ligacao cadastrada.");
            return;
        }

        for (int i = 0; i < locais.length; i++) {
            for (int j = i + 1; j < locais.length; j++) {
                float peso = grafo.pesoEntre(locais[i], locais[j]);
                if (Float.isFinite(peso)) {
                    saida.println(
                        "  " + locais[i] + " <-> " + locais[j]
                        + " (" + formatarDistancia(peso) + " km)"
                    );
                }
            }
        }
    }

    /** Opcao 3: acrescenta um vertice ao mapa atual (inclusive depois da leitura do arquivo). */
    private void opcaoAdicionarLocal() {
        String nome = lerLinha("Nome do novo local: ");
        if (nome == null) {
            return;
        }
        nome = nome.trim();
        if (nome.isEmpty()) {
            saida.println("Erro: o nome do local nao pode ser vazio.");
            return;
        }
        if (nome.indexOf(';') >= 0) {
            saida.println("Erro: o nome do local nao pode conter ponto e virgula (;).");
            return;
        }

        if (!grafo.adicionarVertice(nome)) {
            saida.println("Erro: o local '" + nome + "' ja esta cadastrado no mapa.");
            return;
        }

        saida.println(
            "Local '" + nome + "' adicionado com sucesso. Total de locais: "
            + grafo.quantidadeVertices() + "."
        );
        if (grafo.quantidadeVertices() > CaixeiroViajante.LIMITE_LOCAIS) {
            saida.println(
                "Aviso: o mapa agora possui " + grafo.quantidadeVertices()
                + " locais (acima do limite de " + CaixeiroViajante.LIMITE_LOCAIS
                + " da rota completa). A entrega expressa (Dijkstra) continua disponivel sem limite."
            );
        }
    }

    /**
     * Opcao 4: acrescenta uma aresta entre dois locais ja cadastrados.
     * Cada problema recebe uma mensagem propria antes de chamar o grafo.
     * Diferente do arquivo CSV, aqui a distancia aceita virgula ou ponto decimal.
     */
    private void opcaoAdicionarLigacao() {
        if (grafo.quantidadeVertices() < 2) {
            saida.println("Erro: cadastre pelo menos 2 locais antes de adicionar uma ligacao.");
            return;
        }

        String origem = lerLinha("Local de origem: ");
        if (origem == null) {
            return;
        }
        String destino = lerLinha("Local de destino: ");
        if (destino == null) {
            return;
        }
        String distanciaTexto = lerLinha("Distancia em km: ");
        if (distanciaTexto == null) {
            return;
        }

        origem = origem.trim();
        destino = destino.trim();
        distanciaTexto = distanciaTexto.trim();

        if (origem.isEmpty() || destino.isEmpty()) {
            saida.println("Erro: origem e destino nao podem ser vazios.");
            return;
        }

        String origemCadastrada = localizarLocal(origem);
        if (origemCadastrada == null) {
            saida.println("Erro: local inexistente no mapa: '" + origem + "'.");
            return;
        }
        String destinoCadastrado = localizarLocal(destino);
        if (destinoCadastrado == null) {
            saida.println("Erro: local inexistente no mapa: '" + destino + "'.");
            return;
        }
        if (String.CASE_INSENSITIVE_ORDER.compare(origemCadastrada, destinoCadastrado) == 0) {
            saida.println("Erro: origem e destino devem ser locais diferentes.");
            return;
        }

        float distancia;
        try {
            distancia = Float.parseFloat(distanciaTexto.replace(',', '.'));
        } catch (NumberFormatException e) {
            saida.println("Erro: distancia invalida '" + distanciaTexto + "'. Informe um numero real nao negativo.");
            return;
        }

        if (!Float.isFinite(distancia) || distancia < 0) {
            saida.println("Erro: a distancia deve ser um numero finito e nao negativo.");
            return;
        }

        if (!grafo.adicionarAresta(origemCadastrada, destinoCadastrado, distancia)) {
            saida.println(
                "Erro: ja existe uma ligacao cadastrada entre '"
                + origemCadastrada + "' e '" + destinoCadastrado + "'."
            );
            return;
        }

        saida.println(
            "Ligacao adicionada: " + origemCadastrada + " <-> " + destinoCadastrado
            + " (" + formatarDistancia(distancia) + " km)."
        );
    }

    /** Opcao 5: mostra os locais alcancaveis a partir de um local, na ordem da busca em largura. */
    private void opcaoCaminhamentoEmLargura() {
        if (grafo.quantidadeVertices() == 0) {
            saida.println("Erro: o mapa esta vazio. Carregue um arquivo ou adicione locais primeiro.");
            return;
        }

        String origem = lerLinha("Local de partida para o caminhamento em largura: ");
        if (origem == null) {
            return;
        }
        origem = origem.trim();
        if (origem.isEmpty()) {
            saida.println("Erro: informe o nome do local de partida.");
            return;
        }

        String origemCadastrada = localizarLocal(origem);
        if (origemCadastrada == null) {
            saida.println("Erro: local inexistente no mapa: '" + origem + "'.");
            return;
        }

        String ordem = grafo.caminharEmLargura(origemCadastrada);
        saida.println("Caminhamento em largura a partir de '" + origemCadastrada + "':");
        saida.println("Locais alcancaveis: " + ordem);
        saida.println("(O caminhamento em largura verifica alcance, sem minimizar distancias.)");
    }

    /**
     * Opcao 6: rota completa de entregas (Caixeiro Viajante).
     * O limite de locais e verificado antes de pedir a loja, para orientar o usuario a usar a opcao 7.
     */
    private void opcaoRotaCompleta() {
        if (grafo.quantidadeVertices() == 0) {
            saida.println("Erro: o mapa esta vazio. Carregue um arquivo ou adicione locais primeiro.");
            return;
        }

        if (grafo.quantidadeVertices() > CaixeiroViajante.LIMITE_LOCAIS) {
            saida.println(
                "Erro: limite de locais excedido para a rota completa ("
                + grafo.quantidadeVertices() + " locais cadastrados; maximo permitido: "
                + CaixeiroViajante.LIMITE_LOCAIS + ", incluindo a loja)."
            );
            saida.println(
                "Use a opcao 7 (entrega expressa via Dijkstra) para calcular o menor caminho entre dois locais sem esse limite."
            );
            return;
        }

        String loja = lerLinha("Informe a loja de partida: ");
        if (loja == null) {
            return;
        }
        loja = loja.trim();
        if (loja.isEmpty()) {
            saida.println("Erro: informe o nome da loja de partida.");
            return;
        }

        String lojaCadastrada = localizarLocal(loja);
        if (lojaCadastrada == null) {
            saida.println("Erro: local inexistente no mapa: '" + loja + "'.");
            return;
        }

        Rota<String> rota;
        try {
            rota = CaixeiroViajante.calcular(grafo, lojaCadastrada);
        } catch (IllegalArgumentException e) {
            saida.println("Erro ao calcular rota completa: " + e.getMessage());
            return;
        }

        if (rota == null) {
            saida.println(
                "Nao existe rota completa que saia de '" + lojaCadastrada
                + "', visite todos os locais cadastrados uma vez e retorne a loja."
            );
            return;
        }

        saida.println("=== Rota Completa de Entregas ===");
        saida.println("Loja de partida: " + lojaCadastrada);
        saida.println("Sequencia de entregas (com volta a loja): " + formatarSequencia(rota));
        exibirTrechos(rota, true);
        saida.println("Distancia total: " + formatarDistancia(rota.getDistanciaTotal()) + " km");
    }

    /** Opcao 7: entrega expressa, o menor caminho entre dois locais (Dijkstra), sem limite de locais. */
    private void opcaoEntregaExpressa() {
        if (grafo.quantidadeVertices() == 0) {
            saida.println("Erro: o mapa esta vazio. Carregue um arquivo ou adicione locais primeiro.");
            return;
        }

        String origem = lerLinha("Local de origem: ");
        if (origem == null) {
            return;
        }
        String destino = lerLinha("Local de destino: ");
        if (destino == null) {
            return;
        }

        origem = origem.trim();
        destino = destino.trim();
        if (origem.isEmpty() || destino.isEmpty()) {
            saida.println("Erro: informe os nomes de origem e destino.");
            return;
        }

        String origemCadastrada = localizarLocal(origem);
        if (origemCadastrada == null) {
            saida.println("Erro: local de origem inexistente no mapa: '" + origem + "'.");
            return;
        }
        String destinoCadastrado = localizarLocal(destino);
        if (destinoCadastrado == null) {
            saida.println("Erro: local de destino inexistente no mapa: '" + destino + "'.");
            return;
        }

        Rota<String> rota;
        try {
            rota = Dijkstra.calcular(grafo, origemCadastrada, destinoCadastrado);
        } catch (IllegalArgumentException e) {
            saida.println("Erro ao calcular entrega expressa: " + e.getMessage());
            return;
        }

        if (rota == null) {
            saida.println(
                "Nao existe rota ligando '" + origemCadastrada + "' a '" + destinoCadastrado + "'."
            );
            return;
        }

        saida.println("=== Entrega Expressa (Menor Caminho) ===");
        saida.println("Origem: " + origemCadastrada + " | Destino: " + destinoCadastrado);
        saida.println("Menor caminho: " + formatarSequencia(rota));
        exibirTrechos(rota, false);
        saida.println("Distancia total: " + formatarDistancia(rota.getDistanciaTotal()) + " km");
    }

    /**
     * Imprime cada trecho consecutivo da rota com a distancia da ligacao usada.
     * @param destacarVolta true na rota completa, para marcar o ultimo trecho como volta a loja
     */
    private void exibirTrechos(Rota<String> rota, boolean destacarVolta) {
        String[] passos = extrairPassos(rota);
        if (passos.length <= 1) {
            saida.println("Trechos: nenhum deslocamento necessario.");
            return;
        }

        if (destacarVolta && passos.length == 2 && String.CASE_INSENSITIVE_ORDER.compare(passos[0], passos[1]) == 0) {
            saida.println("Trechos: apenas a loja cadastrada (nenhum deslocamento necessario).");
            return;
        }

        saida.println("Trechos:");
        for (int i = 0; i < passos.length - 1; i++) {
            String de = passos[i];
            String para = passos[i + 1];
            float peso = grafo.pesoEntre(de, para);
            String sufixo = (destacarVolta && i == passos.length - 2) ? " [volta a loja]" : "";
            saida.println("  " + de + " -> " + para + " (" + formatarDistancia(peso) + " km)" + sufixo);
        }
    }

    /** Formata a rota como "A -> B -> C". */
    private String formatarSequencia(Rota<String> rota) {
        StringBuilder sb = new StringBuilder();
        boolean primeiro = true;
        for (String local : rota) {
            if (!primeiro) {
                sb.append(" -> ");
            }
            sb.append(local);
            primeiro = false;
        }
        return sb.toString();
    }

    /** Copia a rota para um vetor (duas passagens: contar e preencher) para acessar trechos por posicao. */
    private String[] extrairPassos(Rota<String> rota) {
        int quantidade = 0;
        for (String ignored : rota) {
            quantidade++;
        }
        String[] passos = new String[quantidade];
        int indice = 0;
        for (String local : rota) {
            passos[indice++] = local;
        }
        return passos;
    }

    /** Copia os nomes dos locais para um vetor, usado na listagem do mapa. */
    private String[] extrairVertices() {
        ListaEncadeada<String> lista = grafo.obterVertices();
        String[] locais = new String[lista.quantidadeNos()];
        int indice = 0;
        for (String local : lista) {
            locais[indice++] = local;
        }
        return locais;
    }

    /**
     * Procura o local ignorando maiusculas e minusculas.
     * @return o nome exatamente como foi cadastrado (ex.: "loja" -> "Loja"), ou null se nao existir
     */
    private String localizarLocal(String nome) {
        return grafo.obterVertices().pesquisar(nome);
    }

    /** Exibe o texto de pedido e le uma linha. Retorna null quando a entrada termina (fim do arquivo/Ctrl+Z). */
    private String lerLinha(String prompt) {
        saida.print(prompt);
        saida.flush();
        if (!entrada.hasNextLine()) {
            return null;
        }
        return entrada.nextLine();
    }

    /** Remove aspas externas, comuns quando o usuario cola um caminho copiado do Explorador do Windows. */
    private static String limparAspas(String texto) {
        if (texto == null) {
            return "";
        }
        String limpo = texto.trim();
        if (limpo.length() >= 2) {
            char inicio = limpo.charAt(0);
            char fim = limpo.charAt(limpo.length() - 1);
            if ((inicio == '"' && fim == '"') || (inicio == '\'' && fim == '\'')) {
                return limpo.substring(1, limpo.length() - 1).trim();
            }
        }
        return limpo;
    }

    /**
     * Formata distancias sem casas decimais desnecessarias (80 em vez de 80.0; 22.1 em vez de 22.0999999).
     * Usa no maximo 4 casas, o que tambem esconde o arredondamento da soma de valores float.
     */
    static String formatarDistancia(double valor) {
        if (valor == Math.rint(valor) && Math.abs(valor) < Long.MAX_VALUE) {
            return Long.toString((long) valor);
        }
        String texto = String.format(Locale.US, "%.4f", valor);
        int fim = texto.length();
        while (fim > 0 && texto.charAt(fim - 1) == '0') {
            fim--;
        }
        if (fim > 0 && texto.charAt(fim - 1) == '.') {
            fim--;
        }
        return texto.substring(0, fim);
    }
}
