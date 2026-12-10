package ast.y;

import ast.Ast;
import java.util.List;

public final class AstY {

    private AstY() {
    }

    public record ProgramaY(
            List<Estructura> estructuras,
            List<Funcion> funciones,
            Ast.Posicion posicion
    ) implements Ast.Nodo {

        public ProgramaY {
            estructuras = List.copyOf(estructuras);
            funciones = List.copyOf(funciones);
        }
    }

    public record Estructura(
            String nombre,
            List<Atributo> atributos,
            Ast.Posicion posicion
    ) implements Ast.Nodo {

        public Estructura {
            atributos = List.copyOf(atributos);
        }
    }

    public record Atributo(
            String tipo,
            String nombre,
            Ast.Posicion posicion
    ) implements Ast.Nodo {
    }

    public record Funcion(
            String nombre,
            List<Parametro> parametros,
            String tipoRetorno,
            Ast.Bloque cuerpo,
            Ast.Posicion posicion
    ) implements Ast.Nodo {

        public Funcion {
            parametros = List.copyOf(parametros);
        }
    }

    public enum Forma {
        VALOR,
        ARREGLO,
        ESTRUCTURA
    }

    public record Parametro(
            String tipo,
            String nombre,
            Forma forma,
            Ast.Posicion posicion
    ) implements Ast.Nodo {
    }

    public record Retornar(
            Ast.Expresion valor,
            Ast.Posicion posicion
    ) implements Ast.Sentencia {
    }
}