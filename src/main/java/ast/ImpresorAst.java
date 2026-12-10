package ast;

import ast.visual.ConstructorGraficoAst;
import ast.visual.NodoGrafico;

public final class ImpresorAst {
    public String imprimir(Ast.Nodo raiz) {
        var arbol = new ConstructorGraficoAst().construir(raiz);
        StringBuilder salida = new StringBuilder();
        recorrer(arbol, 0, salida);
        return salida.toString();
    }

    private void recorrer(NodoGrafico nodo, int nivel, StringBuilder salida) {
        salida.append("    ".repeat(nivel)).append(nodo.getEtiqueta()).append('\n');
        for (var hijo : nodo.getHijos()) recorrer(hijo, nivel + 1, salida);
    }
}
