package ir;

public record Cuarteta(
        String operador,
        String argumento1,
        String argumento2,
        String resultado
) {

    public Cuarteta {
        operador = normalizar(operador);
        argumento1 = normalizar(argumento1);
        argumento2 = normalizar(argumento2);
        resultado = normalizar(resultado);

        if (operador.isBlank()) {
            throw new IllegalArgumentException(
                    "El operador de la cuarteta no puede estar vacío."
            );
        }
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor;
    }

    public String formatoC3D() {
        return "("
                + operador
                + ", "
                + argumento1
                + ", "
                + argumento2
                + ", "
                + resultado
                + ")";
    }

    @Override
    public String toString() {
        return formatoC3D();
    }
}