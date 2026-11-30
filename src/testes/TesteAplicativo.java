package testes;

import app.MenuEntregas;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Testes do menu com entrada simulada: fluxo completo sobre o arquivo de exemplo,
 * inclusao de local e ligacao, erros de arquivo e de local e limite de 10 locais.
 * Execute a partir da raiz do projeto: java -ea -cp bin testes.TesteAplicativo
 */
public class TesteAplicativo {
    public static void main(String[] args) throws Exception {
        boolean habilitadas = false;
        assert habilitadas = true;
        if (!habilitadas) throw new IllegalStateException("Execute com -ea.");

        testarFluxoCompletoPeloMenu();
        testarErrosELimiteDeLocais();
        System.out.println("TesteAplicativo: todos os testes passaram.");
    }

    private static void testarFluxoCompletoPeloMenu() throws Exception {
        String entradaSimulada = String.join("\n",
            "1", "dados/exemplo_entregas.csv",
            "5", "Loja",
            "6", "Loja",
            "7", "A", "B",
            "3", "D",
            "4", "C", "D", "5",
            "7", "Loja", "D",
            "6", "Loja",
            "0"
        ) + "\n";

        String saida = executarMenu(entradaSimulada);
        assert saida.contains("Arquivo carregado com sucesso: dados/exemplo_entregas.csv");
        assert saida.contains("Caminhamento em largura a partir de 'Loja'");
        assert saida.contains("Distancia total: 80 km");
        assert saida.contains("[volta a loja]");
        assert saida.contains("Menor caminho: A -> Loja -> B");
        assert saida.contains("Distancia total: 25 km");
        assert saida.contains("Local 'D' adicionado com sucesso");
        assert saida.contains("Ligacao adicionada: C <-> D (5 km)");
        assert saida.contains("Menor caminho: Loja -> C -> D");
        assert saida.contains("Nao existe rota completa que saia de 'Loja'");
    }

    private static void testarErrosELimiteDeLocais() throws Exception {
        StringBuilder entrada = new StringBuilder();
        // Arquivo inexistente
        entrada.append("1\ndados/nao_existe.csv\n");
        // Adiciona 11 locais (L0..L10) conectados em cadeia
        for (int i = 0; i < 11; i++) {
            entrada.append("3\nL").append(i).append("\n");
        }
        for (int i = 0; i < 10; i++) {
            entrada.append("4\nL").append(i).append("\nL").append(i + 1).append("\n2\n");
        }
        // Local inexistente no BFS
        entrada.append("5\nInexistente\n");
        // Rota completa deve recusar por exceder 10 locais
        entrada.append("6\n");
        // Entrega expressa deve funcionar normalmente com 11 locais
        entrada.append("7\nL0\nL10\n");
        // Adiciona local isolado e testa ausencia de rota no Dijkstra
        entrada.append("3\nIlha\n");
        entrada.append("7\nL0\nIlha\n");
        entrada.append("0\n");

        String saida = executarMenu(entrada.toString());
        assert saida.contains("Erro ao abrir/ler o arquivo");
        assert saida.contains("Erro: local inexistente no mapa: 'Inexistente'");
        assert saida.contains("Erro: limite de locais excedido para a rota completa");
        assert saida.contains("Distancia total: 20 km");
        assert saida.contains("Nao existe rota ligando 'L0' a 'Ilha'");
    }

    private static String executarMenu(String entradaSimulada) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream saida = new PrintStream(buffer, true, "UTF-8");
        MenuEntregas menu = new MenuEntregas(new Scanner(entradaSimulada), saida);
        menu.executar();
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }
}
