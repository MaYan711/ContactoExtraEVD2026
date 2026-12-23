package frontend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class DiagnosticosTest {
    @TempDir Path raiz;

    private AnalisisEditor.Resultado analizar(String imports) {
        return AnalisisEditor.analizar(raiz.resolve("principal.pig"), imports + "\nMAIOR> FINIS;");
    }

    @Test void dosArchivosYConLaMismaPosicion() throws IOException {
        for (String nombre : Set.of("uno", "dos")) {
            Path carpeta = Files.createDirectories(raiz.resolve("modulos/" + nombre));
            Files.writeString(carpeta.resolve("Datos.y"),
                    "%funciones\ndefinir " + nombre + "() -> entero:\n    retornar desconocido\n");
        }
        var r = analizar("import modulos.uno.Datos.y\nimport modulos.dos.Datos.y");
        assertEquals(2, r.diagnosticos().size(), r.errores().toString());
        assertEquals(Set.of("modulos.uno", "modulos.dos"),
                r.diagnosticos().stream().map(AnalisisEditor.Diagnostico::paquete).collect(Collectors.toSet()));
        for (var error : r.diagnosticos()) {
            assertEquals(3, error.linea());
            assertEquals(14, error.columna());
            assertTrue(Files.isRegularFile(error.archivo()));
            assertEquals("Datos.y", error.fila().get(2));
            assertEquals(AnalisisEditor.COLUMNAS_ERRORES.size(), error.fila().size());
        }
    }

    @Test void erroresDeEstructurasY() throws IOException {
        Path datos = raiz.resolve("Datos.y");
        Files.writeString(datos, """
                %estructuras
                estructura Punto:
                    entero x
                    entero x
                %funciones
                definir uno() -> entero:
                    retornar 1
                """);
        var error = analizar("import Datos.y").diagnosticos().getFirst();
        assertEquals(datos, error.archivo());
        assertEquals(4, error.linea());
    }

    @Test void errorSemanticoDeClaseConPaquete() throws IOException {
        Path clase = Files.createDirectories(raiz.resolve("juego/modelos")).resolve("Jugador.z");
        Files.writeString(clase, """
                package juego.modelos;
                public class Jugador {
                    public int puntos() { return "error"; }
                }
                """);
        var error = analizar("import juego.modelos.Jugador.z").diagnosticos().getFirst();
        assertEquals(clase, error.archivo());
        assertEquals("juego.modelos", error.paquete());
        assertEquals(3, error.linea());
    }

    @Test void sintaxisDelModuloEImportacionInexistente() throws IOException {
        Path funciones = Files.createDirectory(raiz.resolve("lib")).resolve("Funciones.y");
        Files.writeString(funciones, "%funciones\ndefinir prueba() -> entero:\n    retornar @\n");
        var r = analizar("import lib.Funciones.y\nimport lib.Faltante.z");
        assertEquals(2, r.diagnosticos().size());
        assertEquals(funciones, r.diagnosticos().getFirst().archivo());
        assertEquals(3, r.diagnosticos().getFirst().linea());
        assertEquals(raiz.resolve("principal.pig"), r.diagnosticos().getLast().archivo());
        assertEquals(2, r.diagnosticos().getLast().linea());
        assertTrue(r.cuartetas().isEmpty());
    }

    @Test void sintaxisDelPrincipal() {
        var archivo = raiz.resolve("principal.pig");
        var r = AnalisisEditor.analizar(archivo, "MAIOR>\n@\nFINIS;");
        var error = r.diagnosticos().getFirst();
        assertEquals(archivo, error.archivo());
        assertEquals(2, error.linea());
        assertEquals(1, error.columna());
        assertNull(r.raiz());
        assertTrue(r.cuartetas().isEmpty());
    }
}
