package semantico;

import ast.Ast;
import ast.y.AstY;
import semantico.errores.ErrorSemantico;
import semantico.simbolos.CategoriaSimbolo;
import semantico.simbolos.TablaSimbolos;
import semantico.tipos.TablaTipos;
import semantico.tipos.TipoDato;

import java.util.ArrayList;
import java.util.List;

import java.util.LinkedHashMap;
import java.util.Map;

import semantico.tipos.DimensionesY;

public final class AnalizadorRetornosY {

    private final TablaTipos tipos;
    private final TablaSimbolos simbolos = new TablaSimbolos();
    private final List<ErrorSemantico> errores = new ArrayList<>();
    private final Map<String, AstY.Funcion> funciones = new LinkedHashMap<>();
    private int profundidadCiclo;
    private int profundidadSeleccion;

    public AnalizadorRetornosY(TablaTipos tipos) {
        this.tipos = tipos;
    }

    public void analizarPrograma(AstY.ProgramaY programa) {
        for (var funcion : programa.funciones()) {
            if (funciones.putIfAbsent(funcion.nombre(), funcion) != null) {
                error("Función duplicada: " + funcion.nombre(), funcion.posicion());
                continue;
            }

            String retorno = funcion.tipoRetorno();
            String declarado = retorno == null ? "void" : retorno;

            simbolos.declarar(
                    funcion.nombre(),
                    retorno == null ? TipoDato.VACIO : TipoDato.desdeY(retorno),
                    CategoriaSimbolo.FUNCION,
                    funcion.posicion().linea(),
                    funcion.posicion().columna(),
                    declarado
            );
        }

        for (var funcion : funciones.values()) {
            analizarFuncion(funcion);
        }
    }

    private void analizarFuncion(AstY.Funcion funcion) {
        simbolos.entrarAmbito("Y/" + funcion.nombre());

        try {
            for (var parametro : funcion.parametros()) {
                registrarParametro(parametro);
            }

            String retorno = funcion.tipoRetorno();

            if (retorno != null && !tipos.existeTipoY(retorno)) {
                error("Tipo de retorno desconocido: " + retorno, funcion.posicion());
            }

            recorrer(funcion.cuerpo(), retorno);
            if (retorno != null && !retorna(funcion.cuerpo())) {
                error("Falta un retorno en algun camino de " + funcion.nombre(), funcion.posicion());
            }
        } finally {
            simbolos.salirAmbito();
        }
    }

    private boolean retorna(Ast.Bloque bloque) {
        for (var s : bloque.sentencias()) {
            if (s instanceof AstY.Retornar) return true;
            if (s instanceof Ast.Interrupcion) return false;
            if (s instanceof Ast.Si condicional && retorna(condicional.cuerpo())
                    && condicional.alternativas().stream().anyMatch(a -> a.condicion() == null)
                    && condicional.alternativas().stream().allMatch(a -> retorna(a.cuerpo()))) return true;
            if (s instanceof AstY.Elegir elegir && elegir.siempre() != null
                    && retorna(elegir.siempre())
                    && elegir.casos().stream().allMatch(c -> retorna(c.cuerpo()))) return true;
        }
        return false;
    }

    private void recorrer(Ast.Bloque bloque, String retorno) {
        for (var sentencia : bloque.sentencias()) {
            analizarSentencia(sentencia, retorno);
        }
    }

    private void enBloque(String nombre, Ast.Bloque bloque, String retorno) {
        String ambito = simbolos.obtenerAmbitoActual() + "/" + nombre
                + "@" + bloque.posicion().linea() + ":" + bloque.posicion().columna();

        simbolos.entrarAmbito(ambito);

        try {
            recorrer(bloque, retorno);
        } finally {
            simbolos.salirAmbito();
        }
    }

