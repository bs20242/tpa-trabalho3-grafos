package app;

import java.util.Scanner;

/** Ponto de entrada do aplicativo de linha de comando para planejamento de entregas. */
public class Aplicativo {
    public static void main(String[] args) {
        Scanner entrada = new Scanner(System.in);
        MenuEntregas menu = new MenuEntregas(entrada, System.out);
        if (args.length > 0 && args[0] != null && !args[0].trim().isEmpty()) {
            menu.carregarArquivoInicial(args[0]);
        }
        menu.executar();
    }
}
