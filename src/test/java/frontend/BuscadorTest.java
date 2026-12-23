package frontend;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import static org.junit.jupiter.api.Assertions.*;

class BuscadorTest {
    @Test void navegarEnTextoYTablaOrdenada() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var editor = new JTextArea("abc [+] ABC [+]");
            var tabla = new JTable(new Object[][]{{"Z.y", "valor"}, {"A.y", "otro"}}, new Object[]{"Archivo", "Error"});
            tabla.setAutoCreateRowSorter(true);
            tabla.getRowSorter().toggleSortOrder(0);
            var tabs = new JTabbedPane();
            tabs.addTab("Errores", tabla);
            var barra = new Buscador(tabs, editor, tabla);
            var raiz = new JRootPane();
            barra.instalar(raiz);
            var tecla = KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.META_DOWN_MASK);
            editor.getActionMap().get(editor.getInputMap().get(tecla)).actionPerformed(null);
            assertTrue(barra.isVisible());
            var entrada = (JTextField) barra.getComponent(1);
            entrada.setText("ABC");
            assertEquals(0, editor.getCaretPosition());
            entrada.postActionEvent();
            assertEquals(8, editor.getCaretPosition());
            entrada.postActionEvent();
            assertEquals(0, editor.getCaretPosition());
            entrada.getActionMap().get("anterior").actionPerformed(null);
            assertEquals(8, editor.getCaretPosition());
            entrada.setText("[+]");
            assertEquals(4, editor.getCaretPosition());
            ((JComboBox<?>) barra.getComponent(2)).setSelectedIndex(1);
            entrada.setText("z.y");
            assertEquals(1, tabla.getSelectedRow());
            assertEquals(0, tabla.getSelectedColumn());
            assertEquals(0, editor.getHighlighter().getHighlights().length);
            raiz.getActionMap().get("cerrarBusqueda").actionPerformed(null);
            assertFalse(barra.isVisible());
        });
    }

    @Test void posicionDelEditorRespetaUnicode() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var editor = new EditorCodigo();
            editor.setText("abc\n🎯 error\n");
            editor.irAPosicion(2, 3);
            assertEquals(7, editor.getCaretPosition());
            editor.irAPosicion(2, 200);
            assertEquals(12, editor.getCaretPosition());
        });
    }
}
