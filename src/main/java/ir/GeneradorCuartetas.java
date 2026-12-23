package ir;

import ast.Ast;
import ast.y.AstY;
import ast.z.AstZ;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class GeneradorCuartetas {

    private final List<Cuarteta> cuartetas = new ArrayList<>();
    private final Deque<String> etiquetasSalida = new ArrayDeque<>();
    private final Deque<String> etiquetasContinuar = new ArrayDeque<>();
    private ClasesZ clases;
    private AstZ.ProgramaZ contexto;
    private final Map<String, AstY.Funcion> funciones = new HashMap<>();
    private final Map<String, AstY.Estructura> estructuras = new HashMap<>();
    private final Map<String, String> tipos = new HashMap<>();
    private final Map<String, String> locales = new HashMap<>();
    private final Set<String> usados = new HashSet<>();
    private final Map<String, String> nombresTipos = new HashMap<>();
    private final Set<String> enConstruccion = new HashSet<>();
    private int inicioFuncion;
    private int primerTemporal;
    private int localesDeclarados;
    private String funcion;
    private boolean constructor;

    private int temporales;
    private int etiquetas;

    public List<Cuarteta> generar(Ast.Nodo raiz) {
        return generar(raiz, List.of(), List.of());
    }

    public List<Cuarteta> generar(
            Ast.Nodo raiz,
            List<AstY.Funcion> funcionesImportadas,
            List<AstZ.ProgramaZ> clasesImportadas
    ) {
        return generar(raiz, funcionesImportadas, clasesImportadas, List.of(), List.of());
    }

    public List<Cuarteta> generar(Ast.Nodo raiz, List<AstY.Funcion> funcionesImportadas,
            List<AstZ.ProgramaZ> clasesImportadas, List<AstY.Estructura> tiposImportados,
            List<AstZ.ProgramaZ> entorno) {
        cuartetas.clear();
        etiquetasSalida.clear();
        etiquetasContinuar.clear();
        contexto = null;
        constructor = false;
        funciones.clear();
        estructuras.clear();
        enConstruccion.clear();
        nombresTipos.clear();
        clases = new ClasesZ(entorno, raiz instanceof AstZ.ProgramaZ z ? List.of(z) : clasesImportadas);
        var definiciones = raiz instanceof AstY.ProgramaY y ? y.estructuras() : tiposImportados;
        for (var tipo : definiciones) definir(tipo, tipo.nombre());
        var rutinas = raiz instanceof AstY.ProgramaY y ? y.funciones() : funcionesImportadas;
        for (var rutina : rutinas) funciones.put(rutina.nombre(), rutina);
        temporales = 0;
        etiquetas = 0;

        for (var rutina : rutinas) generarFuncionY(rutina);
        if (raiz instanceof Ast.ProgramaPig pig) generarPig(pig);
        else if (!(raiz instanceof AstY.ProgramaY || raiz instanceof AstZ.ProgramaZ))
            throw new IllegalArgumentException("Raíz no soportada: " + raiz.getClass());
        while (!clases.pendientes.isEmpty()) generarZ(clases.pendientes.removeFirst());
        return List.copyOf(cuartetas);
    }

    private void generarPig(Ast.ProgramaPig programa) {
        iniciar("void", "main", false);

        for (Ast.Declaracion declaracion : programa.globales()) {
            sentencia(declaracion);
        }

        for (Ast.Sentencia instruccion : programa.sentencias()) {
            sentencia(instruccion);
        }

        emitir("HALT", "", "", "");
        terminar(false);
    }

    private void iniciar(String retorno, String nombre, boolean esConstructor) {
        funcion = nombre;
        constructor = esConstructor;
        tipos.clear();
        locales.clear();
        usados.clear();
        inicioFuncion = cuartetas.size();
        primerTemporal = temporales;
        localesDeclarados = 0;
        emitir("FUNC", retorno, "", nombre);
        if (contexto != null) {
            tipos.put("this", ClasesZ.clave(contexto));
            emitir("PARAM_DEF", tipos.get("this"), "REF", "this");
        }
    }

    private String declarar(String nombre, String tipo) {
        localesDeclarados++;
        String destino = usados.add(nombre) ? nombre : nombre + "$" + cuartetas.size();
        locales.put(nombre, destino);
        tipos.put(destino, tipo);
        return destino;
    }

    private void ambito(Runnable cuerpo) {
        var anteriores = new HashMap<>(locales);
        var definiciones = new HashMap<>(nombresTipos);
        cuerpo.run();
        locales.clear();
        locales.putAll(anteriores);
        nombresTipos.clear();
        nombresTipos.putAll(definiciones);
    }

    private void generarFuncionY(AstY.Funcion rutina) {
        iniciar(rutina.tipoRetorno() == null ? "void" : rutina.tipoRetorno(), "Y." + rutina.nombre(), false);
        for (var p : rutina.parametros()) {
            String tipo = p.tipo() + (p.forma() == AstY.Forma.ARREGLO ? "[]" : "");
            emitir("PARAM_DEF", tipo, p.forma() == AstY.Forma.VALOR ? "VALOR" : "REF",
                    declarar(p.nombre(), tipo));
        }
        sentencia(rutina.cuerpo());
        terminar(rutina.tipoRetorno() == null);
    }

    private void terminar(boolean retornoImplicito) {
        if (retornoImplicito && !cuartetas.getLast().operador().equals("RETURN"))
            emitir("RETURN", constructor ? "this" : "", "", "");
        int celdas = 1 + (contexto == null ? 0 : 1) + localesDeclarados + temporales - primerTemporal;
        var inicio = cuartetas.get(inicioFuncion);
        cuartetas.set(inicioFuncion, new Cuarteta("FUNC", inicio.argumento1(), String.valueOf(celdas), funcion));
        emitir("END_FUNC", "", "", funcion);
    }

    private void generarZ(AstZ.ProgramaZ programa) {
        contexto = programa;
        clases.verificarJerarquia(programa);
        String clase = ClasesZ.clave(programa);
        var padre = clases.padre(programa);
        emitir("CLASS", clase, padre == null ? "" : ClasesZ.clave(padre), "");
        boolean tieneConstructor = false;
        for (var miembro : programa.clase().miembros()) {
            if (miembro instanceof AstZ.Atributo a)
                emitir("FIELD", clases.tipo(programa, a.tipo()), a.acceso(), clase + "." + a.nombre());
            if (miembro instanceof AstZ.Metodo m && !"private".equals(m.acceso())) {
                String firma = clases.firma(programa, m.nombre(), m.parametros());
                emitir("VIRTUAL", clase, firma, clase + "." + firma);
            }
        }
        for (var miembro : programa.clase().miembros()) {
            if (miembro instanceof AstZ.Metodo m) {
                iniciar(clases.tipo(programa, m.tipoRetorno()), clase + "." +
                        clases.firma(programa, m.nombre(), m.parametros()), false);
                parametros(m.parametros());
                sentencia(m.bloque());
                terminar("void".equals(m.tipoRetorno()));
            } else if (miembro instanceof AstZ.Constructor c) {
                tieneConstructor = true;
                generarConstructor(c.parametros(), c.bloque(), padre);
            }
        }
        if (!tieneConstructor) generarConstructor(List.of(), null, padre);
        contexto = null;
    }

    private void parametros(List<AstZ.Parametro> parametros) {
        for (var p : parametros) {
            String tipo = clases.tipo(contexto, p.tipo());
            emitir("PARAM_DEF", tipo, Set.of("int", "double", "boolean", "char", "String").contains(tipo)
                    ? "VALOR" : "REF", declarar(p.nombre(), tipo));
        }
    }

    private void generarConstructor(List<AstZ.Parametro> parametros, Ast.Bloque bloque, AstZ.ProgramaZ padre) {
        String clase = ClasesZ.clave(contexto);
        iniciar(clase, clase + "." + clases.firma(contexto, "<init>", parametros), true);
        parametros(parametros);
        if (padre != null) {
            var destino = clases.buscar(padre, "<init>", List.of());
            emitir("PARAM", "this", "REF", "");
            emitir("CALL", ClasesZ.clave(padre) + "." + destino.firma(), "1", "");
        }
        ambito(() -> {
            locales.clear();
            for (var miembro : contexto.clase().miembros()) {
                if (miembro instanceof AstZ.Atributo a && a.inicializador() != null) {
                    String valor = inicializadorZ(a.tipo(), a.inicializador());
                    emitir("SET_FIELD", "this", clase + "." + a.nombre(), valor);
                }
            }
        });
        sentencia(bloque);
        terminar(true);
    }

    private void sentencia(Ast.Nodo nodo) {
        if (nodo == null) {
            return;
        }

        if (nodo instanceof Ast.Bloque bloque) {
            ambito(() -> bloque.sentencias().forEach(this::sentencia));
            return;
        }

        if (nodo instanceof AstY.Estructura estructura) {
            definir(estructura, funcion + "$" + estructura.nombre() + "$" + cuartetas.size());
            return;
        }

        if (nodo instanceof AstZ.Instruccion instruccion) {
            sentencia(instruccion.contenido());
            return;
        }

        if (nodo instanceof Ast.DeclaracionVariable declaracion) {
            String tipo = declaracion.tipo().name();
            String valor = declaracion.inicializador() == null ? null : expresion(declaracion.inicializador());
            String nombre = declarar(declaracion.nombre(), tipo);
            emitir("DECLARE", tipo, "", nombre);
            if (valor != null) emitir("ASSIGN", valor, "", nombre);
            return;
        }

        if (nodo instanceof Ast.VariableNominal declaracion) {
            String tipo = tipoNominal(declaracion.tipo());
            String nombre = declarar(declaracion.nombre(), tipo);
            emitir("DECLARE", tipo, "", nombre);
            if (declaracion.inicializador() instanceof Ast.Inicializador lista) {
                generarEstructura(tipo, nombre, lista);
            } else if (declaracion.inicializador() != null) {
                emitir("ASSIGN", expresion(declaracion.inicializador()), "", nombre);
            } else if (estructuras.containsKey(tipo)) {
                generarEstructura(tipo, nombre, null);
            }
            return;
        }

        if (nodo instanceof AstY.Arreglo arreglo) {
            generarArreglo(
                    arreglo.nombre(),
                    arreglo.tipo(),
                    arreglo.dimensiones(),
                    arreglo.inicializador()
            );
            return;
        }

        if (nodo instanceof Ast.Arreglo arreglo) {
            generarArreglo(
                    arreglo.nombre(),
                    arreglo.tipo(),
                    arreglo.dimensiones(),
                    arreglo.valores()
            );
            return;
        }

        if (nodo instanceof Ast.Impresion impresion) {
            for (Ast.Expresion valor : impresion.valores()) {
                emitir("PRINT", expresion(valor), "", "");
            }
            return;
        }

        if (nodo instanceof Ast.Lectura lectura) {
            var lugar = lectura.destino() == null ? null : destino(lectura.destino());
            String valor = nuevoTemporal();
            emitir("READ", "", "", valor);
            if (lugar != null) guardar(lugar, valor);
            return;
        }

        if (nodo instanceof AstY.Leer) {
            emitir("READ", "", "", nuevoTemporal());
            return;
        }

        if (nodo instanceof Ast.Evaluar evaluar) {
            expresion(evaluar.valor());
            return;
        }

        if (nodo instanceof Ast.Expresion valor) {
            expresion(valor);
            return;
        }

        if (nodo instanceof Ast.Si condicional) {
            generarSi(condicional);
            return;
        }

        if (nodo instanceof Ast.Mientras ciclo) {
            generarMientras(ciclo);
            return;
        }

        if (nodo instanceof Ast.HacerMientras ciclo) {
            generarHacerMientras(ciclo);
            return;
        }

        if (nodo instanceof Ast.Para ciclo) {
            ambito(() -> generarPara(ciclo));
            return;
        }

        if (nodo instanceof Ast.Interrupcion interrupcion) {
            generarInterrupcion(interrupcion);
            return;
        }

        if (nodo instanceof AstY.Retornar retorno) {
            String valor = retorno.valor() == null
                    ? ""
                    : expresion(retorno.valor());

            emitir("RETURN", valor, "", "");
            return;
        }

        if (nodo instanceof AstY.Elegir elegir) {
            generarElegir(elegir);
            return;
        }

        if (nodo instanceof AstZ.Rama rama) {
            generarRamaZ(rama);
            return;
        }

        throw new UnsupportedOperationException(
                "Sentencia no soportada en generación de cuartetas: "
                        + nodo.getClass().getSimpleName()
        );
    }

    private void generarSi(Ast.Si condicional) {
        String etiquetaFin = nuevaEtiqueta();
        String etiquetaSiguiente = nuevaEtiqueta();

        String condicion = expresion(condicional.condicion());
        emitir("IF_FALSE", condicion, "", etiquetaSiguiente);

        sentencia(condicional.cuerpo());
        emitir("GOTO", "", "", etiquetaFin);
        emitir("LABEL", "", "", etiquetaSiguiente);

        for (Ast.Aliter alternativa : condicional.alternativas()) {
            String etiquetaProxima = nuevaEtiqueta();

            if (alternativa.condicion() != null) {
                String valor = expresion(alternativa.condicion());
                emitir("IF_FALSE", valor, "", etiquetaProxima);
            }

            sentencia(alternativa.cuerpo());

            if (alternativa.condicion() != null) {
                emitir("GOTO", "", "", etiquetaFin);
                emitir("LABEL", "", "", etiquetaProxima);
            }
        }

        emitir("LABEL", "", "", etiquetaFin);
    }

    private void generarMientras(Ast.Mientras ciclo) {
        String inicio = nuevaEtiqueta();
        String salida = nuevaEtiqueta();

        emitir("LABEL", "", "", inicio);

        String condicion = expresion(ciclo.condicion());
        emitir("IF_FALSE", condicion, "", salida);

        etiquetasSalida.push(salida);
        etiquetasContinuar.push(inicio);

        sentencia(ciclo.cuerpo());

        etiquetasContinuar.pop();
        etiquetasSalida.pop();

        emitir("GOTO", "", "", inicio);
        emitir("LABEL", "", "", salida);
    }

    private void generarHacerMientras(Ast.HacerMientras ciclo) {
        String inicio = nuevaEtiqueta();
        String condicionLabel = nuevaEtiqueta();
        String salida = nuevaEtiqueta();

        emitir("LABEL", "", "", inicio);

        etiquetasSalida.push(salida);
        etiquetasContinuar.push(condicionLabel);

        sentencia(ciclo.cuerpo());

        etiquetasContinuar.pop();
        etiquetasSalida.pop();

        emitir("LABEL", "", "", condicionLabel);
        String condicion = expresion(ciclo.condicion());
        emitir("IF_TRUE", condicion, "", inicio);
        emitir("LABEL", "", "", salida);
    }

    private void generarPara(Ast.Para ciclo) {
        String inicio = nuevaEtiqueta();
        String actualizacion = nuevaEtiqueta();
        String salida = nuevaEtiqueta();

        sentencia(ciclo.inicio());

        emitir("LABEL", "", "", inicio);

        if (ciclo.condicion() != null) {
            String condicion = expresion(ciclo.condicion());
            emitir("IF_FALSE", condicion, "", salida);
        }

        etiquetasSalida.push(salida);
        etiquetasContinuar.push(actualizacion);

        sentencia(ciclo.cuerpo());

        etiquetasContinuar.pop();
        etiquetasSalida.pop();

        emitir("LABEL", "", "", actualizacion);

        if (ciclo.actualizacion() != null) {
            expresion(ciclo.actualizacion());
        }

        emitir("GOTO", "", "", inicio);
        emitir("LABEL", "", "", salida);
    }

    private void generarInterrupcion(Ast.Interrupcion interrupcion) {
        String palabra = interrupcion.palabra()
                .toLowerCase();

        if (palabra.contains("continuar") || palabra.contains("perge")) {
            if (etiquetasContinuar.isEmpty()) {
                throw new IllegalStateException(
                        "Se encontró una instrucción de continuación fuera de un ciclo."
                );
            }

            emitir("GOTO", "", "", etiquetasContinuar.peek());
            return;
        }

        if (etiquetasSalida.isEmpty()) {
            throw new IllegalStateException(
                    "Se encontró una interrupción fuera de un ciclo."
            );
        }

        emitir("GOTO", "", "", etiquetasSalida.peek());
    }

    private void generarElegir(AstY.Elegir elegir) {
        String selector = fijar(expresion(elegir.selector()));
        String etiquetaFin = nuevaEtiqueta();

        List<String> etiquetasCasos = new ArrayList<>();

        for (int i = 0; i < elegir.casos().size(); i++) {
            etiquetasCasos.add(nuevaEtiqueta());
        }

        String etiquetaSiempre = elegir.siempre() == null
                ? etiquetaFin
                : nuevaEtiqueta();

        for (int i = 0; i < elegir.casos().size(); i++) {
            AstY.Caso caso = elegir.casos().get(i);
            String valorCaso = expresion(caso.valor());
            String comparacion = nuevoTemporal();

            emitir("EQ", selector, valorCaso, comparacion);
            emitir("IF_TRUE", comparacion, "", etiquetasCasos.get(i));
        }

        emitir("GOTO", "", "", etiquetaSiempre);

        etiquetasSalida.push(etiquetaFin);

        for (int i = 0; i < elegir.casos().size(); i++) {
            emitir("LABEL", "", "", etiquetasCasos.get(i));
            sentencia(elegir.casos().get(i).cuerpo());
            emitir("GOTO", "", "", etiquetaFin);
        }

        if (elegir.siempre() != null) {
            emitir("LABEL", "", "", etiquetaSiempre);
            sentencia(elegir.siempre());
        }
        etiquetasSalida.pop();

        emitir("LABEL", "", "", etiquetaFin);
    }

    private void definir(AstY.Estructura estructura, String nombre) {
        estructuras.put(nombre, estructura);
        nombresTipos.put(estructura.nombre(), nombre);
        emitir("STRUCT", nombre, "", "");
        for (var campo : estructura.atributos())
            emitir("MEMBER", nombresTipos.getOrDefault(campo.tipo(), campo.tipo()) + "[]".repeat(campo.dimensiones().size()), nombre, campo.nombre());
    }

    private String tipoNominal(String tipo) {
        if (nombresTipos.containsKey(tipo)) return nombresTipos.get(tipo);
        return clases.tipo(contexto, tipo);
    }

    private void generarEstructura(String tipo, String destino, Ast.Inicializador lista) {
        if (!enConstruccion.add(tipo))
            throw new IllegalArgumentException("Estructura recursiva sin tamaño finito: " + tipo);
        var estructura = estructuras.get(tipo);
        var valores = lista == null ? List.<Ast.Expresion>of() : lista.elementos();
        int cantidad = estructura == null ? valores.size() : estructura.atributos().size();
        emitir("STRUCT_ALLOC", tipo, String.valueOf(cantidad), destino);
        for (int i = 0; i < cantidad; i++) {
            var campo = estructura == null ? null : estructura.atributos().get(i);
            var inicial = i < valores.size() ? valores.get(i) : null;
            String valor;
            if (campo != null && !campo.dimensiones().isEmpty()) {
                valor = nuevoTemporal();
                arreglo(valor, tipoNominal(campo.tipo()), campo.dimensiones(), inicial);
            } else if (campo != null && estructuras.containsKey(tipoNominal(campo.tipo()))
                    && (inicial == null || inicial instanceof Ast.Inicializador)) {
                valor = nuevoTemporal();
                generarEstructura(tipoNominal(campo.tipo()), valor, (Ast.Inicializador) inicial);
            } else if (inicial != null) valor = expresion(inicial);
            else continue;
            emitir("SET_FIELD", destino, campo == null ? String.valueOf(i) : campo.nombre(), valor);
        }
        enConstruccion.remove(tipo);
    }

    private void generarArreglo(String nombre, String tipo, List<Ast.Expresion> dimensiones,
                                Ast.Expresion inicializador) {
        tipo = tipoNominal(tipo);
        String completo = tipo + "[]".repeat(dimensiones.size());
        nombre = declarar(nombre, completo);
        emitir("DECLARE", completo, "", nombre);
        arreglo(nombre, tipo, dimensiones, inicializador);
    }

    private void arreglo(String nombre, String tipo, List<Ast.Expresion> dimensiones, Ast.Expresion inicial) {
        if (inicial != null && !(inicial instanceof Ast.Inicializador)) {
            String referencia = expresion(inicial);
            emitir("CHECK_NULL", referencia, "", "");
            for (int i = 0; i < dimensiones.size(); i++) {
                String longitud = nuevoTemporal();
                emitir("ARRAY_LENGTH", referencia, String.valueOf(i), longitud);
                emitir("CHECK_DIM", longitud, expresion(dimensiones.get(i)), "");
            }
            emitir("ASSIGN", referencia, "", nombre);
            return;
        }
        List<String> forma = dimensiones.stream().map(d -> fijar(expresion(d))).toList();
        String total = reservar(nombre, tipo, forma);
        if (inicial != null) llenar(nombre, tipo, forma, 0, "0", inicial);
        else if (estructuras.containsKey(tipo)) inicializarElementos(nombre, tipo, total);
    }

    private void inicializarElementos(String nombre, String tipo, String total) {
        String i = nuevoTemporal(), condicion = nuevoTemporal();
        String inicio = nuevaEtiqueta(), fin = nuevaEtiqueta();
        emitir("ASSIGN", "0", "", i);
        emitir("LABEL", "", "", inicio);
        emitir("LT", i, total, condicion);
        emitir("IF_FALSE", condicion, "", fin);
        String elemento = nuevoTemporal();
        generarEstructura(tipo, elemento, null);
        emitir("ARRAY_STORE", nombre, i, elemento);
        emitir("ADD", i, "1", i);
        emitir("GOTO", "", "", inicio);
        emitir("LABEL", "", "", fin);
    }

    private String reservar(String nombre, String tipo, List<String> forma) {
        tipos.put(nombre, tipo + "[]".repeat(forma.size()));
        String total = "1";
        for (String dimension : forma) {
            emitir("CHECK_SIZE", dimension, "", "");
            total = producto(total, dimension);
        }
        emitir("ARRAY_ALLOC", tipo, total, nombre);
        for (int i = 0; i < forma.size(); i++)
            emitir("ARRAY_DIM", nombre, String.valueOf(i), forma.get(i));
        return total;
    }

    private String producto(String a, String b) {
        if ("1".equals(a)) return b;
        if (a.matches("[0-9]+") && b.matches("[0-9]+"))
            return new java.math.BigInteger(a).multiply(new java.math.BigInteger(b)).toString();
        String resultado = nuevoTemporal();
        emitir("MUL", a, b, resultado);
        return resultado;
    }

    private String avanzar(String previo, String ancho, String indice) {
        if ("0".equals(previo)) return indice;
        String base = producto(previo, ancho);
        if ("0".equals(indice)) return base;
        if (base.matches("[0-9]+") && indice.matches("[0-9]+"))
            return new java.math.BigInteger(base).add(new java.math.BigInteger(indice)).toString();
        String resultado = nuevoTemporal();
        emitir("ADD", base, indice, resultado);
        return resultado;
    }

    private List<? extends Ast.Nodo> elementos(Ast.Nodo nodo) {
        if (nodo instanceof Ast.Inicializador lista) return lista.elementos();
        if (nodo instanceof AstZ.Rama r && r.etiqueta().equals("Valores")) return r.hijos();
        throw new IllegalArgumentException("Inicializador de arreglo incompatible");
    }

    private void llenar(String destino, String tipo, List<String> forma, int eje, String posicion, Ast.Nodo nodo) {
        if (eje == forma.size()) {
            String valor;
            if (nodo instanceof Ast.Inicializador lista && estructuras.containsKey(tipo)) {
                valor = nuevoTemporal();
                generarEstructura(tipo, valor, lista);
            } else valor = expresionNodo(nodo);
            emitir("ARRAY_STORE", destino, posicion, valor);
            return;
        }
        var hijos = elementos(nodo);
        String ancho = forma.get(eje);
        if (!hijos.isEmpty()) emitir("BOUNDS_CHECK", destino, String.valueOf(hijos.size() - 1), ancho);
        for (int i = 0; i < hijos.size(); i++)
            llenar(destino, tipo, forma, eje + 1, avanzar(posicion, ancho, String.valueOf(i)), hijos.get(i));
    }

    private String inicializadorZ(String tipo, Ast.Nodo nodo) {
        if (!(nodo instanceof AstZ.Rama r && r.etiqueta().equals("Valores"))) return expresionNodo(nodo);
        String base = tipo.replace("[]", "");
        int rango = Math.max(1, (tipo.length() - base.length()) / 2);
        var forma = new ArrayList<String>();
        List<Ast.Nodo> nivel = List.of(nodo);
        for (int i = 0; i < rango; i++) {
            int ancho = 0;
            var siguiente = new ArrayList<Ast.Nodo>();
            for (var fila : nivel) {
                var hijos = elementos(fila);
                ancho = Math.max(ancho, hijos.size());
                siguiente.addAll(hijos);
            }
            forma.add(String.valueOf(ancho));
            nivel = siguiente;
        }
        String destino = nuevoTemporal();
        reservar(destino, base, forma);
        llenar(destino, base, forma, 0, "0", nodo);
        return destino;
    }

    private void generarForZ(AstZ.Rama rama) {
        AstZ.Rama inicio = parte(rama, "inicio");
        AstZ.Rama condicionParte = parte(rama, "condicion");
        AstZ.Rama actualizacion = parte(rama, "actualizacion");
        Ast.Nodo cuerpo = rama.hijos().isEmpty()
                ? null
                : rama.hijos().getLast();

        if (inicio != null) {
            procesarContenidos(inicio);
        }

        String etiquetaInicio = nuevaEtiqueta();
        String etiquetaActualizacion = nuevaEtiqueta();
        String etiquetaFin = nuevaEtiqueta();

        emitir("LABEL", "", "", etiquetaInicio);

        Ast.Nodo condicion = primerHijo(condicionParte);
        if (condicion != null) {
            emitir("IF_FALSE", expresionNodo(condicion), "", etiquetaFin);
        }

        etiquetasSalida.push(etiquetaFin);
        etiquetasContinuar.push(etiquetaActualizacion);
        sentencia(cuerpo);
        etiquetasContinuar.pop();
        etiquetasSalida.pop();

        emitir("LABEL", "", "", etiquetaActualizacion);
        if (actualizacion != null) {
            procesarContenidos(actualizacion);
        }

        emitir("GOTO", "", "", etiquetaInicio);
        emitir("LABEL", "", "", etiquetaFin);
    }

    private void generarSwitchZ(AstZ.Rama rama) {
        if (rama.hijos().isEmpty()) {
            return;
        }

        String selector = fijar(expresionNodo(rama.hijos().getFirst()));
        String etiquetaFin = nuevaEtiqueta();
        String etiquetaDefault = etiquetaFin;
        List<AstZ.Rama> casos = new ArrayList<>();
        List<String> etiquetasCaso = new ArrayList<>();

        for (int i = 1; i < rama.hijos().size(); i++) {
            Ast.Nodo hijo = rama.hijos().get(i);
            if (!(hijo instanceof AstZ.Rama bloque)) {
                continue;
            }

            if (bloque.etiqueta().equalsIgnoreCase("case")) {
                casos.add(bloque);
                etiquetasCaso.add(nuevaEtiqueta());
            } else if (bloque.etiqueta().equalsIgnoreCase("default")) {
                etiquetaDefault = nuevaEtiqueta();
            }
        }

        for (int i = 0; i < casos.size(); i++) {
            AstZ.Rama caso = casos.get(i);
            if (caso.hijos().isEmpty()) {
                continue;
            }

            String comparacion = nuevoTemporal();
            emitir("EQ", selector,
                    expresionNodo(caso.hijos().getFirst()), comparacion);
            emitir("IF_TRUE", comparacion, "", etiquetasCaso.get(i));
        }

        emitir("GOTO", "", "", etiquetaDefault);

        etiquetasSalida.push(etiquetaFin);
        int indiceCaso = 0;
        for (int i = 1; i < rama.hijos().size(); i++) {
            Ast.Nodo hijo = rama.hijos().get(i);
            if (!(hijo instanceof AstZ.Rama bloque)) {
                continue;
            }

            if (bloque.etiqueta().equalsIgnoreCase("case")) {
                emitir("LABEL", "", "", etiquetasCaso.get(indiceCaso++));
                for (int j = 1; j < bloque.hijos().size(); j++) {
                    sentencia(bloque.hijos().get(j));
                }
            } else if (bloque.etiqueta().equalsIgnoreCase("default")) {
                emitir("LABEL", "", "", etiquetaDefault);
                for (Ast.Nodo sentencia : bloque.hijos()) {
                    sentencia(sentencia);
                }
            }
        }
        etiquetasSalida.pop();

        emitir("LABEL", "", "", etiquetaFin);
    }

    private AstZ.Rama parte(AstZ.Rama rama, String nombre) {
        for (Ast.Nodo hijo : rama.hijos()) {
            if (hijo instanceof AstZ.Rama bloque
                    && bloque.etiqueta().equalsIgnoreCase(nombre)) {
                return bloque;
            }
        }
        return null;
    }

    private Ast.Nodo primerHijo(AstZ.Rama rama) {
        return rama == null || rama.hijos().isEmpty()
                ? null
                : rama.hijos().getFirst();
    }

    private void procesarContenidos(AstZ.Rama rama) {
        for (Ast.Nodo hijo : rama.hijos()) {
            if (hijo instanceof AstZ.Rama envoltura
                    && (envoltura.etiqueta().equalsIgnoreCase("Expresiones")
                    || envoltura.etiqueta().equalsIgnoreCase("Valores"))) {
                procesarContenidos(envoltura);
            } else if (hijo instanceof Ast.Expresion valor) {
                expresion(valor);
            } else {
                sentencia(hijo);
            }
        }
    }

    private void generarRamaZ(AstZ.Rama rama) {
        String etiqueta = rama.etiqueta().toLowerCase();

        if (etiqueta.equals("return")) {
            String valor = rama.hijos().isEmpty()
                    ? (constructor ? "this" : "")
                    : expresionNodo(rama.hijos().getFirst());

            emitir("RETURN", valor, "", "");
            return;
        }

        if (etiqueta.equals("if")) {
            if (rama.hijos().size() < 2) {
                throw new IllegalStateException(
                        "La rama if de Z no contiene condición y cuerpo."
                );
            }

            String salida = nuevaEtiqueta();
            String condicion = expresionNodo(rama.hijos().getFirst());

            emitir("IF_FALSE", condicion, "", salida);
            sentencia(rama.hijos().get(1));

            if (rama.hijos().size() > 2) {
                String fin = nuevaEtiqueta();
                emitir("GOTO", "", "", fin);
                emitir("LABEL", "", "", salida);
                sentencia(rama.hijos().get(2));
                emitir("LABEL", "", "", fin);
            } else {
                emitir("LABEL", "", "", salida);
            }
            return;
        }

        if (etiqueta.equals("while")) {
            if (rama.hijos().size() < 2) {
                throw new IllegalStateException(
                        "La rama while de Z no contiene condición y cuerpo."
                );
            }

            String inicio = nuevaEtiqueta();
            String salida = nuevaEtiqueta();

            emitir("LABEL", "", "", inicio);
            String condicion = expresionNodo(rama.hijos().getFirst());
            emitir("IF_FALSE", condicion, "", salida);

            etiquetasSalida.push(salida);
            etiquetasContinuar.push(inicio);
            sentencia(rama.hijos().get(1));
            etiquetasContinuar.pop();
            etiquetasSalida.pop();

            emitir("GOTO", "", "", inicio);
            emitir("LABEL", "", "", salida);
            return;
        }

        if (etiqueta.equals("for")) {
            ambito(() -> generarForZ(rama));
            return;
        }

        if (etiqueta.equals("switch")) {
            ambito(() -> generarSwitchZ(rama));
            return;
        }

        if (etiqueta.equals("do while")) {
            if (rama.hijos().size() < 2) {
                throw new IllegalStateException(
                        "La rama do while de Z no contiene cuerpo y condición."
                );
            }

            String inicio = nuevaEtiqueta();
            String condicionLabel = nuevaEtiqueta();
            String salida = nuevaEtiqueta();

            emitir("LABEL", "", "", inicio);

            etiquetasSalida.push(salida);
            etiquetasContinuar.push(condicionLabel);
            sentencia(rama.hijos().getFirst());
            etiquetasContinuar.pop();
            etiquetasSalida.pop();

            emitir("LABEL", "", "", condicionLabel);
            String condicion = expresionNodo(rama.hijos().get(1));
            emitir("IF_TRUE", condicion, "", inicio);
            emitir("LABEL", "", "", salida);
            return;
        }

        if (etiqueta.equals("break")) {
            if (etiquetasSalida.isEmpty()) {
                throw new IllegalStateException(
                        "break fuera de un ciclo o selección."
                );
            }

            emitir("GOTO", "", "", etiquetasSalida.peek());
            return;
        }

        if (etiqueta.equals("continue")) {
            if (etiquetasContinuar.isEmpty()) {
                throw new IllegalStateException(
                        "continue fuera de un ciclo."
                );
            }

            emitir("GOTO", "", "", etiquetasContinuar.peek());
            return;
        }

        if (etiqueta.startsWith("declaracion ")) {
            String nombre = rama.etiqueta()
                    .substring("Declaracion ".length())
                    .trim();

            String tipo = rama.hijos().isEmpty()
                    ? ""
                    : rama.hijos().getFirst() instanceof AstZ.Rama tipoRama
                    ? tipoRama.etiqueta()
                    : "";

            tipo = clases.tipo(contexto, tipo);
            String valor = rama.hijos().size() > 1 ? inicializadorZ(tipo, rama.hijos().get(1)) : null;
            nombre = declarar(nombre, tipo);
            emitir("DECLARE", tipo, "", nombre);
            if (valor != null) emitir("ASSIGN", valor, "", nombre);
            return;
        }

        if (etiqueta.equals("expresiones")) {
            for (Ast.Nodo hijo : rama.hijos()) {
                expresionNodo(hijo);
            }
            return;
        }

        if (etiqueta.equals("valores")) {
            inicializadorZ("[]", rama);
            return;
        }

        if (etiqueta.equals("vacia")) {
            return;
        }

        for (Ast.Nodo hijo : rama.hijos()) {
            sentencia(hijo);
        }
    }

    private String expresionNodo(Ast.Nodo nodo) {
        if (nodo instanceof Ast.Expresion expresion) {
            return expresion(expresion);
        }

        if (nodo instanceof AstZ.Rama rama
                && rama.etiqueta().equalsIgnoreCase("Valores")) {
            return inicializadorZ("[]", rama);
        }

        if (nodo instanceof AstZ.Rama rama
                && rama.hijos().size() == 1) {
            return expresionNodo(rama.hijos().getFirst());
        }

        throw new UnsupportedOperationException(
                "Nodo no reconocido como expresión: "
                        + nodo.getClass().getSimpleName()
        );
    }

    private String expresion(Ast.Expresion expresion) {
        if (expresion instanceof Ast.Entero entero) {
            return entero.valor().toString();
        }

        if (expresion instanceof Ast.Decimal decimal) {
            return decimal.valor().toPlainString();
        }

        if (expresion instanceof Ast.Texto texto) {
            return texto.lexema();
        }

        if (expresion instanceof Ast.Caracter caracter) {
            return caracter.lexema();
        }

        if (expresion instanceof Ast.Booleano booleano) {
            return booleano.valor() ? "true" : "false";
        }

        if (expresion instanceof Ast.Nulo) {
            return "null";
        }

        if (expresion instanceof Ast.Identificador identificador) {
            if (contexto != null && identificador.nombre().equals("super")) {
                String referencia = nuevoTemporal();
                tipos.put(referencia, ClasesZ.clave(clases.padre(contexto)));
                emitir("ASSIGN", "this", "", referencia);
                return referencia;
            }
            return leer(destino(identificador));
        }

        if (expresion instanceof Ast.OperacionBinaria binaria) {
            String izquierda = fijar(expresion(binaria.izquierda()));
            if (binaria.operador().equals("&&") || binaria.operador().equals("||")) {
                String fin = nuevaEtiqueta();
                String resultado = nuevoTemporal();
                emitir("ASSIGN", izquierda, "", resultado);
                emitir(binaria.operador().equals("&&") ? "IF_FALSE" : "IF_TRUE", resultado, "", fin);
                emitir("ASSIGN", expresion(binaria.derecha()), "", resultado);
                emitir("LABEL", "", "", fin);
                tipos.put(resultado, "boolean");
                return resultado;
            }
            String derecha = expresion(binaria.derecha());
            String temporal = nuevoTemporal();

            String op = operador(binaria.operador());
            String a = tipo(izquierda), b = tipo(derecha);
            tipos.put(temporal, switch (op) {
                case "EQ", "NE", "LT", "LE", "GT", "GE" -> "boolean";
                default -> a.equals("String") || b.equals("String") ? "String"
                        : a.equals("double") || b.equals("double") ? "double" : "int";
            });
            if (op.equals("ADD") && tipo(temporal).equals("String")) op = "CONCAT";
            emitir(op, izquierda, derecha, temporal);
            return temporal;
        }

        if (expresion instanceof Ast.OperacionUnaria unaria) {
            String operando = expresion(unaria.operando());
            String temporal = nuevoTemporal();
            String operador = switch (unaria.operador()) {
                case "!" -> "NOT";
                case "-" -> "NEG";
                case "+" -> "POS";
                default -> throw new UnsupportedOperationException(
                        "Operador unario no soportado: "
                                + unaria.operador()
                );
            };

            tipos.put(temporal, operador.equals("NOT") ? "boolean" : tipo(operando));
            emitir(operador, operando, "", temporal);
            return temporal;
        }

        if (expresion instanceof Ast.Cambio cambio) {
            var lugar = destino(cambio.operando());
            String anterior = fijar(leer(lugar));
            String temporal = nuevoTemporal();
            tipos.put(temporal, tipo(anterior));
            emitir(cambio.operador().equals("++") ? "ADD" : "SUB", anterior, "1", temporal);
            guardar(lugar, temporal);
            return cambio.prefijo() ? temporal : anterior;
        }

        if (expresion instanceof Ast.Asignacion a) {
            return asignar(variable(a.nombre()), a.valor());
        }

        if (expresion instanceof Ast.Escritura e) {
            return asignar(destino(e.destino()), e.valor());
        }

        if (expresion instanceof Ast.Campo || expresion instanceof Ast.Indice)
            return leer(destino(expresion));

        if (expresion instanceof Ast.Llamada llamada) return llamar(llamada);

        if (expresion instanceof Ast.Nuevo nuevo) {
            var clase = clases.resolver(contexto, nuevo.clase());
            if (clase == null) throw new IllegalArgumentException("Clase desconocida: " + nuevo.clase());
            var argumentos = argumentos(nuevo.argumentos());
            var init = clases.buscar(clase, "<init>", argumentos.stream().map(this::tipo).toList());
            String objeto = nuevoTemporal();
            String nombre = ClasesZ.clave(clase);
            tipos.put(objeto, nombre);
            emitir("NEW", nombre, "HEAP", objeto);
            emitir("PARAM", objeto, "REF", "");
            pasar(argumentos);
            emitir("CALL", nombre + "." + init.firma(), String.valueOf(argumentos.size() + 1), "");
            return objeto;
        }

        if (expresion instanceof Ast.Inicializador inicializador) {
            String destino = nuevoTemporal();
            var forma = List.of(String.valueOf(inicializador.elementos().size()));
            reservar(destino, "", forma);
            llenar(destino, "", forma, 0, "0", inicializador);
            return destino;
        }

        if (expresion instanceof AstY.Leer) {
            String temporal = nuevoTemporal();

            tipos.put(temporal, "String");
            emitir("READ", "", "", temporal);
            return temporal;
        }

        if (expresion instanceof AstZ.Ternaria ternaria) {
            String resultado = nuevoTemporal();
            String etiquetaFalso = nuevaEtiqueta();
            String etiquetaFin = nuevaEtiqueta();

            String condicion = expresion(ternaria.condicion());
            emitir("IF_FALSE", condicion, "", etiquetaFalso);

            String verdadero = expresion(ternaria.siVerdadero());
            emitir("ASSIGN", verdadero, "", resultado);
            emitir("GOTO", "", "", etiquetaFin);

            emitir("LABEL", "", "", etiquetaFalso);
            String falso = expresion(ternaria.siFalso());
            emitir("ASSIGN", falso, "", resultado);
            tipos.put(resultado, tipo(verdadero).equals("null") ? tipo(falso) : tipo(verdadero));

            emitir("LABEL", "", "", etiquetaFin);
            return resultado;
        }

        if (expresion instanceof AstZ.AsignacionCompuesta asignacion) {
            var lugar = destino(asignacion.destino());
            String valorActual = fijar(leer(lugar));
            String valor = expresion(asignacion.valor());
            String temporal = nuevoTemporal();

            String operador = asignacion.operador();
            if (operador.endsWith("=")) {
                operador = operador.substring(0, operador.length() - 1);
            }

            String op = operador.equals("+") && tipo(valorActual).equals("String") ? "CONCAT" : operador(operador);
            emitir(op, valorActual, valor, temporal);
            tipos.put(temporal, tipo(valorActual));
            guardar(lugar, temporal);
            return temporal;
        }

        if (expresion instanceof AstZ.NuevoArreglo arreglo) {
            String temporal = nuevoTemporal();
            arreglo(temporal, clases.tipo(contexto, arreglo.tipo()), arreglo.dimensiones(), null);
            return temporal;
        }

        throw new UnsupportedOperationException(
                "Expresión no soportada para generar cuartetas: "
                        + expresion.getClass().getSimpleName()
        );
    }

    private String operador(String operador) {
        return switch (operador) {
            case "+" -> "ADD";
            case "-" -> "SUB";
            case "*" -> "MUL";
            case "/" -> "DIV";
            case "%" -> "MOD";
            case "==" -> "EQ";
            case "!=" -> "NE";
            case "<" -> "LT";
            case "<=" -> "LE";
            case ">" -> "GT";
            case ">=" -> "GE";
            default -> throw new UnsupportedOperationException(
                    "Operador no soportado: " + operador
            );
        };
    }

    private String nuevoTemporal() {
        return "%t" + temporales++;
    }

    private String nuevaEtiqueta() {
        return "L" + etiquetas++;
    }

    private String tipo(String valor) {
        if (valor.startsWith("\"")) return "String";
        if (valor.startsWith("'")) return "char";
        if (valor.equals("true") || valor.equals("false")) return "boolean";
        if (valor.equals("null")) return "null";
        String tipo = tipos.getOrDefault(valor, valor.contains(".") ? "double" : "int");
        return switch (tipo) {
            case "ENTERO", "numerus", "entero" -> "int";
            case "DECIMAL", "decimalis", "flotante" -> "double";
            case "CADENA", "textum", "cadena" -> "String";
            case "CARACTER", "littera", "caracter" -> "char";
            case "BOOLEANO", "bool" -> "boolean";
            default -> tipo;
        };
    }

    private String fijar(String valor) {
        if (!tipos.containsKey(valor) || valor.startsWith("%") || valor.equals("this")) return valor;
        String copia = nuevoTemporal();
        tipos.put(copia, tipo(valor));
        emitir("ASSIGN", valor, "", copia);
        return copia;
    }

    private List<String> argumentos(List<Ast.Expresion> expresiones) {
        return expresiones.stream().map(e -> fijar(expresion(e))).toList();
    }

    private void pasar(List<String> argumentos) {
        for (String valor : argumentos) {
            String tipo = tipo(valor);
            boolean referencia = !Set.of("int", "double", "boolean", "char", "String").contains(tipo);
            emitir("PARAM", valor, referencia ? "REF" : "VALOR", "");
        }
    }

    private String llamar(Ast.Llamada llamada) {
        String receptor = null;
        boolean superClase = false;
        String nombre;
        if (llamada.destino() instanceof Ast.Campo campo) {
            superClase = contexto != null && campo.base() instanceof Ast.Identificador id && id.nombre().equals("super");
            receptor = fijar(expresion(campo.base()));
            nombre = campo.nombre();
        } else if (llamada.destino() instanceof Ast.Identificador id) {
            nombre = id.nombre();
            if (contexto != null) {
                if (nombre.equals("readln")) {
                    String resultado = nuevoTemporal();
                    tipos.put(resultado, "String");
                    emitir("READ", "", "", resultado);
                    return resultado;
                }
                if (nombre.equals("print") || nombre.equals("println")) {
                    emitir(nombre.equals("print") ? "PRINT" : "PRINTLN",
                            expresion(llamada.argumentos().getFirst()), "", "");
                    return "";
                }
                receptor = "this";
            }
        } else throw new IllegalArgumentException("Destino de llamada inválido");

        var valores = argumentos(llamada.argumentos());
        int cantidad = valores.size();
        String operador = "CALL";
        String retorno;
        if (receptor != null) {
            var clase = clases.resolver(contexto, tipo(receptor));
            if (clase == null) throw new IllegalArgumentException("Receptor desconocido: " + tipo(receptor));
            var metodo = clases.buscar(clase, nombre, valores.stream().map(this::tipo).toList());
            nombre = metodo.firma();
            retorno = metodo.retorno();
            if (superClase || metodo.privado()) nombre = metodo.propietario() + "." + nombre;
            else operador = "CALL_METHOD";
            emitir("CHECK_NULL", receptor, "", "");
            emitir("PARAM", receptor, "REF", "");
            cantidad++;
        } else {
            var rutina = funciones.get(nombre);
            if (rutina == null) throw new IllegalArgumentException("Función Y desconocida: " + nombre);
            retorno = rutina.tipoRetorno();
            nombre = "Y." + nombre;
        }
        pasar(valores);
        String resultado = "";
        if (retorno != null && !retorno.equals("void")) {
            resultado = nuevoTemporal();
            tipos.put(resultado, retorno);
        }
        emitir(operador, nombre, String.valueOf(cantidad), resultado);
        return resultado;
    }

    private record Lugar(String base, String clave, String tipo, boolean indice) {}

    private Lugar variable(String nombre) {
        if (contexto != null && !locales.containsKey(nombre) && !nombre.equals("this")) {
            var campo = clases.campo(contexto, nombre);
            if (campo != null) return new Lugar("this", campo.nombre(), campo.tipo(), false);
        }
        String real = locales.getOrDefault(nombre, nombre);
        return new Lugar(real, null, tipo(real), false);
    }

    private Lugar destino(Ast.Expresion destino) {
        if (destino instanceof Ast.Identificador id) return variable(id.nombre());
        if (destino instanceof Ast.Campo campo) {
            String base = fijar(expresion(campo.base()));
            emitir("CHECK_NULL", base, "", "");
            var estructura = estructuras.get(tipo(base));
            if (estructura != null) {
                for (var a : estructura.atributos()) {
                    if (a.nombre().equals(campo.nombre()))
                        return new Lugar(base, a.nombre(), tipoNominal(a.tipo()) + "[]".repeat(a.dimensiones().size()), false);
                }
            }
            var atributo = clases.campo(clases.resolver(contexto, tipo(base)), campo.nombre());
            return atributo == null ? new Lugar(base, campo.nombre(), "?", false)
                    : new Lugar(base, atributo.nombre(), atributo.tipo(), false);
        }
        if (destino instanceof Ast.Indice) {
            Deque<Ast.Expresion> indices = new ArrayDeque<>();
            while (destino instanceof Ast.Indice indice) {
                indices.push(indice.indice());
                destino = indice.base();
            }
            String base = fijar(expresion(destino));
            emitir("CHECK_NULL", base, "", "");
            String posicion = "0";
            int eje = 0;
            for (var indice : indices) {
                String valor = fijar(expresion(indice));
                String ancho = nuevoTemporal();
                emitir("ARRAY_LENGTH", base, String.valueOf(eje++), ancho);
                emitir("BOUNDS_CHECK", base, valor, ancho);
                posicion = avanzar(posicion, ancho, valor);
            }
            String elemento = tipo(base);
            for (int i = 0; i < eje && elemento.endsWith("[]"); i++)
                elemento = elemento.substring(0, elemento.length() - 2);
            if (elemento.endsWith("[]")) {
                String vista = nuevoTemporal();
                tipos.put(vista, elemento);
                emitir("ARRAY_VIEW", base, posicion, vista);
                emitir("VIEW_RANK", vista, String.valueOf(eje), "");
                return new Lugar(vista, null, elemento, false);
            }
            return new Lugar(base, posicion, elemento, true);
        }
        throw new IllegalArgumentException("Destino no asignable: " + destino);
    }

    private String leer(Lugar lugar) {
        if (lugar.clave() == null) return lugar.base();
        String temporal = nuevoTemporal();
        tipos.put(temporal, lugar.tipo());
        emitir(lugar.indice() ? "GET_INDEX" : "GET_FIELD", lugar.base(), lugar.clave(), temporal);
        return temporal;
    }

    private String asignar(Lugar lugar, Ast.Expresion expresion) {
        if (expresion instanceof Ast.Inicializador lista) {
            String tipo = lugar.tipo();
            if (tipo.endsWith("[]")) {
                String base = leer(lugar);
                var forma = new ArrayList<String>();
                while (tipo.endsWith("[]")) {
                    String ancho = nuevoTemporal();
                    emitir("ARRAY_LENGTH", base, String.valueOf(forma.size()), ancho);
                    forma.add(ancho);
                    tipo = tipo.substring(0, tipo.length() - 2);
                }
                llenar(base, tipo, forma, 0, "0", lista);
                return base;
            }
            if (estructuras.containsKey(tipo)) {
                String objeto = nuevoTemporal();
                tipos.put(objeto, tipo);
                generarEstructura(tipo, objeto, lista);
                guardar(lugar, objeto);
                return objeto;
            }
        }
        String valor = expresion(expresion);
        guardar(lugar, valor);
        return valor;
    }

    private void guardar(Lugar lugar, String valor) {
        if (lugar.clave() == null && lugar.base().startsWith("%"))
            emitir("ARRAY_COPY", valor, "", lugar.base());
        else if (lugar.clave() == null) emitir("ASSIGN", valor, "", lugar.base());
        else emitir(lugar.indice() ? "ARRAY_STORE" : "SET_FIELD", lugar.base(), lugar.clave(), valor);
    }

    private void emitir(
            String operador,
            String argumento1,
            String argumento2,
            String resultado
    ) {
        cuartetas.add(
                new Cuarteta(
                        operador,
                        argumento1,
                        argumento2,
                        resultado
                )
        );
    }
}
