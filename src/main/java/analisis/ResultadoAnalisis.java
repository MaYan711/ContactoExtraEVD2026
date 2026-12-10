package analisis;

import ast.Ast;

import semantico.errores.ErrorSemantico;
import semantico.simbolos.Simbolo;
import semantico.tipos.TablaTipos;

import java.util.List;

public record ResultadoAnalisis(

        Ast.ProgramaPig ast,

        List<Simbolo> simbolos,

        TablaTipos tablaTipos,

        List<ErrorSemantico> errores

) {

    public ResultadoAnalisis {

        simbolos = List.copyOf(simbolos);

        errores = List.copyOf(errores);
    }

    public boolean hayErroresSemanticos() {
        return !errores.isEmpty();
    }
}