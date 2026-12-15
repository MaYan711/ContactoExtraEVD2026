import analisis.AnalizadorY;
import ast.ImpresorAst;
import ast.visual.VentanaAst;
import java.awt.GraphicsEnvironment;

public class DemoY {
    public static void main(String[] args) {
        String grupo = args.length == 0 ? "ciclos" : args[0];
        String codigo = switch (grupo) {
            case "expresiones" -> """
                    %funciones
                    definir evaluar(entero x) -> bool:
                        leer()
                        cadena nombre = leer()
                        caracter letra = 'A'
                        flotante limite = 2.5
                        imprimir("hola")
                        retornar !(x < -limite) && verdadero || falso
                    """;
            case "arreglos" -> """
                    %estructuras
                    estructura Ficha:
                        entero notas[2]
                    %funciones
                    definir consultar() -> entero:
                        estructura Par:
                            entero valor
                        Par dato = {7}
                        entero matriz[2][2] = {{1, 2}, {3, 4}}
                        Ficha ficha = {{5, 6}}
                        ficha.notas[0] = matriz[1][0] + dato.valor
                        retornar ficha.notas[0]
                    """;
            case "seleccion" -> """
                    %funciones
                    definir clasificar(entero x) -> entero:
                        si (x < 0) entonces
                            retornar -1
                        sino (x == 0) entonces
                            retornar 0
                        contrario
                            elegir (x):
                                caso 1:
                                    retornar 10
                                siempre:
                                    retornar 20
                    """;
            case "ciclos" -> """
                    %funciones
                    definir sumar(entero n) -> entero:
                        entero total = 0
                        para (entero i = 0; i < n; i++):
                            si (i == 2) entonces
                                continuar
                            total = total + i
                        mientras (total > 10) hacer
                            total--
                            romper
                        hacer:
                            total++
                        mientras (total < 1)
                        retornar total
                    """;
            default -> throw new IllegalArgumentException("Usa expresiones, arreglos, seleccion o ciclos.");
        };
        var raiz = new AnalizadorY().construirAst(codigo);
        System.out.println(new ImpresorAst().imprimir(raiz));
        if (!GraphicsEnvironment.isHeadless()) VentanaAst.mostrar(raiz);
    }
}
