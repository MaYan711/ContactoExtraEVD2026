package frontend;

import javax.swing.JTextPane;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Color;
import java.awt.Font;

public final class EditorCodigo extends JTextPane {

    private final ColoreadorSintactico coloreador =
            new ColoreadorSintactico();

    private final Timer temporizador;

    private String extension = "";

    public EditorCodigo() {

        setFont(
                new Font(Font.MONOSPACED, Font.PLAIN, 15)
        );

        setBackground(ColoreadorSintactico.FONDO);
        setForeground(ColoreadorSintactico.TEXTO);

        setCaretColor(ColoreadorSintactico.TEXTO);

        setSelectionColor(Color.decode("#44475A"));

        setSelectedTextColor(
                ColoreadorSintactico.TEXTO
        );

        setEditable(false);

        temporizador = new Timer(
                180,
                e -> coloreador.pintar(
                        getStyledDocument(),
                        getText(),
                        extension
                )
        );

        temporizador.setRepeats(false);

        getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        temporizador.restart();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        temporizador.restart();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                    }
                }
        );
    }

    void irAPosicion(int linea, int columna) {
        if (linea < 1) return;
        var documento = getDocument();
        var raiz = documento.getDefaultRootElement();
        var elemento = raiz.getElement(Math.min(linea, raiz.getElementCount()) - 1);
        int inicio = elemento.getStartOffset();
        int fin = Math.min(elemento.getEndOffset() - 1, documento.getLength());
        try {
            String texto = documento.getText(inicio, fin - inicio);
            int indice = Math.clamp(columna - 1, 0, texto.codePointCount(0, texto.length()));
            setCaretPosition(inicio + texto.offsetByCodePoints(0, indice));
        } catch (javax.swing.text.BadLocationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public void establecerExtension(String extension) {

        this.extension = extension;

        temporizador.restart();
    }
}