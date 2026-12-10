import analisis.AnalizadorY;
import ast.ImpresorAst;
import ast.visual.VentanaAst;
import ast.y.AstY;

public class DemoY {

    public static void main(String[] args) {

        String codigo = """
        %estructuras
        estructura Persona:
            cadena nombre
            entero edad
        estructura Curso:
            cadena titulo
            Persona docente
        %funciones
        definir doble(entero x) -> entero:
            entero resultado = x
            resultado = resultado * 2
            imprimir(resultado)
            retornar resultado
            definir cumplirAnio([] Persona personas, entero i) -> entero:
                        personas[i].edad = personas[i].edad + 1
                        retornar personas[i].edad
        """;

        try {
            AnalizadorY analizador = new AnalizadorY();
            AstY.ProgramaY raiz = analizador.construirAst(codigo);

            System.out.println(new ImpresorAst().imprimir(raiz));

            if (!java.awt.GraphicsEnvironment.isHeadless()) {
                VentanaAst.mostrar(raiz);
            }
        } catch (IllegalArgumentException | UnsupportedOperationException error) {
            System.err.println(error.getMessage());
        }
    }
}