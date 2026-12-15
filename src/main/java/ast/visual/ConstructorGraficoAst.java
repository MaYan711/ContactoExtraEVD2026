package ast.visual;

import static ast.visual.NodoGrafico.Tipo.*;

import ast.Ast.*;
import ast.y.AstY;
import ast.z.AstZ;

public class ConstructorGraficoAst {
    private enum Lenguaje { PIG, Y, Z }
    private final Lenguaje lenguaje;

    public ConstructorGraficoAst() {
        this(Lenguaje.PIG);
    }

    private ConstructorGraficoAst(Lenguaje lenguaje) {
        this.lenguaje = lenguaje;
    }

    private NodoGrafico programaY(AstY.ProgramaY programa) {
        var raiz = new NodoGrafico("ProgramaY", RAIZ);
        for (var estructura : programa.estructuras()) raiz.agregarHijo(construir(estructura));
        for (var funcion : programa.funciones()) raiz.agregarHijo(construir(funcion));
        return raiz;
    }

    private NodoGrafico grupo(String nombre, Nodo... hijos) {
        NodoGrafico padre = new NodoGrafico(nombre, BLOQUE);
        for (Nodo hijo : hijos) {
            if (hijo != null) padre.agregarHijo(construir(hijo));
        }
        return padre;
    }

    private NodoGrafico operador(String nombre, Expresion... valores) {
        NodoGrafico n = new NodoGrafico(nombre, OPERADOR);
        for (var v : valores) n.agregarHijo(construir(v));
        return n;
    }

