package ast.y;

import ast.Ast;
import com.compi2.contacto.antlr.y.YParser;
import com.compi2.contacto.antlr.y.YParserBaseVisitor;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.RuleNode;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import semantico.tipos.TipoDato;

public final class YAstBuilder extends YParserBaseVisitor<Ast.Nodo> {

    private Ast.Posicion posicion(Token token) {
        return new Ast.Posicion(
                token.getLine(),
                token.getCharPositionInLine() + 1
        );
    }

    @Override
    public AstY.ProgramaY visitArchivo(YParser.ArchivoContext ctx) {
        List<AstY.Estructura> estructuras = new ArrayList<>();

        if (ctx.seccionEstructuras() != null) {
            for (var entrada : ctx.seccionEstructuras().definicionEstructura()) {
                estructuras.add(visitDefinicionEstructura(entrada));
            }
        }

        List<AstY.Funcion> funciones = new ArrayList<>();

        for (var entrada : ctx.seccionFunciones().definicionFuncion()) {
            funciones.add(visitDefinicionFuncion(entrada));
        }

        return new AstY.ProgramaY(
                estructuras, funciones, posicion(ctx.getStart())
        );
    }

    @Override
    public AstY.Estructura visitDefinicionEstructura(
            YParser.DefinicionEstructuraContext ctx
    ) {
        List<AstY.Atributo> atributos = new ArrayList<>();

        for (var entrada : ctx.atributoEstructura()) {
            atributos.add(visitAtributoEstructura(entrada));
        }

        return new AstY.Estructura(
                ctx.IDENTIFICADOR().getText(),
                atributos,
                posicion(ctx.getStart())
        );
    }

    @Override
    public AstY.Atributo visitAtributoEstructura(
            YParser.AtributoEstructuraContext ctx
    ) {
        if (!ctx.dimensionArreglo().isEmpty()) {
            throw pendiente(ctx.dimensionArreglo(0));
        }

        return new AstY.Atributo(
                ctx.tipoDato().getText(),
                ctx.IDENTIFICADOR().getText(),
                posicion(ctx.getStart())
        );
    }

    @Override
    public AstY.Funcion visitDefinicionFuncion(
            YParser.DefinicionFuncionContext ctx
    ) {
        List<AstY.Parametro> parametros = new ArrayList<>();

        if (ctx.listaParametros() != null) {
            for (var entrada : ctx.listaParametros().parametro()) {
                parametros.add(visitParametro(entrada));
            }
        }

        // retornoFuncion es opcional en la gramatica.
        String tipoRetorno = null;
        if (ctx.retornoFuncion() != null) {
            tipoRetorno = ctx.retornoFuncion().tipoDato().getText();
        }

        return new AstY.Funcion(
                ctx.IDENTIFICADOR().getText(),
                parametros,
                tipoRetorno,
                visitBloque(ctx.bloque()),
                posicion(ctx.getStart())
        );
    }

    @Override
    public AstY.Parametro visitParametro(YParser.ParametroContext ctx) {
        if (ctx.parametroArreglo() != null) {
            var parametro = ctx.parametroArreglo();
            return new AstY.Parametro(
                    parametro.tipoDato().getText(),
                    parametro.IDENTIFICADOR().getText(),
                    AstY.Forma.ARREGLO,
                    posicion(parametro.getStart())
            );
        }

        if (ctx.parametroEstructura() != null) {
            var parametro = ctx.parametroEstructura();
            return new AstY.Parametro(
                    parametro.tipoDato().getText(),
                    parametro.IDENTIFICADOR().getText(),
                    AstY.Forma.ESTRUCTURA,
                    posicion(parametro.getStart())
            );
        }

        var parametro = ctx.parametroValor();
        return new AstY.Parametro(
                parametro.tipoDato().getText(),
                parametro.IDENTIFICADOR().getText(),
                AstY.Forma.VALOR,
                posicion(parametro.getStart())
        );
    }

    @Override
    public Ast.Bloque visitBloque(YParser.BloqueContext ctx) {
        List<Ast.Sentencia> sentencias = new ArrayList<>();

        for (var entrada : ctx.sentencia()) {
            var simple = entrada.sentenciaSimple();

            if (simple == null) {
                throw pendiente(entrada);
            }

            sentencias.add(visitSentenciaSimple(simple));
        }

        return new Ast.Bloque(sentencias, posicion(ctx.getStart()));
    }

    @Override
    public Ast.Sentencia visitSentenciaSimple(YParser.SentenciaSimpleContext ctx) {
        if (ctx.declaracionVariable() != null) {
            return visitDeclaracionVariable(ctx.declaracionVariable());
        }

        if (ctx.asignacion() != null) {
            return visitAsignacion(ctx.asignacion());
        }

        if (ctx.sentenciaImprimir() != null) {
            return visitSentenciaImprimir(ctx.sentenciaImprimir());
        }

        if (ctx.sentenciaRetornar() != null) {
            return visitSentenciaRetornar(ctx.sentenciaRetornar());
        }

        throw pendiente(ctx);
    }

    @Override
    public Ast.DeclaracionVariable visitDeclaracionVariable(
            YParser.DeclaracionVariableContext ctx
    ) {
        if (!ctx.dimensionArreglo().isEmpty() || ctx.tipoDato().IDENTIFICADOR() != null) {
            throw pendiente(ctx);
        }

        Ast.Expresion valor = null;

        if (ctx.inicializador() != null) {
            valor = valorSimple(ctx.inicializador());
        }

        return new Ast.DeclaracionVariable(
                ctx.IDENTIFICADOR().getText(),
                TipoDato.desdeY(ctx.tipoDato().getText()),
                valor,
                posicion(ctx.IDENTIFICADOR().getSymbol())
        );
    }

