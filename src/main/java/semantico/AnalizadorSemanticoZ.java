package semantico;

import ast.Ast;
import ast.z.AstZ;
import semantico.errores.ErrorSemantico;

import java.nio.file.Path;
import java.util.*;

public final class AnalizadorSemanticoZ {

    private final List<ErrorSemantico> errores =
            new ArrayList<>();

    private final Map<String, String> campos =
            new LinkedHashMap<>();

    private final List<AstZ.Metodo> metodos =
            new ArrayList<>();

    private final List<AstZ.Constructor> constructores =
            new ArrayList<>();

    private String clase;

    private AstZ.ProgramaZ actual;

    private final Map<String, AstZ.ProgramaZ> clases =
            new LinkedHashMap<>();

    public List<ErrorSemantico> analizar(
            AstZ.ProgramaZ programa,
            java.nio.file.Path archivo
    ) {
        clases.clear();

        Path origen = archivo.toAbsolutePath().normalize();
        Path carpeta = origen.getParent();
        String paquete = paquete(programa);
        if (!paquete.isEmpty()) {
            Path relativa = Path.of(paquete.replace('.', '/'));
            if (!carpeta.endsWith(relativa)) {
                var posicion = programa.paquete().posicion();
                return List.of(new ErrorSemantico(
                        "El paquete " + paquete + " no coincide con la ruta del archivo",
                        posicion.linea(), posicion.columna()));
            }
            for (int i = 0; i < relativa.getNameCount(); i++) {
                carpeta = carpeta.getParent();
            }
        }

        try (var rutas = java.nio.file.Files.walk(carpeta)) {
            for (var ruta : rutas
                    .filter(java.nio.file.Files::isRegularFile)
                    .filter(x -> x.toString().endsWith(".z"))
                    .toList()) {

                if (ruta.equals(origen)) {
                    continue;
                }

                try {
                    var externo = new analisis.AnalizadorZ()
                            .construirAst(
                                    java.nio.file.Files.readString(ruta)
                            );

                    String nombre = clave(externo);
                    Path esperada = carpeta.resolve(nombre.replace('.', '/') + ".z");
                    if (ruta.equals(esperada)) {
                        clases.putIfAbsent(nombre, externo);
                    }

                } catch (java.io.IOException
                         | IllegalArgumentException ex) {
                    // Un archivo externo invalido no detiene
                    // el analisis del archivo actual.
                }
            }

        } catch (java.io.IOException ex) {
            return List.of(
                    new ErrorSemantico(
                            "No se pudo leer el entorno de clases",
                            1,
                            1
                    )
            );
        }

        var resultado = new ArrayList<>(
                analizar(programa)
        );

        for (var entrada : programa.importaciones()) {
            boolean existe = entrada.comodin()
                    ? clases.values().stream().anyMatch(c -> paquete(c).equals(entrada.ruta()))
                    : clases.containsKey(entrada.ruta());
            if (!existe) {
                String tipo = entrada.comodin() ? "Paquete" : "Clase";
                resultado.add(new ErrorSemantico(
                        tipo + " inexistente en import: " + entrada.ruta(),
                        entrada.posicion().linea(), entrada.posicion().columna()));
            }
        }

        String nombreArchivo =
                archivo.getFileName().toString();

        String nombreEsperado =
                programa.clase().nombre() + ".z";

        if (!nombreArchivo.equals(nombreEsperado)) {
            var posicion = programa.clase().posicion();

            resultado.add(
                    new ErrorSemantico(
                            "El archivo debe llamarse "
                                    + nombreEsperado,
                            posicion.linea(),
                            posicion.columna()
                    )
            );
        }

        return List.copyOf(resultado);
    }

    public List<AstZ.ProgramaZ> entornoClases() {
        return List.copyOf(clases.values());
    }

    private String paquete(AstZ.ProgramaZ programa) {
        return programa.paquete() == null
                ? ""
                : programa.paquete().nombre();
    }

    private String clave(AstZ.ProgramaZ programa) {
        return paquete(programa).isEmpty()
                ? programa.clase().nombre()
                : paquete(programa)
                + "."
                + programa.clase().nombre();
    }

