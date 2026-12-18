package semantico.tipos;

public enum TipoDato {

    ENTERO,
    DECIMAL,
    CADENA,
    CARACTER,
    BOOLEANO,
    VACIO,
    NULO,
    ERROR;

    public boolean esNumerico() {
        return this == ENTERO || this == DECIMAL;
    }

    public boolean esBooleano() {
        return this == BOOLEANO;
    }

    public boolean esCadena() {
        return this == CADENA;
    }

    public static TipoDato desdePig(String tipo) {
        if (tipo == null) {
            return ERROR;
        }

        return switch (tipo) {
            case "numerus" -> ENTERO;
            case "decimalis" -> DECIMAL;
            case "textum" -> CADENA;
            case "littera" -> CARACTER;
            case "bool" -> BOOLEANO;
            default -> ERROR;
        };
    }

    public static TipoDato desdeY(String tipo) {
        if (tipo == null) {
            return ERROR;
        }

        return switch (tipo) {
            case "entero" -> ENTERO;
            case "flotante" -> DECIMAL;
            case "cadena" -> CADENA;
            case "caracter" -> CARACTER;
            case "bool" -> BOOLEANO;
            default -> ERROR;
        };
    }

    public static TipoDato desdeZetariano(String tipo) {
        if (tipo == null) {
            return ERROR;
        }

        return switch (tipo) {
            case "int" -> ENTERO;
            case "double" -> DECIMAL;
            case "String" -> CADENA;
            case "char" -> CARACTER;
            case "boolean" -> BOOLEANO;
            case "void" -> VACIO;
            default -> ERROR;
        };
    }
}