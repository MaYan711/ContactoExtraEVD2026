package ir;

import frontend.AnalisisEditor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class EjecucionCuartetasTest {
    private static final Path DEMO = Path.of("ejemplos/entrega/Entrega.pig");

    private String ejecutar(Path archivo, String codigo) {
        var resultado = AnalisisEditor.analizar(archivo, codigo);
        assertTrue(resultado.errores().isEmpty(), resultado.errores().toString());
        return new Maquina(resultado.cuartetas()).ejecutar();
    }

    @ParameterizedTest
    @CsvSource({
            "entrega/Entrega.pig,18 | 120 | 3",
            "Inicio.pig,Hola",
            "Ramas.pig,15",
            "Global.pig,12",
            "Defensa.pig,12",
            "DefensaImport.pig,''",
            "PerExterno.pig,125",
            "PruebaPig.pig,100",
            "IncrementoObjeto.pig,101",
            "PersonaImport.pig,25",
            "PerValido.pig,6",
            "CambioValido.pig,3",
            "InterrupcionValida.pig,5"
    })
    void salida(String archivo, String esperado) throws IOException {
        Path ruta = Path.of("ejemplos", archivo);
        assertEquals(esperado, ejecutar(ruta, Files.readString(ruta)));
    }

    @Test void estructurasIndependientes() {
        assertEquals("49", ejecutar(DEMO, """
                import Apoyo.y
                MAIOR>
                    series cajas[2] : Caja;
                    cajas[0].puntos[1] = 4;
                    cajas[1].puntos[1] = 9;
                    >> cajas[0].puntos[1] >> cajas[1].puntos[1];
                FINIS;
                """));
    }

    @Test void arregloCompartido() {
        assertEquals("7", ejecutar(DEMO, """
                import Apoyo.y
                MAIOR>
                    series datos[3] : numerus {1, 2, 3};
                    esto caja : Caja {datos};
                    caja.puntos[0] = 7;
                    >> datos[0];
                FINIS;
                """));
    }

    @Test void dimensionesPorAmbito() {
        assertEquals("2", ejecutar(DEMO, """
                MAIOR>
                    series a[3] : numerus;
                    si (verum) {
                        series a[1] : numerus;
                        a[0] = 1;
                    }
                    a[2] = 2;
                    >> a[2];
                FINIS;
                """));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "series a[2][3] : numerus; >> a[0][3]; | fuera de rango",
            "series a[2] : numerus; >> a[1/0]; | entre cero",
            "series a[2] : numerus; esto caja : Caja {a}; | Dimension incompatible",
            "series a[3] : textum; esto caja : Caja {a}; | Se esperaba entero[]"
    })
    void entradaInvalida(String cuerpo, String mensaje) {
        var resultado = AnalisisEditor.analizar(DEMO, "import Apoyo.y\nMAIOR> " + cuerpo + " FINIS;");
        assertTrue(resultado.errores().toString().contains(mensaje), resultado.errores().toString());
        assertTrue(resultado.cuartetas().isEmpty());
    }

    // Intérprete de prueba del subconjunto usado en las demostraciones.
    // Falla explícitamente si se ejecuta una operación que no conoce.
    private static final class Maquina {
        record Instancia(String clase, Map<String, Object> campos) {}
        record Arreglo(Object[] datos, List<Integer> forma) {}
        final List<Cuarteta> codigo;
        final Map<String, Integer> destinos = new HashMap<>();
        final Map<String, String> virtuales = new HashMap<>();
        final StringBuilder salida = new StringBuilder();
        int pasos = 10_000;

        Maquina(List<Cuarteta> codigo) {
            this.codigo = codigo;
            for (int i = 0; i < codigo.size(); i++) {
                var q = codigo.get(i);
                switch (q.operador()) {
                    case "FUNC", "LABEL" -> destinos.put(q.resultado(), i);
                    case "VIRTUAL" -> virtuales.put(q.argumento1() + "." + q.argumento2(), q.resultado());
                }
            }
        }

        String ejecutar() {
            llamar("main", List.of());
            return salida.toString();
        }

        Object valor(String texto, Map<String, Object> marco) {
            if (texto.matches("-?[0-9]+")) return Integer.valueOf(texto);
            if (texto.startsWith("\"")) return texto.substring(1, texto.length() - 1);
            if (texto.equals("true") || texto.equals("false")) return Boolean.valueOf(texto);
            assertTrue(marco.containsKey(texto), "Operando sin definir " + texto);
            return marco.get(texto);
        }

        Object llamar(String funcion, List<Object> argumentos) {
            int pc = destinos.get(funcion);
            int capacidad = Integer.parseInt(codigo.get(pc).argumento2());
            var marco = new HashMap<String, Object>();
            var pendientes = new ArrayList<>();
            var entrada = argumentos.iterator();
            while (--pasos > 0) {
                var q = codigo.get(++pc);
                String a = q.argumento1(), b = q.argumento2(), r = q.resultado();
                switch (q.operador()) {
                    case "STRUCT", "MEMBER", "LABEL" -> {}
                    case "DECLARE" -> marco.put(r, null);
                    case "ASSIGN" -> marco.put(r, valor(a, marco));
                    case "ADD", "SUB", "MUL", "LT", "LE" -> {
                        int x = (int) valor(a, marco), y = (int) valor(b, marco);
                        marco.put(r, switch (q.operador()) {
                            case "ADD" -> x + y;
                            case "SUB" -> x - y;
                            case "MUL" -> x * y;
                            case "LT" -> x < y;
                            default -> x <= y;
                        });
                    }
                    case "EQ" -> marco.put(r, Objects.equals(valor(a, marco), valor(b, marco)));
                    case "IF_FALSE", "IF_TRUE" -> {
                        if (q.operador().equals("IF_TRUE") == (boolean) valor(a, marco)) pc = destinos.get(r);
                    }
                    case "GOTO" -> pc = destinos.get(r);
                    case "PARAM_DEF" -> marco.put(r, entrada.next());
                    case "PARAM" -> pendientes.add(valor(a, marco));
                    case "CALL", "CALL_METHOD" -> {
                        assertEquals(Integer.parseInt(b), pendientes.size());
                        String destino = q.operador().equals("CALL") ? a :
                                virtuales.get(((Instancia) pendientes.getFirst()).clase() + "." + a);
                        Object retorno = llamar(destino, pendientes);
                        pendientes.clear();
                        if (!r.isEmpty()) marco.put(r, retorno);
                    }
                    case "RETURN", "HALT" -> {
                        assertFalse(entrada.hasNext());
                        assertTrue(pendientes.isEmpty());
                        return a.isEmpty() ? null : valor(a, marco);
                    }
                    case "NEW", "STRUCT_ALLOC" -> marco.put(r, new Instancia(a, new HashMap<>()));
                    case "GET_FIELD" -> marco.put(r, ((Instancia) valor(a, marco)).campos().get(b));
                    case "SET_FIELD" -> ((Instancia) valor(a, marco)).campos().put(b, valor(r, marco));
                    case "CHECK_NULL" -> assertNotNull(valor(a, marco));
                    case "CHECK_SIZE" -> assertTrue((int) valor(a, marco) >= 0);
                    case "CHECK_DIM" -> assertEquals(valor(a, marco), valor(b, marco));
                    case "ARRAY_ALLOC" -> marco.put(r, new Arreglo(new Object[(int) valor(b, marco)], new ArrayList<>()));
                    case "ARRAY_DIM" -> ((Arreglo) valor(a, marco)).forma().add(Integer.parseInt(b), (int) valor(r, marco));
                    case "ARRAY_LENGTH" -> marco.put(r, ((Arreglo) valor(a, marco)).forma().get(Integer.parseInt(b)));
                    case "BOUNDS_CHECK" -> {
                        int indice = (int) valor(b, marco);
                        assertTrue(indice >= 0 && indice < (int) valor(r, marco));
                    }
                    case "ARRAY_STORE" -> ((Arreglo) valor(a, marco)).datos()[(int) valor(b, marco)] = valor(r, marco);
                    case "GET_INDEX" -> marco.put(r, ((Arreglo) valor(a, marco)).datos()[(int) valor(b, marco)]);
                    case "PRINT" -> salida.append(valor(a, marco));
                    default -> fail("Operación inesperada " + q);
                }
                assertTrue(marco.size() + 1 <= capacidad, "Marco insuficiente en " + funcion);
            }
            return fail("Demasiados pasos en " + funcion);
        }
    }
}
