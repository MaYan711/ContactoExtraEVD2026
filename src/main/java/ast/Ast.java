package ast;

import semantico.tipos.TipoDato;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

public final class Ast {
    private Ast() {}

    public record Posicion(int linea, int columna, java.nio.file.Path archivo) {
        public Posicion(int linea, int columna) {
            this(linea, columna, null);
        }
    }

    public interface Nodo {
        Posicion posicion();
    }

    public interface Sentencia extends Nodo {}

    public interface Expresion extends Nodo {}

    public record Importacion(String ruta, Posicion posicion) implements Nodo {}

    public record ProgramaPig(
            List<Importacion> importaciones,
            List<Declaracion> globales,
            List<Sentencia> sentencias,
            Posicion posicion)
            implements Nodo {
        public ProgramaPig {
            importaciones = List.copyOf(importaciones);
            globales = List.copyOf(globales);
            sentencias = List.copyOf(sentencias);
        }

        public ProgramaPig(List<Declaracion> g, List<Sentencia> s, Posicion p) {
            this(List.of(), g, s, p);
        }

        public ProgramaPig(List<Sentencia> s, Posicion p) {
            this(List.of(), List.of(), s, p);
        }
    }

    public record DeclaracionVariable(
            String nombre, TipoDato tipo, Expresion inicializador, Posicion posicion)
            implements Declaracion {}

    public record Asignacion(String nombre, Expresion valor, Posicion posicion)
            implements Sentencia, Expresion {}

    public record Impresion(List<Expresion> valores, Posicion posicion) implements Sentencia {
        public Impresion {
            valores = List.copyOf(valores);
        }
    }

    public record Bloque(List<Sentencia> sentencias, Posicion posicion) implements Nodo {
        public Bloque {
            sentencias = List.copyOf(sentencias);
        }
    }

    public record Si(
            Expresion condicion, Bloque cuerpo, List<Aliter> alternativas, Posicion posicion)
            implements Sentencia {
        public Si {
            alternativas = List.copyOf(alternativas);
        }
    }

    public record Aliter(Expresion condicion, Bloque cuerpo, Posicion posicion) implements Nodo {}

    public record Mientras(Expresion condicion, Bloque cuerpo, Posicion posicion)
            implements Sentencia {}

    public record HacerMientras(Bloque cuerpo, Expresion condicion, Posicion posicion)
            implements Sentencia {}

    public record Para(
            Nodo inicio,
            Expresion condicion,
            Expresion actualizacion,
            Bloque cuerpo,
            Posicion posicion)
            implements Sentencia {}

    public record Interrupcion(String palabra, Posicion posicion) implements Sentencia {}

    public record Cambio(String operador, Expresion operando, boolean prefijo, Posicion posicion)
            implements Expresion, Sentencia {}

    public record OperacionBinaria(
            Expresion izquierda, String operador, Expresion derecha, Posicion posicion)
            implements Expresion {}

    public record OperacionUnaria(String operador, Expresion operando, Posicion posicion)
            implements Expresion {}

    public record Entero(BigInteger valor, Posicion posicion) implements Expresion {}

    public record Decimal(BigDecimal valor, Posicion posicion) implements Expresion {}

    public record Texto(String lexema, Posicion posicion) implements Expresion {}

    public record Caracter(String lexema, Posicion posicion) implements Expresion {}

    public record Booleano(boolean valor, Posicion posicion) implements Expresion {}

    public record Identificador(String nombre, Posicion posicion) implements Expresion {}

    public interface Declaracion extends Sentencia {}

    public record VariableNominal(
            String nombre, String tipo, Expresion inicializador, Posicion posicion)
            implements Declaracion {}

    public record Arreglo(
            String nombre,
            String tipo,
            List<Expresion> dimensiones,
            Inicializador valores,
            Posicion posicion)
            implements Declaracion {
        public Arreglo {
            dimensiones = List.copyOf(dimensiones);
        }
    }

    public record Inicializador(List<Expresion> elementos, Posicion posicion) implements Expresion {
        public Inicializador {
            elementos = List.copyOf(elementos);
        }
    }

    public record Nulo(Posicion posicion) implements Expresion {}

    public record Nuevo(String clase, List<Expresion> argumentos, Posicion posicion)
            implements Expresion {
        public Nuevo {
            argumentos = List.copyOf(argumentos);
        }
    }

    public record Campo(Expresion base, String nombre, Posicion posicion) implements Expresion {}

    public record Indice(Expresion base, Expresion indice, Posicion posicion)
            implements Expresion {}

    public record Llamada(Expresion destino, List<Expresion> argumentos, Posicion posicion)
            implements Expresion, Sentencia {
        public Llamada {
            argumentos = List.copyOf(argumentos);
        }
    }

    public record Escritura(Expresion destino, Expresion valor, Posicion posicion)
            implements Expresion, Sentencia {}

    public record Lectura(Expresion destino, Posicion posicion) implements Sentencia {}

    public record Evaluar(Expresion valor, Posicion posicion) implements Sentencia {}
}
