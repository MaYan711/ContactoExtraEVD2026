package ir;

import analisis.AnalizadorZ;
import frontend.AnalisisEditor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeneradorCuartetasTest {
    private List<Cuarteta> ejemplo(String nombre) throws IOException {
        var ruta = Path.of("ejemplos", nombre);
        var resultado = AnalisisEditor.analizar(ruta, Files.readString(ruta));
        assertTrue(resultado.errores().isEmpty(), resultado.errores().toString());
        return resultado.cuartetas();
    }

    private List<Cuarteta> z(String miembros) {
        var raiz = new AnalizadorZ().construirAst("public class Prueba {" + miembros + "}");
        return new GeneradorCuartetas().generar(raiz);
    }

    @Test void estructurasLocalesYMatrizPlana() throws IOException {
        var ir = ejemplo("CierreYValido.y");
        assertEquals(2, ir.stream().filter(q -> q.operador().equals("STRUCT")
                && q.argumento1().contains("$Par$")).map(Cuarteta::argumento1).distinct().count());
        assertTrue(ir.contains(new Cuarteta("ARRAY_ALLOC", "entero", "4", "matriz")));
        assertTrue(ir.contains(new Cuarteta("ARRAY_STORE", "matriz", "3", "4")));
        assertEquals(2, ir.stream().filter(q -> q.operador().equals("GET_INDEX")).count());
    }

    @Test void constructorImportado() throws IOException {
        var ir = ejemplo("IncrementoObjeto.pig");
        assertTrue(ir.contains(new Cuarteta("SET_FIELD", "this", "Persona.codigo", "100")));
        assertTrue(ir.contains(new Cuarteta("CALL", "Persona.<init>(int)", "2", "")));
    }

    @Test void firmasYDespachoVirtual() throws IOException {
        var ir = ejemplo("Sobrecarga.z");
        for (String firma : List.of("calcular(int)", "calcular(int,int)")) {
            assertTrue(ir.contains(new Cuarteta("VIRTUAL", "Sobrecarga", firma, "Sobrecarga." + firma)));
            assertTrue(ir.stream().anyMatch(q -> q.operador().equals("CALL_METHOD") && q.argumento1().equals(firma)));
        }
        var objetos = ejemplo("PruebaObjetos.z");
        assertTrue(objetos.contains(new Cuarteta("CLASS", "Perro", "Animal", "")));
        assertTrue(objetos.contains(new Cuarteta("VIRTUAL", "Perro", "calcular(int)", "Perro.calcular(int)")));
        assertTrue(objetos.contains(new Cuarteta("CALL", "Animal.<init>()", "1", "")));
    }

    @Test void unaSolaEvaluacionDelIndice() {
        var ir = z("void f(){int[] a = {1,2}; int i=0; a[i++] += 3;}");
        assertEquals(2, ir.stream().filter(q -> q.operador().equals("ASSIGN") && q.resultado().equals("i")).count());
        var lectura = ir.stream().filter(q -> q.operador().equals("GET_INDEX")).findFirst().orElseThrow();
        assertTrue(ir.stream().anyMatch(q -> q.operador().equals("ARRAY_STORE")
                && q.argumento1().equals(lectura.argumento1()) && q.argumento2().equals(lectura.argumento2())));
    }

    @Test void cortocircuitoYSalida() {
        var ir = z("void f(){int i=0; if(false && i++ > 0) println(i);}");
        var salto = ir.stream().filter(q -> q.operador().equals("IF_FALSE")).findFirst().orElseThrow();
        var suma = ir.stream().filter(q -> q.operador().equals("ADD")).findFirst().orElseThrow();
        assertTrue(ir.indexOf(salto) < ir.indexOf(suma));
        assertTrue(ir.indexOf(new Cuarteta("LABEL", "", "", salto.resultado())) > ir.indexOf(suma));
        assertTrue(ir.stream().anyMatch(q -> q.operador().equals("PRINTLN")));
    }

    @Test void switchSinBreakContinua() {
        var ir = z("void f(int i){switch(i){case 1: print(1); case 2: print(2); break; default: print(3);}}");
        int primero = ir.indexOf(new Cuarteta("PRINT", "1", "", ""));
        assertTrue(primero >= 0);
        assertEquals("LABEL", ir.get(primero + 1).operador());
        assertEquals("PRINT", ir.get(primero + 2).operador());
        assertEquals("GOTO", ir.get(primero + 3).operador());
    }

    @Test void lecturaSinDestino() {
        var raiz = new analisis.AnalizadorPig().construirAst("MAIOR> <<; FINIS;");
        assertTrue(new GeneradorCuartetas().generar(raiz).stream().anyMatch(q -> q.operador().equals("READ")));
    }

    @Test void recursionYParametrosContiguos() {
        var ir = z("""
                int contar(int n) { return n == 0 ? 0 : contar(n-1) + 1; }
                int sumar(int a, int b) { return a+b; }
                int f() { return sumar(7, contar(2)); }
                """);
        assertEquals(2, ir.stream().filter(q -> q.operador().equals("CALL_METHOD")
                && q.argumento1().equals("contar(int)")).count());
        var llamada = ir.stream().filter(q -> q.argumento1().equals("sumar(int,int)")).findFirst().orElseThrow();
        int fin = ir.indexOf(llamada);
        assertEquals("3", llamada.argumento2());
        assertTrue(ir.subList(fin - 3, fin).stream().allMatch(q -> q.operador().equals("PARAM")));
        assertEquals("7", ir.get(fin - 2).argumento1());
        assertTrue(ir.stream().filter(q -> q.operador().equals("FUNC"))
                .allMatch(q -> Integer.parseInt(q.argumento2()) >= 2));
    }

    @Test void arregloPorReferenciaYVistaDeFila() {
        var raiz = new analisis.AnalizadorY().construirAst("""
                %funciones
                definir cambiar([] entero fila):
                    fila[0] = 7
                definir prueba() -> entero:
                    entero matriz[2][3]
                    cambiar(matriz[1])
                    retornar matriz[1][0]
                """);
        var ir = new GeneradorCuartetas().generar(raiz);
        var vista = ir.stream().filter(q -> q.operador().equals("ARRAY_VIEW")).findFirst().orElseThrow();
        assertTrue(ir.contains(new Cuarteta("PARAM", vista.resultado(), "REF", "")));
        assertTrue(ir.contains(new Cuarteta("PARAM_DEF", "entero[]", "REF", "fila")));
        assertTrue(ir.contains(new Cuarteta("ARRAY_ALLOC", "entero", "6", "matriz")));
    }

    @Test void superUsaLlamadaDirecta() {
        var parser = new AnalizadorZ();
        var padre = parser.construirAst("class Base { public int f(){return 5;} }");
        var hija = parser.construirAst("class Hija extends Base { @Override public int f(){return super.f();} }");
        var ir = new GeneradorCuartetas().generar(hija, List.of(), List.of(), List.of(), List.of(padre));
        assertTrue(ir.stream().anyMatch(q -> q.operador().equals("CALL") && q.argumento1().equals("Base.f()")));
    }

    @Test void sobrecargasDeIgualAridad() {
        var ir = z("""
                int f(boolean b){ return 1; }
                int f(int x){ return 2; }
                int g(){ return f(false) + f(0); }
                """);
        assertEquals(List.of("f(boolean)", "f(int)"), ir.stream()
                .filter(q -> q.operador().equals("CALL_METHOD")).map(Cuarteta::argumento1).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "entrega/Entrega.pig", "entrega/Apoyo.y", "entrega/Doble.z",
            "Animal.z", "CambioValido.pig", "CierreYValido.y", "Defensa.pig", "Defensa.y",
            "Defensa.z", "DefensaImport.pig", "Funciones.y", "Global.pig", "IncrementoObjeto.pig",
            "InicializadoresY.y", "Inicio.pig", "IntegralY.y", "InterrupcionValida.pig",
            "PerExterno.pig", "PerValido.pig", "Perro.z", "Persona.z", "PersonaImport.pig",
            "Producto.z", "PruebaObjetos.z", "PruebaPig.pig", "PruebaTablas.y", "Ramas.pig",
            "Sobrecarga.z", "TiposY.y"
    })
    void destinosResueltos(String archivo) throws IOException {
        var ir = ejemplo(archivo);
        var funciones = new HashSet<String>();
        var etiquetas = new java.util.HashMap<String, String>();
        String funcion = null;
        var virtuales = new HashSet<String>();
        for (var q : ir) {
            switch (q.operador()) {
                case "FUNC" -> {
                    assertNull(funcion);
                    funcion = q.resultado();
                    assertTrue(funciones.add(funcion), q.toString());
                }
                case "END_FUNC" -> {
                    assertEquals(funcion, q.resultado());
                    funcion = null;
                }
                case "LABEL" -> {
                    assertNotNull(funcion);
                    assertNull(etiquetas.put(q.resultado(), funcion));
                }
                case "VIRTUAL" -> virtuales.add(q.argumento2());
            }
        }
        assertNull(funcion);
        assertFalse(funciones.isEmpty());
        int parametros = 0;
        for (var q : ir) {
            switch (q.operador()) {
                case "FUNC" -> funcion = q.resultado();
                case "END_FUNC" -> funcion = null;
                case "IF_FALSE", "IF_TRUE", "GOTO" -> {
                    assertNotNull(funcion);
                    assertEquals(funcion, etiquetas.get(q.resultado()), q.toString());
                }
                case "CALL" -> assertTrue(funciones.contains(q.argumento1()), q.toString());
                case "CALL_METHOD" -> assertTrue(virtuales.contains(q.argumento1()), q.toString());
                case "VIRTUAL" -> assertTrue(funciones.contains(q.resultado()), q.toString());
            }
            switch (q.operador()) {
                case "PARAM" -> parametros++;
                case "CALL", "CALL_METHOD" -> {
                    assertEquals(Integer.parseInt(q.argumento2()), parametros, q.toString());
                    parametros = 0;
                }
                default -> assertEquals(0, parametros, q.toString());
            }
        }
        assertEquals(0, parametros);
    }
}
