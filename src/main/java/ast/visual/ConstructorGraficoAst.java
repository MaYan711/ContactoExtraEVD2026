package ast.visual;

import static ast.visual.NodoGrafico.Tipo.*;

import ast.Ast.*;

public class ConstructorGraficoAst {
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

            case ast.y.AstY.ProgramaY programa -> {
                var raiz = new NodoGrafico("ProgramaY", RAIZ);

                for (var estructura : programa.estructuras()) {
                    raiz.agregarHijo(construir(estructura));
                }

                for (var funcion : programa.funciones()) {
                    raiz.agregarHijo(construir(funcion));
                }

                yield raiz;
            }

            case ast.y.AstY.Estructura estructura -> {
                var padre = grupo("estructura " + estructura.nombre());

                for (var atributo : estructura.atributos()) {
                    padre.agregarHijo(construir(atributo));
                }

                yield padre;
            }

            case ast.y.AstY.Atributo atributo ->
                    new NodoGrafico(atributo.tipo() + " " + atributo.nombre(), TIPO);

            case ast.y.AstY.Funcion funcion -> {
                var padre = grupo("definir " + funcion.nombre());

                for (var parametro : funcion.parametros()) {
                    padre.agregarHijo(construir(parametro));
                }

                if (funcion.tipoRetorno() != null) {
                    padre.agregarHijo(new NodoGrafico("-> " + funcion.tipoRetorno(), TIPO));
                }

                padre.agregarHijo(construir(funcion.cuerpo()));
                yield padre;
            }

            case ast.y.AstY.Parametro parametro -> {
                String marca = switch (parametro.forma()) {
                    case VALOR -> "";
                    case ARREGLO -> "[] ";
                    case ESTRUCTURA -> "{} ";
                };

                yield new NodoGrafico(
                        "Parametro " + marca + parametro.tipo() + " " + parametro.nombre(),
                        TIPO
                );
            }

            case ast.y.AstY.Retornar retorno ->
                    grupo("retornar", retorno.valor());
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
            case Nuevo n -> grupo("novus " + n.clase(), n.argumentos().toArray(Nodo[]::new));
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
            case Aliter a -> grupo("aliter", a.condicion(), a.cuerpo());
            case Mientras m -> grupo("dum", m.condicion(), m.cuerpo());
            case HacerMientras h -> grupo("facere dum", h.cuerpo(), h.condicion());
            case Para p -> {
                var n = grupo("per");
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
            case Booleano b -> new NodoGrafico(b.valor() ? "verum" : "falsus", LITERAL);
            case Identificador i -> new NodoGrafico(i.nombre(), IDENTIFICADOR);
            default ->
                    throw new UnsupportedOperationException(
                            "Nodo pendiente: " + nodo.getClass().getSimpleName());
        };
    }
}
