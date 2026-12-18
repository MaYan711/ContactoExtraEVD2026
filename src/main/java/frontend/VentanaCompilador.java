package frontend;

import ast.visual.VentanaAst;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;

public final class VentanaCompilador extends JFrame {

    private final EditorCodigo editor =
            new EditorCodigo();

    private final JTextArea ast =
            new JTextArea();

    private final JTabbedPane pestanas =
            new JTabbedPane();

    private final JLabel estado =
            new JLabel("Abri un archivo para comenzar.");

    private final JButton analizar =
            new JButton("Analizar");

    private final JButton verArbol =
            new JButton("Ver árbol");

    private final DefaultTableModel tipos =
            modelo(AnalisisEditor.COLUMNAS_TIPOS);

    private final DefaultTableModel simbolos =
            modelo(AnalisisEditor.COLUMNAS_SIMBOLOS);

    private final DefaultTableModel errores =
            modelo(AnalisisEditor.COLUMNAS_ERRORES);

    private final ExploradorArchivos explorador =
            new ExploradorArchivos(this::abrir);

    private final JButton guardar =
            new JButton("Guardar");

    private boolean cargando;

    private boolean modificado;

    private Path archivo;

    private long version;

    private AnalisisEditor.Resultado resultado;

    public VentanaCompilador() {

        super("Contacto Extraterrestre");

        setDefaultCloseOperation(
                WindowConstants.DO_NOTHING_ON_CLOSE
        );

        addWindowListener(
                new java.awt.event.WindowAdapter() {

                    @Override
                    public void windowClosing(
                            java.awt.event.WindowEvent e
                    ) {

                        if (confirmarCambio()) {
                            dispose();
                        }
                    }
                }
        );

        setSize(1150, 700);

        setLocationRelativeTo(null);

        Font fuente = new Font(
                Font.MONOSPACED,
                Font.PLAIN,
                15
        );

        editor.setFont(fuente);

        editor.setEditable(false);

        ast.setFont(fuente);

        ast.setEditable(false);

        JButton carpeta = new JButton("Abrir carpeta");

        carpeta.addActionListener(
                e -> seleccionarCarpeta()
        );

        guardar.addActionListener(
                e -> guardarArchivo()
        );

        guardar.setEnabled(false);

        JButton abrir = new JButton("Abrir archivo");

        abrir.addActionListener(
                e -> seleccionarArchivo()
        );

        analizar.addActionListener(
                e -> analizarTexto()
        );

        verArbol.addActionListener(e -> {

            if (resultado != null) {
                VentanaAst.mostrar(resultado.raiz());
            }
        });

        var barra = new JToolBar();

        barra.setFloatable(false);

        barra.add(carpeta);

        barra.add(abrir);

        barra.add(guardar);

        barra.add(analizar);

        barra.add(verArbol);

        var fuentePanel = new JPanel(
                new BorderLayout()
        );

        fuentePanel.setBorder(
                BorderFactory.createTitledBorder(
                        "Código fuente"
                )
        );

        fuentePanel.add(
                new JScrollPane(editor),
                BorderLayout.CENTER
        );

        pestanas.addTab(
                "Tabla de tipos",
                tabla(tipos)
        );

        pestanas.addTab(
                "Tabla de símbolos",
                tabla(simbolos)
        );

        pestanas.addTab(
                "Errores",
                tabla(errores)
        );

        pestanas.addTab(
                "AST",
                new JScrollPane(ast)
        );

        var izquierda = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                explorador,
                fuentePanel
        );

        izquierda.setResizeWeight(0.25);

        izquierda.setDividerLocation(190);

