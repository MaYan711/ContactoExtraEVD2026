package analisis;

/** Conserva la posición de ANTLR en coordenadas de editor, desde 1. */
public final class ErrorEntrada extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;
    private final int linea;
    private final int columna;

    public ErrorEntrada(int linea, int columna, String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.linea = linea;
        this.columna = columna;
    }

    public int linea() { return linea; }
    public int columna() { return columna; }
}
