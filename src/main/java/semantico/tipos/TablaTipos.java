package semantico.tipos;

public final class TablaTipos {

    public TipoDato obtenerTipoResultado(
            TipoDato izquierdo,
            String operador,
            TipoDato derecho
    ) {

        if (izquierdo == TipoDato.ERROR
                || derecho == TipoDato.ERROR) {
            return TipoDato.ERROR;
        }

        return switch (operador) {

            case "+" ->
                    validarSuma(izquierdo, derecho);

            case "-", "*", "/", "%" ->
                    validarAritmetica(izquierdo, derecho);

            case "<", ">", "<=", ">=" ->
                    validarRelacional(izquierdo, derecho);

            case "==", "!=" ->
                    validarIgualdad(izquierdo, derecho);

            case "&&", "||" ->
                    validarLogica(izquierdo, derecho);

            default -> TipoDato.ERROR;
        };
    }

    private TipoDato validarSuma(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (izquierdo.esCadena() || derecho.esCadena()) {

            if (esConcatenable(izquierdo)
                    && esConcatenable(derecho)) {

                return TipoDato.CADENA;
            }

            return TipoDato.ERROR;
        }

        return validarAritmetica(izquierdo, derecho);
    }

    private boolean esConcatenable(TipoDato tipo) {

        return switch (tipo) {

            case ENTERO, DECIMAL, CADENA,
                 CARACTER, BOOLEANO -> true;

            default -> false;
        };
    }

    private TipoDato validarAritmetica(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (!izquierdo.esNumerico()
                || !derecho.esNumerico()) {

            return TipoDato.ERROR;
        }

        if (izquierdo == TipoDato.DECIMAL
                || derecho == TipoDato.DECIMAL) {

            return TipoDato.DECIMAL;
        }

        return TipoDato.ENTERO;
    }

    private TipoDato validarRelacional(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (izquierdo.esNumerico()
                && derecho.esNumerico()) {

            return TipoDato.BOOLEANO;
        }

        return TipoDato.ERROR;
    }

    private TipoDato validarIgualdad(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (izquierdo == TipoDato.VACIO
                || derecho == TipoDato.VACIO) {

            return TipoDato.ERROR;
        }

        if (izquierdo == derecho) {
            return TipoDato.BOOLEANO;
        }

        if (izquierdo.esNumerico()
                && derecho.esNumerico()) {

            return TipoDato.BOOLEANO;
        }

        return TipoDato.ERROR;
    }

    private TipoDato validarLogica(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (izquierdo.esBooleano()
                && derecho.esBooleano()) {

            return TipoDato.BOOLEANO;
        }

        return TipoDato.ERROR;
    }

    public TipoDato obtenerTipoUnario(
            String operador,
            TipoDato tipo
    ) {

        return switch (operador) {

            case "!" -> tipo.esBooleano()
                    ? TipoDato.BOOLEANO
                    : TipoDato.ERROR;

            case "+", "-" -> tipo.esNumerico()
                    ? tipo
                    : TipoDato.ERROR;

            default -> TipoDato.ERROR;
        };
    }

    public boolean esAsignable(
            TipoDato destino,
            TipoDato origen
    ) {

        if (destino == TipoDato.ERROR
                || origen == TipoDato.ERROR
                || destino == TipoDato.VACIO
                || origen == TipoDato.VACIO) {

            return false;
        }

        if (destino == origen) {
            return true;
        }

        return destino == TipoDato.DECIMAL
                && origen == TipoDato.ENTERO;
    }
}