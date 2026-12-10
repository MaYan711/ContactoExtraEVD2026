// Generated from com/compi2/contacto/antlr/piglatin/PigLatinParser.g4 by ANTLR 4.13.2
package com.compi2.contacto.antlr.piglatin;
import org.antlr.v4.runtime.tree.ParseTreeVisitor;

/**
 * This interface defines a complete generic visitor for a parse tree produced
 * by {@link PigLatinParser}.
 *
 * @param <T> The return type of the visit operation. Use {@link Void} for
 * operations with no return type.
 */
public interface PigLatinParserVisitor<T> extends ParseTreeVisitor<T> {
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#archivo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitArchivo(PigLatinParser.ArchivoContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#importacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitImportacion(PigLatinParser.ImportacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#rutaImportacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRutaImportacion(PigLatinParser.RutaImportacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#extensionImportacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExtensionImportacion(PigLatinParser.ExtensionImportacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#seccionVariables}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeccionVariables(PigLatinParser.SeccionVariablesContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#seccionPrincipal}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeccionPrincipal(PigLatinParser.SeccionPrincipalContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#declaracionGlobal}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeclaracionGlobal(PigLatinParser.DeclaracionGlobalContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#declaracionVariable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeclaracionVariable(PigLatinParser.DeclaracionVariableContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#definicionVariable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDefinicionVariable(PigLatinParser.DefinicionVariableContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#tipoDato}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTipoDato(PigLatinParser.TipoDatoContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#declaracionArreglo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeclaracionArreglo(PigLatinParser.DeclaracionArregloContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#dimensionDeclaracion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDimensionDeclaracion(PigLatinParser.DimensionDeclaracionContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#tipoDatoArreglo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTipoDatoArreglo(PigLatinParser.TipoDatoArregloContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#inicializadorCompuesto}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializadorCompuesto(PigLatinParser.InicializadorCompuestoContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#inicializador}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializador(PigLatinParser.InicializadorContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentencia}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentencia(PigLatinParser.SentenciaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#bloque}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBloque(PigLatinParser.BloqueContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentenciaExpresion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaExpresion(PigLatinParser.SentenciaExpresionContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentenciaEntrada}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaEntrada(PigLatinParser.SentenciaEntradaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentenciaSalida}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaSalida(PigLatinParser.SentenciaSalidaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentenciaSi}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaSi(PigLatinParser.SentenciaSiContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#ramaAliter}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRamaAliter(PigLatinParser.RamaAliterContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentenciaMientras}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaMientras(PigLatinParser.SentenciaMientrasContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentenciaHacerMientras}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaHacerMientras(PigLatinParser.SentenciaHacerMientrasContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentenciaPara}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaPara(PigLatinParser.SentenciaParaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#inicializacionPara}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializacionPara(PigLatinParser.InicializacionParaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#declaracionPara}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeclaracionPara(PigLatinParser.DeclaracionParaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#definicionVariableSinFin}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDefinicionVariableSinFin(PigLatinParser.DefinicionVariableSinFinContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sentenciaInterrupcion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaInterrupcion(PigLatinParser.SentenciaInterrupcionContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresion(PigLatinParser.ExpresionContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionAsignacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionAsignacion(PigLatinParser.ExpresionAsignacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionOr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionOr(PigLatinParser.ExpresionOrContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionAnd}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionAnd(PigLatinParser.ExpresionAndContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionIgualdad}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionIgualdad(PigLatinParser.ExpresionIgualdadContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionRelacional}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionRelacional(PigLatinParser.ExpresionRelacionalContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionAditiva}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionAditiva(PigLatinParser.ExpresionAditivaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionMultiplicativa}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionMultiplicativa(PigLatinParser.ExpresionMultiplicativaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionUnaria}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionUnaria(PigLatinParser.ExpresionUnariaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#expresionPostfija}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionPostfija(PigLatinParser.ExpresionPostfijaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sufijoPostfijo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSufijoPostfijo(PigLatinParser.SufijoPostfijoContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#primaria}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPrimaria(PigLatinParser.PrimariaContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#creacionObjeto}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCreacionObjeto(PigLatinParser.CreacionObjetoContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#argumentos}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitArgumentos(PigLatinParser.ArgumentosContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#listaArgumentos}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitListaArgumentos(PigLatinParser.ListaArgumentosContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#accesoAsignable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAccesoAsignable(PigLatinParser.AccesoAsignableContext ctx);
	/**
	 * Visit a parse tree produced by {@link PigLatinParser#sufijoAsignable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSufijoAsignable(PigLatinParser.SufijoAsignableContext ctx);
}