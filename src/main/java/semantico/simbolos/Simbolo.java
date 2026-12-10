package semantico.simbolos;

import semantico.tipos.TipoDato;

public record Simbolo(

        String nombre,

        TipoDato tipo,

        CategoriaSimbolo categoria,

        String ambito,

        int linea,

        int columna

) {
}