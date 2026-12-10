package semantico.errores;

public record ErrorSemantico(

        String descripcion,

        int linea,

        int columna

) {
}
