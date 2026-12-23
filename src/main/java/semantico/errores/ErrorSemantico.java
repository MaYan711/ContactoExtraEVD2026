package semantico.errores;

import ast.Ast;
import java.nio.file.Path;

public record ErrorSemantico(String descripcion, int linea, int columna, Path archivo) {
    public ErrorSemantico(String descripcion, int linea, int columna) {
        this(descripcion, linea, columna, null);
    }

    public ErrorSemantico(String descripcion, Ast.Posicion posicion) {
        this(descripcion, posicion.linea(), posicion.columna(), posicion.archivo());
    }
}
