package frontend;

import javax.swing.*;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeWillExpandListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.function.Consumer;

public final class ExploradorArchivos extends JPanel {

    private final JTree arbol =
            new JTree(new DefaultMutableTreeNode("Sin carpeta"));

    private DefaultTreeModel modelo;

    private final Consumer<Path> abrirArchivo;

    private static final class Nodo extends DefaultMutableTreeNode {

        final Path ruta;
        final boolean carpeta;
        boolean cargado;

        Nodo(Path ruta) {
            this.ruta = ruta;

            carpeta = Files.isDirectory(
                    ruta, LinkOption.NOFOLLOW_LINKS
            );

            if (carpeta) {
                add(new DefaultMutableTreeNode("..."));
            }
        }

        @Override
        public String toString() {
            return ruta.getFileName() == null
                    ? ruta.toString()
                    : ruta.getFileName().toString();
        }
    }

    public ExploradorArchivos(Consumer<Path> abrirArchivo) {
        super(new java.awt.BorderLayout());

        this.abrirArchivo = abrirArchivo;

        setBorder(BorderFactory.createTitledBorder("Explorador"));

        add(
                new JScrollPane(arbol),
                java.awt.BorderLayout.CENTER
        );

        arbol.setRootVisible(true);

        arbol.addTreeWillExpandListener(
                new TreeWillExpandListener() {

                    @Override
                    public void treeWillExpand(TreeExpansionEvent e) {
                        if (e.getPath().getLastPathComponent()
                                instanceof Nodo nodo) {
                            cargar(nodo);
                        }
                    }

                    @Override
                    public void treeWillCollapse(TreeExpansionEvent e) {
                    }
                }
        );

        arbol.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent e) {

                if (e.getClickCount() != 2
                        || !SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }

                var camino = arbol.getPathForLocation(
                        e.getX(), e.getY()
                );

                if (camino != null
                        && camino.getLastPathComponent() instanceof Nodo nodo
                        && !nodo.carpeta) {

                    abrirArchivo.accept(nodo.ruta);
                }
            }
        });
    }

    public void abrirCarpeta(Path carpeta) {

        if (!Files.isDirectory(carpeta)) {
            return;
        }

        Nodo raiz = new Nodo(
                carpeta.toAbsolutePath().normalize()
        );

        modelo = new DefaultTreeModel(raiz);

        arbol.setModel(modelo);

        cargar(raiz);

        arbol.expandRow(0);
    }

    private void cargar(Nodo nodo) {

        if (!nodo.carpeta || nodo.cargado) {
            return;
        }

        nodo.removeAllChildren();

        try (var entradas = Files.list(nodo.ruta)) {

            entradas
                    .filter(p ->
                            Files.isDirectory(
                                    p, LinkOption.NOFOLLOW_LINKS
                            ) || esFuente(p)
                    )
                    .sorted(
                            Comparator.<Path, Boolean>comparing(
                                    p -> !Files.isDirectory(
                                            p, LinkOption.NOFOLLOW_LINKS
                                    )
                            ).thenComparing(
                                    p -> p.getFileName().toString(),
                                    String.CASE_INSENSITIVE_ORDER
                            )
                    )
                    .forEach(p -> nodo.add(new Nodo(p)));

        } catch (IOException | SecurityException ex) {

            nodo.add(
                    new DefaultMutableTreeNode(
                            "No se pudo leer la carpeta"
                    )
            );
        }

        nodo.cargado = true;

        modelo.nodeStructureChanged(nodo);
    }

    private static boolean esFuente(Path ruta) {

        String nombre = ruta.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        return Files.isRegularFile(
                ruta, LinkOption.NOFOLLOW_LINKS
        ) && (
                nombre.endsWith(".pig")
                        || nombre.endsWith(".y")
                        || nombre.endsWith(".z")
        );
    }
}