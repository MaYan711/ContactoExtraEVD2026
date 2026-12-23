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

    private final JTextArea cuartetasTexto =
            new JTextArea();

    private final JTabbedPane pestanas =
            new JTabbedPane();

    private final JLabel estado =
            new JLabel("Abri un archivo para comenzar.");

    private final JLabel contadorErrores =
            new JLabel("Errores encontrados: 0");

    private final JTextArea numerosLinea =
            new JTextArea("1");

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

        configurarNumerosLinea(fuente);

        ast.setFont(fuente);

        ast.setEditable(false);

        cuartetasTexto.setFont(fuente);
        cuartetasTexto.setEditable(false);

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

            if (resultado != null && resultado.raiz() != null) {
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

        var editorScroll = new JScrollPane(editor);

        editorScroll.setRowHeaderView(numerosLinea);

        fuentePanel.add(
                editorScroll,
                BorderLayout.CENTER
        );

        JTable tablaTipos = tabla(tipos);
        JTable tablaSimbolos = tabla(simbolos);
        JTable tablaErrores = tabla(errores);
        configurarErrores(tablaErrores);
        pestanas.addTab("Tabla de tipos", panelTabla(tablaTipos));
        pestanas.addTab("Tabla de símbolos", panelTabla(tablaSimbolos));

        var panelErrores = new JPanel(
                new BorderLayout(0, 8)
        );

        panelErrores.setBorder(
                BorderFactory.createEmptyBorder(
                        8, 8, 8, 8
                )
        );

        panelErrores.add(
                contadorErrores,
                BorderLayout.NORTH
        );

        panelErrores.add(
                panelTabla(tablaErrores),
                BorderLayout.CENTER
        );

        pestanas.addTab(
                "Errores",
                panelErrores
        );

        pestanas.addTab(
                "AST",
                new JScrollPane(ast)
        );

        pestanas.addTab(
                "Cuartetas",
                new JScrollPane(cuartetasTexto)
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

        var buscador = new Buscador(pestanas, editor, tablaTipos, tablaSimbolos,
                tablaErrores, ast, cuartetasTexto);
        buscador.instalar(getRootPane());
        JButton buscar = new JButton("Buscar");
        buscar.setToolTipText("Buscar (⌘F o Ctrl+F)");
        buscar.addActionListener(e -> buscador.abrir());
        barra.add(buscar);
        var superior = new JPanel(new BorderLayout());
        superior.add(barra, BorderLayout.NORTH);
        superior.add(buscador, BorderLayout.SOUTH);
        add(superior, BorderLayout.NORTH);

        add(division, BorderLayout.CENTER);

        add(estado, BorderLayout.SOUTH);

        analizar.setEnabled(false);

        verArbol.setEnabled(false);

        editor.getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        actualizarNumerosLinea();
                        textoModificado();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        actualizarNumerosLinea();
                        textoModificado();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                    }
                }
        );
    }

    private void configurarNumerosLinea(Font fuente) {

        numerosLinea.setFont(fuente);

        numerosLinea.setEditable(false);

        numerosLinea.setFocusable(false);

        numerosLinea.setBackground(
                java.awt.Color.decode("#21222C")
        );

        numerosLinea.setForeground(
                java.awt.Color.decode("#6272A4")
        );

        numerosLinea.setBorder(
                BorderFactory.createEmptyBorder(
                        0, 6, 0, 8
                )
        );
    }

    private void actualizarNumerosLinea() {

        int cantidad = editor.getDocument()
                .getDefaultRootElement()
                .getElementCount();

        int digitos = String.valueOf(cantidad).length();

        numerosLinea.setColumns(digitos + 1);

        var texto = new StringBuilder();

        for (int linea = 1; linea <= cantidad; linea++) {

            if (linea > 1) {
                texto.append('\n');
            }

            texto.append(
                    String.format(
                            "%" + digitos + "d",
                            linea
                    )
            );
        }

        numerosLinea.setText(
                texto.toString()
        );

        numerosLinea.setCaretPosition(0);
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

    private JTable tabla(
            DefaultTableModel modelo
    ) {

        JTable tabla = new JTable(modelo) {
            @Override
            public String getToolTipText(java.awt.event.MouseEvent e) {
                int fila = rowAtPoint(e.getPoint());
                int columna = columnAtPoint(e.getPoint());
                if (fila < 0 || columna < 0) return null;
                if (getModel().getColumnName(convertColumnIndexToModel(columna)).equals("Archivo")
                        && getModel() == errores && resultado != null) {
                    return resultado.diagnosticos().get(convertRowIndexToModel(fila)).archivo().toString();
                }
                return String.valueOf(getValueAt(fila, columna));
            }
        };

        tabla.setFillsViewportHeight(true);

        tabla.setAutoCreateRowSorter(true);

        tabla.setRowHeight(23);

        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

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

            var columna = tabla.getColumnModel().getColumn(i);
            columna.setPreferredWidth(ancho);
        }

        return tabla;
    }

    private static JScrollPane panelTabla(JTable tabla) {
        var scroll = new JScrollPane(tabla);

        scroll.setMinimumSize(
                new Dimension(240, 120)
        );

        return scroll;
    }

    private void configurarErrores(JTable tabla) {
        tabla.setToolTipText("Doble clic para ir al error");
        tabla.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2)
                    irAlError(tabla, tabla.rowAtPoint(e.getPoint()));
            }
        });
        tabla.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "irAlError");
        tabla.getActionMap().put("irAlError", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                irAlError(tabla, tabla.getSelectedRow());
            }
        });
    }

    private void irAlError(JTable tabla, int fila) {
        if (fila < 0 || resultado == null) return;
        var error = resultado.diagnosticos().get(tabla.convertRowIndexToModel(fila));
        Path destino = error.archivo();
        if (!archivo.toAbsolutePath().normalize().equals(destino)) {
            abrir(destino);
            if (!archivo.toAbsolutePath().normalize().equals(destino)) return;
        }
        editor.requestFocusInWindow();
        editor.irAPosicion(error.linea(), error.columna());
        estado.setText(destino + " — " + error.descripcion());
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

        actualizarContadorErrores();

        ast.setText("");

        cuartetasTexto.setText("");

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

        actualizarContadorErrores();

        ast.setText(
                nuevo.astTexto()
        );

        cuartetasTexto.setText(nuevo.cuartetasTexto());
        cuartetasTexto.setCaretPosition(0);

        ast.setCaretPosition(0);

        verArbol.setEnabled(nuevo.raiz() != null);

        estado.setText(
                nuevo.estado()
        );

        if (!nuevo.errores().isEmpty()) {

            pestanas.setSelectedIndex(2);

        } else if (!nuevo.cuartetas().isEmpty()) {

            pestanas.setSelectedIndex(4);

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

    private void actualizarContadorErrores() {

        int cantidad = errores.getRowCount();

        String etiqueta = cantidad == 1
                ? "error"
                : "errores";

        contadorErrores.setText(
                "Errores encontrados: "
                        + cantidad
                        + " "
                        + etiqueta
                        + (cantidad == 0 ? "" : "  ·  Doble clic o Enter para ir al origen")
        );
    }

    private void mostrarFallo(String mensaje) {

        errores.addRow(
                new Object[]{"", "", archivo.getFileName(), archivo.toAbsolutePath().getParent(), mensaje}
        );

        actualizarContadorErrores();

        pestanas.setSelectedIndex(2);

        estado.setText(
                "No se pudo completar el analisis."
        );
    }
}