    private AstZ.ProgramaZ resolver(
            String nombre,
            AstZ.ProgramaZ contexto
    ) {
        if (nombre == null) {
            return null;
        }

        if (nombre.equals(contexto.clase().nombre())) {
            return contexto;
        }

        if (nombre.contains(".")) {
            return clases.get(nombre);
        }

        var local = clases.get(
                paquete(contexto).isEmpty()
                        ? nombre
                        : paquete(contexto) + "." + nombre
        );

        if (local != null) {
            return local;
        }

        AstZ.ProgramaZ encontrado = null;

        for (var importacion : contexto.importaciones()) {
            String ruta = importacion.comodin()
                    ? importacion.ruta() + "." + nombre
                    : importacion.ruta();

            if (!ruta.endsWith("." + nombre)
                    && !ruta.equals(nombre)) {
                continue;
            }

            var candidato = clases.get(ruta);

            if (candidato != null
                    && encontrado != null
                    && candidato != encontrado) {
                return null;
            }

            if (candidato != null) {
                encontrado = candidato;
            }
        }

        return encontrado;
    }

    private List<AstZ.ProgramaZ> cadena(
            AstZ.ProgramaZ programa
    ) {
        var lista = new ArrayList<AstZ.ProgramaZ>();

        while (programa != null && !lista.contains(programa)) {
            lista.add(programa);

            programa = resolver(
                    programa.clase().superclase(),
                    programa
            );
        }

        return lista;
    }

    private boolean acceso(
            String acceso,
            AstZ.ProgramaZ propietario
    ) {
        if (propietario == actual
                || "public".equals(acceso)) {
            return true;
        }

        if ("private".equals(acceso)) {
            return false;
        }

        return paquete(propietario).equals(paquete(actual))
                || ("protected".equals(acceso)
                && cadena(actual).contains(propietario));
    }

    private String campo(
            String receptor,
            String nombre,
            Ast.Nodo nodo
    ) {
        for (var programa : cadena(
                resolver(receptor, actual)
        )) {
            for (var miembro : programa.clase().miembros()) {
                if (miembro instanceof AstZ.Atributo atributo
                        && atributo.nombre().equals(nombre)) {

                    if (!acceso(
                            atributo.acceso(),
                            programa
                    )) {
                        return fallo(
                                nodo,
                                "Campo no accesible: " + nombre
                        );
                    }

                    return atributo.tipo();
                }
            }
        }

        return fallo(
                nodo,
                "Campo sin resolver: "
                        + receptor
                        + "."
                        + nombre
        );
    }

    private record MetodoVisible(
            AstZ.Metodo metodo,
            AstZ.ProgramaZ propietario
    ) {}

    private List<MetodoVisible> buscarMetodos(
            AstZ.ProgramaZ programa,
            String nombre
    ) {
        var lista = new ArrayList<MetodoVisible>();
        var firmas = new HashSet<List<String>>();

        for (var propietario : cadena(programa)) {
            for (var miembro : propietario.clase().miembros()) {
                if (miembro instanceof AstZ.Metodo metodo
                        && metodo.nombre().equals(nombre)
                        && firmas.add(
                        metodo.parametros()
                                .stream()
                                .map(AstZ.Parametro::tipo)
                                .toList()
                )) {

                    lista.add(
                            new MetodoVisible(
                                    metodo,
                                    propietario
                            )
                    );
                }
            }
        }

        return lista;
    }