    public NodoGrafico construir(Nodo nodo) {
        return switch (nodo) {
            case ast.z.AstZ.ProgramaZ programa -> {
                if (lenguaje != Lenguaje.Z) yield new ConstructorGraficoAst(Lenguaje.Z).construir(programa);
                var raiz = new NodoGrafico("ProgramaZ", RAIZ);
                if (programa.paquete() != null) raiz.agregarHijo(construir(programa.paquete()));
                for (var entrada : programa.importaciones()) raiz.agregarHijo(construir(entrada));
                raiz.agregarHijo(construir(programa.clase()));
                yield raiz;
            }
            case ast.z.AstZ.Paquete p -> new NodoGrafico("package " + p.nombre(), INSTRUCCION);
            case ast.z.AstZ.Importacion i -> new NodoGrafico("import " + i.ruta() + (i.comodin() ? ".*" : ""), INSTRUCCION);
            case ast.z.AstZ.Clase c -> {
                var padre = grupo((c.publica() ? "public class " : "class ") + c.nombre());
                if (c.superclase() != null) padre.agregarHijo(new NodoGrafico("extends " + c.superclase(), TIPO));
                for (var miembro : c.miembros()) padre.agregarHijo(construir(miembro));
                yield padre;
            }
            case AstZ.Atributo a -> {
                var n = grupo("Atributo " + a.nombre());
                if (a.acceso() != null) n.agregarHijo(new NodoGrafico(a.acceso(), INSTRUCCION));
                n.agregarHijo(new NodoGrafico(a.tipo(), TIPO));
                if (a.inicializador() != null) n.agregarHijo(construir(a.inicializador()));
                yield n;
            }
            case AstZ.Parametro p -> new NodoGrafico("Parametro " + p.tipo() + " " + p.nombre(), TIPO);
            case AstZ.Constructor c -> {
                var n = grupo("Constructor " + c.nombre());
                if (c.acceso() != null) n.agregarHijo(new NodoGrafico(c.acceso(), INSTRUCCION));
                for (var p : c.parametros()) n.agregarHijo(construir(p));
                n.agregarHijo(construir(c.bloque()));
                yield n;
            }
            case AstZ.Metodo m -> {
                var n = grupo("Metodo " + m.nombre());
                if (m.sobrescribe()) n.agregarHijo(new NodoGrafico("@Override", INSTRUCCION));
                if (m.acceso() != null) n.agregarHijo(new NodoGrafico(m.acceso(), INSTRUCCION));
                for (var p : m.parametros()) n.agregarHijo(construir(p));
                n.agregarHijo(new NodoGrafico("-> " + m.tipoRetorno(), TIPO));
                n.agregarHijo(construir(m.bloque()));
                yield n;
            }
            case AstZ.Ternaria t -> grupo("?:", t.condicion(), t.siVerdadero(), t.siFalso());
            case AstZ.AsignacionCompuesta a -> grupo(a.operador(), a.destino(), a.valor());
            case AstZ.NuevoArreglo a -> {
                var n = grupo("new " + a.tipo());
                for (var dimension : a.dimensiones()) n.agregarHijo(grupo("Dimension", dimension));
                yield n;
            }
            case AstZ.Instruccion i -> construir(i.contenido());
            case AstZ.Rama r -> {
                var n = grupo(r.etiqueta());
                for (var hijo : r.hijos()) n.agregarHijo(construir(hijo));
                yield n;
            }
            case AstY.ProgramaY programa -> new ConstructorGraficoAst(Lenguaje.Y).programaY(programa);
            case AstY.Estructura estructura -> {
                var padre = grupo("estructura " + estructura.nombre());
                for (var atributo : estructura.atributos()) padre.agregarHijo(construir(atributo));
                yield padre;
            }
            case AstY.Atributo atributo -> {
                var nodoAtributo = new NodoGrafico(atributo.tipo() + " " + atributo.nombre(), TIPO);
                for (var dimension : atributo.dimensiones()) nodoAtributo.agregarHijo(grupo("Dimension", dimension));
                yield nodoAtributo;
            }
            case AstY.Funcion funcion -> {
                var padre = grupo("definir " + funcion.nombre());
                for (var parametro : funcion.parametros()) padre.agregarHijo(construir(parametro));
                if (funcion.tipoRetorno() != null) padre.agregarHijo(new NodoGrafico("-> " + funcion.tipoRetorno(), TIPO));
                padre.agregarHijo(construir(funcion.cuerpo()));
                yield padre;
            }
            case AstY.Parametro parametro -> {
                String marca = switch (parametro.forma()) {
                    case VALOR -> "";
                    case ARREGLO -> "[] ";
                    case ESTRUCTURA -> "{} ";
                };
                yield new NodoGrafico("Parametro " + marca + parametro.tipo() + " " + parametro.nombre(), TIPO);
            }
            case AstY.Retornar retorno -> grupo("retornar", retorno.valor());
            case AstY.Leer lectura -> new NodoGrafico("leer()", INSTRUCCION);
            case AstY.Arreglo arreglo -> {
                var padre = grupo("Arreglo");
                padre.agregarHijo(new NodoGrafico(arreglo.nombre(), IDENTIFICADOR));
                padre.agregarHijo(new NodoGrafico(arreglo.tipo(), TIPO));
                for (var dimension : arreglo.dimensiones()) padre.agregarHijo(grupo("Dimension", dimension));
                if (arreglo.inicializador() != null) padre.agregarHijo(construir(arreglo.inicializador()));
                yield padre;
            }
            case AstY.Elegir elegir -> {
                var padre = grupo("elegir", elegir.selector());
                for (var caso : elegir.casos()) padre.agregarHijo(construir(caso));
                if (elegir.siempre() != null) padre.agregarHijo(grupo("siempre", elegir.siempre()));
                yield padre;
            }
            case AstY.Caso caso -> grupo("caso", caso.valor(), caso.cuerpo());
            case ProgramaPig p -> {
                var raiz = new NodoGrafico("ProgramaPig", RAIZ);
                for (var i : p.importaciones()) raiz.agregarHijo(construir(i));
                if (!p.globales().isEmpty()) {
                    var g = grupo("VARIABILES");
                    for (var d : p.globales()) g.agregarHijo(construir(d));
                    raiz.agregarHijo(g);
                }
                var m = grupo("MAIOR");
                for (var s : p.sentencias()) m.agregarHijo(construir(s));
                raiz.agregarHijo(m);
                yield raiz;
            }
            case Importacion i -> new NodoGrafico("import " + i.ruta(), INSTRUCCION);
            case DeclaracionVariable d -> {
                var n = new NodoGrafico("Declaracion", INSTRUCCION);
                n.agregarHijo(new NodoGrafico(d.nombre(), IDENTIFICADOR));
                n.agregarHijo(new NodoGrafico(d.tipo().name(), TIPO));
                if (d.inicializador() != null) n.agregarHijo(construir(d.inicializador()));
                yield n;
            }
            case VariableNominal v -> {
                var n = grupo("Declaracion");
                n.agregarHijo(new NodoGrafico(v.nombre(), IDENTIFICADOR));
                if (v.tipo() != null) n.agregarHijo(new NodoGrafico(v.tipo(), TIPO));
                if (v.inicializador() != null) n.agregarHijo(construir(v.inicializador()));
                yield n;
            }
            case Arreglo a -> {
                var n = grupo("series");
                n.agregarHijo(new NodoGrafico(a.nombre(), IDENTIFICADOR));
                n.agregarHijo(new NodoGrafico(a.tipo(), TIPO));
                for (var d : a.dimensiones()) n.agregarHijo(grupo("Dimension", d));
                if (a.valores() != null) n.agregarHijo(construir(a.valores()));
                yield n;
            }
            case Inicializador i -> grupo("Valores", i.elementos().toArray(Nodo[]::new));
            case Nuevo n -> grupo((lenguaje == Lenguaje.Z ? "new " : "novus ") + n.clase(), n.argumentos().toArray(Nodo[]::new));
            case Nulo n -> new NodoGrafico("null", LITERAL);
            case Campo c -> operador(".", c.base(), new Identificador(c.nombre(), c.posicion()));
            case Indice i -> operador("[]", i.base(), i.indice());
            case Llamada l -> {
                var n = grupo("Llamada", l.destino());
                for (var a : l.argumentos()) n.agregarHijo(construir(a));
                yield n;
            }
            case Escritura e -> operador("=", e.destino(), e.valor());
            case Lectura l -> grupo("Leer", l.destino());
            case Evaluar e -> construir(e.valor());
            case Asignacion a ->
                    operador("=", new Identificador(a.nombre(), a.posicion()), a.valor());
            case Impresion i -> {
                var n = new NodoGrafico("Impresion", INSTRUCCION);
                for (var v : i.valores()) n.agregarHijo(construir(v));
                yield n;
            }
            case Bloque b -> {
                var n = grupo("Bloque");
                for (var s : b.sentencias()) n.agregarHijo(construir(s));
                yield n;
            }
            case Si s -> {
                var n = grupo("si", s.condicion(), s.cuerpo());
                for (var a : s.alternativas()) n.agregarHijo(construir(a));
                yield n;
            }
            case Aliter a -> {
                String nombre = "aliter";
                if (lenguaje == Lenguaje.Y) nombre = a.condicion() == null ? "contrario" : "sino";
                yield grupo(nombre, a.condicion(), a.cuerpo());
            }
            case Mientras m -> grupo(lenguaje == Lenguaje.Y ? "mientras" : "dum", m.condicion(), m.cuerpo());
            case HacerMientras h -> grupo(lenguaje == Lenguaje.Y ? "hacer mientras" : "facere dum", h.cuerpo(), h.condicion());
            case Para p -> {
                var n = grupo(lenguaje == Lenguaje.Y ? "para" : "per");
                if (p.inicio() != null) n.agregarHijo(grupo("Inicio", p.inicio()));
                if (p.condicion() != null) n.agregarHijo(grupo("Condicion", p.condicion()));
                if (p.actualizacion() != null)
                    n.agregarHijo(grupo("Actualizacion", p.actualizacion()));
                n.agregarHijo(construir(p.cuerpo()));
                yield n;
            }
            case Interrupcion i -> new NodoGrafico(i.palabra(), INSTRUCCION);
            case Cambio c ->
                    operador(c.operador() + (c.prefijo() ? " pre" : " post"), c.operando());
            case OperacionBinaria b -> operador(b.operador(), b.izquierda(), b.derecha());
            case OperacionUnaria u -> operador(u.operador(), u.operando());
            case Entero e -> new NodoGrafico(e.valor().toString(), LITERAL);
            case Decimal d -> new NodoGrafico(d.valor().toString(), LITERAL);
            case Texto t -> new NodoGrafico(t.lexema(), LITERAL);
            case Caracter c -> new NodoGrafico(c.lexema(), LITERAL);
            case Booleano b -> {
                String etiqueta = b.valor() ? "verum" : "falsus";
                if (lenguaje == Lenguaje.Y) etiqueta = b.valor() ? "verdadero" : "falso";
                if (lenguaje == Lenguaje.Z) etiqueta = Boolean.toString(b.valor());
                yield new NodoGrafico(etiqueta, LITERAL);
            }
            case Identificador i -> new NodoGrafico(i.nombre(), IDENTIFICADOR);
            default ->
                    throw new UnsupportedOperationException(
                            "Nodo pendiente: " + nodo.getClass().getSimpleName());
        };
    }
}
