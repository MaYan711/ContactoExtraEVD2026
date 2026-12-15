import analisis.AnalizadorZ;
import ast.ImpresorAst;
import ast.visual.VentanaAst;

import java.awt.GraphicsEnvironment;

public class DemoZ {

    public static void main(String[] args) {
        String codigo = """
        package escuela;
        import modelos.Persona;
        import utilidades.*;

        public class Alumno extends Persona {
            private int edad;
            protected String[] cursos;

            public Alumno(int edad, String[] cursos) {
            }
        }
        """;

        var raiz = new AnalizadorZ().construirAst(codigo);

        System.out.println(new ImpresorAst().imprimir(raiz));

        if (!GraphicsEnvironment.isHeadless()) {
            VentanaAst.mostrar(raiz);
        }
    }
}