    private void revisarHerencia() {
        var padre = resolver(
                actual.clase().superclase(),
                actual
        );

        if (actual.clase().superclase() != null
                && padre == null) {
            error(
                    actual.clase(),
                    "Superclase no encontrada: "
                            + actual.clase().superclase()
            );
        }

        if (padre != null
                && cadena(padre).contains(actual)) {
            error(actual.clase(), "Ciclo de herencia");
        }

        for (var metodo : metodos) {
            var heredado = buscarMetodos(
                    padre,
                    metodo.nombre()
            ).stream()
                    .filter(x -> acceso(
                            x.metodo().acceso(),
                            x.propietario()
                    ))
                    .filter(x -> x.metodo()
                            .parametros()
                            .stream()
                            .map(AstZ.Parametro::tipo)
                            .toList()
                            .equals(
                                    metodo.parametros()
                                            .stream()
                                            .map(AstZ.Parametro::tipo)
                                            .toList()
                            ))
                    .findFirst();

            if (metodo.sobrescribe()
                    && heredado.isEmpty()) {
                error(
                        metodo,
                        "@Override sin metodo heredado compatible: "
                                + metodo.nombre()
                );
            }

            if (heredado.isPresent()) {
                var base = heredado.get().metodo();

                if (!metodo.sobrescribe()) {
                    error(
                            metodo,
                            "Falta @Override: "
                                    + metodo.nombre()
                    );
                }

                if (!base.tipoRetorno()
                        .equals(metodo.tipoRetorno())) {
                    error(
                            metodo,
                            "Retorno incompatible en @Override: "
                                    + metodo.nombre()
                    );
                }

                if (nivel(metodo.acceso())
                        < nivel(base.acceso())) {
                    error(
                            metodo,
                            "No se puede reducir el acceso en @Override"
                    );
                }
            }
        }
    }

    private boolean tipoValido(
            String tipo,
            boolean permiteVoid
    ) {
        if (tipo == null) {
            return false;
        }

        String base = tipo;

        while (base.endsWith("[]")) {
            base = base.substring(
                    0,
                    base.length() - 2
            );
        }

        if (base.equals("void")) {
            return permiteVoid && tipo.equals("void");
        }

        if (Set.of(
                "int",
                "double",
                "char",
                "boolean",
                "String"
        ).contains(base)) {
            return true;
        }

        return resolver(base, actual) != null;
    }

    private void validarTipo(
            String tipo,
            boolean permiteVoid,
            Ast.Nodo nodo
    ) {
        if (!tipoValido(tipo, permiteVoid)) {
            error(
                    nodo,
                    "Tipo desconocido o invalido: " + tipo
            );
        }
    }

    private int nivel(String acceso) {
        return "public".equals(acceso) ? 3
                : "protected".equals(acceso) ? 2
                : "private".equals(acceso) ? 0
                : 1;
    }

    private String retorno;

    private int ciclos;

    private int selecciones;

    public List<ErrorSemantico> analizar(
            AstZ.ProgramaZ programa
    ) {
        errores.clear();
        campos.clear();
        metodos.clear();
        constructores.clear();

        actual = programa;
        clases.put(clave(programa), programa);
        clase = programa.clase().nombre();

        var firmas = new HashSet<String>();

        for (var miembro : programa.clase().miembros()) {
            if (miembro instanceof AstZ.Atributo atributo) {
                validarTipo(atributo.tipo(), false, atributo);

                if (campos.putIfAbsent(
                        atributo.nombre(),
                        atributo.tipo()
                ) != null) {
                    error(
                            atributo,
                            "Atributo duplicado: "
                                    + atributo.nombre()
                    );
                }

            } else if (miembro instanceof AstZ.Metodo metodo) {
                validarTipo(
                        metodo.tipoRetorno(),
                        true,
                        metodo
                );

                metodos.add(metodo);

                firma(
                        firmas,
                        metodo.nombre(),
                        metodo.parametros(),
                        metodo
                );

            } else if (miembro instanceof AstZ.Constructor constructor) {
                constructores.add(constructor);

                if (!clase.equals(constructor.nombre())) {
                    error(
                            constructor,
                            "Nombre de constructor incorrecto"
                    );
                }

                firma(
                        firmas,
                        "<init>",
                        constructor.parametros(),
                        constructor
                );
            }
        }

        revisarHerencia();

        for (var miembro : programa.clase().miembros()) {
            if (miembro instanceof AstZ.Atributo atributo
                    && atributo.inicializador() != null) {
                inicializar(
                        atributo.tipo(),
                        atributo.inicializador(),
                        Map.of()
                );
            }

            if (miembro instanceof AstZ.Metodo metodo) {
                cuerpo(
                        metodo.tipoRetorno(),
                        metodo.parametros(),
                        metodo.bloque()
                );
            }

            if (miembro instanceof AstZ.Constructor constructor) {
                cuerpo(
                        "void",
                        constructor.parametros(),
                        constructor.bloque()
                );
            }
        }

        return List.copyOf(errores);
    }

