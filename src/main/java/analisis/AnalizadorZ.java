package analisis;

import ast.z.AstZ;
import ast.z.ZetarianoAstBuilder;

import com.compi2.contacto.antlr.zetariano.ZetarianoLexer;
import com.compi2.contacto.antlr.zetariano.ZetarianoParser;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

public final class AnalizadorZ {

    public AstZ.ProgramaZ construirAst(String codigo) {
        var errores = new ErroresZ();

        var lexer = new ZetarianoLexer(CharStreams.fromString(codigo));
        lexer.removeErrorListeners();
        lexer.addErrorListener(errores);

        var parser = new ZetarianoParser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(errores);

        return new ZetarianoAstBuilder().visitArchivo(parser.archivo());
    }

    private static final class ErroresZ extends BaseErrorListener {

        @Override
        public void syntaxError(
                Recognizer<?, ?> origen,
                Object simbolo,
                int linea,
                int columna,
                String mensaje,
                RecognitionException causa
        ) {
            throw new ErrorEntrada(linea, columna + 1,
                    "Linea " + linea
                            + ", columna " + (columna + 1)
                            + ": " + mensaje,
                    causa
            );
        }
    }
}