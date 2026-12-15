package ast.z;

import ast.Ast;
import ast.Ast.Nodo;
import ast.Ast.Expresion;
import java.math.BigDecimal;
import java.math.BigInteger;
import org.antlr.v4.runtime.tree.TerminalNode;
import org.antlr.v4.runtime.Token;
import ast.z.AstZ.*;
import com.compi2.contacto.antlr.zetariano.ZetarianoParser.*;
import com.compi2.contacto.antlr.zetariano.ZetarianoParserBaseVisitor;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import java.util.ArrayList;
import java.util.List;

public final class ZetarianoAstBuilder extends ZetarianoParserBaseVisitor<Nodo> {
    private Ast.Posicion pos(ParserRuleContext c) {
        return pos(c.getStart());
    }

    private Ast.Posicion pos(Token t) {
        return new Ast.Posicion(t.getLine(), t.getCharPositionInLine() + 1);
    }

    private String texto(ParseTree t) { return t == null ? null : t.getText(); }

    private Rama rama(ParserRuleContext c, String nombre, Nodo... hijos) {
        return new Rama(nombre, List.of(hijos), pos(c));
    }

    private List<Nodo> visitar(List<? extends ParserRuleContext> reglas) {
        return reglas.stream().map(this::visit).toList();
    }

    private List<Parametro> parametros(ListaParametrosContext c) {
        if (c == null) return List.of();
        return c.parametro().stream().map(p -> new Parametro(
                p.tipo().getText(), p.IDENTIFICADOR().getText(), pos(p))).toList();
    }

    @Override public ProgramaZ visitArchivo(ArchivoContext c) {
        var p = c.declaracionPaquete();
        var paquete = p == null ? null : new Paquete(p.nombreCalificado().getText(), pos(p));
        var imports = c.importacion().stream().map(i -> new Importacion(
                i.nombreCalificado().getText(), i.MULTIPLICACION() != null, pos(i))).toList();
        return new ProgramaZ(paquete, imports, visitDefinicionClase(c.definicionClase()), pos(c));
    }

    @Override public Clase visitDefinicionClase(DefinicionClaseContext c) {
        List<Miembro> miembros = new ArrayList<>();
        for (var m : c.miembroClase()) {
            if (m.atributo() != null) miembros.add(visitAtributo(m.atributo()));
            else if (m.metodo() != null) miembros.add(visitMetodo(m.metodo()));
            else miembros.add(visitConstructor(m.constructor()));
        }
        String padre = c.herencia() == null ? null : c.herencia().IDENTIFICADOR().getText();
        return new Clase(c.IDENTIFICADOR().getText(), c.KW_PUBLIC() != null, padre, miembros, pos(c));
    }

    @Override public Atributo visitAtributo(AtributoContext c) {
        Nodo valor = c.inicializador() == null ? null : visit(c.inicializador());
        return new Atributo(texto(c.modificadorAcceso()), c.tipo().getText(),
                c.IDENTIFICADOR().getText(), valor, pos(c));
    }

    @Override public Constructor visitConstructor(ConstructorContext c) {
        return new Constructor(texto(c.modificadorAcceso()), c.IDENTIFICADOR().getText(),
                parametros(c.listaParametros()), visitBloque(c.bloque()), pos(c));
    }

    @Override public Metodo visitMetodo(MetodoContext c) {
        return new Metodo(texto(c.modificadorAcceso()), c.tipoRetorno().getText(),
                c.IDENTIFICADOR().getText(), c.KW_OVERRIDE() != null,
                parametros(c.listaParametros()), visitBloque(c.bloque()), pos(c));
    }

    @Override public Ast.Bloque visitBloque(BloqueContext c) {
        List<Ast.Sentencia> hijos = new ArrayList<>();
        for (var s : c.sentencia()) hijos.add(visitSentencia(s));
        return new Ast.Bloque(hijos, pos(c));
    }

    @Override public Instruccion visitSentencia(SentenciaContext c) {
        Nodo contenido;
        if (c.getChild(0) instanceof ParserRuleContext regla) contenido = visit(regla);
        else contenido = rama(c, c.getText().equals(";") ? "Vacia" : c.getStart().getText());
        return new Instruccion(contenido, pos(c));
    }

