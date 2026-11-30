package testes;

import app.MenuEntregas;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Testes de integracao executados pelo menu, como um usuario faria no CMD.
 *
 * Cada cenario carrega um dos arquivos da pasta dados/, digita as opcoes do menu
 * e confere a saida. Os valores esperados (distancias e caminhos) foram calculados
 * de forma independente, por forca bruta (todas as ordens de visita) e pelo
 * algoritmo de Floyd-Warshall, e nao copiados da saida do proprio programa.
 * Todos os menores caminhos usados aqui sao unicos, entao a sequencia exibida
 * nao depende da ordem em que os vizinhos sao explorados.
 *
 * Execute a partir da pasta raiz do projeto: java -ea -cp bin testes.TesteIntegracao
 */
public class TesteIntegracao {
    public static void main(String[] args) throws Exception {
        // Garante que os asserts estao ativos; sem -ea nenhuma verificacao seria feita.
        boolean habilitadas = false;
        assert habilitadas = true;
        if (!habilitadas) throw new IllegalStateException("Execute com -ea.");

        testarMapaDaSerra();
        testarMapaAcimaDoLimite();
        testarInclusaoDeLocaisAposLeitura();
        testarArquivoInvalidoPreservaMapaAnterior();
        System.out.println("TesteIntegracao: todos os testes passaram.");
    }

    /** Mapa com 10 locais (limite da rota completa) e varios menores caminhos indiretos. */
    private static void testarMapaDaSerra() throws Exception {
        String saida = executarMenu(
            "1", "dados/entregas_serra.csv",
            "6", "loja",                                   // nome digitado em minusculas
            "7", "Serra Sede", "Manguinhos",
            "7", "Jacaraipe", "Valparaiso",
            "7", "Loja", "Novo Horizonte",                 // nao ha ligacao direta
            "7", "Colina de Laranjeiras", "Carapina",
            "7", "Loja", "Serra Sede",                     // a ligacao direta e a menor
            "0"
        );

        assert saida.contains("Arquivo carregado com sucesso: dados/entregas_serra.csv");
        assert saida.contains("Mapa atual: 10 local(is), 17 ligacao(oes)");

        // Rota completa: 52 km. Existem duas ordens otimas, uma o inverso da outra.
        String ida = "Loja -> Colina de Laranjeiras -> Serra Sede -> Barcelona -> Feu Rosa -> Jacaraipe"
            + " -> Manguinhos -> Carapina -> Novo Horizonte -> Valparaiso -> Loja";
        String volta = "Loja -> Valparaiso -> Novo Horizonte -> Carapina -> Manguinhos -> Jacaraipe"
            + " -> Feu Rosa -> Barcelona -> Serra Sede -> Colina de Laranjeiras -> Loja";
        assert saida.contains(ida) || saida.contains(volta);
        assert saida.contains("Distancia total: 52 km");
        assert saida.contains("[volta a loja]");

        // Entregas expressas (Dijkstra).
        assert saida.contains("Menor caminho: Serra Sede -> Barcelona -> Feu Rosa -> Jacaraipe -> Manguinhos");
        assert saida.contains("Distancia total: 22.1 km");
        assert saida.contains("Menor caminho: Jacaraipe -> Feu Rosa -> Barcelona -> Valparaiso");
        assert saida.contains("Distancia total: 10.7 km");
        assert saida.contains("Menor caminho: Loja -> Valparaiso -> Novo Horizonte");
        assert saida.contains("Distancia total: 8.2 km");
        assert saida.contains("Menor caminho: Colina de Laranjeiras -> Loja -> Carapina");
        assert saida.contains("Distancia total: 8.9 km");
        assert saida.contains("Menor caminho: Loja -> Serra Sede\n");
        assert saida.contains("Distancia total: 10.5 km");
    }

    /** Com 16 locais a rota completa e recusada, mas a entrega expressa continua funcionando. */
    private static void testarMapaAcimaDoLimite() throws Exception {
        String saida = executarMenu(
            "1", "dados/entregas_serra_ampliado.csv",
            "6",
            "7", "Serra Sede", "Bicanga",
            "7", "Nova Almeida", "Bicanga",
            "7", "Loja", "Andre Carloni",
            "0"
        );

        assert saida.contains("Mapa atual: 16 local(is), 28 ligacao(oes)");
        assert saida.contains("Aviso: o mapa possui 16 locais.");
        assert saida.contains("Erro: limite de locais excedido para a rota completa (16 locais cadastrados");
        assert saida.contains("Menor caminho: Serra Sede -> Civit II -> Andre Carloni -> Novo Horizonte -> Carapina -> Bicanga");
        assert saida.contains("Distancia total: 20.3 km");
        assert saida.contains("Menor caminho: Nova Almeida -> Jacaraipe -> Manguinhos -> Bicanga");
        assert saida.contains("Distancia total: 18 km");
        assert saida.contains("Menor caminho: Loja -> Valparaiso -> Novo Horizonte -> Andre Carloni");
        assert saida.contains("Distancia total: 10.4 km");
    }

