package ast.y;

import ast.Ast;
import java.util.List;

public final class AstY {
    private AstY() {}

    public record ProgramaY(List<Estructura> estructuras, List<Funcion> funciones, Ast.Posicion posicion)
            implements Ast.Nodo {
        public ProgramaY {
            estructuras = List.copyOf(estructuras);
            funciones = List.copyOf(funciones);
        }
    }

    public record Estructura(String nombre, List<Atributo> atributos, Ast.Posicion posicion)
            implements Ast.Sentencia {
        public Estructura { atributos = List.copyOf(atributos); }
    }

    public record Atributo(String tipo, String nombre, List<Ast.Expresion> dimensiones, Ast.Posicion posicion)
            implements Ast.Nodo {
        public Atributo { dimensiones = List.copyOf(dimensiones); }
        public Atributo(String tipo, String nombre, Ast.Posicion posicion) {
            this(tipo, nombre, List.of(), posicion);
        }
    }

    public enum Forma { VALOR, ARREGLO, ESTRUCTURA }

    public record Parametro(String tipo, String nombre, Forma forma, Ast.Posicion posicion)
            implements Ast.Nodo {}

    public record Funcion(String nombre, List<Parametro> parametros, String tipoRetorno,
                          Ast.Bloque cuerpo, Ast.Posicion posicion) implements Ast.Nodo {
        public Funcion { parametros = List.copyOf(parametros); }
    }

    public record Retornar(Ast.Expresion valor, Ast.Posicion posicion) implements Ast.Sentencia {}
    public record Leer(Ast.Posicion posicion) implements Ast.Expresion, Ast.Sentencia {}

    public record Arreglo(String nombre, String tipo, List<Ast.Expresion> dimensiones,
                          Ast.Expresion inicializador, Ast.Posicion posicion) implements Ast.Declaracion {
        public Arreglo { dimensiones = List.copyOf(dimensiones); }
    }

    public record Elegir(Ast.Expresion selector, List<Caso> casos, Ast.Bloque siempre,
                         Ast.Posicion posicion) implements Ast.Sentencia {
        public Elegir { casos = List.copyOf(casos); }
    }

    public record Caso(Ast.Expresion valor, Ast.Bloque cuerpo, Ast.Posicion posicion) implements Ast.Nodo {}
}