    @Override public Nodo visitDeclaracionLocal(DeclaracionLocalContext c) {
        var hijos = new ArrayList<Nodo>();
        hijos.add(rama(c.tipo(), c.tipo().getText()));
        if (c.inicializador() != null) hijos.add(visit(c.inicializador()));
        return new Rama("Declaracion " + c.IDENTIFICADOR().getText(), hijos, pos(c));
    }

    @Override public Nodo visitInicializadorLista(InicializadorListaContext c) {
        return new Rama("Valores", visitar(c.inicializador()), pos(c));
    }

    @Override public Nodo visitSentenciaReturn(SentenciaReturnContext c) {
        return c.expresion() == null ? rama(c, "return") : rama(c, "return", visit(c.expresion()));
    }

    @Override public Nodo visitSentenciaIf(SentenciaIfContext c) {
        var hijos = new ArrayList<Nodo>();
        hijos.add(visit(c.expresion()));
        hijos.add(visit(c.sentencia(0)));
        if (c.KW_ELSE() != null) hijos.add(rama(c.sentencia(1), "else", visit(c.sentencia(1))));
        return new Rama("if", hijos, pos(c));
    }

    @Override public Nodo visitSentenciaSwitch(SentenciaSwitchContext c) {
        var hijos = new ArrayList<Nodo>();
        hijos.add(visit(c.expresion()));
        hijos.addAll(visitar(c.bloqueSwitch()));
        return new Rama("switch", hijos, pos(c));
    }

    @Override public Nodo visitBloqueSwitch(BloqueSwitchContext c) {
        var hijos = new ArrayList<Nodo>();
        if (c.expresion() != null) hijos.add(visit(c.expresion()));
        hijos.addAll(visitar(c.sentencia()));
        return new Rama(c.KW_DEFAULT() == null ? "case" : "default", hijos, pos(c));
    }

    private Nodo parteFor(ParserRuleContext origen, String nombre, ParserRuleContext parte) {
        return parte == null ? rama(origen, nombre) : rama(parte, nombre, visit(parte));
    }

    @Override public Nodo visitSentenciaFor(SentenciaForContext c) {
        return rama(c, "for", parteFor(c, "Inicio", c.inicializacionFor()),
                parteFor(c, "Condicion", c.expresion()), parteFor(c, "Actualizacion", c.listaExpresiones()),
                visit(c.sentencia()));
    }

    @Override public Nodo visitListaExpresiones(ListaExpresionesContext c) {
        return new Rama("Expresiones", visitar(c.expresion()), pos(c));
    }

    @Override public Nodo visitSentenciaWhile(SentenciaWhileContext c) {
        return rama(c, "while", visit(c.expresion()), visit(c.sentencia()));
    }

    @Override public Nodo visitSentenciaDoWhile(SentenciaDoWhileContext c) {
        return rama(c, "do while", visit(c.sentencia()), visit(c.expresion()));
    }

    private Expresion expresion(ParseTree regla) {
        Nodo nodo = visit(regla);
        if (nodo instanceof Expresion resultado) return resultado;
        throw new IllegalStateException("Se esperaba una expresión en " + regla.getText());
    }

    @Override public Expresion visitExpresionAsignacion(ExpresionAsignacionContext c) {
        var destino = expresion(c.expresionTernaria());
        if (c.operadorAsignacion() == null) return destino;
        var operador = c.operadorAsignacion();
        var valor = visitExpresionAsignacion(c.expresionAsignacion());
        if (!operador.getText().equals("="))
            return new AsignacionCompuesta(operador.getText(), destino, valor, pos(operador));
        if (destino instanceof Ast.Identificador id)
            return new Ast.Asignacion(id.nombre(), valor, id.posicion());
        return new Ast.Escritura(destino, valor, pos(operador));
    }