    private void analizarSentencia(Ast.Sentencia sentencia, String retorno) {
        switch (sentencia) {
            case Ast.DeclaracionVariable d ->
                    declararLocal(d.nombre(), nombreY(d.tipo()), d.inicializador(), d.posicion());

            case Ast.VariableNominal d -> {
                String tipo = tipos.resolverNombreTipo(
                        d.tipo(), simbolos.obtenerAmbitoActual()
                );
                declararLocal(d.nombre(), tipo, d.inicializador(), d.posicion());
            }

            case AstY.Arreglo a -> {
                for (var dimension : a.dimensiones()) {
                    exigir("entero", tipoDe(dimension), dimension.posicion(), "Dimensión");
                }

                var longitudes = DimensionesY.analizar(a.dimensiones(), false, errores);

                if (a.inicializador() != null) {
                    DimensionesY.revisarLista(a.inicializador(), longitudes, 0, errores);
                }

                String base = tipos.resolverNombreTipo(
                        a.tipo(), simbolos.obtenerAmbitoActual()
                );
                String tipo = base + "[]".repeat(a.dimensiones().size());

                declararLocal(a.nombre(), tipo, a.inicializador(), a.posicion());
            }

            case Ast.Asignacion a -> {
                String destino = tipoIdentificador(new Ast.Identificador(a.nombre(), a.posicion()));
                revisarValor(destino, a.valor(), "Asignación");
            }

            case Ast.Escritura e ->
                    revisarValor(tipoDe(e.destino()), e.valor(), "Asignación");

            case Ast.Impresion i -> {
                for (var valor : i.valores()) {
                    tipoDe(valor);
                }
            }

            case AstY.Leer lectura -> {}
            case AstY.Retornar r -> revisarRetorno(r, retorno);
            case Ast.Cambio c -> tipoCambio(c);
            case Ast.Llamada llamada -> tipoLlamada(llamada, false);

            case Ast.Si s -> {
                condicion(s.condicion());
                enBloque("si", s.cuerpo(), retorno);

                for (var alternativa : s.alternativas()) {
                    if (alternativa.condicion() != null) {
                        condicion(alternativa.condicion());
                    }
                    enBloque("alternativa", alternativa.cuerpo(), retorno);
                }
            }

            case Ast.Mientras m -> {
                condicion(m.condicion());
                cuerpoCiclo("mientras", m.cuerpo(), retorno);
            }

            case Ast.HacerMientras h -> {
                cuerpoCiclo("hacer", h.cuerpo(), retorno);
                condicion(h.condicion());
            }

            case Ast.Para p -> analizarPara(p, retorno);
            case AstY.Elegir e -> analizarElegir(e, retorno);

            case Ast.Interrupcion i -> {
                boolean permitida = switch (i.palabra()) {
                    case "continuar" -> profundidadCiclo > 0;
                    case "romper" -> profundidadCiclo > 0 || profundidadSeleccion > 0;
                    default -> false;
                };

                if (!permitida) {
                    error("Instrucción fuera de contexto: " + i.palabra(), i.posicion());
                }
            }

            case AstY.Estructura e ->
                    tipos.registrarLocal(e, simbolos.obtenerAmbitoActual(), errores);

            default -> throw new UnsupportedOperationException(
                    "Sentencia de Y pendiente: " + sentencia.getClass().getSimpleName()
            );
        }
    }

    private void cuerpoCiclo(String nombre, Ast.Bloque cuerpo, String retorno) {
        profundidadCiclo++;

        try {
            enBloque(nombre, cuerpo, retorno);
        } finally {
            profundidadCiclo--;
        }
    }

    private void analizarPara(Ast.Para p, String retorno) {
        String ambito = simbolos.obtenerAmbitoActual() + "/para@"
                + p.posicion().linea() + ":" + p.posicion().columna();

        simbolos.entrarAmbito(ambito);

        try {
            if (p.inicio() instanceof Ast.Sentencia inicio) {
                analizarSentencia(inicio, retorno);
            } else if (p.inicio() instanceof Ast.Expresion inicio) {
                tipoDe(inicio);
            }

            if (p.condicion() != null) {
                condicion(p.condicion());
            }

            cuerpoCiclo("cuerpo", p.cuerpo(), retorno);

            if (p.actualizacion() instanceof Ast.Sentencia actualizacion) {
                analizarSentencia(actualizacion, retorno);
            } else if (p.actualizacion() != null) {
                tipoDe(p.actualizacion());
            }
        } finally {
            simbolos.salirAmbito();
        }
    }

    private void analizarElegir(AstY.Elegir e, String retorno) {
        String selector = tipoDe(e.selector());
        profundidadSeleccion++;

        try {
            for (var caso : e.casos()) {
                String valor = tipoDe(caso.valor());

                if (selector != null && valor != null
                        && !compatible(selector, valor) && !compatible(valor, selector)) {
                    error("Caso de tipo " + valor + " incompatible con " + selector,
                            caso.posicion());
                }

                enBloque("caso", caso.cuerpo(), retorno);
            }

            if (e.siempre() != null) {
                enBloque("siempre", e.siempre(), retorno);
            }
        } finally {
            profundidadSeleccion--;
        }
    }

