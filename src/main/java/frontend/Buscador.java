package frontend;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class Buscador extends JPanel {
    private record Resultado(int inicio, int fin) {}

    private final JTextField consulta = new JTextField(21);
    private final JComboBox<String> alcance = new JComboBox<>();
    private final JLabel cantidad = new JLabel();
    private final JTabbedPane pestanas;
    private final List<JComponent> destinos;
    private final List<Resultado> resultados = new ArrayList<>();
    private int actual = -1;
    private JTextComponent marcado;
    private Object resaltado;

    Buscador(JTabbedPane pestanas, JTextComponent editor, JComponent... vistas) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 4));
        this.pestanas = pestanas;
        destinos = new ArrayList<>();
        destinos.add(editor);
        alcance.addItem("Código fuente");
        for (int i = 0; i < vistas.length; i++) {
            destinos.add(vistas[i]);
            alcance.addItem(pestanas.getTitleAt(i));
        }
        add(new JLabel("Buscar"));
        add(consulta);
        add(alcance);
        add(boton("Anterior", () -> mover(-1)));
        add(boton("Siguiente", () -> mover(1)));
        add(cantidad);
        add(boton("Cerrar", this::cerrar));
        setVisible(false);

        consulta.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { actualizar(); }
            public void removeUpdate(DocumentEvent e) { actualizar(); }
            public void changedUpdate(DocumentEvent e) {}
        });
        alcance.addActionListener(e -> {
            if (alcance.getSelectedIndex() > 0)
                pestanas.setSelectedIndex(alcance.getSelectedIndex() - 1);
            actualizar();
        });
        pestanas.addChangeListener(e -> {
            if (isVisible() && alcance.getSelectedIndex() > 0)
                alcance.setSelectedIndex(pestanas.getSelectedIndex() + 1);
        });
        consulta.addActionListener(e -> mover(1));
        consulta.getInputMap().put(KeyStroke.getKeyStroke("shift ENTER"), "anterior");
        consulta.getActionMap().put("anterior", accion(() -> mover(-1)));
        for (var destino : destinos) {
            if (destino instanceof JTable tabla) {
                tabla.getRowSorter().addRowSorterListener(e -> refrescar(tabla));
                tabla.getModel().addTableModelListener(e -> refrescar(tabla));
            } else if (destino instanceof JTextComponent texto) {
                texto.getDocument().addDocumentListener(new DocumentListener() {
                    public void insertUpdate(DocumentEvent e) { refrescar(texto); }
                    public void removeUpdate(DocumentEvent e) { refrescar(texto); }
                    public void changedUpdate(DocumentEvent e) {}
                });
            }
        }
    }

    private final Timer espera = new Timer(80, e -> actualizar());

    private void refrescar(JComponent origen) {
        if (isVisible() && destino() == origen) {
            espera.setRepeats(false);
            espera.restart();
        }
    }

    private static JButton boton(String texto, Runnable ejecutar) {
        JButton boton = new JButton(texto);
        boton.addActionListener(e -> ejecutar.run());
        return boton;
    }

    private static Action accion(Runnable ejecutar) {
        return new AbstractAction() {
            public void actionPerformed(ActionEvent e) { ejecutar.run(); }
        };
    }

    void instalar(JRootPane raiz) {
        var mapa = raiz.getInputMap(WHEN_IN_FOCUSED_WINDOW);
        var buscar = accion(this::abrir);
        raiz.getActionMap().put("buscar", buscar);
        raiz.getActionMap().put("cerrarBusqueda", accion(() -> {
            if (isVisible()) cerrar();
        }));
        mapa.put(KeyStroke.getKeyStroke("ESCAPE"), "cerrarBusqueda");
        for (int mascara : new int[]{InputEvent.META_DOWN_MASK, InputEvent.CTRL_DOWN_MASK}) {
            var atajo = KeyStroke.getKeyStroke(KeyEvent.VK_F, mascara);
            mapa.put(atajo, "buscar");
            for (var componente : destinos) {
                componente.getInputMap().put(atajo, "buscar");
                componente.getActionMap().put("buscar", buscar);
            }
        }
    }

    private JComponent destino() {
        return destinos.get(alcance.getSelectedIndex());
    }

    void abrir() {
        Component foco = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        int indice = destinos.indexOf(foco);
        if (indice < 0 && foco != null && SwingUtilities.isDescendingFrom(foco, pestanas))
            indice = pestanas.getSelectedIndex() + 1;
        if (indice >= 0) alcance.setSelectedIndex(indice);
        setVisible(true);
        if (foco instanceof JTextComponent texto && destinos.contains(texto)
                && texto.getSelectedText() != null && !texto.getSelectedText().contains("\n"))
            consulta.setText(texto.getSelectedText());
        actualizar();
        consulta.requestFocusInWindow();
        consulta.selectAll();
    }

    private void cerrar() {
        espera.stop();
        quitarMarca();
        setVisible(false);
        destino().requestFocusInWindow();
    }

    private void quitarMarca() {
        if (marcado != null) {
            marcado.getHighlighter().removeHighlight(resaltado);
            marcado = null;
        }
    }

    private void actualizar() {
        if (!isVisible()) return;
        espera.stop();
        quitarMarca();
        resultados.clear();
        actual = -1;
        cantidad.setText("");
        if (destino() instanceof JTable tabla) tabla.clearSelection();
        if (consulta.getText().isEmpty()) return;
        Pattern patron = Pattern.compile(consulta.getText(),
                Pattern.LITERAL | Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        if (destino() instanceof JTextComponent texto) {
            try {
                var doc = texto.getDocument();
                var matcher = patron.matcher(doc.getText(0, doc.getLength()));
                while (matcher.find()) resultados.add(new Resultado(matcher.start(), matcher.end()));
            } catch (BadLocationException ex) {
                throw new IllegalStateException(ex);
            }
        } else if (destino() instanceof JTable tabla) {
            for (int fila = 0; fila < tabla.getRowCount(); fila++)
                for (int columna = 0; columna < tabla.getColumnCount(); columna++)
                    if (patron.matcher(String.valueOf(tabla.getValueAt(fila, columna))).find())
                        resultados.add(new Resultado(fila, columna));
        }
        if (resultados.isEmpty()) cantidad.setText("Sin resultados");
        else mover(1);
    }

    private void mover(int paso) {
        if (espera.isRunning()) {
            actualizar();
            return;
        }
        if (resultados.isEmpty()) return;
        actual = Math.floorMod(actual + paso, resultados.size());
        cantidad.setText((actual + 1) + " de " + resultados.size());
        var resultado = resultados.get(actual);
        if (destino() instanceof JTable tabla) {
            tabla.changeSelection(resultado.inicio(), resultado.fin(), false, false);
            tabla.scrollRectToVisible(tabla.getCellRect(resultado.inicio(), resultado.fin(), true));
        } else if (destino() instanceof JTextComponent texto) {
            quitarMarca();
            try {
                texto.setCaretPosition(resultado.inicio());
                resaltado = texto.getHighlighter().addHighlight(resultado.inicio(), resultado.fin(),
                        new DefaultHighlighter.DefaultHighlightPainter(new Color(255, 177, 0, 155)));
                marcado = texto;
                var zona = texto.modelToView2D(resultado.inicio());
                if (zona != null) texto.scrollRectToVisible(zona.getBounds());
            } catch (BadLocationException ex) {
                refrescar(texto);
            }
        }
    }
}
