package analisis;

import com.compi2.contacto.antlr.y.YLexer;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CommonToken;
import org.antlr.v4.runtime.Token;

import java.util.ArrayDeque;
import java.util.Deque;

public final class TokenizadorIndentacionY extends YLexer {

    private static final int COLUMNAS_POR_NIVEL = 4;

    private final Deque<Integer> niveles = new ArrayDeque<>();
    private final Deque<Token> pendientes = new ArrayDeque<>();

    private boolean inicioDeLinea = true;
    private boolean hayCodigoEnLinea = false;
    private int columnas = 0;
    private Token finDeArchivo;

    public TokenizadorIndentacionY(CharStream entrada) {
        super(entrada);
        niveles.push(0);
    }

    @Override
    public Token nextToken() {
        while (pendientes.isEmpty()) {
            if (finDeArchivo != null) {
                return finDeArchivo;
            }

            Token token = super.nextToken();

            if (token.getType() == Token.EOF) {
                cerrarArchivo(token);
            } else if (token.getType() == NUEVA_LINEA) {
                procesarNuevaLinea(token);
            } else if (token.getChannel() != Token.DEFAULT_CHANNEL) {
                if (inicioDeLinea && token.getType() == ESPACIO) {
                    columnas = contarColumnas(token.getText(), columnas);
                }
                pendientes.addLast(token);
            } else {
                if (inicioDeLinea) {
                    ajustarNivel(token);
                    inicioDeLinea = false;
                }
                hayCodigoEnLinea = true;
                pendientes.addLast(token);
            }
        }

        return pendientes.removeFirst();
    }

    private void procesarNuevaLinea(Token token) {
        if (hayCodigoEnLinea) {
            pendientes.addLast(token);
        }

        columnas = contarColumnas(token.getText(), 0);
        inicioDeLinea = true;
        hayCodigoEnLinea = false;
    }

    private int contarColumnas(String texto, int columnaInicial) {
        int total = columnaInicial;

        for (int i = 0; i < texto.length(); i++) {
            char caracter = texto.charAt(i);

            if (caracter == ' ') {
                total++;
            } else if (caracter == '\t') {
                total += COLUMNAS_POR_NIVEL - (total % COLUMNAS_POR_NIVEL);
            }
        }

        return total;
    }

    private void ajustarNivel(Token referencia) {
        int actual = niveles.peek();

        if (columnas == actual) {
            return;
        }

        if (columnas > actual && columnas == actual + COLUMNAS_POR_NIVEL) {
            niveles.push(columnas);
            agregarMarca(INDENT, "<INDENT>", referencia);
            return;
        }

        if (columnas < actual && niveles.contains(columnas)) {
            while (niveles.peek() > columnas) {
                niveles.pop();
                agregarMarca(DEDENT, "<DEDENT>", referencia);
            }
            return;
        }

        agregarMarca(
                ERROR_INDENTACION,
                "<Sangría inválida: " + columnas + " columnas. Niveles abiertos: "
                        + niveles + ". Para abrir un bloque: " + (actual + COLUMNAS_POR_NIVEL) + ">",
                referencia
        );
    }

    private void cerrarArchivo(Token eof) {
        if (hayCodigoEnLinea) {
            agregarMarca(NUEVA_LINEA, "<NUEVA_LINEA>", eof);
        }

        while (niveles.size() > 1) {
            niveles.pop();
            agregarMarca(DEDENT, "<DEDENT>", eof);
        }

        finDeArchivo = eof;
        pendientes.addLast(eof);
    }

    private void agregarMarca(int tipo, String texto, Token referencia) {
        CommonToken marca = new CommonToken(referencia);
        marca.setType(tipo);
        marca.setText(texto);
        marca.setChannel(Token.DEFAULT_CHANNEL);
        marca.setStopIndex(marca.getStartIndex() - 1);
        pendientes.addLast(marca);
    }
}