    private String nombreY(TipoDato tipo) {
        return switch (tipo) {
            case ENTERO -> "entero";
            case DECIMAL -> "flotante";
            case CADENA -> "cadena";
            case CARACTER -> "caracter";
            case BOOLEANO -> "bool";
            case VACIO -> "void";
            default -> throw new IllegalArgumentException("Tipo sin nombre en Y: " + tipo);
        };
    }

    private String baseDe(String tipo) {
        int indice = tipo.indexOf('[');
        return indice < 0 ? tipo : tipo.substring(0, indice);
    }

    private boolean compatible(String esperado, String obtenido) {
        if (esperado.equals(obtenido)) {
            return true;
        }

        TipoDato destino = TipoDato.desdeY(esperado);
        TipoDato origen = TipoDato.desdeY(obtenido);

        return destino != TipoDato.ERROR
                && origen != TipoDato.ERROR
                && tipos.esAsignable(destino, origen);
    }

    private void exigir(String esperado, String obtenido, Ast.Posicion posicion, String contexto) {
        if (esperado != null && obtenido != null && !compatible(esperado, obtenido)) {
            error(contexto + ": se esperaba " + esperado + " y se obtuvo " + obtenido, posicion);
        }
    }

    private void condicion(Ast.Expresion expresion) {
        exigir("bool", tipoDe(expresion), expresion.posicion(), "Condición");
    }

    private void declararLocal(
            String nombre,
            String tipo,
            Ast.Expresion inicializador,
            Ast.Posicion posicion
    ) {
        if (simbolos.existeEnAmbitoActual(nombre)) {
            error("Variable duplicada: " + nombre, posicion);
            return;
        }

        String base = baseDe(tipo);
        boolean conocido = tipos.existeTipoY(base);

        if (!conocido) {
            error("Tipo desconocido para " + nombre + ": " + base, posicion);
        }

        if (inicializador != null && conocido) {
            revisarValor(tipo, inicializador, "Inicializador de " + nombre);
        }

        CategoriaSimbolo categoria = tipo.endsWith("[]")
                ? CategoriaSimbolo.ARREGLO
                : CategoriaSimbolo.VARIABLE;

        simbolos.declarar(nombre, TipoDato.desdeY(base), categoria,
                posicion.linea(), posicion.columna(), tipo);
    }

    private void revisarValor(String destino, Ast.Expresion valor, String contexto) {
        if (!(valor instanceof Ast.Inicializador lista)) {
            exigir(destino, tipoDe(valor), valor.posicion(), contexto);
            return;
        }

        if (destino == null) {
            return;
        }

        if (destino.endsWith("[]")) {
            String elemento = destino.substring(0, destino.length() - 2);

            for (var entrada : lista.elementos()) {
                revisarValor(elemento, entrada, contexto);
            }
            return;
        }

        if (TipoDato.desdeY(destino) != TipoDato.ERROR) {
            error("Un valor de tipo " + destino + " no admite una lista de valores",
                    valor.posicion());
            return;
        }

        var campos = tipos.obtenerCampos().stream()
                .filter(campo -> campo.estructura().equals(destino))
                .toList();

        if (campos.size() != lista.elementos().size()) {
            error("Inicializador de " + destino + ": se esperaban " + campos.size()
                    + " campos y se recibieron " + lista.elementos().size(), valor.posicion());
        }

        int comunes = Math.min(campos.size(), lista.elementos().size());

        for (int i = 0; i < comunes; i++) {
            var campo = campos.get(i);
            var elemento = lista.elementos().get(i);

            if (campo.dimensiones() > 0) {
                DimensionesY.revisarLista(elemento, campo.longitudes(), 0, errores);
            }

            revisarValor(
                    campo.tipoVisible(),
                    elemento,
                    "Campo " + destino + "." + campo.nombre()
            );
        }
    }

