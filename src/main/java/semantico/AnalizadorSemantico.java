package semantico;

import ast.Ast;
import ast.z.AstZ;
import ast.y.AstY;

import java.util.*;
import java.math.BigInteger;
import semantico.tipos.DimensionesY;

import semantico.errores.ErrorSemantico;
import semantico.simbolos.CategoriaSimbolo;
import semantico.simbolos.Simbolo;
import semantico.simbolos.TablaSimbolos;
import semantico.tipos.TablaTipos;
import semantico.tipos.TipoDato;

public final class AnalizadorSemantico {

    private final Map<String, AstY.Funcion> funcionesY =
            new LinkedHashMap<>();

    private final Map<String, AstZ.ProgramaZ> clasesZ =
            new LinkedHashMap<>();

    private final TablaTipos tablaTipos = new TablaTipos();

    private TablaSimbolos tablaSimbolos = new TablaSimbolos();

    private final List<ErrorSemantico> errores =
            new ArrayList<>();

    private final Map<Simbolo, List<Optional<BigInteger>>> tamanosArreglos =
            new HashMap<>();

    private int profundidadCiclos;

    public void registrarFuncionesY(List<AstY.Funcion> funciones) {
        for (var funcion : funciones) {
            if (funcionesY.putIfAbsent(
                    funcion.nombre(), funcion
            ) != null) {
                registrarError(
                        "Funcion importada duplicada: "
                                + funcion.nombre(),
                        funcion.posicion()
                );
            }
        }
    }

    public boolean registrarClaseZ(AstZ.ProgramaZ programa) {
        return clasesZ.putIfAbsent(
                programa.clase().nombre(),
                programa
        ) == null;
    }

    private List<AstZ.ProgramaZ> jerarquia(String tipo) {
        var lista = new ArrayList<AstZ.ProgramaZ>();
        var vistos = new HashSet<String>();

        while (tipo != null
                && vistos.add(tipo)
                && clasesZ.containsKey(tipo)) {

            var programa = clasesZ.get(tipo);
            lista.add(programa);
            tipo = programa.clase().superclase();
        }

        return lista;
    }

    private TipoDato primitivo(String tipo) {
        if (tipo == null) {
            return TipoDato.ERROR;
        }

        if ("null".equals(tipo)) {
            return TipoDato.NULO;
        }

        var tipoY = TipoDato.desdeY(tipo);

        if (tipoY != TipoDato.ERROR) {
            return tipoY;
        }

        var tipoZ = TipoDato.desdeZetariano(tipo);

        if (tipoZ != TipoDato.ERROR) {
            return tipoZ;
        }

        try {
            return TipoDato.valueOf(tipo);
        } catch (IllegalArgumentException ex) {
            return TipoDato.ERROR;
        }
    }

    private boolean compatible(
            String esperado,
            String recibido
    ) {
        if (esperado == null || recibido == null) {
            return false;
        }

        if (recibido.isEmpty()) {
            return true;
        }

        if (esperado.equals(recibido)) {
            return true;
        }

        if (clasesZ.containsKey(esperado)) {
            return recibido.equals("null")
                    || jerarquia(recibido).stream()
                    .anyMatch(
                            p -> p.clase().nombre().equals(esperado)
                    );
        }

        var destino = primitivo(esperado);
        var origen = primitivo(recibido);

        return destino != TipoDato.ERROR
                && origen != TipoDato.ERROR
                && tablaTipos.esAsignable(destino, origen);
    }

    private String tipoExp(Ast.Expresion expresion) {
        if (expresion instanceof Ast.Nulo) {
            return "null";
        }

        if (expresion instanceof Ast.Nuevo nuevo) {
            return nuevo(nuevo);
        }

        if (expresion instanceof Ast.Llamada llamada) {
            String resultado = llamada(llamada);

            if ("void".equals(resultado)) {
                registrarError(
                        "La funcion no devuelve un valor",
                        llamada.posicion()
                );

                return "";
            }

            return resultado;
        }

        if (expresion instanceof Ast.Identificador
                || expresion instanceof Ast.Campo
                || expresion instanceof Ast.Indice) {

            return tipoAcceso(expresion);
        }

        var tipo = analizarExpresion(expresion);

        return tipo == TipoDato.ERROR ? "" : tipo.name();
    }

