package semantico.tipos;

import ast.y.AstY;
import semantico.errores.ErrorSemantico;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ast.Ast;
import java.math.BigInteger;
import ast.Ast;

public final class TablaTipos {

    public TipoDato obtenerTipoResultado(
            TipoDato izquierdo,
            String operador,
            TipoDato derecho
    ) {

        if (izquierdo == TipoDato.ERROR
                || derecho == TipoDato.ERROR) {
            return TipoDato.ERROR;
        }

        return switch (operador) {

            case "+" ->
                    validarSuma(izquierdo, derecho);

            case "-", "*", "/", "%" ->
                    validarAritmetica(izquierdo, derecho);

            case "<", ">", "<=", ">=" ->
                    validarRelacional(izquierdo, derecho);

            case "==", "!=" ->
                    validarIgualdad(izquierdo, derecho);

            case "&&", "||" ->
                    validarLogica(izquierdo, derecho);

            default -> TipoDato.ERROR;
        };
    }

    public record CampoRegistrado(
            String estructura,
            String nombre,
            String tipoBase,
            List<Optional<BigInteger>> longitudes,
            Ast.Posicion posicion
    ) {
        public CampoRegistrado {
            longitudes = List.copyOf(longitudes);
        }

        public int dimensiones() {
            return longitudes.size();
        }

        public String tipoVisible() {
            return tipoBase + "[]".repeat(dimensiones());
        }
    }

    private final Map<String, Map<String, CampoRegistrado>> estructuras =
            new LinkedHashMap<>();

    public List<ErrorSemantico> registrarEstructurasY(AstY.ProgramaY programa) {
        return registrarEstructurasImportadas(programa.estructuras());
    }

    public List<ErrorSemantico> registrarEstructurasImportadas(
            List<AstY.Estructura> definiciones
    ) {
        estructuras.clear();

        var errores = new ArrayList<ErrorSemantico>();
        var aceptadas = new ArrayList<AstY.Estructura>();

        for (var estructura : definiciones) {
            if (estructuras.putIfAbsent(
                    estructura.nombre(), new LinkedHashMap<>()) == null) {
                aceptadas.add(estructura);
            } else {
                agregarError(errores, estructura,
                        "Estructura duplicada: " + estructura.nombre());
            }
        }

        for (var estructura : aceptadas) {
            registrarCampos(estructura.nombre(), "", estructura, errores);
        }

        return List.copyOf(errores);
    }

    public String resolverNombreTipo(String nombre, String ambito) {
        if (existeTipoY(nombre)) {
            if (TipoDato.desdeY(nombre) != TipoDato.ERROR || nombre.contains("::")) {
                return nombre;
            }
        }

        String actual = ambito;

        while (!actual.isEmpty()) {
            String clave = actual + "::" + nombre;

            if (estructuras.containsKey(clave)) {
                return clave;
            }

            int separador = actual.lastIndexOf('/');
            actual = separador < 0 ? "" : actual.substring(0, separador);
        }

        return nombre;
    }

    public void registrarLocal(
            AstY.Estructura estructura,
            String ambito,
            List<ErrorSemantico> errores
    ) {
        String clave = ambito + "::" + estructura.nombre();

        if (estructuras.putIfAbsent(clave, new LinkedHashMap<>()) != null) {
            agregarError(errores, estructura,
                    "Estructura duplicada en este ámbito: " + estructura.nombre());
            return;
        }

        registrarCampos(clave, ambito, estructura, errores);
    }

    private void registrarCampos(
            String clave,
            String ambito,
            AstY.Estructura estructura,
            List<ErrorSemantico> errores
    ) {
        var campos = estructuras.get(clave);

        for (var atributo : estructura.atributos()) {
            if (campos.containsKey(atributo.nombre())) {
                agregarError(errores, atributo,
                        "Campo duplicado en " + estructura.nombre() + ": " + atributo.nombre());
                continue;
            }

            String base = resolverNombreTipo(atributo.tipo(), ambito);
            var longitudes = DimensionesY.analizar(atributo.dimensiones(), true, errores);

            campos.put(atributo.nombre(), new CampoRegistrado(
                    clave,
                    atributo.nombre(),
                    base,
                    longitudes,
                    atributo.posicion()
            ));

            if (!existeTipoY(base)) {
                agregarError(errores, atributo,
                        "Tipo desconocido para " + estructura.nombre() + "."
                                + atributo.nombre() + ": " + atributo.tipo());
            }
        }
    }