    private void firma(
            Set<String> firmas,
            String nombre,
            List<AstZ.Parametro> parametros,
            Ast.Nodo nodo
    ) {
        String firma = nombre
                + parametros.stream()
                .map(AstZ.Parametro::tipo)
                .toList();

        if (!firmas.add(firma)) {
            error(nodo, "Firma duplicada: " + firma);
        }
    }

    private void cuerpo(
            String tipo,
            List<AstZ.Parametro> parametros,
            Ast.Bloque bloque
    ) {
        retorno = tipo;

        var locales = new HashMap<String, String>();

        for (var parametro : parametros) {
            validarTipo(
                    parametro.tipo(),
                    false,
                    parametro
            );

            if (locales.putIfAbsent(
                    parametro.nombre(),
                    parametro.tipo()
            ) != null) {
                error(
                        parametro,
                        "Parametro duplicado: "
                                + parametro.nombre()
                );
            }
        }

        boolean retorna = sentencia(bloque, locales);

        if (!tipo.equals("void") && !retorna) {
            error(
                    bloque,
                    "Verificar retorno en todos los caminos"
            );
        }
    }

    private boolean sentencia(
            Ast.Nodo nodo,
            Map<String, String> locales
    ) {
        if (nodo instanceof AstZ.Instruccion instruccion) {
            return sentencia(
                    instruccion.contenido(),
                    locales
            );
        }

        if (nodo instanceof Ast.Bloque bloque) {
            var interior = new HashMap<>(locales);
            boolean retorna = false;

            for (var sentencia : bloque.sentencias()) {
                retorna |= sentencia(
                        sentencia,
                        interior
                );
            }

            return retorna;
        }

        if (nodo instanceof Ast.Expresion expresion) {
            tipo(expresion, locales);
            return false;
        }

        if (!(nodo instanceof AstZ.Rama rama)) {
            return false;
        }

        var hijos = rama.hijos();
        String etiqueta = rama.etiqueta();

        if (etiqueta.startsWith("Declaracion ")) {
            String nombre = etiqueta.substring(12);

            String declarado =
                    ((AstZ.Rama) hijos.getFirst())
                            .etiqueta();

            validarTipo(declarado, false, rama);

            if (hijos.size() > 1) {
                inicializar(
                        declarado,
                        hijos.get(1),
                        locales
                );
            }

            if (locales.putIfAbsent(
                    nombre,
                    declarado
            ) != null) {
                error(
                        rama,
                        "Variable duplicada: " + nombre
                );
            }

            return false;
        }

        switch (etiqueta) {
            case "return" -> {
                String valor = hijos.isEmpty()
                        ? "void"
                        : tipo(hijos.getFirst(), locales);

                exigir(retorno, valor, rama);
                return true;
            }

            case "if" -> {
                exigir(
                        "boolean",
                        tipo(hijos.getFirst(), locales),
                        hijos.getFirst()
                );

                boolean si = sentencia(
                        hijos.get(1),
                        new HashMap<>(locales)
                );

                boolean sino = hijos.size() > 2
                        && sentencia(
                        hijos.get(2),
                        new HashMap<>(locales)
                );

                return si && sino;
            }

            case "else" -> {
                return sentencia(
                        hijos.getFirst(),
                        locales
                );
            }

            case "while", "do while", "for" -> {
                ciclos++;

                var interior =
                        new HashMap<>(locales);

                for (int i = 0; i < hijos.size(); i++) {
                    var hijo = hijos.get(i);

                    if ((etiqueta.equals("while") && i == 0)
                            || (etiqueta.equals("do while")
                            && i == 1)) {

                        exigir(
                                "boolean",
                                tipo(hijo, interior),
                                hijo
                        );

                    } else {
                        sentencia(hijo, interior);
                    }
                }

                ciclos--;
            }

            case "Condicion" -> {
                if (!hijos.isEmpty()) {
                    exigir(
                            "boolean",
                            tipo(hijos.getFirst(), locales),
                            hijos.getFirst()
                    );
                }
            }

            case "switch" -> {
                selecciones++;

                var interior =
                        new HashMap<>(locales);

                for (var hijo : hijos) {
                    sentencia(hijo, interior);
                }

                selecciones--;
            }

            case "break" -> {
                if (ciclos + selecciones == 0) {
                    error(rama, "break fuera de contexto");
                }
            }

            case "continue" -> {
                if (ciclos == 0) {
                    error(rama, "continue fuera de ciclo");
                }
            }

            default -> {
                for (var hijo : hijos) {
                    sentencia(hijo, locales);
                }
            }
        }

        return false;
    }

