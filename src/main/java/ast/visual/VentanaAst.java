package ast.visual;

import ast.Ast;

import javax.swing.*;
import java.awt.*;

public final class VentanaAst extends JFrame {

    public VentanaAst(Ast.Nodo raiz) {

        setTitle("Arbol de Sintaxis Abstracta");

        setSize(1200, 750);

        setLocationRelativeTo(null);

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        setLayout(new BorderLayout());

        ConstructorGraficoAst constructor =
                new ConstructorGraficoAst();

        NodoGrafico nodoRaiz = constructor.construir(raiz);

        PanelAst panel = new PanelAst(nodoRaiz);

        JScrollPane scroll = new JScrollPane(panel);

        scroll.getViewport().setBackground(Color.WHITE);

        scroll.getVerticalScrollBar().setUnitIncrement(20);

        scroll.getHorizontalScrollBar().setUnitIncrement(20);

        add(scroll, BorderLayout.CENTER);
    }

    public static void mostrar(Ast.Nodo raiz) {

        SwingUtilities.invokeLater(() -> {

            VentanaAst ventana = new VentanaAst(raiz);

            ventana.setVisible(true);
        });
    }
}