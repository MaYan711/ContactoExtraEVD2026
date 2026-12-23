package ast.y;

import ast.Ast;
import com.compi2.contacto.antlr.y.YParser;
import com.compi2.contacto.antlr.y.YParserBaseVisitor;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.RuleNode;
import org.antlr.v4.runtime.tree.TerminalNode;
import semantico.tipos.TipoDato;

public final class YAstBuilder extends YParserBaseVisitor<Ast.Nodo> {
    private final java.nio.file.Path archivo;

    public YAstBuilder() {
        this(null);
    }

    public YAstBuilder(java.nio.file.Path archivo) {
        this.archivo = archivo;
    }

    private Ast.Posicion posicion(Token token) {
        return new Ast.Posicion(token.getLine(), token.getCharPositionInLine() + 1, archivo);
    }

    private Ast.Expresion expresion(YParser.ExpresionContext ctx) {
        return (Ast.Expresion) visit(ctx);
    }

    @Override
    public AstY.ProgramaY visitArchivo(YParser.ArchivoContext ctx) {
        List<AstY.Estructura> estructuras = new ArrayList<>();
        if (ctx.seccionEstructuras() != null) {
            for (var estructura : ctx.seccionEstructuras().definicionEstructura()) {
                estructuras.add(visitDefinicionEstructura(estructura));
            }
        }
        var funciones = ctx.seccionFunciones().definicionFuncion().stream()
                .map(this::visitDefinicionFuncion).toList();
        return new AstY.ProgramaY(estructuras, funciones, posicion(ctx.getStart()));
    }

    @Override
    public AstY.Estructura visitDefinicionEstructura(YParser.DefinicionEstructuraContext ctx) {
        var atributos = ctx.atributoEstructura().stream().map(this::visitAtributoEstructura).toList();
        return new AstY.Estructura(ctx.IDENTIFICADOR().getText(), atributos, posicion(ctx.getStart()));
    }

    private List<Ast.Expresion> dimensiones(List<YParser.DimensionArregloContext> lista) {
        return lista.stream().map(dimension -> expresion(dimension.expresion())).toList();
    }

    @Override
    public AstY.Atributo visitAtributoEstructura(YParser.AtributoEstructuraContext ctx) {
        return new AstY.Atributo(ctx.tipoDato().getText(), ctx.IDENTIFICADOR().getText(),
                dimensiones(ctx.dimensionArreglo()), posicion(ctx.getStart()));
    }

    @Override
    public AstY.Funcion visitDefinicionFuncion(YParser.DefinicionFuncionContext ctx) {
        List<AstY.Parametro> parametros = new ArrayList<>();
        if (ctx.listaParametros() != null) {
            for (var parametro : ctx.listaParametros().parametro()) parametros.add(visitParametro(parametro));
        }
        String retorno = ctx.retornoFuncion() == null ? null : ctx.retornoFuncion().tipoDato().getText();
        return new AstY.Funcion(ctx.IDENTIFICADOR().getText(), parametros, retorno,
                visitBloque(ctx.bloque()), posicion(ctx.getStart()));
    }

    @Override
    public AstY.Parametro visitParametro(YParser.ParametroContext ctx) {
        var inicio = posicion(ctx.getStart());
        if (ctx.parametroArreglo() != null) {
            var p = ctx.parametroArreglo();
            return new AstY.Parametro(p.tipoDato().getText(), p.IDENTIFICADOR().getText(), AstY.Forma.ARREGLO, inicio);
        }
        if (ctx.parametroEstructura() != null) {
            var p = ctx.parametroEstructura();
            return new AstY.Parametro(p.tipoDato().getText(), p.IDENTIFICADOR().getText(), AstY.Forma.ESTRUCTURA, inicio);
        }
        var p = ctx.parametroValor();
        return new AstY.Parametro(p.tipoDato().getText(), p.IDENTIFICADOR().getText(), AstY.Forma.VALOR, inicio);
    }

    @Override
    public Ast.Bloque visitBloque(YParser.BloqueContext ctx) {
        List<Ast.Sentencia> sentencias = new ArrayList<>();
        for (var entrada : ctx.sentencia()) sentencias.add((Ast.Sentencia) visit(entrada));
        return new Ast.Bloque(sentencias, posicion(ctx.getStart()));
    }

    @Override
    public Ast.Sentencia visitSentenciaSimple(YParser.SentenciaSimpleContext ctx) {
        if (ctx.KW_ROMPER() != null || ctx.KW_CONTINUAR() != null)
            return new Ast.Interrupcion(ctx.getStart().getText(), posicion(ctx.getStart()));
        return (Ast.Sentencia) visit(ctx.getChild(0));
    }

    @Override
    public Ast.Declaracion visitDeclaracionVariable(YParser.DeclaracionVariableContext ctx) {
        String nombre = ctx.IDENTIFICADOR().getText();
        String tipo = ctx.tipoDato().getText();
        var inicio = posicion(ctx.IDENTIFICADOR().getSymbol());
        var valor = ctx.inicializador() == null ? null : visitInicializador(ctx.inicializador());
        if (!ctx.dimensionArreglo().isEmpty())
            return new AstY.Arreglo(nombre, tipo, dimensiones(ctx.dimensionArreglo()), valor, inicio);
        if (ctx.tipoDato().IDENTIFICADOR() != null)
            return new Ast.VariableNominal(nombre, tipo, valor, inicio);
        return new Ast.DeclaracionVariable(nombre, TipoDato.desdeY(tipo), valor, inicio);
    }

