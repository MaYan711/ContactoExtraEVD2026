package analisis;

import ast.y.AstY;
import ast.y.YAstBuilder;

import com.compi2.contacto.antlr.y.YParser;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;

public final class AnalizadorY {

    public AstY.ProgramaY construirAst(String codigo) {
        return construirAst(codigo, null);
    }

    public AstY.ProgramaY construirAst(String codigo, java.nio.file.Path archivo) {

        var lexer = new TokenizadorIndentacionY(
                CharStreams.fromString(codigo)
        );

        var errores = new ErroresY();

        lexer.removeErrorListeners();
        lexer.addErrorListener(errores);

        var parser = new YParser(new CommonTokenStream(lexer));

        parser.removeErrorListeners();
        parser.addErrorListener(errores);

        return new YAstBuilder(archivo).visitArchivo(parser.archivo());
    }

    private static final class ErroresY extends BaseErrorListener {

        @Override
        public void syntaxError(
                Recognizer<?, ?> origen,
                Object simbolo,
                int linea,
                int columna,
                String mensaje,
                RecognitionException causa
        ) {

            String detalle = mensaje;

            if (simbolo instanceof Token token
                    && token.getType() == YParser.ERROR_INDENTACION) {

                detalle = token.getText();
            }

            throw new ErrorEntrada(linea, columna + 1,
                    "Linea " + linea
                            + ", columna " + (columna + 1)
                            + ": " + detalle,
                    causa
            );
        }
    }
}