    @Override
    public Ast.Sentencia visitAsignacion(YParser.AsignacionContext ctx) {
        Ast.Expresion destino = visitAccesoAsignable(ctx.accesoAsignable());
        Ast.Expresion valor = valorSimple(ctx.inicializador());

        if (destino instanceof Ast.Identificador identificador) {
            return new Ast.Asignacion(
                    identificador.nombre(),
                    valor,
                    identificador.posicion()
            );
        }

        return new Ast.Escritura(destino, valor, posicion(ctx.getStart()));
    }

    @Override
    public Ast.Expresion visitAccesoAsignable(YParser.AccesoAsignableContext ctx) {
        Ast.Expresion base = new Ast.Identificador(
                ctx.IDENTIFICADOR().getText(),
                posicion(ctx.getStart())
        );

        for (var sufijo : ctx.sufijoAsignable()) {
            base = agregarAcceso(
                    base,
                    sufijo.IDENTIFICADOR(),
                    sufijo.expresion(),
                    sufijo.getStart()
            );
        }

        return base;
    }

    @Override
    public Ast.Expresion visitExpresionPostfija(YParser.ExpresionPostfijaContext ctx) {
        Ast.Expresion base = visitPrimaria(ctx.primaria());

        for (var sufijo : ctx.sufijoPostfijo()) {
            if (sufijo.PARENTESIS_ABRE() != null) {
                throw pendiente(sufijo);
            }

            base = agregarAcceso(
                    base,
                    sufijo.IDENTIFICADOR(),
                    sufijo.expresion(),
                    sufijo.getStart()
            );
        }

        if (ctx.INCREMENTO() != null || ctx.DECREMENTO() != null) {
            throw pendiente(ctx);
        }

        return base;
    }

    private Ast.Expresion agregarAcceso(
            Ast.Expresion base,
            TerminalNode campo,
            YParser.ExpresionContext indice,
            Token inicio
    ) {
        if (campo != null) {
            return new Ast.Campo(
                    base,
                    campo.getText(),
                    posicion(campo.getSymbol())
            );
        }

        Ast.Expresion posicionDelArreglo = (Ast.Expresion) visit(indice);

        return new Ast.Indice(base, posicionDelArreglo, posicion(inicio));
    }

    private Ast.Expresion valorSimple(YParser.InicializadorContext ctx) {
        if (ctx.expresion() == null) {
            throw pendiente(ctx);
        }

        return (Ast.Expresion) visit(ctx.expresion());
    }

    @Override
    public Ast.Impresion visitSentenciaImprimir(
            YParser.SentenciaImprimirContext ctx
    ) {
        Ast.Expresion valor = (Ast.Expresion) visit(ctx.expresion());

        return new Ast.Impresion(
                List.of(valor),
                posicion(ctx.getStart())
        );
    }

    @Override
    public AstY.Retornar visitSentenciaRetornar(
            YParser.SentenciaRetornarContext ctx
    ) {
        Ast.Expresion valor = (Ast.Expresion) visit(ctx.expresion());

        return new AstY.Retornar(valor, posicion(ctx.getStart()));
    }

    @Override
    public Ast.Expresion visitExpresionAditiva(
            YParser.ExpresionAditivaContext ctx
    ) {
        return construirBinaria(ctx);
    }

    @Override
    public Ast.Expresion visitExpresionMultiplicativa(
            YParser.ExpresionMultiplicativaContext ctx
    ) {
        return construirBinaria(ctx);
    }

    private Ast.Expresion construirBinaria(ParserRuleContext ctx) {
        Ast.Expresion izquierda = (Ast.Expresion) visit(ctx.getChild(0));

        for (int i = 1; i < ctx.getChildCount(); i += 2) {
            TerminalNode operador = (TerminalNode) ctx.getChild(i);
            Ast.Expresion derecha = (Ast.Expresion) visit(ctx.getChild(i + 1));

            izquierda = new Ast.OperacionBinaria(
                    izquierda,
                    operador.getText(),
                    derecha,
                    posicion(operador.getSymbol())
            );
        }

        return izquierda;
    }

    @Override
    public Ast.Expresion visitPrimaria(YParser.PrimariaContext ctx) {
        Ast.Posicion inicio = posicion(ctx.getStart());

        if (ctx.ENTERO() != null) {
            return new Ast.Entero(new BigInteger(ctx.ENTERO().getText()), inicio);
        }

        if (ctx.IDENTIFICADOR() != null) {
            return new Ast.Identificador(ctx.IDENTIFICADOR().getText(), inicio);
        }

        if (ctx.expresion() != null) {
            return (Ast.Expresion) visit(ctx.expresion());
        }

        throw pendiente(ctx);
    }

    @Override
    public Ast.Nodo visitChildren(RuleNode nodo) {
        ParserRuleContext ctx = (ParserRuleContext) nodo;

        // Una regla intermedia con un solo hijo transmite el nodo de ese hijo.
        if (ctx.getChildCount() == 1
                && ctx.getChild(0) instanceof ParserRuleContext hijo) {
            return visit(hijo);
        }

        throw pendiente(ctx);
    }

    private UnsupportedOperationException pendiente(ParserRuleContext ctx) {
        return new UnsupportedOperationException(
                "AST pendiente para " + YParser.ruleNames[ctx.getRuleIndex()]
                        + " en linea " + ctx.getStart().getLine()
        );
    }
}