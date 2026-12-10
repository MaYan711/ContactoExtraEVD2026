// Generated from com/compi2/contacto/antlr/zetariano/ZetarianoParser.g4 by ANTLR 4.13.2
package com.compi2.contacto.antlr.zetariano;
import org.antlr.v4.runtime.tree.ParseTreeVisitor;

/**
 * This interface defines a complete generic visitor for a parse tree produced
 * by {@link ZetarianoParser}.
 *
 * @param <T> The return type of the visit operation. Use {@link Void} for
 * operations with no return type.
 */
public interface ZetarianoParserVisitor<T> extends ParseTreeVisitor<T> {
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#archivo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitArchivo(ZetarianoParser.ArchivoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#declaracionPaquete}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeclaracionPaquete(ZetarianoParser.DeclaracionPaqueteContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#importacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitImportacion(ZetarianoParser.ImportacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#nombreCalificado}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNombreCalificado(ZetarianoParser.NombreCalificadoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#definicionClase}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDefinicionClase(ZetarianoParser.DefinicionClaseContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#herencia}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHerencia(ZetarianoParser.HerenciaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#miembroClase}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMiembroClase(ZetarianoParser.MiembroClaseContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#atributo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAtributo(ZetarianoParser.AtributoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#constructor}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConstructor(ZetarianoParser.ConstructorContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#metodo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMetodo(ZetarianoParser.MetodoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#modificadorAcceso}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitModificadorAcceso(ZetarianoParser.ModificadorAccesoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#tipoRetorno}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTipoRetorno(ZetarianoParser.TipoRetornoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#tipo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTipo(ZetarianoParser.TipoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#tipoBase}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTipoBase(ZetarianoParser.TipoBaseContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#corchetesVacios}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCorchetesVacios(ZetarianoParser.CorchetesVaciosContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#listaParametros}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitListaParametros(ZetarianoParser.ListaParametrosContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#parametro}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParametro(ZetarianoParser.ParametroContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#bloque}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBloque(ZetarianoParser.BloqueContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#sentencia}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentencia(ZetarianoParser.SentenciaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#declaracionLocal}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeclaracionLocal(ZetarianoParser.DeclaracionLocalContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#inicializador}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializador(ZetarianoParser.InicializadorContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#inicializadorLista}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializadorLista(ZetarianoParser.InicializadorListaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#sentenciaIf}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaIf(ZetarianoParser.SentenciaIfContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#sentenciaSwitch}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaSwitch(ZetarianoParser.SentenciaSwitchContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#bloqueSwitch}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBloqueSwitch(ZetarianoParser.BloqueSwitchContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#sentenciaFor}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaFor(ZetarianoParser.SentenciaForContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#inicializacionFor}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInicializacionFor(ZetarianoParser.InicializacionForContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#listaExpresiones}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitListaExpresiones(ZetarianoParser.ListaExpresionesContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#sentenciaWhile}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaWhile(ZetarianoParser.SentenciaWhileContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#sentenciaDoWhile}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaDoWhile(ZetarianoParser.SentenciaDoWhileContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#sentenciaReturn}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSentenciaReturn(ZetarianoParser.SentenciaReturnContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresion(ZetarianoParser.ExpresionContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionAsignacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionAsignacion(ZetarianoParser.ExpresionAsignacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#operadorAsignacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitOperadorAsignacion(ZetarianoParser.OperadorAsignacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionTernaria}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionTernaria(ZetarianoParser.ExpresionTernariaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionOr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionOr(ZetarianoParser.ExpresionOrContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionAnd}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionAnd(ZetarianoParser.ExpresionAndContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionIgualdad}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionIgualdad(ZetarianoParser.ExpresionIgualdadContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionRelacional}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionRelacional(ZetarianoParser.ExpresionRelacionalContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionAditiva}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionAditiva(ZetarianoParser.ExpresionAditivaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionMultiplicativa}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionMultiplicativa(ZetarianoParser.ExpresionMultiplicativaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionUnaria}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionUnaria(ZetarianoParser.ExpresionUnariaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#expresionPostfija}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExpresionPostfija(ZetarianoParser.ExpresionPostfijaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#sufijoPostfijo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSufijoPostfijo(ZetarianoParser.SufijoPostfijoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#miembroAcceso}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMiembroAcceso(ZetarianoParser.MiembroAccesoContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#primaria}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPrimaria(ZetarianoParser.PrimariaContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#creacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCreacion(ZetarianoParser.CreacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#argumentosConstructor}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitArgumentosConstructor(ZetarianoParser.ArgumentosConstructorContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#dimensionCreacion}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDimensionCreacion(ZetarianoParser.DimensionCreacionContext ctx);
	/**
	 * Visit a parse tree produced by {@link ZetarianoParser#listaArgumentos}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitListaArgumentos(ZetarianoParser.ListaArgumentosContext ctx);
}