package semantico;

import ast.Ast;

import semantico.errores.ErrorSemantico;
import semantico.simbolos.CategoriaSimbolo;
import semantico.simbolos.Simbolo;
import semantico.simbolos.TablaSimbolos;
import semantico.tipos.TablaTipos;
import semantico.tipos.TipoDato;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class AnalizadorSemantico {

    private final TablaTipos tablaTipos = new TablaTipos();

    private TablaSimbolos tablaSimbolos = new TablaSimbolos();

    private final List<ErrorSemantico> errores =
            new ArrayList<>();

    public void analizar(Ast.ProgramaPig programa) {

        errores.clear();

        tablaSimbolos = new TablaSimbolos();

        // Registrar variables globales

        for (var declaracion : programa.globales()) {

            analizarSentencia(declaracion);
        }

        // Entrar al bloque principal

        tablaSimbolos.entrarAmbito("MAIOR");

        try {

            for (var sentencia : programa.sentencias()) {

                analizarSentencia(sentencia);
            }

        } finally {

            tablaSimbolos.salirAmbito();
        }
    }

    private void analizarSentencia(Ast.Sentencia sentencia) {

        switch (sentencia) {

            case Ast.VariableNominal variable -> analizarNominal(variable);

            case Ast.DeclaracionVariable declaracion ->
                    analizarDeclaracion(declaracion);

            case Ast.Asignacion asignacion ->
                    analizarAsignacion(asignacion);

            case Ast.Impresion impresion ->
                    analizarImpresion(impresion);

            case Ast.Si condicional -> analizarSi(condicional);

            case Ast.Mientras ciclo -> {
                verificarCondicion(ciclo.condicion());
                analizarBloque("dum", ciclo.cuerpo());
            }

            case Ast.HacerMientras ciclo -> {
                analizarBloque("facere", ciclo.cuerpo());
                verificarCondicion(ciclo.condicion());
            }

            case Ast.Para ciclo -> analizarPara(ciclo);

            case Ast.Cambio cambio -> analizarCambio(cambio);

            default -> throw new UnsupportedOperationException(
                    "Sentencia pendiente de analizar"
            );
        }
    }

    private void analizarNominal(Ast.VariableNominal variable) {
        var posicion = variable.posicion();

        if (tablaSimbolos.existeEnAmbitoActual(variable.nombre())) {
            registrarError("Variable duplicada: " + variable.nombre(), posicion);
            return;
        }

        if (!tablaTipos.existeTipoY(variable.tipo())) {
            registrarError("Tipo desconocido: " + variable.tipo(), posicion);
            return;
        }

        if (variable.inicializador() != null) {
            validarValorImportado(
                    variable.tipo(), List.of(), variable.inicializador(), variable.nombre()
            );
        }

        tablaSimbolos.declarar(
                variable.nombre(), TipoDato.ERROR, CategoriaSimbolo.VARIABLE,
                posicion.linea(), posicion.columna(), variable.tipo()
        );
    }

    private void validarValorImportado(
            String tipo,
            List<Optional<java.math.BigInteger>> dimensiones,
            Ast.Expresion valor,
            String nombre
    ) {
        if (!dimensiones.isEmpty()) {
            if (!(valor instanceof Ast.Inicializador lista)) {
                registrarError("Se esperaba un arreglo para " + nombre, valor.posicion());
                return;
            }

            var longitud = dimensiones.get(0);
            var cantidad = java.math.BigInteger.valueOf(lista.elementos().size());
            if (longitud.isPresent() && !longitud.get().equals(cantidad)) {
                registrarError("Cantidad de elementos incorrecta para " + nombre,
                        valor.posicion());
                return;
            }

            for (var elemento : lista.elementos()) {
                validarValorImportado(tipo, dimensiones.subList(1, dimensiones.size()),
                        elemento, nombre);
            }
            return;
        }

        var esperado = TipoDato.desdeY(tipo);
        if (esperado != TipoDato.ERROR) {
            if (valor instanceof Ast.Inicializador) {
                registrarError("Se esperaba " + tipo + " para " + nombre, valor.posicion());
                return;
            }

            var obtenido = analizarExpresion(valor);
            if (obtenido != TipoDato.ERROR && !tablaTipos.esAsignable(esperado, obtenido)) {
                registrarError("Para " + nombre + " se esperaba " + tipo
                        + " y se obtuvo " + obtenido, valor.posicion());
            }
            return;
        }

        if (valor instanceof Ast.Identificador id) {
            var simbolo = tablaSimbolos.buscar(id.nombre());
            if (simbolo.isEmpty()) {
                registrarError("Variable no declarada: " + id.nombre(), id.posicion());
            } else if (!tipo.equals(simbolo.get().tipoDeclarado())) {
                registrarError("Se esperaba " + tipo + " para " + nombre, id.posicion());
            }
            return;
        }

        if (!(valor instanceof Ast.Inicializador lista)) {
            registrarError("Se esperaba un inicializador de " + tipo, valor.posicion());
            return;
        }

        var campos = tablaTipos.obtenerCampos().stream()
                .filter(campo -> campo.estructura().equals(tipo))
                .toList();

        if (campos.size() != lista.elementos().size()) {
            registrarError("Cantidad de campos incorrecta para " + tipo, valor.posicion());
            return;
        }

        for (int i = 0; i < campos.size(); i++) {
            var campo = campos.get(i);
            validarValorImportado(campo.tipoBase(), campo.longitudes(),
                    lista.elementos().get(i), tipo + "." + campo.nombre());
        }
    }

    private void analizarPara(Ast.Para ciclo) {
        var posicion = ciclo.posicion();
        String ambito = tablaSimbolos.obtenerAmbitoActual()
                + "/per@" + posicion.linea() + ":" + posicion.columna();

        tablaSimbolos.entrarAmbito(ambito);

        try {
            if (ciclo.inicio() instanceof Ast.Declaracion declaracion) {
                analizarSentencia(declaracion);
            } else if (ciclo.inicio() instanceof Ast.Expresion expresion) {
                analizarExpresionDeCabecera(expresion);
            }

            if (ciclo.condicion() != null) {
                verificarCondicion(ciclo.condicion());
            }

            analizarBloque("cuerpo", ciclo.cuerpo());

            if (ciclo.actualizacion() != null) {
                analizarExpresionDeCabecera(ciclo.actualizacion());
            }
        } finally {
            tablaSimbolos.salirAmbito();
        }
    }

    private void analizarExpresionDeCabecera(Ast.Expresion expresion) {
        if (expresion instanceof Ast.Asignacion asignacion) {
            analizarAsignacion(asignacion);
        } else {
            analizarExpresion(expresion);
        }
    }

    private void analizarSi(Ast.Si condicional) {
        verificarCondicion(condicional.condicion());
        analizarBloque("si", condicional.cuerpo());

        for (var alternativa : condicional.alternativas()) {
            if (alternativa.condicion() != null) {
                verificarCondicion(alternativa.condicion());
            }
            analizarBloque("aliter", alternativa.cuerpo());
        }
    }

    private void verificarCondicion(Ast.Expresion condicion) {
        TipoDato tipo = analizarExpresion(condicion);

        if (tipo != TipoDato.ERROR && tipo != TipoDato.BOOLEANO) {
            registrarError(
                    "La condición debe ser BOOLEANO y se obtuvo " + tipo,
                    condicion.posicion()
            );
        }
    }

    private void analizarBloque(String nombre, Ast.Bloque bloque) {
        var posicion = bloque.posicion();
        String ambito = tablaSimbolos.obtenerAmbitoActual()
                + "/" + nombre
                + "@" + posicion.linea() + ":" + posicion.columna();

        tablaSimbolos.entrarAmbito(ambito);
        try {
            for (var sentencia : bloque.sentencias()) {
                analizarSentencia(sentencia);
            }
        } finally {
            tablaSimbolos.salirAmbito();
        }
    }

    private void analizarDeclaracion(
            Ast.DeclaracionVariable declaracion
    ) {

        if (tablaSimbolos.existeEnAmbitoActual(
                declaracion.nombre()
        )) {

            registrarError(
                    "Variable duplicada: " + declaracion.nombre(),
                    declaracion.posicion()
            );

            return;
        }

        if (declaracion.inicializador() != null) {

            TipoDato tipoValor = analizarExpresion(
                    declaracion.inicializador()
            );

            if (tipoValor != TipoDato.ERROR
                    && !tablaTipos.esAsignable(
                    declaracion.tipo(),
                    tipoValor
            )) {

                registrarError(
                        "No se puede asignar "
                                + tipoValor
                                + " a una variable de tipo "
                                + declaracion.tipo(),
                        declaracion.posicion()
                );
            }
        }

        tablaSimbolos.declarar(
                declaracion.nombre(),
                declaracion.tipo(),
                CategoriaSimbolo.VARIABLE,
                declaracion.posicion().linea(),
                declaracion.posicion().columna()
        );
    }

    private void analizarAsignacion(Ast.Asignacion asignacion) {

        Optional<Simbolo> encontrado =
                tablaSimbolos.buscar(asignacion.nombre());

        TipoDato tipoValor =
                analizarExpresion(asignacion.valor());

        if (encontrado.isEmpty()) {

            registrarError(
                    "Variable no declarada: " + asignacion.nombre(),
                    asignacion.posicion()
            );

            return;
        }

        Simbolo simbolo = encontrado.get();

        if (tipoValor != TipoDato.ERROR
                && !tablaTipos.esAsignable(
                simbolo.tipo(),
                tipoValor
        )) {

            registrarError(
                    "Asignacion incompatible para "
                            + simbolo.nombre()
                            + ". Se esperaba "
                            + simbolo.tipo()
                            + " y se obtuvo "
                            + tipoValor,
                    asignacion.posicion()
            );
        }
    }

    private void analizarImpresion(Ast.Impresion impresion) {

        for (var valor : impresion.valores()) {

            analizarExpresion(valor);
        }
    }


    private TipoDato analizarExpresion(
            Ast.Expresion expresion
    ) {

        return switch (expresion) {

            case Ast.Entero entero ->
                    TipoDato.ENTERO;

            case Ast.Decimal decimal ->
                    TipoDato.DECIMAL;

            case Ast.Texto texto ->
                    TipoDato.CADENA;

            case Ast.Caracter caracter ->
                    TipoDato.CARACTER;

            case Ast.Booleano booleano ->
                    TipoDato.BOOLEANO;

            case Ast.Identificador identificador ->
                    analizarIdentificador(identificador);

            case Ast.OperacionBinaria binaria ->
                    analizarOperacionBinaria(binaria);

            case Ast.OperacionUnaria unaria ->
                    analizarOperacionUnaria(unaria);

            case Ast.Cambio cambio -> analizarCambio(cambio);

            default -> throw new UnsupportedOperationException(
                    "Expresion pendiente de analizar"
            );
        };
    }


    private TipoDato analizarCambio(Ast.Cambio cambio) {
        if (!(cambio.operando() instanceof Ast.Identificador identificador)) {
            throw new UnsupportedOperationException(
                    "Cambio sobre un operando distinto de una variable simple pendiente en línea "
                            + cambio.posicion().linea()
            );
        }

        TipoDato tipo = analizarIdentificador(identificador);

        if (tipo == TipoDato.ERROR) {
            return TipoDato.ERROR;
        }

        if (!tipo.esNumerico()) {
            registrarError(
                    "El operador " + cambio.operador()
                            + " requiere una variable numérica; "
                            + identificador.nombre() + " es de tipo " + tipo,
                    cambio.posicion()
            );
            return TipoDato.ERROR;
        }

        return tipo;
    }
    private TipoDato analizarIdentificador(
            Ast.Identificador identificador
    ) {

        Optional<Simbolo> encontrado =
                tablaSimbolos.buscar(identificador.nombre());

        if (encontrado.isEmpty()) {

            registrarError(
                    "Variable no declarada: "
                            + identificador.nombre(),
                    identificador.posicion()
            );

            return TipoDato.ERROR;
        }

        return encontrado.get().tipo();
    }

    private TipoDato analizarOperacionBinaria(
            Ast.OperacionBinaria operacion
    ) {

        TipoDato izquierdo =
                analizarExpresion(operacion.izquierda());

        TipoDato derecho =
                analizarExpresion(operacion.derecha());

        if (izquierdo == TipoDato.ERROR
                || derecho == TipoDato.ERROR) {

            return TipoDato.ERROR;
        }

        TipoDato resultado = tablaTipos.obtenerTipoResultado(
                izquierdo,
                operacion.operador(),
                derecho
        );

        if (resultado == TipoDato.ERROR) {

            registrarError(
                    "Operacion incompatible: "
                            + izquierdo
                            + " "
                            + operacion.operador()
                            + " "
                            + derecho,
                    operacion.posicion()
            );
        }

        return resultado;
    }

    private TipoDato analizarOperacionUnaria(
            Ast.OperacionUnaria operacion
    ) {

        TipoDato operando =
                analizarExpresion(operacion.operando());

        if (operando == TipoDato.ERROR) {
            return TipoDato.ERROR;
        }

        TipoDato resultado = tablaTipos.obtenerTipoUnario(
                operacion.operador(),
                operando
        );

        if (resultado == TipoDato.ERROR) {

            registrarError(
                    "Operador "
                            + operacion.operador()
                            + " incompatible con "
                            + operando,
                    operacion.posicion()
            );
        }

        return resultado;
    }

    private void registrarError(
            String descripcion,
            Ast.Posicion posicion
    ) {

        errores.add(
                new ErrorSemantico(
                        descripcion,
                        posicion.linea(),
                        posicion.columna()
                )
        );
    }

    public List<ErrorSemantico> obtenerErrores() {
        return List.copyOf(errores);
    }

    public TablaSimbolos obtenerTablaSimbolos() {
        return tablaSimbolos;
    }

    public TablaTipos obtenerTablaTipos() {
        return tablaTipos;
    }
}