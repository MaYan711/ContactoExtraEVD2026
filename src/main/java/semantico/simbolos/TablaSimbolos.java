package semantico.simbolos;

import semantico.tipos.TipoDato;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class TablaSimbolos {

    private record Ambito(
            String nombre,
            Map<String, Simbolo> simbolos
    ) {
    }

    private final Deque<Ambito> ambitos = new ArrayDeque<>();

    private final List<Simbolo> historial = new ArrayList<>();

    public TablaSimbolos() {
        entrarAmbito("GLOBAL");
    }

    public void entrarAmbito(String nombre) {

        Ambito nuevoAmbito = new Ambito(
                nombre,
                new LinkedHashMap<>()
        );

        ambitos.push(nuevoAmbito);
    }

    public void salirAmbito() {

        if (ambitos.size() <= 1) {

            throw new IllegalStateException(
                    "No se puede eliminar el ambito global"
            );
        }

        ambitos.pop();
    }

    public String obtenerAmbitoActual() {
        return ambitos.peek().nombre();
    }

    public boolean declarar(
            String nombre,
            TipoDato tipo,
            CategoriaSimbolo categoria,
            int linea,
            int columna
    ) {
        return declarar(nombre, tipo, categoria, linea, columna, tipo.name());
    }

    public boolean declarar(
            String nombre,
            TipoDato tipo,
            CategoriaSimbolo categoria,
            int linea,
            int columna,
            String tipoDeclarado
    ) {
        Ambito actual = ambitos.peek();

        if (actual.simbolos().containsKey(nombre)) {
            return false;
        }

        Simbolo simbolo = new Simbolo(
                nombre,
                tipo,
                categoria,
                actual.nombre(),
                linea,
                columna,
                tipoDeclarado
        );

        actual.simbolos().put(nombre, simbolo);
        historial.add(simbolo);
        return true;
    }

    public Optional<Simbolo> buscar(String nombre) {

        for (Ambito ambito : ambitos) {

            Simbolo simbolo = ambito.simbolos().get(nombre);

            if (simbolo != null) {
                return Optional.of(simbolo);
            }
        }

        return Optional.empty();
    }

    public boolean existeEnAmbitoActual(String nombre) {

        return ambitos.peek()
                .simbolos()
                .containsKey(nombre);
    }

    public List<Simbolo> obtenerSimbolos() {
        return List.copyOf(historial);
    }
}