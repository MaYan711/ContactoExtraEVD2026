package ast.visual;

import javax.swing.JPanel;
import java.awt.*;

public final class PanelAst extends JPanel {

    private static final int ALTO_NODO = 45;

    private static final int SEPARACION_HORIZONTAL = 30;

    private static final int SEPARACION_VERTICAL = 95;

    private static final int MARGEN = 40;

    private static final Font FUENTE =
            new Font(Font.MONOSPACED, Font.PLAIN, 16);

    private final NodoGrafico raiz;

    public PanelAst(NodoGrafico raiz) {

        this.raiz = raiz;

        setBackground(Color.WHITE);

        setFont(FUENTE);

        calcularAncho(raiz);

        posicionar(raiz, MARGEN, MARGEN);

        int ancho = raiz.getAnchoSubarbol() + MARGEN * 2;

        int alto = obtenerAltura(raiz) + MARGEN;

        setPreferredSize(new Dimension(ancho, alto));
    }

    // Calcula el espacio que necesita cada nodo

    private int calcularAncho(NodoGrafico nodo) {

        FontMetrics metricas = getFontMetrics(FUENTE);

        int anchoTexto = metricas.stringWidth(
                nodo.getEtiqueta()
        );

        int anchoNodo = Math.max(
                ALTO_NODO,
                anchoTexto + 30
        );

        nodo.setAncho(anchoNodo);

        int anchoHijos = 0;

        var hijos = nodo.getHijos();

        for (NodoGrafico hijo : hijos) {

            anchoHijos += calcularAncho(hijo);
        }

        if (!hijos.isEmpty()) {

            anchoHijos += (hijos.size() - 1)
                    * SEPARACION_HORIZONTAL;
        }

        int anchoSubarbol = Math.max(
                anchoNodo,
                anchoHijos
        );

        nodo.setAnchoSubarbol(anchoSubarbol);

        return anchoSubarbol;
    }

    // Asigna las coordenadas de cada nodo

    private void posicionar(
            NodoGrafico nodo,
            int inicioX,
            int inicioY
    ) {

        int centro = inicioX
                + nodo.getAnchoSubarbol() / 2;

        nodo.setX(centro);

        nodo.setY(inicioY);

        var hijos = nodo.getHijos();

        int anchoHijos = 0;

        for (NodoGrafico hijo : hijos) {

            anchoHijos += hijo.getAnchoSubarbol();
        }

        if (!hijos.isEmpty()) {

            anchoHijos += (hijos.size() - 1)
                    * SEPARACION_HORIZONTAL;
        }

        int posicionHijo = centro - anchoHijos / 2;

        for (NodoGrafico hijo : hijos) {

            posicionar(
                    hijo,
                    posicionHijo,
                    inicioY + SEPARACION_VERTICAL
            );

            posicionHijo += hijo.getAnchoSubarbol()
                    + SEPARACION_HORIZONTAL;
        }
    }

    // Obtiene la altura total del arbol

    private int obtenerAltura(NodoGrafico nodo) {

        int altura = nodo.getY() + ALTO_NODO;

        for (NodoGrafico hijo : nodo.getHijos()) {

            altura = Math.max(
                    altura,
                    obtenerAltura(hijo)
            );
        }

        return altura;
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics.create();

        try {

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g.setFont(FUENTE);

            g.setStroke(new BasicStroke(1.5f));

            int desplazamiento = Math.max(
                    0,
                    (getWidth() - getPreferredSize().width) / 2
            );

            g.translate(desplazamiento, 0);

            dibujarConexiones(g, raiz);

            dibujarNodos(g, raiz);

        } finally {

            g.dispose();
        }
    }

    // Dibuja las conexiones entre padres e hijos

    private void dibujarConexiones(
            Graphics2D g,
            NodoGrafico nodo
    ) {

        g.setColor(Color.BLACK);

        for (NodoGrafico hijo : nodo.getHijos()) {

            g.drawLine(
                    nodo.getX(),
                    nodo.getY() + ALTO_NODO,
                    hijo.getX(),
                    hijo.getY()
            );

            dibujarConexiones(g, hijo);
        }
    }

    // Dibuja cada nodo con su respectivo texto

    private void dibujarNodos(
            Graphics2D g,
            NodoGrafico nodo
    ) {

        int ancho = nodo.getAncho();

        int x = nodo.getX() - ancho / 2;

        int y = nodo.getY();

        g.setColor(Color.WHITE);

        g.fillOval(x, y, ancho, ALTO_NODO);

        g.setColor(Color.BLACK);

        g.drawOval(x, y, ancho, ALTO_NODO);

        FontMetrics metricas = g.getFontMetrics();

        int textoX = nodo.getX()
                - metricas.stringWidth(nodo.getEtiqueta()) / 2;

        int textoY = y
                + (ALTO_NODO - metricas.getHeight()) / 2
                + metricas.getAscent();

        g.drawString(
                nodo.getEtiqueta(),
                textoX,
                textoY
        );

        for (NodoGrafico hijo : nodo.getHijos()) {

            dibujarNodos(g, hijo);
        }
    }
}