    private void inicializar(
            String esperado,
            Ast.Nodo valor,
            Map<String, String> locales
    ) {
        if (valor instanceof AstZ.Rama rama
                && rama.etiqueta().equals("Valores")) {

            if (!esperado.endsWith("[]")) {
                error(rama, "Se esperaba un tipo arreglo");
                return;
            }

            for (var hijo : rama.hijos()) {
                inicializar(
                        elemento(esperado),
                        hijo,
                        locales
                );
            }

        } else {
            exigir(
                    esperado,
                    tipo(valor, locales),
                    valor
            );
        }
    }

    private String tipo(
            Ast.Nodo nodo,
            Map<String, String> locales
    ) {
        return switch (nodo) {
            case Ast.Entero valor ->
                    "int";

            case Ast.Decimal valor ->
                    "double";

            case Ast.Texto valor ->
                    "String";

            case Ast.Booleano valor ->
                    "boolean";

            case Ast.Caracter valor ->
                    "char";

            case Ast.Nulo valor ->
                    "null";

            case Ast.Identificador identificador ->
                    nombre(
                            identificador.nombre(),
                            locales,
                            identificador
                    );

            case Ast.Campo campo -> {
                String base = tipo(campo.base(), locales);

                yield base.equals("?")
                        ? "?"
                        : campo(base, campo.nombre(), campo);
            }

            case Ast.Indice indice -> {
                String base = tipo(indice.base(), locales);

                exigir(
                        "int",
                        tipo(indice.indice(), locales),
                        indice.indice()
                );

                yield base.endsWith("[]")
                        ? elemento(base)
                        : fallo(indice, "Se esperaba un arreglo");
            }

            case Ast.OperacionBinaria binaria ->
                    operador(
                            binaria.operador(),
                            tipo(binaria.izquierda(), locales),
                            tipo(binaria.derecha(), locales),
                            binaria
                    );

            case Ast.OperacionUnaria unaria -> {
                String tipo = tipo(unaria.operando(), locales);

                if (unaria.operador().equals("!")) {
                    exigir("boolean", tipo, unaria);
                    yield "boolean";
                }

                yield numerico(tipo)
                        ? tipo
                        : fallo(unaria, "Operando no numerico");
            }

            case Ast.Cambio cambio -> {
                String tipo = tipo(cambio.operando(), locales);

                if (!(cambio.operando()
                        instanceof Ast.Identificador
                        || cambio.operando() instanceof Ast.Campo
                        || cambio.operando() instanceof Ast.Indice)) {

                    error(
                            cambio,
                            "Se requiere un destino modificable"
                    );
                }

                yield numerico(tipo)
                        ? tipo
                        : fallo(
                        cambio,
                        "Cambio requiere operando numerico"
                );
            }

            case Ast.Asignacion asignacion -> {
                String tipo = nombre(
                        asignacion.nombre(),
                        locales,
                        asignacion
                );

                exigir(
                        tipo,
                        tipo(asignacion.valor(), locales),
                        asignacion
                );

                yield tipo;
            }

            case Ast.Escritura escritura -> {
                String tipo = tipo(
                        escritura.destino(),
                        locales
                );

                exigir(
                        tipo,
                        tipo(escritura.valor(), locales),
                        escritura
                );

                yield tipo;
            }

            case AstZ.AsignacionCompuesta asignacion -> {
                String tipo = tipo(
                        asignacion.destino(),
                        locales
                );

                operador(
                        asignacion.operador().substring(0, 1),
                        tipo,
                        tipo(asignacion.valor(), locales),
                        asignacion
                );

                yield tipo;
            }

            case AstZ.Ternaria ternaria -> {
                exigir(
                        "boolean",
                        tipo(ternaria.condicion(), locales),
                        ternaria.condicion()
                );

                String si = tipo(
                        ternaria.siVerdadero(),
                        locales
                );

                String sino = tipo(
                        ternaria.siFalso(),
                        locales
                );

                if (compatible(si, sino)) {
                    yield si;
                }

                if (compatible(sino, si)) {
                    yield sino;
                }

                yield fallo(
                        ternaria,
                        "Alternativas incompatibles"
                );
            }

            case AstZ.NuevoArreglo arreglo -> {
                validarTipo(
                        arreglo.tipo(),
                        false,
                        arreglo
                );

                for (var dimension : arreglo.dimensiones()) {
                    exigir(
                            "int",
                            tipo(dimension, locales),
                            dimension
                    );
                }

                yield arreglo.tipo()
                        + "[]".repeat(
                        arreglo.dimensiones().size()
                );
            }

            case Ast.Nuevo nuevo -> {
                var argumentos = nuevo.argumentos()
                        .stream()
                        .map(argumento -> tipo(argumento, locales))
                        .toList();

                var destino = resolver(
                        nuevo.clase(),
                        actual
                );

                if (destino == null) {
                    yield fallo(
                            nuevo,
                            "Clase no encontrada: "
                                    + nuevo.clase()
                    );
                }

                var constructores = destino.clase()
                        .miembros()
                        .stream()
                        .filter(
                                AstZ.Constructor.class::isInstance
                        )
                        .map(AstZ.Constructor.class::cast)
                        .toList();

                if (!(argumentos.isEmpty()
                        && constructores.isEmpty())
                        && constructores.stream().noneMatch(
                        constructor ->
                                acceso(
                                        constructor.acceso(),
                                        destino
                                )
                                        && acepta(
                                        constructor.parametros(),
                                        argumentos
                                )
                )) {

                    error(
                            nuevo,
                            "Constructor incompatible: "
                                    + nuevo.clase()
                                    + argumentos
                    );
                }

                yield nuevo.clase();
            }

            case Ast.Llamada llamada ->
                    llamada(llamada, locales);

            default ->
                    fallo(
                            nodo,
                            "Nodo pendiente: "
                                    + nodo.getClass().getSimpleName()
                    );
        };
    }