    @Override public Expresion visitExpresionTernaria(ExpresionTernariaContext c) {
        var condicion = expresion(c.expresionOr());
        if (c.TERNARIO() == null) return condicion;
        return new Ternaria(condicion, expresion(c.expresion()), visitExpresionTernaria(c.expresionTernaria()),
                pos(c.TERNARIO().getSymbol()));
    }

    private Expresion binaria(ParserRuleContext c) {
        var izquierda = expresion(c.getChild(0));
        for (int i = 1; i < c.getChildCount(); i += 2) {
            var operador = (TerminalNode) c.getChild(i);
            izquierda = new Ast.OperacionBinaria(izquierda, operador.getText(),
                    expresion(c.getChild(i + 1)), pos(operador.getSymbol()));
        }
        return izquierda;
    }

    @Override public Expresion visitExpresionOr(ExpresionOrContext c) { return binaria(c); }
    @Override public Expresion visitExpresionAnd(ExpresionAndContext c) { return binaria(c); }
    @Override public Expresion visitExpresionIgualdad(ExpresionIgualdadContext c) { return binaria(c); }
    @Override public Expresion visitExpresionRelacional(ExpresionRelacionalContext c) { return binaria(c); }
    @Override public Expresion visitExpresionAditiva(ExpresionAditivaContext c) { return binaria(c); }
    @Override public Expresion visitExpresionMultiplicativa(ExpresionMultiplicativaContext c) { return binaria(c); }

    @Override public Expresion visitExpresionUnaria(ExpresionUnariaContext c) {
        if (c.expresionPostfija() != null) return visitExpresionPostfija(c.expresionPostfija());
        var operando = visitExpresionUnaria(c.expresionUnaria());
        String op = c.getStart().getText();
        if (c.INCREMENTO() != null || c.DECREMENTO() != null)
            return new Ast.Cambio(op, operando, true, pos(c));
        return new Ast.OperacionUnaria(op, operando, pos(c));
    }

    @Override public Expresion visitPrimaria(PrimariaContext c) {
        if (c.creacion() != null) return visitCreacion(c.creacion());
        if (c.expresion() != null) return expresion(c.expresion());
        String texto = c.getText();
        if (c.ENTERO() != null) return new Ast.Entero(new BigInteger(texto), pos(c));
        if (c.DECIMAL() != null) return new Ast.Decimal(new BigDecimal(texto), pos(c));
        if (c.CADENA() != null) return new Ast.Texto(texto, pos(c));
        if (c.CARACTER() != null) return new Ast.Caracter(texto, pos(c));
        if (c.BOOL_TRUE() != null || c.BOOL_FALSE() != null)
            return new Ast.Booleano(c.BOOL_TRUE() != null, pos(c));
        if (c.NULL_VALUE() != null) return new Ast.Nulo(pos(c));
        return new Ast.Identificador(texto, pos(c));
    }

    private List<Expresion> argumentos(ListaArgumentosContext c) {
        if (c == null) return List.of();
        return c.expresion().stream().map(this::expresion).toList();
    }

    @Override public Expresion visitExpresionPostfija(ExpresionPostfijaContext c) {
        Expresion base = visitPrimaria(c.primaria());
        for (var s : c.sufijoPostfijo()) {
            if (s.miembroAcceso() != null)
                base = new Ast.Campo(base, s.miembroAcceso().getText(), pos(s.miembroAcceso()));
            else if (s.expresion() != null)
                base = new Ast.Indice(base, expresion(s.expresion()), pos(s));
            else
                base = new Ast.Llamada(base, argumentos(s.listaArgumentos()), pos(s));
        }
        if (c.INCREMENTO() != null || c.DECREMENTO() != null)
            return new Ast.Cambio(c.getStop().getText(), base, false, pos(c.getStop()));
        return base;
    }

    @Override public Expresion visitCreacion(CreacionContext c) {
        String tipo = c.tipoBase().getText();
        if (c.argumentosConstructor() != null)
            return new Ast.Nuevo(tipo, argumentos(c.argumentosConstructor().listaArgumentos()), pos(c));
        var dimensiones = c.dimensionCreacion().stream().map(d -> expresion(d.expresion())).toList();
        return new NuevoArreglo(tipo, dimensiones, pos(c));
    }
}
