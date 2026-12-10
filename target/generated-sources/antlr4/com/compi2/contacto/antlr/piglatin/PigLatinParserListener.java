// Generated from com/compi2/contacto/antlr/piglatin/PigLatinParser.g4 by ANTLR 4.13.2
package com.compi2.contacto.antlr.piglatin;
import org.antlr.v4.runtime.tree.ParseTreeListener;

/**
 * This interface defines a complete listener for a parse tree produced by
 * {@link PigLatinParser}.
 */
public interface PigLatinParserListener extends ParseTreeListener {
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#archivo}.
	 * @param ctx the parse tree
	 */
	void enterArchivo(PigLatinParser.ArchivoContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#archivo}.
	 * @param ctx the parse tree
	 */
	void exitArchivo(PigLatinParser.ArchivoContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#importacion}.
	 * @param ctx the parse tree
	 */
	void enterImportacion(PigLatinParser.ImportacionContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#importacion}.
	 * @param ctx the parse tree
	 */
	void exitImportacion(PigLatinParser.ImportacionContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#rutaImportacion}.
	 * @param ctx the parse tree
	 */
	void enterRutaImportacion(PigLatinParser.RutaImportacionContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#rutaImportacion}.
	 * @param ctx the parse tree
	 */
	void exitRutaImportacion(PigLatinParser.RutaImportacionContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#extensionImportacion}.
	 * @param ctx the parse tree
	 */
	void enterExtensionImportacion(PigLatinParser.ExtensionImportacionContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#extensionImportacion}.
	 * @param ctx the parse tree
	 */
	void exitExtensionImportacion(PigLatinParser.ExtensionImportacionContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#seccionVariables}.
	 * @param ctx the parse tree
	 */
	void enterSeccionVariables(PigLatinParser.SeccionVariablesContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#seccionVariables}.
	 * @param ctx the parse tree
	 */
	void exitSeccionVariables(PigLatinParser.SeccionVariablesContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#seccionPrincipal}.
	 * @param ctx the parse tree
	 */
	void enterSeccionPrincipal(PigLatinParser.SeccionPrincipalContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#seccionPrincipal}.
	 * @param ctx the parse tree
	 */
	void exitSeccionPrincipal(PigLatinParser.SeccionPrincipalContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#declaracionGlobal}.
	 * @param ctx the parse tree
	 */
	void enterDeclaracionGlobal(PigLatinParser.DeclaracionGlobalContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#declaracionGlobal}.
	 * @param ctx the parse tree
	 */
	void exitDeclaracionGlobal(PigLatinParser.DeclaracionGlobalContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#declaracionVariable}.
	 * @param ctx the parse tree
	 */
	void enterDeclaracionVariable(PigLatinParser.DeclaracionVariableContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#declaracionVariable}.
	 * @param ctx the parse tree
	 */
	void exitDeclaracionVariable(PigLatinParser.DeclaracionVariableContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#definicionVariable}.
	 * @param ctx the parse tree
	 */
	void enterDefinicionVariable(PigLatinParser.DefinicionVariableContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#definicionVariable}.
	 * @param ctx the parse tree
	 */
	void exitDefinicionVariable(PigLatinParser.DefinicionVariableContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#tipoDato}.
	 * @param ctx the parse tree
	 */
	void enterTipoDato(PigLatinParser.TipoDatoContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#tipoDato}.
	 * @param ctx the parse tree
	 */
	void exitTipoDato(PigLatinParser.TipoDatoContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#declaracionArreglo}.
	 * @param ctx the parse tree
	 */
	void enterDeclaracionArreglo(PigLatinParser.DeclaracionArregloContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#declaracionArreglo}.
	 * @param ctx the parse tree
	 */
	void exitDeclaracionArreglo(PigLatinParser.DeclaracionArregloContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#dimensionDeclaracion}.
	 * @param ctx the parse tree
	 */
	void enterDimensionDeclaracion(PigLatinParser.DimensionDeclaracionContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#dimensionDeclaracion}.
	 * @param ctx the parse tree
	 */
	void exitDimensionDeclaracion(PigLatinParser.DimensionDeclaracionContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#tipoDatoArreglo}.
	 * @param ctx the parse tree
	 */
	void enterTipoDatoArreglo(PigLatinParser.TipoDatoArregloContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#tipoDatoArreglo}.
	 * @param ctx the parse tree
	 */
	void exitTipoDatoArreglo(PigLatinParser.TipoDatoArregloContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#inicializadorCompuesto}.
	 * @param ctx the parse tree
	 */
	void enterInicializadorCompuesto(PigLatinParser.InicializadorCompuestoContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#inicializadorCompuesto}.
	 * @param ctx the parse tree
	 */
	void exitInicializadorCompuesto(PigLatinParser.InicializadorCompuestoContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#inicializador}.
	 * @param ctx the parse tree
	 */
	void enterInicializador(PigLatinParser.InicializadorContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#inicializador}.
	 * @param ctx the parse tree
	 */
	void exitInicializador(PigLatinParser.InicializadorContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentencia}.
	 * @param ctx the parse tree
	 */
	void enterSentencia(PigLatinParser.SentenciaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentencia}.
	 * @param ctx the parse tree
	 */
	void exitSentencia(PigLatinParser.SentenciaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#bloque}.
	 * @param ctx the parse tree
	 */
	void enterBloque(PigLatinParser.BloqueContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#bloque}.
	 * @param ctx the parse tree
	 */
	void exitBloque(PigLatinParser.BloqueContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentenciaExpresion}.
	 * @param ctx the parse tree
	 */
	void enterSentenciaExpresion(PigLatinParser.SentenciaExpresionContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentenciaExpresion}.
	 * @param ctx the parse tree
	 */
	void exitSentenciaExpresion(PigLatinParser.SentenciaExpresionContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentenciaEntrada}.
	 * @param ctx the parse tree
	 */
	void enterSentenciaEntrada(PigLatinParser.SentenciaEntradaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentenciaEntrada}.
	 * @param ctx the parse tree
	 */
	void exitSentenciaEntrada(PigLatinParser.SentenciaEntradaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentenciaSalida}.
	 * @param ctx the parse tree
	 */
	void enterSentenciaSalida(PigLatinParser.SentenciaSalidaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentenciaSalida}.
	 * @param ctx the parse tree
	 */
	void exitSentenciaSalida(PigLatinParser.SentenciaSalidaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentenciaSi}.
	 * @param ctx the parse tree
	 */
	void enterSentenciaSi(PigLatinParser.SentenciaSiContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentenciaSi}.
	 * @param ctx the parse tree
	 */
	void exitSentenciaSi(PigLatinParser.SentenciaSiContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#ramaAliter}.
	 * @param ctx the parse tree
	 */
	void enterRamaAliter(PigLatinParser.RamaAliterContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#ramaAliter}.
	 * @param ctx the parse tree
	 */
	void exitRamaAliter(PigLatinParser.RamaAliterContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentenciaMientras}.
	 * @param ctx the parse tree
	 */
	void enterSentenciaMientras(PigLatinParser.SentenciaMientrasContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentenciaMientras}.
	 * @param ctx the parse tree
	 */
	void exitSentenciaMientras(PigLatinParser.SentenciaMientrasContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentenciaHacerMientras}.
	 * @param ctx the parse tree
	 */
	void enterSentenciaHacerMientras(PigLatinParser.SentenciaHacerMientrasContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentenciaHacerMientras}.
	 * @param ctx the parse tree
	 */
	void exitSentenciaHacerMientras(PigLatinParser.SentenciaHacerMientrasContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentenciaPara}.
	 * @param ctx the parse tree
	 */
	void enterSentenciaPara(PigLatinParser.SentenciaParaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentenciaPara}.
	 * @param ctx the parse tree
	 */
	void exitSentenciaPara(PigLatinParser.SentenciaParaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#inicializacionPara}.
	 * @param ctx the parse tree
	 */
	void enterInicializacionPara(PigLatinParser.InicializacionParaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#inicializacionPara}.
	 * @param ctx the parse tree
	 */
	void exitInicializacionPara(PigLatinParser.InicializacionParaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#declaracionPara}.
	 * @param ctx the parse tree
	 */
	void enterDeclaracionPara(PigLatinParser.DeclaracionParaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#declaracionPara}.
	 * @param ctx the parse tree
	 */
	void exitDeclaracionPara(PigLatinParser.DeclaracionParaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#definicionVariableSinFin}.
	 * @param ctx the parse tree
	 */
	void enterDefinicionVariableSinFin(PigLatinParser.DefinicionVariableSinFinContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#definicionVariableSinFin}.
	 * @param ctx the parse tree
	 */
	void exitDefinicionVariableSinFin(PigLatinParser.DefinicionVariableSinFinContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sentenciaInterrupcion}.
	 * @param ctx the parse tree
	 */
	void enterSentenciaInterrupcion(PigLatinParser.SentenciaInterrupcionContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sentenciaInterrupcion}.
	 * @param ctx the parse tree
	 */
	void exitSentenciaInterrupcion(PigLatinParser.SentenciaInterrupcionContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresion}.
	 * @param ctx the parse tree
	 */
	void enterExpresion(PigLatinParser.ExpresionContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresion}.
	 * @param ctx the parse tree
	 */
	void exitExpresion(PigLatinParser.ExpresionContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionAsignacion}.
	 * @param ctx the parse tree
	 */
	void enterExpresionAsignacion(PigLatinParser.ExpresionAsignacionContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionAsignacion}.
	 * @param ctx the parse tree
	 */
	void exitExpresionAsignacion(PigLatinParser.ExpresionAsignacionContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionOr}.
	 * @param ctx the parse tree
	 */
	void enterExpresionOr(PigLatinParser.ExpresionOrContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionOr}.
	 * @param ctx the parse tree
	 */
	void exitExpresionOr(PigLatinParser.ExpresionOrContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionAnd}.
	 * @param ctx the parse tree
	 */
	void enterExpresionAnd(PigLatinParser.ExpresionAndContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionAnd}.
	 * @param ctx the parse tree
	 */
	void exitExpresionAnd(PigLatinParser.ExpresionAndContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionIgualdad}.
	 * @param ctx the parse tree
	 */
	void enterExpresionIgualdad(PigLatinParser.ExpresionIgualdadContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionIgualdad}.
	 * @param ctx the parse tree
	 */
	void exitExpresionIgualdad(PigLatinParser.ExpresionIgualdadContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionRelacional}.
	 * @param ctx the parse tree
	 */
	void enterExpresionRelacional(PigLatinParser.ExpresionRelacionalContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionRelacional}.
	 * @param ctx the parse tree
	 */
	void exitExpresionRelacional(PigLatinParser.ExpresionRelacionalContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionAditiva}.
	 * @param ctx the parse tree
	 */
	void enterExpresionAditiva(PigLatinParser.ExpresionAditivaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionAditiva}.
	 * @param ctx the parse tree
	 */
	void exitExpresionAditiva(PigLatinParser.ExpresionAditivaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionMultiplicativa}.
	 * @param ctx the parse tree
	 */
	void enterExpresionMultiplicativa(PigLatinParser.ExpresionMultiplicativaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionMultiplicativa}.
	 * @param ctx the parse tree
	 */
	void exitExpresionMultiplicativa(PigLatinParser.ExpresionMultiplicativaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionUnaria}.
	 * @param ctx the parse tree
	 */
	void enterExpresionUnaria(PigLatinParser.ExpresionUnariaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionUnaria}.
	 * @param ctx the parse tree
	 */
	void exitExpresionUnaria(PigLatinParser.ExpresionUnariaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#expresionPostfija}.
	 * @param ctx the parse tree
	 */
	void enterExpresionPostfija(PigLatinParser.ExpresionPostfijaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#expresionPostfija}.
	 * @param ctx the parse tree
	 */
	void exitExpresionPostfija(PigLatinParser.ExpresionPostfijaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sufijoPostfijo}.
	 * @param ctx the parse tree
	 */
	void enterSufijoPostfijo(PigLatinParser.SufijoPostfijoContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sufijoPostfijo}.
	 * @param ctx the parse tree
	 */
	void exitSufijoPostfijo(PigLatinParser.SufijoPostfijoContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#primaria}.
	 * @param ctx the parse tree
	 */
	void enterPrimaria(PigLatinParser.PrimariaContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#primaria}.
	 * @param ctx the parse tree
	 */
	void exitPrimaria(PigLatinParser.PrimariaContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#creacionObjeto}.
	 * @param ctx the parse tree
	 */
	void enterCreacionObjeto(PigLatinParser.CreacionObjetoContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#creacionObjeto}.
	 * @param ctx the parse tree
	 */
	void exitCreacionObjeto(PigLatinParser.CreacionObjetoContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#argumentos}.
	 * @param ctx the parse tree
	 */
	void enterArgumentos(PigLatinParser.ArgumentosContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#argumentos}.
	 * @param ctx the parse tree
	 */
	void exitArgumentos(PigLatinParser.ArgumentosContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#listaArgumentos}.
	 * @param ctx the parse tree
	 */
	void enterListaArgumentos(PigLatinParser.ListaArgumentosContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#listaArgumentos}.
	 * @param ctx the parse tree
	 */
	void exitListaArgumentos(PigLatinParser.ListaArgumentosContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#accesoAsignable}.
	 * @param ctx the parse tree
	 */
	void enterAccesoAsignable(PigLatinParser.AccesoAsignableContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#accesoAsignable}.
	 * @param ctx the parse tree
	 */
	void exitAccesoAsignable(PigLatinParser.AccesoAsignableContext ctx);
	/**
	 * Enter a parse tree produced by {@link PigLatinParser#sufijoAsignable}.
	 * @param ctx the parse tree
	 */
	void enterSufijoAsignable(PigLatinParser.SufijoAsignableContext ctx);
	/**
	 * Exit a parse tree produced by {@link PigLatinParser#sufijoAsignable}.
	 * @param ctx the parse tree
	 */
	void exitSufijoAsignable(PigLatinParser.SufijoAsignableContext ctx);
}