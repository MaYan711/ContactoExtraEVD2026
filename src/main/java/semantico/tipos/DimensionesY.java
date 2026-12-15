package semantico.tipos;

import ast.Ast;
import semantico.errores.ErrorSemantico;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class DimensionesY {

    private DimensionesY() {}

    public static List<Optional<BigInteger>> analizar(
            List<Ast.Expresion> dimensiones,
            boolean requiereConstante,
            List<ErrorSemantico> errores
    ) {
        var resultado = new ArrayList<Optional<BigInteger>>();

        for (var dimension : dimensiones) {
            try {
                var valor = constante(dimension);

                if (valor.isEmpty() && requiereConstante) {
                    agregarError(errores, dimension,
                            "La dimensión de un campo debe ser una constante entera");
                } else if (valor.isPresent() && valor.get().signum() < 0) {
                    agregarError(errores, dimension,
                            "La dimensión de un arreglo no puede ser negativa");
                    valor = Optional.empty();
                }

                resultado.add(valor);
            } catch (ArithmeticException ex) {
                agregarError(errores, dimension,
                        "División o residuo entre cero en la dimensión");
                resultado.add(Optional.empty());
            }
        }

        return List.copyOf(resultado);
    }

    private static Optional<BigInteger> constante(Ast.Expresion expresion) {
        if (expresion instanceof Ast.Entero entero) {
            return Optional.of(entero.valor());
        }

        if (expresion instanceof Ast.OperacionUnaria unaria) {
            var valor = constante(unaria.operando());
            return switch (unaria.operador()) {
                case "+" -> valor;
                case "-" -> valor.map(BigInteger::negate);
                default -> Optional.empty();
            };
        }

        if (expresion instanceof Ast.OperacionBinaria binaria) {
            var izquierda = constante(binaria.izquierda());
            var derecha = constante(binaria.derecha());

            if (izquierda.isEmpty() || derecha.isEmpty()) {
                return Optional.empty();
            }

            var a = izquierda.get();
            var b = derecha.get();

            return switch (binaria.operador()) {
                case "+" -> Optional.of(a.add(b));
                case "-" -> Optional.of(a.subtract(b));
                case "*" -> Optional.of(a.multiply(b));
                case "/" -> Optional.of(a.divide(b));
                case "%" -> Optional.of(a.remainder(b));
                default -> Optional.empty();
            };
        }

        return Optional.empty();
    }

    public static void revisarLista(
            Ast.Expresion valor,
            List<Optional<BigInteger>> dimensiones,
            int nivel,
            List<ErrorSemantico> errores
    ) {
        if (nivel >= dimensiones.size() || !(valor instanceof Ast.Inicializador lista)) {
            return;
        }

        var esperado = dimensiones.get(nivel);
        int cantidad = lista.elementos().size();

        if (esperado.isPresent()
                && !esperado.get().equals(BigInteger.valueOf(cantidad))) {
            agregarError(errores, lista, "Dimensión " + (nivel + 1)
                    + ": se esperaban " + esperado.get()
                    + " elementos y se recibieron " + cantidad);
        }

        for (var elemento : lista.elementos()) {
            revisarLista(elemento, dimensiones, nivel + 1, errores);
        }
    }

    private static void agregarError(
            List<ErrorSemantico> errores,
            Ast.Nodo nodo,
            String mensaje
    ) {
        errores.add(new ErrorSemantico(
                mensaje, nodo.posicion().linea(), nodo.posicion().columna()
        ));
    }
}