package leitura;

/** Excecao lancada quando o arquivo de entrada possui formato ou dados invalidos. */
public class ArquivoInvalidoException extends Exception {
    private static final long serialVersionUID = 1L;
    private final int numeroLinha;

    /** Erro que nao se refere a uma linha especifica (por exemplo, arquivo sem locais). */
    public ArquivoInvalidoException(String mensagem) {
        this(-1, mensagem);
    }

    /** Erro em uma linha do arquivo; a mensagem final recebe o prefixo "Linha N: ". */
    public ArquivoInvalidoException(int numeroLinha, String mensagem) {
        super(numeroLinha > 0 ? "Linha " + numeroLinha + ": " + mensagem : mensagem);
        this.numeroLinha = numeroLinha;
    }

    /** @return numero da linha com erro, ou -1 quando o erro e do arquivo como um todo */
    public int getNumeroLinha() {
        return numeroLinha;
    }
}