    private int costo(
            List<AstZ.Parametro> parametros,
            List<String> argumentos
    ) {
        if (parametros.size() != argumentos.size()) {
            return -1;
        }

        int costo = 0;

        for (int i = 0; i < parametros.size(); i++) {
            String esperado = parametros.get(i).tipo();
            String recibido = argumentos.get(i);

            if (!compatible(esperado, recibido)) {
                return -1;
            }

            if (!esperado.equals(recibido)
                    && !(primitivo(esperado) != TipoDato.ERROR
                    && primitivo(esperado) == primitivo(recibido))) {

                costo++;
            }
        }

        return costo;
    }

    private String nuevo(Ast.Nuevo nuevo) {
        var argumentos = nuevo.argumentos()
                .stream()
                .map(this::tipoExp)
                .toList();

        var programa = clasesZ.get(nuevo.clase());

        if (programa == null) {
            registrarError(
                    "Clase no importada: " + nuevo.clase(),
                    nuevo.posicion()
            );

            return "";
        }

        var constructores = programa.clase()
                .miembros()
                .stream()
                .filter(AstZ.Constructor.class::isInstance)
                .map(AstZ.Constructor.class::cast)
                .toList();

        if (constructores.isEmpty() && argumentos.isEmpty()) {
            return nuevo.clase();
        }

        int mejor = Integer.MAX_VALUE;
        int cantidad = 0;

        for (var constructor : constructores) {
            if (!"public".equals(constructor.acceso())) {
                continue;
            }

            int actual = costo(
                    constructor.parametros(),
                    argumentos
            );

            if (actual >= 0 && actual <= mejor) {
                if (actual < mejor) {
                    cantidad = 0;
                }

                mejor = actual;
                cantidad++;
            }
        }

        if (cantidad != 1) {
            registrarError(
                    "Constructor incompatible, no accesible o ambiguo: "
                            + nuevo.clase(),
                    nuevo.posicion()
            );

            return "";
        }

        return nuevo.clase();
    }

    private String llamadaY(
            Ast.Llamada llamada,
            AstY.Funcion funcion
    ) {
        var argumentos = llamada.argumentos();
        var parametros = funcion.parametros();

        if (argumentos.size() != parametros.size()) {
            registrarError(
                    "La funcion " + funcion.nombre()
                            + " espera " + parametros.size()
                            + " argumentos y recibio "
                            + argumentos.size(),
                    llamada.posicion()
            );
        }

        for (int i = 0; i < argumentos.size(); i++) {
            var argumento = argumentos.get(i);
            String recibido = tipoExp(argumento);

            if (i >= parametros.size() || recibido.isEmpty()) {
                continue;
            }

            var parametro = parametros.get(i);

            boolean arreglo =
                    parametro.forma() == AstY.Forma.ARREGLO;

            boolean referencia = arreglo
                    || parametro.forma() == AstY.Forma.ESTRUCTURA;

            String esperado = parametro.tipo()
                    + (arreglo ? "[]" : "");

            boolean esReferencia =
                    argumento instanceof Ast.Identificador
                            || argumento instanceof Ast.Campo
                            || argumento instanceof Ast.Indice;

            if ((referencia
                    && (!esReferencia
                    || !esperado.equals(recibido)))
                    || (!referencia
                    && !compatible(esperado, recibido))) {

                registrarError(
                        "Argumento " + (i + 1)
                                + " de " + funcion.nombre()
                                + ": se esperaba " + esperado
                                + " y se obtuvo " + recibido,
                        argumento.posicion()
                );
            }
        }

        return funcion.tipoRetorno() == null
                ? "void"
                : funcion.tipoRetorno();
    }

