package analisis;

import ast.Ast;
import ast.pig.PigAstBuilder;

import com.compi2.contacto.antlr.piglatin.PigLatinLexer;
import com.compi2.contacto.antlr.piglatin.PigLatinParser;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

public final class AnalizadorPig {

    public Ast.ProgramaPig construirAst(String codigo) {

        ErrorDeEntrada errores = new ErrorDeEntrada();


        PigLatinLexer lexer = new PigLatinLexer(
                CharStreams.fromString(codigo)
        );

        lexer.removeErrorListeners();
        lexer.addErrorListener(errores);

        CommonTokenStream tokens = new CommonTokenStream(lexer);


        PigLatinParser parser = new PigLatinParser(tokens);

        parser.removeErrorListeners();
        parser.addErrorListener(errores);


        PigLatinParser.ArchivoContext arbol = parser.archivo();


        PigAstBuilder constructor = new PigAstBuilder();


        return constructor.visitArchivo(arbol);
    }

    private static final class ErrorDeEntrada
            extends BaseErrorListener {

        @Override
        public void syntaxError(
                Recognizer<?, ?> origen,
                Object simbolo,
                int linea,
                int columna,
                String mensaje,
                RecognitionException causa
        ) {

            String tipo = origen instanceof PigLatinLexer
                    ? "lexico"
                    : "sintactico";

            throw new ErrorEntrada(linea, columna + 1,
                    "Error " + tipo
                            + " en linea " + linea
                            + ", columna " + (columna + 1)
                            + ": " + mensaje,
                    causa
            );
        }
    }
}