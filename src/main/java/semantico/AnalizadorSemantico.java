package semantico;

import ast.Ast;
import ast.y.AstY;
import ast.z.AstZ;
import semantico.errores.ErrorSemantico;
import semantico.simbolos.CategoriaSimbolo;
import semantico.simbolos.TablaSimbolos;
import semantico.tipos.DimensionesY;
import semantico.tipos.TablaTipos;
import semantico.tipos.TipoDato;

import java.math.BigInteger;
import java.util.*;

public final class AnalizadorSemantico {

    private int profundidadCiclos;

    private final Map<String, AstZ.ProgramaZ> clasesZ =
            new LinkedHashMap<>();

    private final Map<String, AstY.Funcion> funcionesY =
            new LinkedHashMap<>();

    private final Map<String, Ast.Posicion> posicionesImportacionY =
            new LinkedHashMap<>();

    private final TablaTipos tablaTipos = new TablaTipos();

    private TablaSimbolos tablaSimbolos = new TablaSimbolos();

    private final List<ErrorSemantico> errores = new ArrayList<>();

    public boolean registrarClaseZ(AstZ.ProgramaZ programa) {
        return clasesZ.putIfAbsent(
                programa.clase().nombre(),
                programa
        ) == null;
    }

    public boolean registrarFuncionY(
            AstY.Funcion funcion,
            Ast.Posicion posicionImportacion
    ) {
        if (funcionesY.putIfAbsent(
                funcion.nombre(), funcion
        ) != null) {
            return false;
        }

        posicionesImportacionY.put(
                funcion.nombre(),
                posicionImportacion
        );

        return true;
    }

