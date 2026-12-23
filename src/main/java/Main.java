import ast.Ast;
import frontend.AnalisisEditor;
import frontend.VentanaCompilador;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {

    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            throw new IllegalArgumentException("Indica un solo archivo.");
        }

        Path archivo = args.length == 1 ? Path.of(args[0]) : null;

        if (GraphicsEnvironment.isHeadless()) {
            if (archivo == null) {
                throw new IllegalArgumentException("Indica un archivo .pig, .y o .z.");
            }

            var resultado = AnalisisEditor.analizar(archivo, Files.readString(archivo));
            System.out.print(resultado.astTexto());
            imprimir("TABLA DE TIPOS", AnalisisEditor.COLUMNAS_TIPOS, resultado.tipos());
            imprimir("TABLA DE SIMBOLOS", AnalisisEditor.COLUMNAS_SIMBOLOS, resultado.simbolos());

            if (!resultado.errores().isEmpty()) {
                imprimir("ERRORES", AnalisisEditor.COLUMNAS_ERRORES, resultado.errores());
            }

            if (!resultado.cuartetas().isEmpty()) {
                System.out.println("CUARTETAS");
                System.out.println(resultado.cuartetasTexto());
            }
            System.out.println(resultado.estado());
            return;
        }

        SwingUtilities.invokeLater(() -> {
            var ventana = new VentanaCompilador();
            ventana.setVisible(true);

            if (archivo != null) {
                ventana.abrir(archivo);
            }
        });
    }

    public static Ast.Nodo analizar(Path archivo) throws IOException {
        return AnalisisEditor.construirAst(archivo, Files.readString(archivo));
    }

    private static void imprimir(
            String titulo,
            java.util.List<String> columnas,
            java.util.List<java.util.List<String>> filas
    ) {
        System.out.println();
        System.out.println(titulo);
        System.out.println(String.join("\t", columnas));

        for (var fila : filas) {
            System.out.println(String.join("\t", fila));
        }
    }
}