    private String llamada(
            Ast.Llamada llamada,
            Map<String, String> locales
    ) {
        String nombre;
        String receptor = clase;

        if (llamada.destino()
                instanceof Ast.Identificador identificador) {

            nombre = identificador.nombre();

        } else if (llamada.destino() instanceof Ast.Campo campo) {
            receptor = tipo(campo.base(), locales);
            nombre = campo.nombre();

        } else {
            return fallo(
                    llamada,
                    "Destino de llamada invalido"
            );
        }

        var argumentos = llamada.argumentos()
                .stream()
                .map(argumento -> tipo(argumento, locales))
                .toList();

        if (llamada.destino() instanceof Ast.Identificador) {
            if (nombre.equals("println")
                    || nombre.equals("print")) {

                if (argumentos.size() != 1
                        || argumentos.getFirst().equals("void")) {
                    error(
                            llamada,
                            nombre
                                    + " requiere un argumento con valor"
                    );
                }

                return "void";
            }

            if (nombre.equals("readln")) {
                if (!argumentos.isEmpty()) {
                    error(
                            llamada,
                            "readln no recibe argumentos"
                    );
                }

                return "String";
            }
        }

        var candidatas = buscarMetodos(
                resolver(receptor, actual),
                nombre
        ).stream()
                .filter(
                        metodo -> acceso(
                                metodo.metodo().acceso(),
                                metodo.propietario()
                        )
                )
                .map(MetodoVisible::metodo)
                .filter(
                        metodo -> acepta(
                                metodo.parametros(),
                                argumentos
                        )
                )
                .toList();

        for (var metodo : candidatas) {
            if (metodo.parametros()
                    .stream()
                    .map(AstZ.Parametro::tipo)
                    .toList()
                    .equals(argumentos)) {
                return metodo.tipoRetorno();
            }
        }

        if (candidatas.size() == 1) {
            return candidatas.getFirst().tipoRetorno();
        }

        return fallo(
                llamada,
                "Llamada incompatible o ambigua: "
                        + nombre + argumentos
        );
    }