    public void analizar(Ast.ProgramaPig programa) {

        errores.clear();
        profundidadCiclos = 0;
        tablaSimbolos = new TablaSimbolos();

        validarFirmasY();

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

    private TipoDato primitivo(String tipo) {

        if (tipo == null || tipo.isEmpty()) {
            return TipoDato.ERROR;
        }

        if (tipo.equals("null")) {
            return TipoDato.NULO;
        }

        var pig = TipoDato.desdePig(tipo);

        if (pig != TipoDato.ERROR) {
            return pig;
        }

        var y = TipoDato.desdeY(tipo);

        if (y != TipoDato.ERROR) {
            return y;
        }

        var z = TipoDato.desdeZetariano(tipo);

        if (z != TipoDato.ERROR) {
            return z;
        }

        try {
            return TipoDato.valueOf(tipo);
        } catch (IllegalArgumentException ex) {
            return TipoDato.ERROR;
        }
    }

    private String normalizarTipoY(String tipo) {

        if (tipo == null || tipo.isEmpty()) {
            return "";
        }

        int indice = tipo.indexOf('[');

        String base = indice < 0
                ? tipo
                : tipo.substring(0, indice);

        String dimensiones = indice < 0
                ? ""
                : tipo.substring(indice);

        String nombre = switch (primitivo(base)) {
            case ENTERO -> "entero";
            case DECIMAL -> "flotante";
            case CADENA -> "cadena";
            case CARACTER -> "caracter";
            case BOOLEANO -> "bool";
            case VACIO -> "void";
            case NULO -> "null";
            default -> base;
        };

        return nombre + dimensiones;
    }

    private boolean compatible(
            String esperado,
            String recibido
    ) {

        if (esperado == null || recibido == null) {
            return false;
        }

        if (esperado.isEmpty() || recibido.isEmpty()) {
            return false;
        }

        if (normalizarTipoY(esperado)
                .equals(normalizarTipoY(recibido))) {
            return true;
        }

        if (esperado.endsWith("[]")
                || recibido.endsWith("[]")) {
            return recibido.equals("null")
                    && esperado.endsWith("[]");
        }

        if (clasesZ.containsKey(esperado)) {

            if (recibido.equals("null")) {
                return true;
            }

            return jerarquia(recibido)
                    .stream()
                    .anyMatch(p ->
                            p.clase().nombre().equals(esperado)
                    );
        }

        if (tablaTipos.existeTipoY(esperado)
                && primitivo(esperado) == TipoDato.ERROR
                && recibido.equals("null")) {
            return true;
        }

        var destino = primitivo(esperado);
        var origen = primitivo(recibido);

        return destino != TipoDato.ERROR
                && origen != TipoDato.ERROR
                && tablaTipos.esAsignable(destino, origen);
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

    private void validarFirmasY() {

        for (var funcion : funcionesY.values()) {

            var posicion =
                    posicionesImportacionY.get(
                            funcion.nombre()
                    );

            String retorno = funcion.tipoRetorno();

            if (retorno != null
                    && !tablaTipos.existeTipoY(retorno)) {

                registrarError(
                        "Tipo de retorno desconocido en "
                                + funcion.nombre()
                                + ": " + retorno,
                        posicion
                );
            }

            for (var parametro : funcion.parametros()) {

                if (!tablaTipos.existeTipoY(
                        parametro.tipo()
                )) {

                    registrarError(
                            "Tipo desconocido en parametro "
                                    + parametro.nombre()
                                    + " de " + funcion.nombre()
                                    + ": " + parametro.tipo(),
                            posicion
                    );
                }
            }
        }
    }

    private String tipoParametroY(
            AstY.Parametro parametro
    ) {

        return parametro.tipo()
                + (parametro.forma() == AstY.Forma.ARREGLO
                ? "[]"
                : "");
    }

    private String tipoExp(Ast.Expresion expresion) {

        if (expresion instanceof Ast.Nulo) {
            return "null";
        }

        if (expresion instanceof Ast.Nuevo nuevo) {
            return nuevo(nuevo);
        }

        if (expresion instanceof Ast.Llamada llamada) {
            return llamadaConValor(llamada);
        }

        if (expresion instanceof Ast.Identificador
                || expresion instanceof Ast.Campo
                || expresion instanceof Ast.Indice) {

            return tipoAcceso(expresion);
        }

        TipoDato tipo = analizarExpresion(expresion);

        return tipo == TipoDato.ERROR
                ? ""
                : tipo.name();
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
            String obtenido = argumentos.get(i);

            if (!compatible(esperado, obtenido)) {
                return -1;
            }

            if (!normalizarTipoY(esperado)
                    .equals(normalizarTipoY(obtenido))) {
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

        if (constructores.isEmpty()
                && argumentos.isEmpty()) {
            return nuevo.clase();
        }

        int mejor = Integer.MAX_VALUE;
        int cantidad = 0;

        for (var constructor : constructores) {

            if (!"public".equals(constructor.acceso())) {
                continue;
            }

            int costo = costo(
                    constructor.parametros(),
                    argumentos
            );

            if (costo >= 0 && costo <= mejor) {

                if (costo < mejor) {
                    cantidad = 0;
                }

                mejor = costo;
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

    private String llamada(Ast.Llamada llamada) {

        if (llamada.destino() instanceof Ast.Identificador id) {
            return llamadaFuncionY(id, llamada);
        }

        if (!(llamada.destino() instanceof Ast.Campo campo)) {

            registrarError(
                    "Llamada sin resolver",
                    llamada.posicion()
            );

            return "";
        }

        String base = tipoExp(campo.base());

        var argumentos = llamada.argumentos()
                .stream()
                .map(this::tipoExp)
                .toList();

        if (base.isEmpty()) {
            return "";
        }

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

                var firma = metodo.parametros()
                        .stream()
                        .map(AstZ.Parametro::tipo)
                        .toList();

                if (!firmas.add(firma)) {
                    continue;
                }

                if (!"public".equals(metodo.acceso())) {
                    continue;
                }

                int costo = costo(
                        metodo.parametros(),
                        argumentos
                );

                if (costo >= 0 && costo <= mejor) {

                    if (costo < mejor) {
                        cantidad = 0;
                    }

                    mejor = costo;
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

    private String llamadaFuncionY(
            Ast.Identificador destino,
            Ast.Llamada llamada
    ) {

        var funcion = funcionesY.get(destino.nombre());

        if (funcion == null) {

            registrarError(
                    "Funcion no importada: " + destino.nombre(),
                    destino.posicion()
            );

            return "";
        }

        var parametros = funcion.parametros();
        var argumentos = llamada.argumentos();

        if (parametros.size() != argumentos.size()) {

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
            String obtenido = tipoExp(argumento);

            if (i >= parametros.size()
                    || obtenido.isEmpty()) {
                continue;
            }

            var parametro = parametros.get(i);

            String esperado = tipoParametroY(parametro);

            boolean referencia =
                    parametro.forma() != AstY.Forma.VALOR;

            if (referencia) {

                boolean destinoValido =
                        argumento instanceof Ast.Identificador
                                || argumento instanceof Ast.Campo
                                || argumento instanceof Ast.Indice;

                boolean mismoTipo =
                        normalizarTipoY(esperado).equals(
                                normalizarTipoY(obtenido)
                        );

                if (!destinoValido || !mismoTipo) {

                    registrarError(
                            "Argumento " + (i + 1)
                                    + ": se requiere referencia de tipo "
                                    + esperado,
                            argumento.posicion()
                    );
                }

            } else if (!compatible(esperado, obtenido)) {

                registrarError(
                        "Argumento " + (i + 1)
                                + " de " + funcion.nombre()
                                + ": se esperaba " + esperado
                                + " y se obtuvo " + obtenido,
                        argumento.posicion()
                );
            }
        }

        return funcion.tipoRetorno() == null
                ? "void"
                : funcion.tipoRetorno();
    }

    private String llamadaConValor(Ast.Llamada llamada) {

        String tipo = llamada(llamada);

        if ("void".equals(tipo)) {

            registrarError(
                    "La funcion no devuelve un valor",
                    llamada.posicion()
            );

            return "";
        }

        return tipo;
    }

    private void analizarSentencia(Ast.Sentencia sentencia) {

        switch (sentencia) {

            case Ast.Arreglo arreglo ->
                    registrarArreglo(arreglo);

            case Ast.Escritura escritura -> {

                String destino =
                        tipoAcceso(escritura.destino());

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

                    String destino =
                            tipoAcceso(lectura.destino());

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
                    "Sentencia pendiente de analizar: "
                            + sentencia.getClass().getSimpleName()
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
                    "Variable duplicada: " + variable.nombre(),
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
            List<Optional<BigInteger>> dimensiones,
            Ast.Expresion valor,
            String nombre
    ) {

        if (!dimensiones.isEmpty()) {

            if (!(valor instanceof Ast.Inicializador lista)) {

                registrarError(
                        "Se esperaba un arreglo para " + nombre,
                        valor.posicion()
                );

                return;
            }

            var longitud = dimensiones.get(0);

            var cantidad = BigInteger.valueOf(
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
                                1, dimensiones.size()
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

        TipoDato esperado = primitivo(tipo);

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

            if (!declarado.isEmpty()
                    && !compatible(tipo, declarado)) {

                registrarError(
                        "Para " + nombre
                                + " se esperaba " + tipo
                                + " y se obtuvo "
                                + primitivo(declarado),
                        valor.posicion()
                );
            }

            return;
        }

        if (!(valor instanceof Ast.Inicializador lista)) {

            String obtenido = tipoExp(valor);

            if (!obtenido.isEmpty()
                    && !compatible(tipo, obtenido)) {

                registrarError(
                        "Se esperaba " + tipo
                                + " para " + nombre,
                        valor.posicion()
                );
            }

            return;
        }

        var campos = tablaTipos.obtenerCampos()
                .stream()
                .filter(c -> c.estructura().equals(tipo))
                .toList();

        if (campos.size() != lista.elementos().size()) {

            registrarError(
                    "Cantidad de campos incorrecta para " + tipo,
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

            if (ciclo.inicio()
                    instanceof Ast.Declaracion declaracion) {

                analizarSentencia(declaracion);

            } else if (ciclo.inicio()
                    instanceof Ast.Expresion expresion) {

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
                verificarCondicion(alternativa.condicion());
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

        if (declarado.isEmpty()) {
            return;
        }

        TipoDato tipo = primitivo(declarado);

        if (tipo != TipoDato.BOOLEANO) {

            registrarError(
                    "La condicion debe ser BOOLEANO y se obtuvo "
                            + declarado,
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
                        + "/" + nombre
                        + "@" + posicion.linea()
                        + ":" + posicion.columna();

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

            String obtenido =
                    tipoExp(declaracion.inicializador());

            if (!obtenido.isEmpty()
                    && !compatible(
                    declaracion.tipo().name(),
                    obtenido
            )) {

                registrarError(
                        "No se puede asignar "
                                + primitivo(obtenido)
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

        var encontrado = tablaSimbolos.buscar(
                asignacion.nombre()
        );

        if (encontrado.isEmpty()) {

            registrarError(
                    "Variable no declarada: "
                            + asignacion.nombre(),
                    asignacion.posicion()
            );

            return;
        }

        var simbolo = encontrado.get();

        String esperado = simbolo.tipoDeclarado();

        if (clasesZ.containsKey(esperado)) {

            validarValorImportado(
                    esperado,
                    List.of(),
                    asignacion.valor(),
                    asignacion.nombre()
            );

            return;
        }

        String obtenido = tipoExp(asignacion.valor());

        if (!obtenido.isEmpty()
                && !compatible(esperado, obtenido)) {

            registrarError(
                    "Asignacion incompatible para "
                            + simbolo.nombre()
                            + ". Se esperaba "
                            + esperado
                            + " y se obtuvo "
                            + primitivo(obtenido),
                    asignacion.posicion()
            );
        }
    }

    private void analizarImpresion(
            Ast.Impresion impresion
    ) {

        for (var valor : impresion.valores()) {
            tipoExp(valor);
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

            case Ast.Nulo nulo ->
                    TipoDato.NULO;

            case Ast.Identificador identificador ->
                    primitivo(tipoAcceso(identificador));

            case Ast.Campo campo ->
                    primitivo(tipoAcceso(campo));

            case Ast.Indice indice ->
                    primitivo(tipoAcceso(indice));

            case Ast.Nuevo nuevo ->
                    primitivo(nuevo(nuevo));

            case Ast.Llamada llamada ->
                    primitivo(llamadaConValor(llamada));

            case Ast.OperacionBinaria binaria ->
                    analizarOperacionBinaria(binaria);

            case Ast.OperacionUnaria unaria ->
                    analizarOperacionUnaria(unaria);

            case Ast.Cambio cambio ->
                    analizarCambio(cambio);

            case Ast.Asignacion asignacion -> {

                analizarAsignacion(asignacion);

                yield primitivo(
                        tipoAcceso(
                                new Ast.Identificador(
                                        asignacion.nombre(),
                                        asignacion.posicion()
                                )
                        )
                );
            }

            default -> throw new UnsupportedOperationException(
                    "Expresion pendiente de analizar: "
                            + expresion.getClass().getSimpleName()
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

        if (!tablaTipos.existeTipoY(base)
                && !clasesZ.containsKey(base)) {

            registrarError(
                    "Tipo desconocido: " + base,
                    arreglo.posicion()
            );
        }

        for (var dimension : arreglo.dimensiones()) {

            if (primitivo(tipoExp(dimension))
                    != TipoDato.ENTERO) {

                registrarError(
                        "Dimension debe ser entera",
                        dimension.posicion()
                );
            }
        }

        var dimensiones = DimensionesY.analizar(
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

        boolean nuevo = tablaSimbolos.declarar(
                arreglo.nombre(),
                primitivo(base),
                CategoriaSimbolo.ARREGLO,
                arreglo.posicion().linea(),
                arreglo.posicion().columna(),
                base + "[]".repeat(dimensiones.size())
        );

        if (!nuevo) {

            registrarError(
                    "Variable duplicada: " + arreglo.nombre(),
                    arreglo.posicion()
            );
        }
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
                    "Variable no declarada: " + id.nombre(),
                    id.posicion()
            );

        } else if (expresion instanceof Ast.Campo campo) {

            String base = tipoExp(campo.base());

            if (base.isEmpty()) {
                return "";
            }

            if (clasesZ.containsKey(base)) {

                for (var programa : jerarquia(base)) {

                    for (var miembro
                            : programa.clase().miembros()) {

                        if (miembro instanceof AstZ.Atributo a
                                && a.nombre().equals(
                                campo.nombre()
                        )) {

                            if ("public".equals(a.acceso())) {
                                return a.tipo();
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

            registrarError(
                    "El tipo " + base
                            + " no declara el campo "
                            + campo.nombre(),
                    campo.posicion()
            );

        } else if (expresion instanceof Ast.Indice indice) {

            String base = tipoExp(indice.base());

            TipoDato tipoIndice = primitivo(
                    tipoExp(indice.indice())
            );

            if (tipoIndice != TipoDato.ENTERO) {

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

        if (!(cambio.operando() instanceof Ast.Identificador)
                && !(cambio.operando() instanceof Ast.Campo)
                && !(cambio.operando() instanceof Ast.Indice)) {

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

        if (tipo == TipoDato.ERROR) {

            if (!declarado.isEmpty()) {

                registrarError(
                        "El operador " + cambio.operador()
                                + " requiere un destino numerico",
                        cambio.posicion()
                );
            }

            return TipoDato.ERROR;
        }

        if (!tipo.esNumerico()) {

            registrarError(
                    "El operador " + cambio.operador()
                            + " requiere una variable numerica; "
                            + declarado
                            + " no es numerico",
                    cambio.posicion()
            );

            return TipoDato.ERROR;
        }

        return tipo;
    }

    private TipoDato analizarOperacionBinaria(
            Ast.OperacionBinaria operacion
    ) {

        TipoDato izquierdo = primitivo(
                tipoExp(operacion.izquierda())
        );

        TipoDato derecho = primitivo(
                tipoExp(operacion.derecha())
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
                            + " " + operacion.operador()
                            + " " + derecho,
                    operacion.posicion()
            );
        }

        return resultado;
    }

    private TipoDato analizarOperacionUnaria(
            Ast.OperacionUnaria operacion
    ) {

        TipoDato operando = primitivo(
                tipoExp(operacion.operando())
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