    private void registrarParametro(AstY.Parametro parametro) {
        String base = parametro.tipo();
        boolean arreglo = parametro.forma() == AstY.Forma.ARREGLO;
        String declarado = arreglo ? base + "[]" : base;
        var posicion = parametro.posicion();

        boolean nuevo = simbolos.declarar(
                parametro.nombre(),
                TipoDato.desdeY(base),
                CategoriaSimbolo.PARAMETRO,
                posicion.linea(),
                posicion.columna(),
                declarado
        );

        if (!nuevo) {
            error("Parámetro duplicado: " + parametro.nombre(), posicion);
            return;
        }

        if (!tipos.existeTipoY(base)) {
            error("Tipo desconocido para " + parametro.nombre() + ": " + base, posicion);
            return;
        }

        boolean primitivo = TipoDato.desdeY(base) != TipoDato.ERROR;

        if (parametro.forma() == AstY.Forma.ESTRUCTURA && primitivo) {
            error("El parámetro {} requiere una estructura: " + base, posicion);
        }

        if (parametro.forma() == AstY.Forma.VALOR && !primitivo) {
            error("El parámetro de estructura requiere {}: " + parametro.nombre(), posicion);
        }
    }

    private void revisarRetorno(AstY.Retornar retorno, String esperado) {
        if (retorno.valor() == null) {
            if (esperado != null) {
                error("Se esperaba retornar un valor de tipo " + esperado, retorno.posicion());
            }
            return;
        }

        String obtenido = tipoDe(retorno.valor());

        if (obtenido == null) {
            return;
        }

        if (esperado == null) {
            error("La función retorna un valor sin declarar tipo de retorno", retorno.posicion());
            return;
        }

        if (!tipos.existeTipoY(esperado) || esperado.equals(obtenido)) {
            return;
        }

        TipoDato destino = TipoDato.desdeY(esperado);
        TipoDato origen = TipoDato.desdeY(obtenido);

        if (destino != TipoDato.ERROR && origen != TipoDato.ERROR
                && tipos.esAsignable(destino, origen)) {
            return;
        }

        error("Retorno incompatible: se esperaba " + esperado
                + " y se obtuvo " + obtenido, retorno.posicion());
    }

    private String tipoDe(Ast.Expresion expresion) {
        return switch (expresion) {
            case Ast.Identificador id -> tipoIdentificador(id);
            case Ast.Campo campo -> tipoCampo(campo);
            case Ast.Entero valor -> "entero";
            case Ast.Decimal valor -> "flotante";
            case Ast.Texto valor -> "cadena";
            case Ast.Caracter valor -> "caracter";
            case Ast.Booleano valor -> "bool";
            case Ast.Indice indice -> tipoIndice(indice);
            case Ast.OperacionBinaria b -> tipoBinaria(b);
            case Ast.OperacionUnaria u -> tipoUnaria(u);
            case Ast.Cambio c -> tipoCambio(c);
            case Ast.Llamada l -> tipoLlamada(l, true);
            case AstY.Leer lectura -> "cadena";
            default -> throw new UnsupportedOperationException(
                    "Tipo de expresión pendiente en Y: "
                            + expresion.getClass().getSimpleName()
                            + " en línea " + expresion.posicion().linea()
            );
        };
    }

    private String tipoBinaria(Ast.OperacionBinaria b) {
        String izquierda = tipoDe(b.izquierda());
        String derecha = tipoDe(b.derecha());

        if (izquierda == null || derecha == null) {
            return null;
        }

        TipoDato resultado = tipos.obtenerTipoResultado(
                TipoDato.desdeY(izquierda),
                b.operador(),
                TipoDato.desdeY(derecha)
        );

        if (resultado == TipoDato.ERROR) {
            error("Operación incompatible: " + izquierda + " " + b.operador()
                    + " " + derecha, b.posicion());
            return null;
        }

        return nombreY(resultado);
    }

    private String tipoUnaria(Ast.OperacionUnaria u) {
        String operando = tipoDe(u.operando());

        if (operando == null) {
            return null;
        }

        TipoDato resultado = tipos.obtenerTipoUnario(u.operador(), TipoDato.desdeY(operando));

        if (resultado == TipoDato.ERROR) {
            error("Operación incompatible: " + u.operador() + " sobre " + operando,
                    u.posicion());
            return null;
        }

        return nombreY(resultado);
    }

    private boolean esReferencia(Ast.Expresion e) {
        return e instanceof Ast.Identificador || e instanceof Ast.Campo || e instanceof Ast.Indice;
    }

    private String tipoCambio(Ast.Cambio c) {
        String tipo = tipoDe(c.operando());

        if (tipo == null) {
            return null;
        }

        if (!esReferencia(c.operando()) || !TipoDato.desdeY(tipo).esNumerico()) {
            error(c.operador() + " requiere una referencia numérica", c.posicion());
            return null;
        }

        return tipo;
    }

