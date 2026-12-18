package frontend;

import com.compi2.contacto.antlr.piglatin.PigLatinLexer;
import com.compi2.contacto.antlr.y.YLexer;
import com.compi2.contacto.antlr.zetariano.ZetarianoLexer;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.Token;

import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.Color;
import java.util.Locale;
import java.util.Set;

public final class ColoreadorSintactico {

    public static final Color FONDO =
            Color.decode("#282A36");

    public static final Color TEXTO =
            Color.decode("#F8F8F2");

    private static final Color ROSA =
            Color.decode("#FF79C6");

    private static final Color CIAN =
            Color.decode("#8BE9FD");

    private static final Color AMARILLO =
            Color.decode("#F1FA8C");

    private static final Color MORADO =
            Color.decode("#BD93F9");

    private static final Color COMENTARIO =
            Color.decode("#6272A4");

    private static final Set<String> OPERADORES = Set.of(
            "INCREMENTO",
            "DECREMENTO",
            "IGUALDAD",
            "DIFERENTE",
            "MENOR_IGUAL",
            "MAYOR_IGUAL",
            "AND",
            "OR",
            "ASIGNACION",
            "SUMA",
            "RESTA",
            "MULTIPLICACION",
            "DIVISION",
            "MODULO",
            "NEGACION",
            "MENOR",
            "MAYOR",
            "FLECHA",
            "TERNARIO",
            "SUMA_ASIG",
            "RESTA_ASIG",
            "MULT_ASIG",
            "DIV_ASIG",
            "LEER",
            "IMPRIMIR"
    );

    private static SimpleAttributeSet estilo(Color color) {

        var estilo = new SimpleAttributeSet();

        StyleConstants.setForeground(
                estilo, color
        );

        return estilo;
    }

    public void pintar(
            StyledDocument documento,
            String codigo,
            String extension
    ) {

        documento.setCharacterAttributes(
                0,
                documento.getLength(),
                estilo(TEXTO),
                true
        );

        Lexer lexer = switch (
                extension.toLowerCase(Locale.ROOT)
                ) {

            case "pig" -> new PigLatinLexer(
                    CharStreams.fromString(codigo)
            );

            case "y" -> new YLexer(
                    CharStreams.fromString(codigo)
            );

            case "z" -> new ZetarianoLexer(
                    CharStreams.fromString(codigo)
            );

            default -> null;
        };

        if (lexer == null) {
            return;
        }

        lexer.removeErrorListeners();

        int cantidad = codigo.codePointCount(
                0, codigo.length()
        );

        int[] offsets = new int[cantidad + 1];

        for (int i = 0, j = 0; i < cantidad; i++) {

            offsets[i] = j;

            j += Character.charCount(
                    codigo.codePointAt(j)
            );

            offsets[i + 1] = j;
        }

        for (
                Token token = lexer.nextToken();
                token.getType() != Token.EOF;
                token = lexer.nextToken()
        ) {

            String nombre = lexer.getVocabulary()
                    .getSymbolicName(token.getType());

            if (nombre == null) {
                continue;
            }

            Color color = colorDe(nombre);

            if (color == null) {
                continue;
            }

            int inicio = token.getStartIndex();

            int fin = token.getStopIndex() + 1;

            if (inicio < 0
                    || fin <= inicio
                    || fin > cantidad) {
                continue;
            }

            int desde = offsets[inicio];

            int hasta = offsets[fin];

            documento.setCharacterAttributes(
                    desde,
                    hasta - desde,
                    estilo(color),
                    true
            );
        }
    }

    private Color colorDe(String nombre) {

        if (nombre.startsWith("COMENTARIO")) {
            return COMENTARIO;
        }

        if (nombre.startsWith("TYPE_")) {
            return CIAN;
        }

        if (nombre.equals("CADENA")
                || nombre.equals("CARACTER")) {
            return AMARILLO;
        }

        if (nombre.equals("ENTERO")
                || nombre.equals("DECIMAL")
                || nombre.startsWith("BOOL_")
                || nombre.equals("NULL_VALUE")) {
            return MORADO;
        }

        if (nombre.startsWith("KW_")
                || nombre.startsWith("SECCION_")
                || nombre.equals("FIN_PROGRAMA")
                || OPERADORES.contains(nombre)) {
            return ROSA;
        }

        return null;
    }
}