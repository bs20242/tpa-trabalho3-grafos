package leitura;

/** Excecao lancada quando o arquivo de entrada possui formato ou dados invalidos. */
public class ArquivoInvalidoException extends Exception {
    private static final long serialVersionUID = 1L;
    private final int numeroLinha;

    public ArquivoInvalidoException(String mensagem) {
        this(-1, mensagem);
    }

    public ArquivoInvalidoException(int numeroLinha, String mensagem) {
        super(numeroLinha > 0 ? "Linha " + numeroLinha + ": " + mensagem : mensagem);
        this.numeroLinha = numeroLinha;
    }

    public int getNumeroLinha() {
        return numeroLinha;
    }
}