    private String tipoLlamada(Ast.Llamada llamada, boolean requiereValor) {
        if (!(llamada.destino() instanceof Ast.Identificador id)) {
            error("El destino de la llamada debe identificar una función", llamada.posicion());
            return null;
        }

        var simbolo = simbolos.buscar(id.nombre());
        var funcion = funciones.get(id.nombre());

        if (simbolo.isEmpty() || simbolo.get().categoria() != CategoriaSimbolo.FUNCION
                || funcion == null) {
            error("Función no disponible: " + id.nombre(), llamada.posicion());
            return null;
        }

        var parametros = funcion.parametros();
        var argumentos = llamada.argumentos();

        if (parametros.size() != argumentos.size()) {
            error("La función " + id.nombre() + " espera " + parametros.size()
                    + " argumentos y recibió " + argumentos.size(), llamada.posicion());
        }

        for (int i = 0; i < argumentos.size(); i++) {
            var argumento = argumentos.get(i);
            String obtenido = tipoDe(argumento);

            if (i >= parametros.size() || obtenido == null) {
                continue;
            }

            var parametro = parametros.get(i);
            boolean arreglo = parametro.forma() == AstY.Forma.ARREGLO;
            boolean referencia = arreglo || parametro.forma() == AstY.Forma.ESTRUCTURA;
            String esperado = arreglo ? parametro.tipo() + "[]" : parametro.tipo();

            if (referencia) {
                if (!esReferencia(argumento) || !esperado.equals(obtenido)) {
                    error("Argumento " + (i + 1) + " de " + id.nombre()
                                    + ": se requiere referencia de tipo " + esperado,
                            argumento.posicion());
                }
            } else {
                exigir(esperado, obtenido, argumento.posicion(), "Argumento " + (i + 1));
            }
        }

        String retorno = funcion.tipoRetorno();

        if (requiereValor && retorno == null) {
            error("La función " + id.nombre() + " no devuelve un valor", llamada.posicion());
        }

        return retorno != null && tipos.existeTipoY(retorno) ? retorno : null;
    }

    private String tipoIndice(Ast.Indice indice) {
        String tipoBase = tipoDe(indice.base());
        String tipoSubindice = tipoDe(indice.indice());
        boolean valido = true;

        if (tipoBase != null && !tipoBase.endsWith("[]")) {
            error("Se intentó indexar un valor de tipo " + tipoBase,
                    indice.base().posicion());
            valido = false;
        }

        if (tipoSubindice != null && !tipoSubindice.equals("entero")) {
            error("El índice debe ser entero y se obtuvo " + tipoSubindice,
                    indice.indice().posicion());
            valido = false;
        }

        if (!valido || tipoBase == null || tipoSubindice == null) {
            return null;
        }

        return tipoBase.substring(0, tipoBase.length() - 2);
    }

    private String tipoIdentificador(Ast.Identificador id) {
        var encontrado = simbolos.buscar(id.nombre());

        if (encontrado.isEmpty()) {
            error("Identificador no declarado: " + id.nombre(), id.posicion());
            return null;
        }

        var simbolo = encontrado.get();

        if (simbolo.categoria() == CategoriaSimbolo.FUNCION) {
            error("La función " + id.nombre() + " requiere una llamada", id.posicion());
            return null;
        }

        String declarado = simbolo.tipoDeclarado();
        return tipos.existeTipoY(baseDe(declarado)) ? declarado : null;
    }

    private String tipoCampo(Ast.Campo campo) {
        String base = tipoDe(campo.base());

        if (base == null) {
            return null;
        }

        if (base.endsWith("[]") || TipoDato.desdeY(base) != TipoDato.ERROR) {
            error("El tipo " + base + " no admite el campo " + campo.nombre(),
                    campo.posicion());
            return null;
        }

        var encontrado = tipos.buscarCampo(base, campo.nombre());

        if (encontrado.isEmpty()) {
            error("El tipo " + base + " no declara el campo " + campo.nombre(),
                    campo.posicion());
            return null;
        }

        var registrado = encontrado.get();
        return tipos.existeTipoY(registrado.tipoBase())
                ? registrado.tipoVisible()
                : null;
    }

    private void error(String mensaje, Ast.Posicion posicion) {
        errores.add(new ErrorSemantico(mensaje, posicion.linea(), posicion.columna()));
    }

    public TablaSimbolos obtenerTablaSimbolos() {
        return simbolos;
    }

    public List<ErrorSemantico> obtenerErrores() {
        return List.copyOf(errores);
    }
}