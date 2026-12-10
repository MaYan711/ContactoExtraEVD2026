package ast.pig;

import ast.Ast.*;

import com.compi2.contacto.antlr.piglatin.PigLatinParser;
import com.compi2.contacto.antlr.piglatin.PigLatinParser.*;
import com.compi2.contacto.antlr.piglatin.PigLatinParserBaseVisitor;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.*;

import semantico.tipos.TipoDato;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

public final class PigAstBuilder extends PigLatinParserBaseVisitor<Nodo> {
    private Posicion pos(Token t) {
        return new Posicion(t.getLine(), t.getCharPositionInLine() + 1);
    }

    private UnsupportedOperationException pendiente(ParserRuleContext c) {
        return new UnsupportedOperationException(
                "AST pendiente para "
                        + PigLatinParser.ruleNames[c.getRuleIndex()]
                        + " en linea "
                        + c.getStart().getLine());
    }

    private Expresion expr(ExpresionContext c) {
        return c == null ? null : (Expresion) visit(c);
    }

    private List<Sentencia> instrucciones(List<SentenciaContext> lista) {
        List<Sentencia> resultado = new ArrayList<>();
        for (var s : lista) resultado.add((Sentencia) visit(s));
        return resultado;
    }

    @Override
    public ProgramaPig visitArchivo(ArchivoContext c) {
        var imports = c.importacion().stream().map(this::visitImportacion).toList();
        List<Declaracion> globales = new ArrayList<>();
        if (c.seccionVariables() != null) {
            for (var g : c.seccionVariables().declaracionGlobal()) {
                globales.add((Declaracion) visit(g));
            }
        }
        return new ProgramaPig(
                imports,
                globales,
                instrucciones(c.seccionPrincipal().sentencia()),
                pos(c.getStart()));
    }

    @Override
    public Importacion visitImportacion(ImportacionContext c) {
        String ext = c.rutaImportacion().extensionImportacion().getText();
        if (!ext.equals("y") && !ext.equals("z"))
            throw new IllegalArgumentException(
                    "Importacion sin .y o .z en linea " + c.getStart().getLine());
        return new Importacion(c.rutaImportacion().getText(), pos(c.getStart()));
    }

    @Override
    public Declaracion visitDeclaracionVariable(DeclaracionVariableContext c) {
        var d = c.definicionVariable();
        return declarar(
                c.IDENTIFICADOR(),
                d.tipoDato(),
                d.expresion(),
                d.IDENTIFICADOR(),
                d.argumentos(),
                d.KW_NOVUS(),
                d.KW_NULL(),
                d.inicializadorCompuesto());
    }

    @Override
    public Declaracion visitDeclaracionPara(DeclaracionParaContext c) {
        var d = c.definicionVariableSinFin();
        return declarar(
                c.IDENTIFICADOR(),
                d.tipoDato(),
                d.expresion(),
                d.IDENTIFICADOR(),
                d.argumentos(),
                d.KW_NOVUS(),
                d.KW_NULL(),
                d.inicializadorCompuesto());
    }

    // Las dos reglas de declaracion usan el mismo constructor.
    private Declaracion declarar(
            TerminalNode id,
            TipoDatoContext tipo,
            ExpresionContext valor,
            List<TerminalNode> nombres,
            ArgumentosContext args,
            TerminalNode novus,
            TerminalNode nulo,
            InicializadorCompuestoContext lista) {
        String nombre = id.getText();
        Posicion p = pos(id.getSymbol());
        if (tipo != null)
            return new DeclaracionVariable(
                    nombre, TipoDato.desdePig(tipo.getText()), expr(valor), p);
        String base = nombres.getFirst().getText();
        if (args != null) {
            // Sin tipo explicito se conserva la ausencia del tipo.
            String declarado = nombres.size() == 2 ? nombres.get(1).getText() : null;
            var nuevo = new Nuevo(base, argumentos(args), pos(novus.getSymbol()));
            return new VariableNominal(nombre, declarado, nuevo, p);
        }
        Expresion inicial = null;
        if (nulo != null) inicial = new Nulo(pos(nulo.getSymbol()));
        else if (lista != null) inicial = visitInicializadorCompuesto(lista);
        return new VariableNominal(nombre, base, inicial, p);
    }

