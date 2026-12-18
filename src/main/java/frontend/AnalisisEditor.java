package frontend;

import analisis.AnalizadorPig;
import analisis.AnalizadorY;
import analisis.AnalizadorZ;
import ast.Ast;
import ast.ImpresorAst;
import ast.y.AstY;
import ast.z.AstZ;
import semantico.AnalizadorRetornosY;
import semantico.AnalizadorSemantico;
import semantico.tipos.TablaTipos;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class AnalisisEditor {

    public static final List<String> COLUMNAS_TIPOS = List.of(
            "Tipo definido",
            "Campo",
            "Tipo del campo",
            "Línea",
            "Columna"
    );

    public static final List<String> COLUMNAS_SIMBOLOS = List.of(
            "Nombre",
            "Tipo declarado",
            "Categoría",
            "Ámbito",
            "Línea",
            "Columna"
    );

    public static final List<String> COLUMNAS_ERRORES = List.of(
            "Línea",
            "Columna",
            "Descripción"
    );

    public record Resultado(
            Ast.Nodo raiz,
            String astTexto,
            List<List<String>> tipos,
            List<List<String>> simbolos,
            List<List<String>> errores,
            String estado
    ) {}

    private final List<List<String>> tipos =
            new ArrayList<>();

    private final List<List<String>> simbolos =
            new ArrayList<>();

    private final List<List<String>> errores =
            new ArrayList<>();

    private String estado;

    private AnalisisEditor() {}

    public static Ast.Nodo construirAst(
            Path archivo,
            String codigo
    ) {
        String nombre = archivo.getFileName().toString();
        int punto = nombre.lastIndexOf('.');

        if (punto < 0 || punto == nombre.length() - 1) {
            throw new IllegalArgumentException(
                    "Falta la extension del archivo."
            );
        }

        String extension = nombre
                .substring(punto + 1)
                .toLowerCase(Locale.ROOT);

        return switch (extension) {
            case "pig" ->
                    new AnalizadorPig().construirAst(codigo);

            case "y" ->
                    new AnalizadorY().construirAst(codigo);

            case "z" ->
                    new AnalizadorZ().construirAst(codigo);

            default ->
                    throw new IllegalArgumentException(
                            "Extension desconocida: " + extension
                    );
        };
    }

    public static Resultado analizar(
            Path archivo,
            String codigo
    ) {
        var analisis = new AnalisisEditor();
        Ast.Nodo raiz = construirAst(archivo, codigo);

        try {
            if (raiz instanceof Ast.ProgramaPig pig) {
                analisis.revisarPig(archivo, pig);

            } else if (raiz instanceof AstY.ProgramaY y) {
                analisis.revisarY(y);

            } else if (raiz instanceof AstZ.ProgramaZ z) {
                analisis.registrarZ(archivo, z);

            } else {
                throw new IllegalArgumentException(
                        "Raiz de AST desconocida."
                );
            }

        } catch (UnsupportedOperationException ex) {
            analisis.errores.add(
                    List.of("", "", mensaje(ex))
            );

            analisis.estado =
                    "Analisis incompleto. Hay una operacion pendiente.";
        }

        return new Resultado(
                raiz,
                new ImpresorAst().imprimir(raiz),
                List.copyOf(analisis.tipos),
                List.copyOf(analisis.simbolos),
                List.copyOf(analisis.errores),
                analisis.estado
        );
    }

    private void revisarPig(
            Path archivo,
            Ast.ProgramaPig programa
    ) {
        var analizador = new AnalizadorSemantico();

        var estructuras =
                new ArrayList<AstY.Estructura>();

        var funciones =
                new ArrayList<AstY.Funcion>();

        var leidos =
                new java.util.HashSet<Path>();

        Path carpeta =
                archivo.toAbsolutePath().getParent();

        for (var entrada : programa.importaciones()) {
            String ruta = entrada.ruta();

            int punto = ruta.lastIndexOf('.');

            var posicion = entrada.posicion();

            if (punto <= 0) {
                agregarError(
                        posicion.linea(),
                        posicion.columna(),
                        "Importacion invalida: " + ruta
                );

                continue;
            }

            String extension = ruta.substring(punto);

            if (!extension.equals(".y")
                    && !extension.equals(".z")) {
                agregarError(
                        posicion.linea(),
                        posicion.columna(),
                        "Extension de importacion invalida: "
                                + ruta
                );

                continue;
            }

            String relativo = ruta.substring(0, punto)
                    .replace('.', '/')
                    + extension;

            Path destino = carpeta
                    .resolve(relativo)
                    .normalize();

            if (!leidos.add(destino)) {
                continue;
            }

            if (!java.nio.file.Files.isRegularFile(destino)) {
                agregarError(
                        posicion.linea(),
                        posicion.columna(),
                        "Archivo importado inexistente: " + ruta
                );

                continue;
            }

            if (extension.equals(".y")) {
                try {
                    String codigoY =
                            java.nio.file.Files.readString(destino);

                    var programaY =
                            (AstY.ProgramaY) construirAst(
                                    destino,
                                    codigoY
                            );

                    estructuras.addAll(
                            programaY.estructuras()
                    );

                    funciones.addAll(
                            programaY.funciones()
                    );

                } catch (java.io.IOException
                         | RuntimeException ex) {
                    agregarError(
                            posicion.linea(),
                            posicion.columna(),
                            "Error al cargar "
                                    + ruta
                                    + ": "
                                    + mensaje(ex)
                    );
                }

            } else {
                try {
                    var z = (AstZ.ProgramaZ) construirAst(
                            destino,
                            java.nio.file.Files.readString(destino)
                    );

                    if (!analizador.registrarClaseZ(z)) {
                        agregarError(
                                posicion.linea(),
                                posicion.columna(),
                                "Clase importada duplicada: "
                                        + z.clase().nombre()
                        );

                    } else {
                        copiarTiposZImportados(z);
                    }

                } catch (java.io.IOException
                         | RuntimeException ex) {
                    agregarError(
                            posicion.linea(),
                            posicion.columna(),
                            "Error al cargar "
                                    + ruta
                                    + ": "
                                    + mensaje(ex)
                    );
                }
            }
        }

        var tablaImportada =
                analizador.obtenerTablaTipos();

        for (var error : tablaImportada
                .registrarEstructurasImportadas(estructuras)) {

            agregarError(
                    error.linea(),
                    error.columna(),
                    error.descripcion()
            );
        }

        analizador.registrarFuncionesY(funciones);

        for (var error : analizador.obtenerErrores()) {
            agregarError(
                    error.linea(),
                    error.columna(),
                    error.descripcion()
            );
        }

        if (!funciones.isEmpty()) {
            var verificador = new AnalizadorRetornosY(tablaImportada);
            verificador.analizarPrograma(
                    new AstY.ProgramaY(
                            estructuras,
                            funciones,
                            programa.posicion()
                    )
            );

            for (var error : verificador.obtenerErrores()) {
                agregarError(
                        error.linea(),
                        error.columna(),
                        error.descripcion()
                );
            }
        }

        copiarCampos(tablaImportada);
        analizador.analizar(programa);

        for (var simbolo : analizador
                .obtenerTablaSimbolos()
                .obtenerSimbolos()) {

            agregarSimbolo(
                    simbolo.nombre(),
                    String.valueOf(simbolo.tipoDeclarado()),
                    String.valueOf(simbolo.categoria()),
                    String.valueOf(simbolo.ambito()),
                    simbolo.linea(),
                    simbolo.columna()
            );
        }

        for (var error : analizador.obtenerErrores()) {
            agregarError(
                    error.linea(),
                    error.columna(),
                    error.descripcion()
            );
        }

        terminar("Pig");
    }

    private void revisarY(AstY.ProgramaY programa) {
        var tabla = new TablaTipos();

        var erroresRegistro =
                tabla.registrarEstructurasY(programa);

        for (var error : erroresRegistro) {
            agregarError(
                    error.linea(),
                    error.columna(),
                    error.descripcion()
            );
        }

        if (erroresRegistro.isEmpty()) {
            var analizador =
                    new AnalizadorRetornosY(tabla);

            try {
                analizador.analizarPrograma(programa);

            } finally {
                for (var simbolo : analizador
                        .obtenerTablaSimbolos()
                        .obtenerSimbolos()) {

                    agregarSimbolo(
                            simbolo.nombre(),
                            String.valueOf(simbolo.tipoDeclarado()),
                            String.valueOf(simbolo.categoria()),
                            String.valueOf(simbolo.ambito()),
                            simbolo.linea(),
                            simbolo.columna()
                    );
                }

                for (var error : analizador.obtenerErrores()) {
                    agregarError(
                            error.linea(),
                            error.columna(),
                            error.descripcion()
                    );
                }

                copiarCampos(tabla);
            }

        } else {
            copiarCampos(tabla);
        }

        terminar("Y");
    }

    private void copiarTiposZImportados(
            AstZ.ProgramaZ programa
    ) {
        var clase = programa.clase();

        boolean tieneCampos = false;

        for (var miembro : clase.miembros()) {
            if (miembro instanceof AstZ.Atributo atributo) {
                tieneCampos = true;

                agregarTipo(
                        clase.nombre(),
                        atributo.nombre(),
                        atributo.tipo(),
                        atributo.posicion()
                );
            }
        }

        if (!tieneCampos) {
            agregarTipo(
                    clase.nombre(),
                    "",
                    "",
                    clase.posicion()
            );
        }
    }

    private void copiarCampos(TablaTipos tabla) {
        for (var campo : tabla.obtenerCampos()) {
            agregarTipo(
                    campo.estructura(),
                    campo.nombre(),
                    String.valueOf(campo.tipoVisible()),
                    campo.posicion()
            );
        }
    }

    private void registrarZ(
            Path archivo,
            AstZ.ProgramaZ programa
    ) {
        var clase = programa.clase();

        String paquete = programa.paquete() == null
                ? ""
                : programa.paquete().nombre();

        String ambito = paquete.isEmpty()
                ? "GLOBAL"
                : paquete;

        String nombreClase = paquete.isEmpty()
                ? clase.nombre()
                : paquete + "." + clase.nombre();

        simboloZ(
                clase.nombre(),
                nombreClase,
                "CLASE",
                ambito,
                clase
        );

        boolean tieneCampos = false;

        for (var miembro : clase.miembros()) {
            if (miembro instanceof AstZ.Atributo atributo) {
                tieneCampos = true;

                agregarTipo(
                        nombreClase,
                        atributo.nombre(),
                        atributo.tipo(),
                        atributo.posicion()
                );

                simboloZ(
                        atributo.nombre(),
                        atributo.tipo(),
                        "ATRIBUTO",
                        nombreClase,
                        atributo
                );

            } else if (miembro
                    instanceof AstZ.Constructor constructor) {

                simboloZ(
                        constructor.nombre(),
                        nombreClase,
                        "CONSTRUCTOR",
                        nombreClase,
                        constructor
                );

                registrarCuerpo(
                        nombreClase,
                        constructor.nombre(),
                        constructor.parametros(),
                        constructor.bloque()
                );

            } else if (miembro instanceof AstZ.Metodo metodo) {
                simboloZ(
                        metodo.nombre(),
                        metodo.tipoRetorno(),
                        "METODO",
                        nombreClase,
                        metodo
                );

                registrarCuerpo(
                        nombreClase,
                        metodo.nombre(),
                        metodo.parametros(),
                        metodo.bloque()
                );
            }
        }

        if (!tieneCampos) {
            agregarTipo(
                    nombreClase,
                    "",
                    "",
                    clase.posicion()
            );
        }

        for (var error : new semantico.AnalizadorSemanticoZ()
                .analizar(programa, archivo)) {

            agregarError(
                    error.linea(),
                    error.columna(),
                    error.descripcion()
            );
        }

        terminar("Z");
    }

    private void registrarCuerpo(
            String clase,
            String nombre,
            List<AstZ.Parametro> parametros,
            Ast.Bloque bloque
    ) {
        String firma = parametros.stream()
                .map(AstZ.Parametro::tipo)
                .collect(Collectors.joining(", "));

        String ambito = clase
                + "/"
                + nombre
                + "("
                + firma
                + ")";

        for (var parametro : parametros) {
            simboloZ(
                    parametro.nombre(),
                    parametro.tipo(),
                    "PARAMETRO",
                    ambito,
                    parametro
            );
        }

        for (var sentencia : bloque.sentencias()) {
            registrarLocales(sentencia, ambito);
        }
    }

    private void registrarLocales(
            Ast.Nodo nodo,
            String ambito
    ) {
        if (nodo instanceof AstZ.Instruccion instruccion) {
            registrarLocales(
                    instruccion.contenido(),
                    ambito
            );

        } else if (nodo instanceof Ast.Bloque bloque) {
            String interior = subambito(
                    ambito,
                    "bloque",
                    bloque
            );

            for (var sentencia : bloque.sentencias()) {
                registrarLocales(sentencia, interior);
            }

        } else if (nodo instanceof AstZ.Rama rama) {
            String etiqueta = rama.etiqueta();

            if (etiqueta.startsWith("Declaracion ")
                    && !rama.hijos().isEmpty()
                    && rama.hijos().getFirst()
                    instanceof AstZ.Rama tipo) {

                String nombre = etiqueta.substring(
                        "Declaracion ".length()
                );

                simboloZ(
                        nombre,
                        tipo.etiqueta(),
                        "VARIABLE",
                        ambito,
                        rama
                );

                return;
            }

            String interior = switch (etiqueta) {
                case "for", "switch" ->
                        subambito(ambito, etiqueta, rama);

                default -> ambito;
            };

            for (var hijo : rama.hijos()) {
                registrarLocales(hijo, interior);
            }
        }
    }

    private static String subambito(
            String padre,
            String nombre,
            Ast.Nodo nodo
    ) {
        var posicion = nodo.posicion();

        return padre
                + "/"
                + nombre
                + "@"
                + posicion.linea()
                + ":"
                + posicion.columna();
    }

    private void simboloZ(
            String nombre,
            String tipo,
            String categoria,
            String ambito,
            Ast.Nodo nodo
    ) {
        var posicion = nodo.posicion();

        agregarSimbolo(
                nombre,
                tipo,
                categoria,
                ambito,
                posicion.linea(),
                posicion.columna()
        );
    }

    private void agregarSimbolo(
            String nombre,
            String tipo,
            String categoria,
            String ambito,
            int linea,
            int columna
    ) {
        simbolos.add(
                List.of(
                        nombre,
                        tipo,
                        categoria,
                        ambito,
                        String.valueOf(linea),
                        String.valueOf(columna)
                )
        );
    }

    private void agregarTipo(
            String estructura,
            String campo,
            String tipo,
            Ast.Posicion posicion
    ) {
        tipos.add(
                List.of(
                        estructura,
                        campo,
                        tipo,
                        String.valueOf(posicion.linea()),
                        String.valueOf(posicion.columna())
                )
        );
    }

    private void agregarError(
            int linea,
            int columna,
            String descripcion
    ) {
        errores.add(
                List.of(
                        String.valueOf(linea),
                        String.valueOf(columna),
                        descripcion
                )
        );
    }

    private void terminar(String lenguaje) {
        estado = errores.isEmpty()
                ? lenguaje
                + ": analisis semantico completado "
                + "sin errores."
                : lenguaje
                + ": errores semanticos encontrados: "
                + errores.size();
    }

    static String mensaje(Throwable excepcion) {
        String texto = excepcion.getMessage();

        return texto == null || texto.isBlank()
                ? excepcion.getClass().getSimpleName()
                : texto;
    }
}