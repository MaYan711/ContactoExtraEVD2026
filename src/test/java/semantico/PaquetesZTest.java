package semantico;

import frontend.AnalisisEditor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PaquetesZTest {
    @TempDir Path raiz;

    @Test void rechazaPaqueteFueraDeSuCarpeta() {
        var resultado = AnalisisEditor.analizar(raiz.resolve("Clase.z"),
                "package escuela.curso; public class Clase {}");
        assertTrue(resultado.errores().toString().contains("no coincide con la ruta"));
        assertTrue(resultado.cuartetas().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"modelos.Persona", "modelos.*"})
    void rechazaImportacionInexistenteAunqueNoSeUse(String ruta) {
        var resultado = AnalisisEditor.analizar(raiz.resolve("Clase.z"),
                "import " + ruta + "; public class Clase {}");
        assertTrue(resultado.errores().toString().contains("inexistente en import"));
        assertTrue(resultado.cuartetas().isEmpty());
    }

    @Test void unaSubcarpetaNoAportaClasesAlPaqueteRaiz() throws IOException {
        var sub = Files.createDirectory(raiz.resolve("sub"));
        Files.writeString(sub.resolve("Otra.z"), "public class Otra {}");
        var resultado = AnalisisEditor.analizar(raiz.resolve("Clase.z"),
                "public class Clase { Otra objeto; }");
        assertTrue(resultado.errores().toString().contains("Otra"));
        assertTrue(resultado.cuartetas().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"modelos.Persona", "modelos.*"})
    void resuelveImportacionDesdePaqueteAnidado(String ruta) throws IOException {
        var origen = Files.createDirectories(raiz.resolve("escuela/curso"));
        var modelos = Files.createDirectory(raiz.resolve("modelos"));
        Files.writeString(modelos.resolve("Persona.z"), "package modelos; public class Persona {}");
        var resultado = AnalisisEditor.analizar(origen.resolve("Alumno.z"),
                "package escuela.curso; import " + ruta + "; public class Alumno extends Persona {}");
        assertTrue(resultado.errores().isEmpty(), resultado.errores().toString());
        assertTrue(resultado.cuartetas().stream().anyMatch(q -> q.operador().equals("CLASS")
                && q.argumento1().equals("escuela.curso.Alumno") && q.argumento2().equals("modelos.Persona")));
    }
}