    private String llamada(Ast.Llamada llamada) {
        if (llamada.destino() instanceof Ast.Identificador id
                && funcionesY.containsKey(id.nombre())) {

            return llamadaY(
                    llamada,
                    funcionesY.get(id.nombre())
            );
        }

        var argumentos = llamada.argumentos()
                .stream()
                .map(this::tipoExp)
                .toList();

        if (!(llamada.destino() instanceof Ast.Campo campo)) {
            registrarError(
                    "Llamada sin resolver",
                    llamada.posicion()
            );

            return "";
        }

        String base = tipoExp(campo.base());

        int mejor = Integer.MAX_VALUE;
        int cantidad = 0;
        String retorno = "";

        var firmas = new HashSet<List<String>>();

        for (var programa : jerarquia(base)) {
            for (var miembro : programa.clase().miembros()) {
                if (!(miembro instanceof AstZ.Metodo metodo)) {
                    continue;
                }

                if (!metodo.nombre().equals(campo.nombre())) {
                    continue;
                }

                if (!firmas.add(
                        metodo.parametros()
                                .stream()
                                .map(AstZ.Parametro::tipo)
                                .toList()
                )) {
                    continue;
                }

                if (!"public".equals(metodo.acceso())) {
                    continue;
                }

                int actual = costo(
                        metodo.parametros(),
                        argumentos
                );

                if (actual >= 0 && actual <= mejor) {
                    if (actual < mejor) {
                        cantidad = 0;
                    }

                    mejor = actual;
                    cantidad++;
                    retorno = metodo.tipoRetorno();
                }
            }
        }

        if (cantidad != 1) {
            registrarError(
                    "Metodo incompatible, no accesible o ambiguo: "
                            + campo.nombre(),
                    llamada.posicion()
            );

            return "";
        }

        return retorno;
    }