        var division = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                izquierda,
                pestanas
        );

        division.setResizeWeight(0.40);

        division.setDividerLocation(500);

        estado.setBorder(
                BorderFactory.createEmptyBorder(
                        5, 8, 5, 8
                )
        );

        add(barra, BorderLayout.NORTH);

        add(division, BorderLayout.CENTER);

        add(estado, BorderLayout.SOUTH);

        analizar.setEnabled(false);

        verArbol.setEnabled(false);

        editor.getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        textoModificado();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        textoModificado();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                    }
                }
        );
    }

    private static DefaultTableModel modelo(
            List<String> columnas
    ) {

        return new DefaultTableModel(
                columnas.toArray(), 0
        ) {

            @Override
            public boolean isCellEditable(
                    int fila,
                    int columna
            ) {
                return false;
            }
        };
    }

    private static JScrollPane tabla(
            DefaultTableModel modelo
    ) {

        JTable tabla = new JTable(modelo);

        tabla.setFillsViewportHeight(true);

        tabla.setAutoCreateRowSorter(true);

        tabla.setRowHeight(23);

        tabla.setAutoResizeMode(
                JTable.AUTO_RESIZE_OFF
        );

        for (
                int i = 0;
                i < modelo.getColumnCount();
                i++
        ) {

            int ancho = switch (
                    modelo.getColumnName(i)
                    ) {

                case "Descripción" -> 540;

                case "Ámbito" -> 270;

                case "Línea", "Columna" -> 75;

                default -> 155;
            };

            tabla.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(ancho);
        }

        var scroll = new JScrollPane(tabla);

        scroll.setMinimumSize(
                new Dimension(240, 120)
        );

        return scroll;
    }

    private void seleccionarCarpeta() {

        var selector = new JFileChooser(
                archivo == null
                        ? Path.of(".").toFile()
                        : archivo.toAbsolutePath()
                        .getParent()
                        .toFile()
        );

        selector.setFileSelectionMode(
                JFileChooser.DIRECTORIES_ONLY
        );

        if (selector.showOpenDialog(this)
                == JFileChooser.APPROVE_OPTION) {

            explorador.abrirCarpeta(
                    selector.getSelectedFile().toPath()
            );
        }
    }

    private boolean guardarArchivo() {

        if (archivo == null) {
            return false;
        }

        try {

            Files.writeString(
                    archivo,
                    editor.getText()
            );

            modificado = false;

            guardar.setEnabled(false);

            estado.setText("Archivo guardado.");

            return true;

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    AnalisisEditor.mensaje(ex),
                    "No se pudo guardar",
                    JOptionPane.ERROR_MESSAGE
            );

            return false;
        }
    }

    private boolean confirmarCambio() {

        if (!modificado) {
            return true;
        }

        int opcion = JOptionPane.showConfirmDialog(
                this,
                "¿Guardar los cambios del archivo actual?",
                "Cambios pendientes",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (opcion == JOptionPane.YES_OPTION) {
            return guardarArchivo();
        }

        return opcion == JOptionPane.NO_OPTION;
    }

    private void seleccionarArchivo() {

        var selector = new JFileChooser(
                archivo == null
                        ? Path.of(".").toFile()
                        : archivo.toAbsolutePath()
                        .getParent()
                        .toFile()
        );

        selector.setFileFilter(
                new FileNameExtensionFilter(
                        "Código Pig, Y o Z",
                        "pig",
                        "y",
                        "z"
                )
        );

        if (selector.showOpenDialog(this)
                == JFileChooser.APPROVE_OPTION) {

            abrir(
                    selector.getSelectedFile().toPath()
            );
        }
    }

    public void abrir(Path nuevo) {

        if (!confirmarCambio()) {
            return;
        }

        try {

            String codigo = Files.readString(nuevo);

            archivo = nuevo;

            cargando = true;

            try {

                String nombre = nuevo.getFileName()
                        .toString();

                editor.establecerExtension(
                        nombre.substring(
                                nombre.lastIndexOf('.') + 1
                        )
                );

                editor.setText(codigo);

            } finally {

                cargando = false;
            }

            modificado = false;

            guardar.setEnabled(false);

            version++;

            limpiarResultados();

            analizar.setEnabled(true);

            editor.setCaretPosition(0);

            editor.setEditable(true);

            setTitle(
                    nuevo.getFileName()
                            + " - Contacto Extraterrestre"
            );

            estado.setText(
                    "Archivo abierto. Presiona Analizar."
            );

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    AnalisisEditor.mensaje(ex),
                    "No se pudo abrir el archivo",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void textoModificado() {

        if (!cargando && archivo != null) {

            modificado = true;

            guardar.setEnabled(true);
        }

        version++;

        limpiarResultados();

        analizar.setEnabled(archivo != null);

        estado.setText(
                "Codigo modificado. Presiona Analizar."
        );
    }

    private void limpiarResultados() {

        resultado = null;

        tipos.setRowCount(0);

        simbolos.setRowCount(0);

        errores.setRowCount(0);

        ast.setText("");

        verArbol.setEnabled(false);
    }

    private void analizarTexto() {

        if (archivo == null) {
            return;
        }

        long solicitud = ++version;

        Path origen = archivo;

        String codigo = editor.getText();

        limpiarResultados();

        analizar.setEnabled(false);

        estado.setText(
                "Analizando " + origen.getFileName() + "..."
        );

        new SwingWorker<AnalisisEditor.Resultado, Void>() {

            @Override
            protected AnalisisEditor.Resultado doInBackground() {

                return AnalisisEditor.analizar(
                        origen,
                        codigo
                );
            }

            @Override
            protected void done() {

                if (solicitud != version) {
                    return;
                }

                analizar.setEnabled(true);

                try {

                    mostrar(get());

                } catch (InterruptedException ex) {

                    Thread.currentThread().interrupt();

                    mostrarFallo(
                            "Analisis interrumpido."
                    );

                } catch (ExecutionException ex) {

                    mostrarFallo(
                            AnalisisEditor.mensaje(
                                    ex.getCause()
                            )
                    );
                }
            }

        }.execute();
    }

    private void mostrar(
            AnalisisEditor.Resultado nuevo
    ) {

        resultado = nuevo;

        cargar(tipos, nuevo.tipos());

        cargar(simbolos, nuevo.simbolos());

        cargar(errores, nuevo.errores());

        ast.setText(
                nuevo.astTexto()
        );

        ast.setCaretPosition(0);

        verArbol.setEnabled(true);

        estado.setText(
                nuevo.estado()
        );

        if (!nuevo.errores().isEmpty()) {

            pestanas.setSelectedIndex(2);

        } else if (nuevo.tipos().isEmpty()
                && !nuevo.simbolos().isEmpty()) {

            pestanas.setSelectedIndex(1);

        } else {

            pestanas.setSelectedIndex(0);
        }
    }

    private static void cargar(
            DefaultTableModel modelo,
            List<List<String>> filas
    ) {

        for (var fila : filas) {

            modelo.addRow(
                    fila.toArray()
            );
        }
    }

    private void mostrarFallo(String mensaje) {

        errores.addRow(
                new Object[]{"", "", mensaje}
        );

        pestanas.setSelectedIndex(2);

        estado.setText(
                "No se pudo completar el analisis."
        );
    }
}