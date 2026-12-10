import analisis.AnalizadorPig;

import ast.Ast;
import ast.ImpresorAst;
import ast.visual.VentanaAst;

public class Main {
    public static void main(String[] args) {
        String codigo =
                """
                import funciones.Calculos.y
                MAIOR>
                    series lista[3] : numerus {4, 5, 6};
                    lista[1] = doble(lista[0]);
                    >> lista[1];
                FINIS;
                """;
        try {
            Ast.ProgramaPig raiz = new AnalizadorPig().construirAst(codigo);
            System.out.println(new ImpresorAst().imprimir(raiz));
            if (!java.awt.GraphicsEnvironment.isHeadless()) VentanaAst.mostrar(raiz);
        } catch (IllegalArgumentException | UnsupportedOperationException error) {
            System.err.println(error.getMessage());
        }
    }
}