    /**
     * Requisito do enunciado: depois de ler o arquivo, o usuario acrescenta locais e
     * ligacoes pelo menu e volta a executar o processamento principal.
     * O mapa lido e uma arvore com um local isolado, portanto nao tem rota completa.
     * As inclusoes formam o ciclo Loja-Centro-Bairro Sul-Distrito Industrial-
     * Sitio Isolado-Vila Nova-Bairro Norte-Loja (29.5 km), o unico possivel.
     */
    private static void testarInclusaoDeLocaisAposLeitura() throws Exception {
        String saida = executarMenu(
            "1", "dados/entregas_sem_rota_completa.csv",
            "5", "Loja",
            "6", "Loja",
            "7", "Loja", "Sitio Isolado",
            "7", "Bairro Norte", "Distrito Industrial",
            // Inclusoes feitas pelo menu, apos a leitura do arquivo.
            "3", "Vila Nova",
            "4", "Distrito Industrial", "Sitio Isolado", "5",
            "4", "Sitio Isolado", "Vila Nova", "4",
            "4", "Vila Nova", "Bairro Norte", "3,5",       // o menu aceita virgula decimal
            "4", "Bairro Norte", "Loja", "6",
            "6", "Loja",
            "7", "Loja", "Sitio Isolado",
            "0"
        );

        // Antes das inclusoes.
        assert saida.contains("Locais alcancaveis: [Loja, Centro, Bairro Sul, Bairro Norte, Distrito Industrial]");
        assert saida.contains("Nao existe rota completa que saia de 'Loja'");
        assert saida.contains("Nao existe rota ligando 'Loja' a 'Sitio Isolado'.");
        assert saida.contains("Menor caminho: Bairro Norte -> Centro -> Bairro Sul -> Distrito Industrial");
        assert saida.contains("Distancia total: 12.5 km");

        // Inclusoes.
        assert saida.contains("Local 'Vila Nova' adicionado com sucesso. Total de locais: 7.");
        assert saida.contains("Ligacao adicionada: Distrito Industrial <-> Sitio Isolado (5 km).");
        assert saida.contains("Ligacao adicionada: Vila Nova <-> Bairro Norte (3.5 km).");
        assert saida.contains("Mapa atual: 7 local(is), 8 ligacao(oes)");

        // Depois das inclusoes, a rota completa passa a existir e o local isolado fica acessivel.
        String ida = "Loja -> Centro -> Bairro Sul -> Distrito Industrial -> Sitio Isolado -> Vila Nova -> Bairro Norte -> Loja";
        String volta = "Loja -> Bairro Norte -> Vila Nova -> Sitio Isolado -> Distrito Industrial -> Bairro Sul -> Centro -> Loja";
        assert saida.contains(ida) || saida.contains(volta);
        assert saida.contains("Distancia total: 29.5 km");
        assert saida.contains("Menor caminho: Loja -> Bairro Norte -> Vila Nova -> Sitio Isolado");
        assert saida.contains("Distancia total: 13.5 km");
    }

    /** Um arquivo com erro e rejeitado com o numero da linha e o mapa carregado antes e mantido. */
    private static void testarArquivoInvalidoPreservaMapaAnterior() throws Exception {
        String saida = executarMenu(
            "1", "dados/entregas_serra.csv",
            "1", "dados/exemplo_invalido.csv",
            "6", "Loja",
            "0"
        );

        String erro = "Erro: arquivo invalido - Linha 5: distancia invalida '3,5'. Use ponto decimal (ex.: 12.5).";
        assert saida.contains(erro);
        // Depois do erro, o menu continua mostrando o mapa anterior e a rota continua sendo calculada sobre ele.
        int posicaoErro = saida.indexOf(erro);
        assert saida.indexOf("Mapa atual: 10 local(is), 17 ligacao(oes) | Arquivo: dados/entregas_serra.csv", posicaoErro) > posicaoErro;
        assert saida.indexOf("Distancia total: 52 km", posicaoErro) > posicaoErro;
    }

    /** Executa o menu com as linhas informadas como se fossem digitadas e devolve tudo que foi impresso. */
    private static String executarMenu(String... linhas) throws Exception {
        String entradaSimulada = String.join("\n", linhas) + "\n";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream saida = new PrintStream(buffer, true, "UTF-8");
        MenuEntregas menu = new MenuEntregas(new Scanner(entradaSimulada), saida);
        menu.executar();
        // Normaliza quebras de linha para que as verificacoes funcionem no Windows e no Linux.
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
