package ast.z;

import ast.Ast;
import ast.Ast.Nodo;
import ast.Ast.Posicion;
import java.util.List;

public final class AstZ {
    private AstZ() {}

    public interface Miembro extends Nodo {}

    public record ProgramaZ(Paquete paquete, List<Importacion> importaciones,
                            Clase clase, Posicion posicion) implements Nodo {
        public ProgramaZ { importaciones = List.copyOf(importaciones); }
    }

    public record Paquete(String nombre, Posicion posicion) implements Nodo {}
    public record Importacion(String ruta, boolean comodin, Posicion posicion) implements Nodo {}

    public record Clase(String nombre, boolean publica, String superclase,
                        List<Miembro> miembros, Posicion posicion) implements Nodo {
        public Clase { miembros = List.copyOf(miembros); }
    }

    public record Atributo(String acceso, String tipo, String nombre,
                           Nodo inicializador, Posicion posicion) implements Miembro {}

    public record Parametro(String tipo, String nombre, Posicion posicion) implements Nodo {}

    public record Constructor(String acceso, String nombre, List<Parametro> parametros,
                              Ast.Bloque bloque, Posicion posicion) implements Miembro {
        public Constructor { parametros = List.copyOf(parametros); }
    }

    public record Metodo(String acceso, String tipoRetorno, String nombre, boolean sobrescribe,
                         List<Parametro> parametros, Ast.Bloque bloque, Posicion posicion) implements Miembro {
        public Metodo { parametros = List.copyOf(parametros); }
    }

    public record Rama(String etiqueta, List<Nodo> hijos, Posicion posicion) implements Nodo {
        public Rama { hijos = List.copyOf(hijos); }
    }

    public record Instruccion(Nodo contenido, Posicion posicion) implements Ast.Sentencia {}

    public record Ternaria(Ast.Expresion condicion, Ast.Expresion siVerdadero,
                           Ast.Expresion siFalso, Posicion posicion) implements Ast.Expresion {}

    public record AsignacionCompuesta(String operador, Ast.Expresion destino,
                                      Ast.Expresion valor, Posicion posicion) implements Ast.Expresion {}

    public record NuevoArreglo(String tipo, List<Ast.Expresion> dimensiones,
                               Posicion posicion) implements Ast.Expresion {
        public NuevoArreglo { dimensiones = List.copyOf(dimensiones); }
    }
}