    private boolean acepta(
            List<AstZ.Parametro> parametros,
            List<String> argumentos
    ) {
        if (parametros.size() != argumentos.size()) {
            return false;
        }

        for (int i = 0; i < argumentos.size(); i++) {
            if (!compatible(
                    parametros.get(i).tipo(),
                    argumentos.get(i)
            )) {
                return false;
            }
        }

        return true;
    }

    private String nombre(
            String identificador,
            Map<String, String> locales,
            Ast.Nodo nodo
    ) {
        if (identificador.equals("this")) {
            return clase;
        }

        if (identificador.equals("super")) {
            String padre = actual.clase().superclase();

            return padre == null
                    ? fallo(nodo, "super sin clase padre")
                    : padre;
        }

        String tipo = locales.getOrDefault(
                identificador,
                campos.get(identificador)
        );

        return tipo == null
                ? campo(clase, identificador, nodo)
                : tipo;
    }

    private String operador(
            String operador,
            String izquierdo,
            String derecho,
            Ast.Nodo nodo
    ) {
        if (izquierdo.equals("?")
                || derecho.equals("?")) {
            return "?";
        }

        boolean numericos =
                numerico(izquierdo)
                        && numerico(derecho);

        return switch (operador) {
            case "==", "!=" ->
                    compatible(izquierdo, derecho)
                            || compatible(derecho, izquierdo)
                            ? "boolean"
                            : fallo(
                            nodo,
                            "Comparacion incompatible"
                    );

            case "<", ">", "<=", ">=" ->
                    numericos
                            ? "boolean"
                            : fallo(
                            nodo,
                            "Comparacion requiere numeros"
                    );

            case "&&", "||" ->
                    izquierdo.equals("boolean")
                            && derecho.equals("boolean")
                            ? "boolean"
                            : fallo(
                            nodo,
                            "Se esperaban booleanos"
                    );

            default -> {
                if (operador.equals("+")
                        && (izquierdo.equals("String")
                        || derecho.equals("String"))) {
                    yield "String";
                }

                yield numericos
                        ? izquierdo.equals("double")
                        || derecho.equals("double")
                        ? "double"
                        : "int"
                        : fallo(
                        nodo,
                        "Operacion incompatible: "
                                + operador
                );
            }
        };
    }

    private boolean compatible(
            String destino,
            String origen
    ) {
        if (destino.equals(origen)
                || origen.equals("?")
                || destino.equals("?")) {
            return true;
        }

        if (destino.equals("double")
                && numerico(origen)) {
            return true;
        }

        if (destino.equals("int")
                && origen.equals("char")) {
            return true;
        }

        var base = resolver(destino, actual);
        var derivada = resolver(origen, actual);

        if (base != null
                && derivada != null
                && cadena(derivada).contains(base)) {
            return true;
        }

        return origen.equals("null")
                && !numerico(destino)
                && !Set.of("boolean", "void")
                .contains(destino);
    }

    private void exigir(
            String esperado,
            String obtenido,
            Ast.Nodo nodo
    ) {
        if (!compatible(esperado, obtenido)) {
            error(
                    nodo,
                    "Se esperaba "
                            + esperado
                            + " y se obtuvo "
                            + obtenido
            );
        }
    }

    private boolean numerico(String tipo) {
        return Set.of(
                "char",
                "int",
                "double"
        ).contains(tipo);
    }

    private String elemento(String tipo) {
        return tipo.substring(
                0,
                tipo.length() - 2
        );
    }

    private String fallo(
            Ast.Nodo nodo,
            String texto
    ) {
        error(nodo, texto);
        return "?";
    }

    private void error(
            Ast.Nodo nodo,
            String texto
    ) {
        errores.add(
                new ErrorSemantico(
                        texto,
                        nodo.posicion().linea(),
                        nodo.posicion().columna()
                )
        );
    }
}