    public void analizar(Ast.ProgramaPig programa) {
        profundidadCiclos = 0;
        tablaSimbolos = new TablaSimbolos();
        tamanosArreglos.clear();

        for (var declaracion : programa.globales()) {
            analizarSentencia(declaracion);
        }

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

            case Ast.Arreglo arreglo ->
                    registrarArreglo(arreglo);

            case Ast.Escritura escritura -> {
                String destino = tipoAcceso(
                        escritura.destino()
                );

                if (!destino.isEmpty()) {
                    validarValorImportado(
                            destino,
                            List.of(),
                            escritura.valor(),
                            "asignacion"
                    );
                }
            }

            case Ast.Llamada llamada ->
                    llamada(llamada);

            case Ast.Lectura lectura -> {
                if (lectura.destino() != null) {
                    String destino = tipoAcceso(
                            lectura.destino()
                    );

                    if (!destino.isEmpty()
                            && primitivo(destino) == TipoDato.ERROR) {

                        registrarError(
                                "Destino de lectura no primitivo: "
                                        + destino,
                                lectura.posicion()
                        );
                    }
                }
            }

            case Ast.Interrupcion interrupcion -> {
                if (profundidadCiclos == 0) {
                    registrarError(
                            interrupcion.palabra()
                                    + " fuera de ciclo",
                            interrupcion.posicion()
                    );
                }
            }

            case Ast.Evaluar evaluar ->
                    analizarExpresion(evaluar.valor());

            case Ast.VariableNominal variable ->
                    analizarNominal(variable);

            case Ast.DeclaracionVariable declaracion ->
                    analizarDeclaracion(declaracion);

            case Ast.Asignacion asignacion ->
                    analizarAsignacion(asignacion);

            case Ast.Impresion impresion ->
                    analizarImpresion(impresion);

            case Ast.Si condicional ->
                    analizarSi(condicional);

            case Ast.Mientras ciclo -> {
                verificarCondicion(ciclo.condicion());

                analizarCuerpoCiclo(
                        "dum",
                        ciclo.cuerpo()
                );
            }

            case Ast.HacerMientras ciclo -> {
                analizarCuerpoCiclo(
                        "facere",
                        ciclo.cuerpo()
                );

                verificarCondicion(ciclo.condicion());
            }

            case Ast.Para ciclo ->
                    analizarPara(ciclo);

            case Ast.Cambio cambio ->
                    analizarCambio(cambio);

            default -> throw new UnsupportedOperationException(
                    "Sentencia pendiente de analizar"
            );
        }
    }

    private void analizarNominal(
            Ast.VariableNominal variable
    ) {
        var posicion = variable.posicion();

        if (tablaSimbolos.existeEnAmbitoActual(
                variable.nombre()
        )) {
            registrarError(
                    "Variable duplicada: "
                            + variable.nombre(),
                    posicion
            );

            return;
        }

        if (!tablaTipos.existeTipoY(variable.tipo())
                && !clasesZ.containsKey(variable.tipo())) {

            registrarError(
                    "Tipo desconocido: " + variable.tipo(),
                    posicion
            );

            return;
        }

        if (variable.inicializador() != null) {
            validarValorImportado(
                    variable.tipo(),
                    List.of(),
                    variable.inicializador(),
                    variable.nombre()
            );
        }

        tablaSimbolos.declarar(
                variable.nombre(),
                TipoDato.ERROR,
                CategoriaSimbolo.VARIABLE,
                posicion.linea(),
                posicion.columna(),
                variable.tipo()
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
                String esperado = tipo + "[]".repeat(dimensiones.size());
                String recibido = tipoExp(valor);
                if (!recibido.isEmpty() && !esperado.equals(recibido)) {
                    registrarError("Se esperaba " + esperado + " para " + nombre, valor.posicion());
                } else {
                    var origen = forma(valor);
                    for (int i = 0; i < Math.min(origen.size(), dimensiones.size()); i++) {
                        if (origen.get(i).isPresent() && dimensiones.get(i).isPresent()
                                && !origen.get(i).equals(dimensiones.get(i))) {
                            registrarError("Dimension incompatible para " + nombre, valor.posicion());
                            break;
                        }
                    }
                }

                return;
            }

            var longitud = dimensiones.getFirst();

            var cantidad = java.math.BigInteger.valueOf(
                    lista.elementos().size()
            );

            if (longitud.isPresent()
                    && !longitud.get().equals(cantidad)) {

                registrarError(
                        "Cantidad de elementos incorrecta para "
                                + nombre,
                        valor.posicion()
                );

                return;
            }

            for (var elemento : lista.elementos()) {
                validarValorImportado(
                        tipo,
                        dimensiones.subList(
                                1,
                                dimensiones.size()
                        ),
                        elemento,
                        nombre
                );
            }

            return;
        }

        if (clasesZ.containsKey(tipo)) {
            String obtenido = tipoExp(valor);

            if (!obtenido.isEmpty()
                    && !compatible(tipo, obtenido)) {
                registrarError(
                        "Para " + nombre
                                + " se esperaba " + tipo
                                + " y se obtuvo " + obtenido,
                        valor.posicion()
                );
            }

            return;
        }

        var esperado = primitivo(tipo);

        if (esperado != TipoDato.ERROR) {
            if (valor instanceof Ast.Inicializador) {
                registrarError(
                        "Se esperaba " + tipo
                                + " para " + nombre,
                        valor.posicion()
                );

                return;
            }

            String declarado = tipoExp(valor);

            var obtenido = primitivo(declarado);

            if (!declarado.isEmpty()
                    && !tablaTipos.esAsignable(
                    esperado,
                    obtenido
            )) {

                registrarError(
                        "Para " + nombre
                                + " se esperaba " + tipo
                                + " y se obtuvo " + obtenido,
                        valor.posicion()
                );
            }

            return;
        }

        if (valor instanceof Ast.Identificador id) {
            var simbolo = tablaSimbolos.buscar(id.nombre());

            if (simbolo.isEmpty()) {
                registrarError(
                        "Variable no declarada: "
                                + id.nombre(),
                        id.posicion()
                );
            } else if (!tipo.equals(
                    simbolo.get().tipoDeclarado()
            )) {
                registrarError(
                        "Se esperaba " + tipo
                                + " para " + nombre,
                        id.posicion()
                );
            }

            return;
        }

        if (!(valor instanceof Ast.Inicializador lista)) {
            registrarError(
                    "Se esperaba un inicializador de " + tipo,
                    valor.posicion()
            );

            return;
        }

        var campos = tablaTipos.obtenerCampos()
                .stream()
                .filter(
                        campo -> campo.estructura().equals(tipo)
                )
                .toList();

        if (campos.size() != lista.elementos().size()) {
            registrarError(
                    "Cantidad de campos incorrecta para "
                            + tipo,
                    valor.posicion()
            );

            return;
        }

        for (int i = 0; i < campos.size(); i++) {
            var campo = campos.get(i);

            validarValorImportado(
                    campo.tipoBase(),
                    campo.longitudes(),
                    lista.elementos().get(i),
                    tipo + "." + campo.nombre()
            );
        }
    }

    private void analizarPara(Ast.Para ciclo) {
        var posicion = ciclo.posicion();

        String ambito =
                tablaSimbolos.obtenerAmbitoActual()
                        + "/per@"
                        + posicion.linea()
                        + ":"
                        + posicion.columna();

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

            analizarCuerpoCiclo(
                    "cuerpo",
                    ciclo.cuerpo()
            );

            if (ciclo.actualizacion() != null) {
                analizarExpresionDeCabecera(
                        ciclo.actualizacion()
                );
            }

        } finally {
            tablaSimbolos.salirAmbito();
        }
    }

    private void analizarExpresionDeCabecera(
            Ast.Expresion expresion
    ) {
        if (expresion instanceof Ast.Asignacion asignacion) {
            analizarAsignacion(asignacion);
        } else {
            analizarExpresion(expresion);
        }
    }

    private void analizarSi(Ast.Si condicional) {
        verificarCondicion(condicional.condicion());

        analizarBloque(
                "si",
                condicional.cuerpo()
        );

        for (var alternativa : condicional.alternativas()) {
            if (alternativa.condicion() != null) {
                verificarCondicion(
                        alternativa.condicion()
                );
            }

            analizarBloque(
                    "aliter",
                    alternativa.cuerpo()
            );
        }
    }

    private void verificarCondicion(
            Ast.Expresion condicion
    ) {
        String declarado = tipoExp(condicion);
        TipoDato tipo = primitivo(declarado);

        if (!declarado.isEmpty()
                && tipo != TipoDato.BOOLEANO) {

            registrarError(
                    "La condición debe ser BOOLEANO y se obtuvo "
                            + tipo,
                    condicion.posicion()
            );
        }
    }

    private void analizarCuerpoCiclo(
            String nombre,
            Ast.Bloque bloque
    ) {
        profundidadCiclos++;

        try {
            analizarBloque(nombre, bloque);
        } finally {
            profundidadCiclos--;
        }
    }

    private void analizarBloque(
            String nombre,
            Ast.Bloque bloque
    ) {
        var posicion = bloque.posicion();

        String ambito =
                tablaSimbolos.obtenerAmbitoActual()
                        + "/"
                        + nombre
                        + "@"
                        + posicion.linea()
                        + ":"
                        + posicion.columna();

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
                    "Variable duplicada: "
                            + declaracion.nombre(),
                    declaracion.posicion()
            );

            return;
        }

        if (declaracion.inicializador() != null) {
            String obtenido = tipoExp(
                    declaracion.inicializador()
            );

            TipoDato tipoValor = primitivo(obtenido);

            if (!obtenido.isEmpty()
                    && !tablaTipos.esAsignable(
                    declaracion.tipo(),
                    tipoValor
            )) {

                registrarError(
                        "No se puede asignar " + tipoValor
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

    private void analizarAsignacion(
            Ast.Asignacion asignacion
    ) {
        Optional<Simbolo> encontrado =
                tablaSimbolos.buscar(asignacion.nombre());

        if (encontrado.isPresent()
                && clasesZ.containsKey(
                encontrado.get().tipoDeclarado()
        )) {

            validarValorImportado(
                    encontrado.get().tipoDeclarado(),
                    List.of(),
                    asignacion.valor(),
                    asignacion.nombre()
            );

            return;
        }

        String obtenido = tipoExp(
                asignacion.valor()
        );

        TipoDato tipoValor = primitivo(obtenido);

        if (encontrado.isEmpty()) {
            registrarError(
                    "Variable no declarada: "
                            + asignacion.nombre(),
                    asignacion.posicion()
            );

            return;
        }

        Simbolo simbolo = encontrado.get();

        if (!obtenido.isEmpty()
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

    private void analizarImpresion(
            Ast.Impresion impresion
    ) {
        for (var valor : impresion.valores()) {
            analizarExpresion(valor);
        }
    }

    private TipoDato analizarExpresion(
            Ast.Expresion expresion
    ) {
        return switch (expresion) {

            case Ast.Campo campo ->
                    primitivo(tipoAcceso(campo));

            case Ast.Nuevo nuevo ->
                    primitivo(nuevo(nuevo));

            case Ast.Nulo nulo ->
                    TipoDato.NULO;

            case Ast.Llamada llamada ->
                    primitivo(llamada(llamada));

            case Ast.Indice indice ->
                    primitivo(tipoAcceso(indice));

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

            case Ast.Cambio cambio ->
                    analizarCambio(cambio);

            default -> throw new UnsupportedOperationException(
                    "Expresion pendiente de analizar"
            );
        };
    }

    private void registrarArreglo(
            Ast.Arreglo arreglo
    ) {
        String base = switch (arreglo.tipo()) {

            case "numerus" -> "entero";
            case "decimalis" -> "flotante";
            case "textum" -> "cadena";
            case "littera" -> "caracter";

            default -> arreglo.tipo();
        };

        if (!tablaTipos.existeTipoY(base) && !clasesZ.containsKey(base)) {
            registrarError(
                    "Tipo desconocido: " + base,
                    arreglo.posicion()
            );
        }

        for (var dimension : arreglo.dimensiones()) {
            if (analizarExpresion(dimension)
                    != TipoDato.ENTERO) {

                registrarError(
                        "Dimension debe ser entera",
                        dimension.posicion()
                );
            }
        }

        var dimensiones =
                semantico.tipos.DimensionesY.analizar(
                        arreglo.dimensiones(),
                        false,
                        errores
                );

        if (arreglo.valores() != null) {
            validarValorImportado(
                    base,
                    dimensiones,
                    arreglo.valores(),
                    arreglo.nombre()
            );
        }

        if (!tablaSimbolos.declarar(
                arreglo.nombre(),
                TipoDato.ERROR,
                CategoriaSimbolo.ARREGLO,
                arreglo.posicion().linea(),
                arreglo.posicion().columna(),
                base + "[]".repeat(dimensiones.size())
        )) {

            registrarError(
                    "Variable duplicada: "
                            + arreglo.nombre(),
                    arreglo.posicion()
            );
        } else {
            var simbolo = tablaSimbolos.buscar(arreglo.nombre()).orElseThrow();
            tamanosArreglos.put(simbolo, dimensiones);
        }
    }

    private List<Optional<BigInteger>> forma(Ast.Expresion expresion) {
        if (expresion instanceof Ast.Identificador id)
            return tablaSimbolos.buscar(id.nombre()).map(tamanosArreglos::get).orElse(List.of());
        if (expresion instanceof Ast.Indice indice) {
            var dimensiones = forma(indice.base());
            if (!dimensiones.isEmpty()) return dimensiones.subList(1, dimensiones.size());
        }
        return List.of();
    }

    private String tipoAcceso(
            Ast.Expresion expresion
    ) {
        if (expresion instanceof Ast.Identificador id) {
            var encontrado = tablaSimbolos.buscar(
                    id.nombre()
            );

            if (encontrado.isPresent()) {
                return encontrado.get().tipoDeclarado();
            }

            registrarError(
                    "Variable no declarada: "
                            + id.nombre(),
                    id.posicion()
            );

        } else if (expresion instanceof Ast.Campo campo) {
            String base = tipoExp(campo.base());

            if (clasesZ.containsKey(base)) {
                for (var programa : jerarquia(base)) {
                    for (var miembro : programa.clase().miembros()) {

                        if (miembro instanceof AstZ.Atributo atributo
                                && atributo.nombre().equals(
                                campo.nombre()
                        )) {

                            if ("public".equals(
                                    atributo.acceso()
                            )) {
                                return atributo.tipo();
                            }

                            registrarError(
                                    "Campo no accesible: "
                                            + campo.nombre(),
                                    campo.posicion()
                            );

                            return "";
                        }
                    }
                }

                registrarError(
                        "El tipo " + base
                                + " no declara el campo "
                                + campo.nombre(),
                        campo.posicion()
                );

                return "";
            }

            var atributo = tablaTipos.buscarCampo(
                    base,
                    campo.nombre()
            );

            if (atributo.isPresent()) {
                return atributo.get().tipoVisible();
            }

            if (!base.isEmpty()) {
                registrarError(
                        "El tipo " + base
                                + " no declara el campo "
                                + campo.nombre(),
                        campo.posicion()
                );
            }

        } else if (expresion instanceof Ast.Indice indice) {
            String base = tipoAcceso(indice.base());

            var dimensiones = forma(indice.base());
            Optional<BigInteger> posicion;
            try {
                posicion = DimensionesY.constante(indice.indice());
            } catch (ArithmeticException ex) {
                registrarError("Division o residuo entre cero en el indice", indice.indice().posicion());
                posicion = Optional.empty();
            }
            if (posicion.isPresent() && (posicion.get().signum() < 0 ||
                    (!dimensiones.isEmpty() && dimensiones.getFirst().isPresent()
                    && posicion.get().compareTo(dimensiones.getFirst().get()) >= 0))) {
                registrarError("Indice fuera de rango: " + posicion.get(), indice.indice().posicion());
            }

            if (analizarExpresion(indice.indice())
                    != TipoDato.ENTERO) {

                registrarError(
                        "Indice debe ser entero",
                        indice.indice().posicion()
                );
            }

            if (base.endsWith("[]")) {
                return base.substring(
                        0,
                        base.length() - 2
                );
            }

            if (!base.isEmpty()) {
                registrarError(
                        "Se esperaba arreglo: " + base,
                        indice.posicion()
                );
            }
        }

        return "";
    }

    private TipoDato analizarCambio(
            Ast.Cambio cambio
    ) {
        if (!(cambio.operando() instanceof Ast.Identificador
                || cambio.operando() instanceof Ast.Campo
                || cambio.operando() instanceof Ast.Indice)) {

            registrarError(
                    "El operador " + cambio.operador()
                            + " requiere un destino asignable",
                    cambio.posicion()
            );

            return TipoDato.ERROR;
        }

        String declarado = tipoAcceso(
                cambio.operando()
        );

        TipoDato tipo = primitivo(declarado);

        if (tipo == TipoDato.ERROR
                && !declarado.isEmpty()) {

            registrarError(
                    "El operador " + cambio.operador()
                            + " requiere un destino numerico",
                    cambio.posicion()
            );
        }

        if (tipo == TipoDato.ERROR) {
            return TipoDato.ERROR;
        }

        if (!tipo.esNumerico()) {
            registrarError(
                    "El operador " + cambio.operador()
                            + " requiere una variable numérica; "
                            + declarado
                            + " no es numerico",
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
                tablaSimbolos.buscar(
                        identificador.nombre()
                );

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
        TipoDato izquierdo = analizarExpresion(
                operacion.izquierda()
        );

        TipoDato derecho = analizarExpresion(
                operacion.derecha()
        );

        if (izquierdo == TipoDato.ERROR
                || derecho == TipoDato.ERROR) {

            return TipoDato.ERROR;
        }

        TipoDato resultado =
                tablaTipos.obtenerTipoResultado(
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
        TipoDato operando = analizarExpresion(
                operacion.operando()
        );

        if (operando == TipoDato.ERROR) {
            return TipoDato.ERROR;
        }

        TipoDato resultado =
                tablaTipos.obtenerTipoUnario(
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
                new ErrorSemantico(descripcion, posicion)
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