    @Override
    public Arreglo visitDeclaracionArreglo(DeclaracionArregloContext c) {
        var dims = c.dimensionDeclaracion().stream().map(d -> expr(d.expresion())).toList();
        var lista = c.inicializadorCompuesto();
        return new Arreglo(
                c.IDENTIFICADOR().getText(),
                c.tipoDatoArreglo().getText(),
                dims,
                lista == null ? null : visitInicializadorCompuesto(lista),
                pos(c.getStart()));
    }

    @Override
    public Inicializador visitInicializadorCompuesto(InicializadorCompuestoContext c) {
        List<Expresion> elementos = new ArrayList<>();
        for (var e : c.inicializador()) elementos.add((Expresion) visit(e));
        return new Inicializador(elementos, pos(c.getStart()));
    }

    private List<Expresion> argumentos(ArgumentosContext c) {
        if (c.listaArgumentos() == null) return List.of();
        return c.listaArgumentos().expresion().stream().map(this::expr).toList();
    }

    private Expresion acceso(Expresion base, TerminalNode campo, ExpresionContext indice, Token t) {
        if (campo != null) return new Campo(base, campo.getText(), pos(campo.getSymbol()));
        return new Indice(base, expr(indice), pos(t));
    }

    @Override
    public Lectura visitSentenciaEntrada(SentenciaEntradaContext c) {
        var a = c.accesoAsignable();
        Expresion destino = null;
        if (a != null) {
            destino = new Identificador(a.IDENTIFICADOR().getText(), pos(a.getStart()));
            for (var s : a.sufijoAsignable()) {
                destino = acceso(destino, s.IDENTIFICADOR(), s.expresion(), s.getStart());
            }
        }
        return new Lectura(destino, pos(c.getStart()));
    }

    @Override
    public Impresion visitSentenciaSalida(SentenciaSalidaContext c) {
        return new Impresion(c.expresion().stream().map(this::expr).toList(), pos(c.getStart()));
    }

    @Override
    public Bloque visitBloque(BloqueContext c) {
        return new Bloque(instrucciones(c.sentencia()), pos(c.getStart()));
    }

    @Override
    public Si visitSentenciaSi(SentenciaSiContext c) {
        List<Aliter> ramas = new ArrayList<>();
        boolean hayFinal = false;
        for (var r : c.ramaAliter()) {
            if (hayFinal)
                throw new IllegalArgumentException(
                        "aliter sin condicion debe ser el ultimo. Linea " + r.getStart().getLine());
            ramas.add(visitRamaAliter(r));
            hayFinal = r.expresion() == null;
        }
        return new Si(expr(c.expresion()), visitBloque(c.bloque()), ramas, pos(c.getStart()));
    }

    @Override
    public Aliter visitRamaAliter(RamaAliterContext c) {
        return new Aliter(expr(c.expresion()), visitBloque(c.bloque()), pos(c.getStart()));
    }

    @Override
    public Mientras visitSentenciaMientras(SentenciaMientrasContext c) {
        return new Mientras(expr(c.expresion()), visitBloque(c.bloque()), pos(c.getStart()));
    }

    @Override
    public HacerMientras visitSentenciaHacerMientras(SentenciaHacerMientrasContext c) {
        return new HacerMientras(visitBloque(c.bloque()), expr(c.expresion()), pos(c.getStart()));
    }

    @Override
    public Para visitSentenciaPara(SentenciaParaContext c) {
        Nodo inicio = c.inicializacionPara() == null ? null : visit(c.inicializacionPara());
        return new Para(
                inicio,
                expr(c.condicion),
                expr(c.actualizacion),
                visitBloque(c.bloque()),
                pos(c.getStart()));
    }

    @Override
    public Interrupcion visitSentenciaInterrupcion(SentenciaInterrupcionContext c) {
        return new Interrupcion(c.getStart().getText(), pos(c.getStart()));
    }

    @Override
    public Sentencia visitSentenciaExpresion(SentenciaExpresionContext c) {
        Expresion valor = expr(c.expresion());
        if (valor instanceof Sentencia s) return s;
        return new Evaluar(valor, pos(c.getStart()));
    }