    private void agregarError(
            List<ErrorSemantico> errores,
            Ast.Nodo nodo,
            String mensaje
    ) {
        errores.add(new ErrorSemantico(
                mensaje, nodo.posicion().linea(), nodo.posicion().columna()
        ));
    }
    public Optional<CampoRegistrado> buscarCampo(String estructura, String campo) {
        var campos = estructuras.get(estructura);
        if (campos == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(campos.get(campo));
    }

    public boolean existeTipoY(String nombre) {
        return TipoDato.desdeY(nombre) != TipoDato.ERROR
                || estructuras.containsKey(nombre);
    }

    public List<CampoRegistrado> obtenerCampos() {
        List<CampoRegistrado> resultado = new ArrayList<>();
        for (var campos : estructuras.values()) {
            resultado.addAll(campos.values());
        }
        return List.copyOf(resultado);
    }

    private TipoDato validarSuma(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (izquierdo.esCadena() || derecho.esCadena()) {

            if (esConcatenable(izquierdo)
                    && esConcatenable(derecho)) {

                return TipoDato.CADENA;
            }

            return TipoDato.ERROR;
        }

        return validarAritmetica(izquierdo, derecho);
    }

    private boolean esConcatenable(TipoDato tipo) {

        return switch (tipo) {

            case ENTERO, DECIMAL, CADENA,
                 CARACTER, BOOLEANO -> true;

            default -> false;
        };
    }

    private TipoDato validarAritmetica(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (!izquierdo.esNumerico()
                || !derecho.esNumerico()) {

            return TipoDato.ERROR;
        }

        if (izquierdo == TipoDato.DECIMAL
                || derecho == TipoDato.DECIMAL) {

            return TipoDato.DECIMAL;
        }

        return TipoDato.ENTERO;
    }

    private TipoDato validarRelacional(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (izquierdo.esNumerico()
                && derecho.esNumerico()) {

            return TipoDato.BOOLEANO;
        }

        return TipoDato.ERROR;
    }

    private TipoDato validarIgualdad(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (izquierdo == TipoDato.VACIO
                || derecho == TipoDato.VACIO) {

            return TipoDato.ERROR;
        }

        if (izquierdo == derecho) {
            return TipoDato.BOOLEANO;
        }

        if (izquierdo.esNumerico()
                && derecho.esNumerico()) {

            return TipoDato.BOOLEANO;
        }

        return TipoDato.ERROR;
    }

    private TipoDato validarLogica(
            TipoDato izquierdo,
            TipoDato derecho
    ) {

        if (izquierdo.esBooleano()
                && derecho.esBooleano()) {

            return TipoDato.BOOLEANO;
        }

        return TipoDato.ERROR;
    }

    public TipoDato obtenerTipoUnario(
            String operador,
            TipoDato tipo
    ) {

        return switch (operador) {

            case "!" -> tipo.esBooleano()
                    ? TipoDato.BOOLEANO
                    : TipoDato.ERROR;

            case "+", "-" -> tipo.esNumerico()
                    ? tipo
                    : TipoDato.ERROR;

            default -> TipoDato.ERROR;
        };
    }

    public boolean esAsignable(
            TipoDato destino,
            TipoDato origen
    ) {

        if (destino == TipoDato.ERROR
                || origen == TipoDato.ERROR
                || destino == TipoDato.VACIO
                || origen == TipoDato.VACIO) {

            return false;
        }

        if (destino == origen) {
            return true;
        }

        return destino == TipoDato.DECIMAL
                && origen == TipoDato.ENTERO;
    }
}