    @Override
    public Ast.Expresion visitInicializador(YParser.InicializadorContext ctx) {
        if (ctx.expresion() != null) return expresion(ctx.expresion());
        return visitInicializadorCompuesto(ctx.inicializadorCompuesto());
    }

    @Override
    public Ast.Inicializador visitInicializadorCompuesto(YParser.InicializadorCompuestoContext ctx) {
        var elementos = ctx.inicializador().stream().map(this::visitInicializador).toList();
        return new Ast.Inicializador(elementos, posicion(ctx.getStart()));
    }

    @Override
    public Ast.Sentencia visitAsignacion(YParser.AsignacionContext ctx) {
        var destino = visitAccesoAsignable(ctx.accesoAsignable());
        var valor = visitInicializador(ctx.inicializador());
        if (destino instanceof Ast.Identificador id) return new Ast.Asignacion(id.nombre(), valor, id.posicion());
        return new Ast.Escritura(destino, valor, posicion(ctx.getStart()));
    }

    private Ast.Expresion acceso(Ast.Expresion base, TerminalNode campo, YParser.ExpresionContext indice, Token inicio) {
        if (campo != null) return new Ast.Campo(base, campo.getText(), posicion(campo.getSymbol()));
        return new Ast.Indice(base, expresion(indice), posicion(inicio));
    }

    @Override
    public Ast.Expresion visitAccesoAsignable(YParser.AccesoAsignableContext ctx) {
        Ast.Expresion base = new Ast.Identificador(ctx.IDENTIFICADOR().getText(), posicion(ctx.getStart()));
        for (var sufijo : ctx.sufijoAsignable())
            base = acceso(base, sufijo.IDENTIFICADOR(), sufijo.expresion(), sufijo.getStart());
        return base;
    }

    private Ast.Cambio cambio(Ast.Expresion base, Token operador) {
        return new Ast.Cambio(operador.getText(), base, false, posicion(operador));
    }

    @Override
    public Ast.Cambio visitIncrementoDecremento(YParser.IncrementoDecrementoContext ctx) {
        return cambio(visitAccesoAsignable(ctx.accesoAsignable()), ctx.getStop());
    }

    private List<Ast.Expresion> argumentos(YParser.ListaArgumentosContext ctx) {
        return ctx == null ? List.of() : ctx.expresion().stream().map(this::expresion).toList();
    }

    @Override
    public Ast.Llamada visitLlamadaFuncion(YParser.LlamadaFuncionContext ctx) {
        var destino = new Ast.Identificador(ctx.IDENTIFICADOR().getText(), posicion(ctx.getStart()));
        return new Ast.Llamada(destino, argumentos(ctx.listaArgumentos()), posicion(ctx.PARENTESIS_ABRE().getSymbol()));
    }

    @Override
    public AstY.Leer visitLlamadaLeer(YParser.LlamadaLeerContext ctx) {
        return new AstY.Leer(posicion(ctx.getStart()));
    }

    @Override
    public Ast.Impresion visitSentenciaImprimir(YParser.SentenciaImprimirContext ctx) {
        return new Ast.Impresion(List.of(expresion(ctx.expresion())), posicion(ctx.getStart()));
    }

    @Override
    public AstY.Retornar visitSentenciaRetornar(YParser.SentenciaRetornarContext ctx) {
        return new AstY.Retornar(expresion(ctx.expresion()), posicion(ctx.getStart()));
    }

    @Override
    public Ast.Si visitSentenciaSi(YParser.SentenciaSiContext ctx) {
        List<Ast.Aliter> alternativas = new ArrayList<>();
        for (var rama : ctx.ramaSino()) {
            alternativas.add(new Ast.Aliter(expresion(rama.expresion()), visitBloque(rama.bloque()), posicion(rama.getStart())));
        }
        var finalCondicional = ctx.ramaContrario();
        if (finalCondicional != null)
            alternativas.add(new Ast.Aliter(null, visitBloque(finalCondicional.bloque()), posicion(finalCondicional.getStart())));
        return new Ast.Si(expresion(ctx.expresion()), visitBloque(ctx.bloque()), alternativas, posicion(ctx.getStart()));
    }

    @Override
    public AstY.Elegir visitSentenciaElegir(YParser.SentenciaElegirContext ctx) {
        List<AstY.Caso> casos = new ArrayList<>();
        for (var rama : ctx.ramaCaso())
            casos.add(new AstY.Caso(expresion(rama.expresion()), visitBloque(rama.bloque()), posicion(rama.getStart())));
        var siempre = ctx.ramaSiempre() == null ? null : visitBloque(ctx.ramaSiempre().bloque());
        return new AstY.Elegir(expresion(ctx.expresion()), casos, siempre, posicion(ctx.getStart()));
    }