    @Override
    public Expresion visitExpresionAsignacion(ExpresionAsignacionContext c) {
        Expresion izq = (Expresion) visit(c.expresionOr());
        // La asignacion se agrupa de derecha a izquierda.
        if (c.ASIGNACION() == null) return izq;
        Expresion der = visitExpresionAsignacion(c.expresionAsignacion());
        if (izq instanceof Identificador id) return new Asignacion(id.nombre(), der, id.posicion());
        if (izq instanceof Campo || izq instanceof Indice)
            return new Escritura(izq, der, izq.posicion());
        throw new IllegalArgumentException(
                "Destino de asignacion invalido en linea " + c.getStart().getLine());
    }

    @Override
    public Expresion visitExpresionOr(ExpresionOrContext c) {
        return construirBinaria(c);
    }

    @Override
    public Expresion visitExpresionAnd(ExpresionAndContext c) {
        return construirBinaria(c);
    }

    @Override
    public Expresion visitExpresionIgualdad(ExpresionIgualdadContext c) {
        return construirBinaria(c);
    }

    @Override
    public Expresion visitExpresionRelacional(ExpresionRelacionalContext c) {
        return construirBinaria(c);
    }

    @Override
    public Expresion visitExpresionAditiva(ExpresionAditivaContext c) {
        return construirBinaria(c);
    }

    @Override
    public Expresion visitExpresionMultiplicativa(ExpresionMultiplicativaContext c) {
        return construirBinaria(c);
    }
    private Expresion construirBinaria(ParserRuleContext c) {
        Expresion izq = (Expresion) visit(c.getChild(0));
        for (int i = 1; i < c.getChildCount(); i += 2) {
            TerminalNode op = (TerminalNode) c.getChild(i);
            Expresion der = (Expresion) visit(c.getChild(i + 1));
            izq = new OperacionBinaria(izq, op.getText(), der, pos(op.getSymbol()));
        }
        return izq;
    }

    @Override
    public Expresion visitExpresionUnaria(ExpresionUnariaContext c) {
        if (c.expresionPostfija() != null) return visitExpresionPostfija(c.expresionPostfija());
        String op = c.getStart().getText();
        Expresion valor = visitExpresionUnaria(c.expresionUnaria());
        if (op.equals("++") || op.equals("--"))
            return new Cambio(op, valor, true, pos(c.getStart()));
        return new OperacionUnaria(op, valor, pos(c.getStart()));
    }

    @Override
    public Expresion visitExpresionPostfija(ExpresionPostfijaContext c) {
        Expresion valor = visitPrimaria(c.primaria());
        // Cada sufijo envuelve el arbol construido en el paso anterior.
        for (var s : c.sufijoPostfijo()) {
            if (s.argumentos() != null)
                valor = new Llamada(valor, argumentos(s.argumentos()), pos(s.getStart()));
            else valor = acceso(valor, s.IDENTIFICADOR(), s.expresion(), s.getStart());
        }
        if (c.INCREMENTO() == null && c.DECREMENTO() == null) return valor;
        return new Cambio(c.getStop().getText(), valor, false, pos(c.getStop()));
    }

    @Override
    public Expresion visitPrimaria(PrimariaContext c) {
        Posicion p = pos(c.getStart());
        String t = c.getStart().getText();
        if (c.KW_NULL() != null) return new Nulo(p);
        if (c.creacionObjeto() != null) {
            var obj = c.creacionObjeto();
            return new Nuevo(obj.IDENTIFICADOR().getText(), argumentos(obj.argumentos()), p);
        }
        if (c.ENTERO() != null) return new Entero(new BigInteger(t), p);
        if (c.DECIMAL() != null) return new Decimal(new BigDecimal(t), p);
        if (c.CADENA() != null) return new Texto(t, p);
        if (c.CARACTER() != null) return new Caracter(t, p);
        if (c.BOOL_VERUM() != null) return new Booleano(true, p);
        if (c.BOOL_FALSUS() != null) return new Booleano(false, p);
        if (c.IDENTIFICADOR() != null) return new Identificador(t, p);
        if (c.expresion() != null) return expr(c.expresion());
        throw pendiente(c);
    }

    @Override
    public Nodo visitChildren(RuleNode nodo) {
        ParserRuleContext c = (ParserRuleContext) nodo;
        if (c.getChildCount() == 1 && c.getChild(0) instanceof ParserRuleContext hijo)
            return visit(hijo);
        throw pendiente(c);
    }
}
