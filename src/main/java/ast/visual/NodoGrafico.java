package ast.visual;

import java.util.ArrayList;
import java.util.List;

public class NodoGrafico {

    public enum Tipo {

        RAIZ,
        BLOQUE,
        INSTRUCCION,
        OPERADOR,
        LITERAL,
        IDENTIFICADOR,
        TIPO
    }

    private final String etiqueta;

    private final Tipo tipo;

    private final List<NodoGrafico> hijos;

    private int x;

    private int y;

    private int ancho;

    private int anchoSubarbol;

    public NodoGrafico(String etiqueta, Tipo tipo) {

        this.etiqueta = etiqueta;

        this.tipo = tipo;

        this.hijos = new ArrayList<>();
    }

    public void agregarHijo(NodoGrafico hijo) {
        hijos.add(hijo);
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public List<NodoGrafico> getHijos() {
        return List.copyOf(hijos);
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getAncho() {
        return ancho;
    }

    public void setAncho(int ancho) {
        this.ancho = ancho;
    }

    public int getAnchoSubarbol() {
        return anchoSubarbol;
    }

    public void setAnchoSubarbol(int anchoSubarbol) {
        this.anchoSubarbol = anchoSubarbol;
    }
}