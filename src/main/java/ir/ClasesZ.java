package ir;

import ast.z.AstZ.*;
import java.util.*;
import java.util.stream.Collectors;

final class ClasesZ {
    private final Map<String, ProgramaZ> disponibles = new LinkedHashMap<>();
    private final Map<String, ProgramaZ> directas = new LinkedHashMap<>();
    private final Set<String> verificadas = new HashSet<>();
    private final Set<String> solicitadas = new HashSet<>();
    final Deque<ProgramaZ> pendientes = new ArrayDeque<>();

    ClasesZ(List<ProgramaZ> entorno, List<ProgramaZ> entradas) {
        for (var programa : entorno) disponibles.put(clave(programa), programa);
        for (var programa : entradas) {
            disponibles.put(clave(programa), programa);
            directas.put(programa.clase().nombre(), programa);
            solicitar(programa);
        }
    }

    static String clave(ProgramaZ programa) {
        return prefijo(programa) + programa.clase().nombre();
    }

    private static String prefijo(ProgramaZ programa) {
        return programa.paquete() == null ? "" : programa.paquete().nombre() + ".";
    }

    private ProgramaZ solicitar(ProgramaZ programa) {
        if (programa != null && solicitadas.add(clave(programa))) pendientes.add(programa);
        return programa;
    }

    ProgramaZ resolver(ProgramaZ contexto, String nombre) {
        if (nombre == null) return null;
        if (nombre.contains(".")) return solicitar(disponibles.get(nombre));
        if (contexto == null) return solicitar(directas.get(nombre));
        var local = disponibles.get(prefijo(contexto) + nombre);
        if (local != null) return solicitar(local);
        for (var entrada : contexto.importaciones()) {
            String ruta = entrada.comodin() ? entrada.ruta() + "." + nombre : entrada.ruta();
            if ((ruta.endsWith("." + nombre) || ruta.equals(nombre)) && disponibles.containsKey(ruta))
                return solicitar(disponibles.get(ruta));
        }
        return null;
    }

    ProgramaZ padre(ProgramaZ clase) {
        return resolver(clase, clase.clase().superclase());
    }

    String tipo(ProgramaZ contexto, String nombre) {
        String base = nombre.replace("[]", "");
        var clase = resolver(contexto, base);
        return clase == null ? nombre : clave(clase) + nombre.substring(base.length());
    }

    String firma(ProgramaZ clase, String nombre, List<Parametro> parametros) {
        return selector(nombre, parametros.stream().map(p -> tipo(clase, p.tipo())).toList());
    }

    static String selector(String nombre, List<String> tipos) {
        return tipos.stream().collect(Collectors.joining(",", nombre + "(", ")"));
    }

    record Campo(String nombre, String tipo) {}

    void verificarJerarquia(ProgramaZ clase) {
        if (clase == null || verificadas.contains(clave(clase))) return;
        var ruta = new HashSet<String>();
        for (var actual = clase; actual != null; actual = padre(actual)) {
            if (!ruta.add(clave(actual))) throw new IllegalArgumentException("Herencia circular: " + clave(actual));
            if (actual.clase().superclase() != null && padre(actual) == null)
                throw new IllegalArgumentException("Superclase no encontrada: " + actual.clase().superclase());
        }
        verificadas.addAll(ruta);
    }

    Campo campo(ProgramaZ clase, String nombre) {
        verificarJerarquia(clase);
        for (var actual = clase; actual != null; actual = padre(actual)) {
            for (var miembro : actual.clase().miembros()) {
                if (miembro instanceof Atributo a && a.nombre().equals(nombre))
                    return new Campo(clave(actual) + "." + nombre, tipo(actual, a.tipo()));
            }
        }
        return null;
    }

    record Destino(String propietario, String firma, String retorno, boolean privado) {}

    Destino buscar(ProgramaZ clase, String nombre, List<String> argumentos) {
        verificarJerarquia(clase);
        String exacta = selector(nombre, argumentos);
        var opciones = new LinkedHashMap<String, Destino>();
        boolean constructor = nombre.equals("<init>");
        for (var actual = clase; actual != null; actual = constructor ? null : padre(actual)) {
            for (var miembro : actual.clase().miembros()) {
                List<Parametro> parametros;
                String retorno;
                boolean privado;
                if (constructor && miembro instanceof Constructor c) {
                    parametros = c.parametros();
                    retorno = clave(actual);
                    privado = false;
                } else if (miembro instanceof Metodo m && m.nombre().equals(nombre)) {
                    parametros = m.parametros();
                    retorno = tipo(actual, m.tipoRetorno());
                    privado = "private".equals(m.acceso());
                } else continue;
                if (parametros.size() != argumentos.size()) continue;
                String firma = firma(actual, nombre, parametros);
                var destino = new Destino(clave(actual), firma, retorno, privado);
                if (firma.equals(exacta)) return destino;
                boolean compatible = true;
                for (int i = 0; i < argumentos.size(); i++) {
                    if (!acepta(tipo(actual, parametros.get(i).tipo()), argumentos.get(i))) {
                        compatible = false;
                        break;
                    }
                }
                if (compatible) opciones.putIfAbsent(firma, destino);
            }
        }
        if (opciones.size() == 1) return opciones.values().iterator().next();
        if (opciones.size() > 1) throw new IllegalArgumentException("Llamada ambigua: " + exacta);
        if (constructor && argumentos.isEmpty() && clase.clase().miembros().stream().noneMatch(Constructor.class::isInstance))
            return new Destino(clave(clase), exacta, clave(clase), false);
        throw new IllegalArgumentException("No se encontró " + clave(clase) + "." + exacta);
    }

    private boolean acepta(String esperado, String real) {
        if (esperado.equals(real)) return true;
        if (real.equals("null")) return !Set.of("int","char","double","boolean").contains(esperado);
        if (esperado.equals("double") && Set.of("int", "char").contains(real)) return true;
        if (esperado.equals("int") && real.equals("char")) return true;
        verificarJerarquia(disponibles.get(real));
        for (var actual = disponibles.get(real); actual != null; actual = padre(actual))
            if (clave(actual).equals(esperado)) return true;
        return false;
    }
}
