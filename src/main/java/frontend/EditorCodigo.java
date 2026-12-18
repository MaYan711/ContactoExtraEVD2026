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

    public void establecerExtension(String extension) {

        this.extension = extension;

        temporizador.restart();
    }
}