    @Override
    public Ast.Mientras visitSentenciaMientras(YParser.SentenciaMientrasContext ctx) {
        return new Ast.Mientras(expresion(ctx.expresion()), visitBloque(ctx.bloque()), posicion(ctx.getStart()));
    }

    @Override
    public Ast.HacerMientras visitSentenciaHacerMientras(YParser.SentenciaHacerMientrasContext ctx) {
        return new Ast.HacerMientras(visitBloque(ctx.bloque()), expresion(ctx.expresion()), posicion(ctx.getStart()));
    }

    @Override
    public Ast.Para visitSentenciaPara(YParser.SentenciaParaContext ctx) {
        var inicio = visit(ctx.inicializacionPara());
        var actualizacion = (Ast.Expresion) visit(ctx.actualizacionPara());
        return new Ast.Para(inicio, expresion(ctx.expresion()), actualizacion,
                visitBloque(ctx.bloque()), posicion(ctx.getStart()));
    }

    private Ast.Expresion construirBinaria(ParserRuleContext ctx) {
        Ast.Expresion izquierda = (Ast.Expresion) visit(ctx.getChild(0));
        for (int i = 1; i < ctx.getChildCount(); i += 2) {
            var operador = (TerminalNode) ctx.getChild(i);
            var derecha = (Ast.Expresion) visit(ctx.getChild(i + 1));
            izquierda = new Ast.OperacionBinaria(izquierda, operador.getText(), derecha, posicion(operador.getSymbol()));
        }
        return izquierda;
    }

    @Override
    public Ast.Expresion visitExpresionOr(YParser.ExpresionOrContext ctx) {
        return construirBinaria(ctx);
    }

    @Override
    public Ast.Expresion visitExpresionAnd(YParser.ExpresionAndContext ctx) {
        return construirBinaria(ctx);
    }

    @Override
    public Ast.Expresion visitExpresionIgualdad(YParser.ExpresionIgualdadContext ctx) {
        return construirBinaria(ctx);
    }

    @Override
    public Ast.Expresion visitExpresionRelacional(YParser.ExpresionRelacionalContext ctx) {
        return construirBinaria(ctx);
    }

    @Override
    public Ast.Expresion visitExpresionAditiva(YParser.ExpresionAditivaContext ctx) {
        return construirBinaria(ctx);
    }

    @Override
    public Ast.Expresion visitExpresionMultiplicativa(YParser.ExpresionMultiplicativaContext ctx) {
        return construirBinaria(ctx);
    }

    @Override
    public Ast.Expresion visitExpresionUnaria(YParser.ExpresionUnariaContext ctx) {
        if (ctx.expresionPostfija() != null) return visitExpresionPostfija(ctx.expresionPostfija());
        return new Ast.OperacionUnaria(ctx.getStart().getText(), visitExpresionUnaria(ctx.expresionUnaria()),
                posicion(ctx.getStart()));
    }

    @Override
    public Ast.Expresion visitExpresionPostfija(YParser.ExpresionPostfijaContext ctx) {
        Ast.Expresion base = visitPrimaria(ctx.primaria());
        for (var sufijo : ctx.sufijoPostfijo()) {
            if (sufijo.PARENTESIS_ABRE() != null)
                base = new Ast.Llamada(base, argumentos(sufijo.listaArgumentos()), posicion(sufijo.getStart()));
            else
                base = acceso(base, sufijo.IDENTIFICADOR(), sufijo.expresion(), sufijo.getStart());
        }
        if (ctx.INCREMENTO() != null || ctx.DECREMENTO() != null) return cambio(base, ctx.getStop());
        return base;
    }

    @Override
    public Ast.Expresion visitPrimaria(YParser.PrimariaContext ctx) {
        var inicio = posicion(ctx.getStart());
        String texto = ctx.getStart().getText();
        if (ctx.ENTERO() != null) return new Ast.Entero(new BigInteger(texto), inicio);
        if (ctx.DECIMAL() != null) return new Ast.Decimal(new BigDecimal(texto), inicio);
        if (ctx.CADENA() != null) return new Ast.Texto(texto, inicio);
        if (ctx.CARACTER() != null) return new Ast.Caracter(texto, inicio);
        if (ctx.BOOL_VERDADERO() != null || ctx.BOOL_FALSO() != null)
            return new Ast.Booleano(ctx.BOOL_VERDADERO() != null, inicio);
        if (ctx.KW_LEER() != null) return new AstY.Leer(inicio);
        if (ctx.IDENTIFICADOR() != null) return new Ast.Identificador(texto, inicio);
        return expresion(ctx.expresion());
    }

    @Override
    public Ast.Nodo visitChildren(RuleNode nodo) {
        var ctx = (ParserRuleContext) nodo;
        if (ctx.getChildCount() == 1 && ctx.getChild(0) instanceof ParserRuleContext hijo)
            return visit(hijo);
        throw new IllegalStateException("Regla Y sin visita: " + YParser.ruleNames[ctx.getRuleIndex()]
                + " en linea " + ctx.getStart().getLine());
    }
}
