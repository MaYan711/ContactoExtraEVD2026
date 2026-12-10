// Generated from com/compi2/contacto/antlr/y/YParser.g4 by ANTLR 4.13.2
package com.compi2.contacto.antlr.y;
import org.antlr.v4.runtime.tree.ParseTreeVisitor;

/**
 * This interface defines a complete generic visitor for a parse tree produced
 * by {@link YParser}.
 *
 * @param <T> The return type of the visit operation. Use {@link Void} for
 * operations with no return type.
 */
public interface YParserVisitor<T> extends ParseTreeVisitor<T> {
	/**
	 * Visit a parse tree produced by {@link YParser#archivo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitArchivo(YParser.ArchivoContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#seccionEstructuras}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeccionEstructuras(YParser.SeccionEstructurasContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#seccionFunciones}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeccionFunciones(YParser.SeccionFuncionesContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#definicionEstructura}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDefinicionEstructura(YParser.DefinicionEstructuraContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#atributoEstructura}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAtributoEstructura(YParser.AtributoEstructuraContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#dimensionArreglo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDimensionArreglo(YParser.DimensionArregloContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#definicionFuncion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDefinicionFuncion(YParser.DefinicionFuncionContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#retornoFuncion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRetornoFuncion(YParser.RetornoFuncionContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#listaParametros}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitListaParametros(YParser.ListaParametrosContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#parametro}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParametro(YParser.ParametroContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#parametroValor}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParametroValor(YParser.ParametroValorContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#parametroArreglo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParametroArreglo(YParser.ParametroArregloContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#parametroEstructura}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParametroEstructura(YParser.ParametroEstructuraContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#bloque}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBloque(YParser.BloqueContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentencia}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentencia(YParser.SentenciaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentenciaSimple}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaSimple(YParser.SentenciaSimpleContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#declaracionVariable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeclaracionVariable(YParser.DeclaracionVariableContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#asignacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAsignacion(YParser.AsignacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#incrementoDecremento}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitIncrementoDecremento(YParser.IncrementoDecrementoContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#accesoAsignable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAccesoAsignable(YParser.AccesoAsignableContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sufijoAsignable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSufijoAsignable(YParser.SufijoAsignableContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#inicializador}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializador(YParser.InicializadorContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#inicializadorCompuesto}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializadorCompuesto(YParser.InicializadorCompuestoContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentenciaSi}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaSi(YParser.SentenciaSiContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#ramaSino}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRamaSino(YParser.RamaSinoContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#ramaContrario}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRamaContrario(YParser.RamaContrarioContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentenciaElegir}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaElegir(YParser.SentenciaElegirContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#ramaCaso}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRamaCaso(YParser.RamaCasoContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#ramaSiempre}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRamaSiempre(YParser.RamaSiempreContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentenciaPara}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaPara(YParser.SentenciaParaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#inicializacionPara}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializacionPara(YParser.InicializacionParaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#actualizacionPara}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitActualizacionPara(YParser.ActualizacionParaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentenciaMientras}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaMientras(YParser.SentenciaMientrasContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentenciaHacerMientras}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaHacerMientras(YParser.SentenciaHacerMientrasContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentenciaImprimir}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaImprimir(YParser.SentenciaImprimirContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#llamadaLeer}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLlamadaLeer(YParser.LlamadaLeerContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sentenciaRetornar}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaRetornar(YParser.SentenciaRetornarContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#llamadaFuncion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLlamadaFuncion(YParser.LlamadaFuncionContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#listaArgumentos}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitListaArgumentos(YParser.ListaArgumentosContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresion(YParser.ExpresionContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresionOr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionOr(YParser.ExpresionOrContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresionAnd}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionAnd(YParser.ExpresionAndContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresionIgualdad}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionIgualdad(YParser.ExpresionIgualdadContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresionRelacional}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionRelacional(YParser.ExpresionRelacionalContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresionAditiva}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionAditiva(YParser.ExpresionAditivaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresionMultiplicativa}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionMultiplicativa(YParser.ExpresionMultiplicativaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresionUnaria}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionUnaria(YParser.ExpresionUnariaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#expresionPostfija}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionPostfija(YParser.ExpresionPostfijaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#sufijoPostfijo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSufijoPostfijo(YParser.SufijoPostfijoContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#primaria}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPrimaria(YParser.PrimariaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#tipoDato}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTipoDato(YParser.TipoDatoContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#finLinea}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFinLinea(YParser.FinLineaContext ctx);
	/**
	 * Visit a parse tree produced by {@link YParser#finSentencia}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFinSentencia(YParser.FinSentenciaContext ctx);
}