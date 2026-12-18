package semantico;

import ast.Ast;
import ast.z.AstZ;
import semantico.errores.ErrorSemantico;
import java.util.*;

public final class AnalizadorSemanticoZ {
    private final List<ErrorSemantico> errores = new ArrayList<>();
    private final Map<String,String> campos = new LinkedHashMap<>();
    private final List<AstZ.Metodo> metodos = new ArrayList<>();
    private final List<AstZ.Constructor> constructores = new ArrayList<>();
    private String clase;
    private AstZ.ProgramaZ actual;
    private final Map<String, AstZ.ProgramaZ> clases = new LinkedHashMap<>();

    public List<ErrorSemantico> analizar(AstZ.ProgramaZ programa, java.nio.file.Path archivo) {
        clases.clear();
        var carpeta = archivo.toAbsolutePath().normalize().getParent();
        String paquete = paquete(programa);
        if (!paquete.isEmpty()) {
            var partes = paquete.split("\\.");
            var raiz = carpeta;
            for (int i = partes.length - 1; i >= 0 && raiz != null; i--) {
                if (!raiz.getFileName().toString().equals(partes[i])) { raiz = null; break; }
                raiz = raiz.getParent();
            }
            if (raiz != null) carpeta = raiz;
        }
        try (var rutas = java.nio.file.Files.walk(carpeta)) {
            for (var ruta : rutas.filter(java.nio.file.Files::isRegularFile)
                    .filter(x -> x.toString().endsWith(".z")).toList()) {
                if (ruta.equals(archivo.toAbsolutePath().normalize())) continue;
                try {
                    var externo = new analisis.AnalizadorZ().construirAst(java.nio.file.Files.readString(ruta));
                    clases.putIfAbsent(clave(externo), externo);
                } catch (java.io.IOException | IllegalArgumentException ex) {
                    // Un archivo ajeno invalido no impide analizar el archivo activo.
                }
            }
        } catch (java.io.IOException ex) {
            return List.of(new ErrorSemantico("No se pudo leer el entorno de clases", 1, 1));
        }
        var resultado = new ArrayList<ErrorSemantico>(
                analizar(programa)
        );

        String nombreArchivo = archivo.getFileName().toString();

        int punto = nombreArchivo.lastIndexOf('.');

        String nombreSinExtension = punto < 0
                ? nombreArchivo
                : nombreArchivo.substring(0, punto);

        String nombreClase = programa.clase().nombre();

        if (!nombreSinExtension.equals(nombreClase)) {

            resultado.add(new ErrorSemantico(
                    "El archivo " + nombreArchivo
                            + " debe llamarse " + nombreClase + ".z",
                    programa.clase().posicion().linea(),
                    programa.clase().posicion().columna()
            ));
        }

        return List.copyOf(resultado);
    }

    private String paquete(AstZ.ProgramaZ p) { return p.paquete() == null ? "" : p.paquete().nombre(); }
    private String clave(AstZ.ProgramaZ p) { return paquete(p).isEmpty() ? p.clase().nombre() : paquete(p) + "." + p.clase().nombre(); }
    private AstZ.ProgramaZ resolver(String nombre, AstZ.ProgramaZ contexto) {
        if (nombre == null) return null;
        if (nombre.equals(contexto.clase().nombre())) return contexto;
        if (nombre.contains(".")) return clases.get(nombre);
        var local = clases.get(paquete(contexto).isEmpty() ? nombre : paquete(contexto) + "." + nombre);
        if (local != null) return local;
        AstZ.ProgramaZ encontrado = null;
        for (var imp : contexto.importaciones()) {
            String ruta = imp.comodin() ? imp.ruta() + "." + nombre : imp.ruta();
            if (!ruta.endsWith("." + nombre) && !ruta.equals(nombre)) continue;
            var candidato = clases.get(ruta);
            if (candidato != null && encontrado != null && candidato != encontrado) return null;
            if (candidato != null) encontrado = candidato;
        }
        return encontrado;
    }
    private List<AstZ.ProgramaZ> cadena(AstZ.ProgramaZ p) {
        var lista = new ArrayList<AstZ.ProgramaZ>();
        while (p != null && !lista.contains(p)) { lista.add(p); p = resolver(p.clase().superclase(), p); }
        return lista;
    }
    private boolean acceso(String acceso, AstZ.ProgramaZ propietario) {
        if (propietario == actual || "public".equals(acceso)) return true;
        if ("private".equals(acceso)) return false;
        return paquete(propietario).equals(paquete(actual)) || ("protected".equals(acceso) && cadena(actual).contains(propietario));
    }
    private String campo(String receptor, String nombre, Ast.Nodo nodo) {
        for (var p : cadena(resolver(receptor, actual)))
            for (var m : p.clase().miembros()) if (m instanceof AstZ.Atributo a && a.nombre().equals(nombre)) {
                if (!acceso(a.acceso(), p)) return fallo(nodo, "Campo no accesible: " + nombre);
                return a.tipo();
            }
        return fallo(nodo, "Campo sin resolver: " + receptor + "." + nombre);
    }
    private record MetodoVisible(AstZ.Metodo metodo, AstZ.ProgramaZ propietario) {}
    private List<MetodoVisible> buscarMetodos(AstZ.ProgramaZ p, String nombre) {
        var lista = new ArrayList<MetodoVisible>();
        var firmas = new HashSet<List<String>>();
        for (var propietario : cadena(p)) for (var miembro : propietario.clase().miembros())
            if (miembro instanceof AstZ.Metodo m && m.nombre().equals(nombre)
                    && firmas.add(m.parametros().stream().map(AstZ.Parametro::tipo).toList()))
                lista.add(new MetodoVisible(m, propietario));
        return lista;
    }
    private void revisarHerencia() {
        var padre = resolver(actual.clase().superclase(), actual);
        if (actual.clase().superclase() != null && padre == null) error(actual.clase(), "Superclase no encontrada: " + actual.clase().superclase());
        if (padre != null && cadena(padre).contains(actual)) error(actual.clase(), "Ciclo de herencia");
        for (var m : metodos) {
            var heredado = buscarMetodos(padre, m.nombre()).stream().filter(x -> acceso(x.metodo().acceso(), x.propietario()))
                    .filter(x -> x.metodo().parametros().stream().map(AstZ.Parametro::tipo).toList().equals(m.parametros().stream().map(AstZ.Parametro::tipo).toList())).findFirst();
            if (m.sobrescribe() && heredado.isEmpty()) error(m, "@Override sin metodo heredado compatible: " + m.nombre());
            if (heredado.isPresent()) {
                var base = heredado.get().metodo();
                if (!m.sobrescribe()) error(m, "Falta @Override: " + m.nombre());
                if (!base.tipoRetorno().equals(m.tipoRetorno())) error(m, "Retorno incompatible en @Override: " + m.nombre());
                if (nivel(m.acceso()) < nivel(base.acceso())) error(m, "No se puede reducir el acceso en @Override");
            }
        }
    }
    private int nivel(String a) { return "public".equals(a) ? 3 : "protected".equals(a) ? 2 : "private".equals(a) ? 0 : 1; }

    private String retorno;
    private int ciclos;
    private int selecciones;

    public List<ErrorSemantico> analizar(
            AstZ.ProgramaZ programa
    ) {
        errores.clear();
        campos.clear();
        metodos.clear();
        constructores.clear();

        ciclos = 0;
        selecciones = 0;

        actual = programa;

        clases.put(clave(programa), programa);

        clase = programa.clase().nombre();

        var firmas = new HashSet<String>();

        for (var miembro : programa.clase().miembros()) {

            if (miembro instanceof AstZ.Atributo a) {

                validarTipoDeclarado(
                        a.tipo(),
                        false,
                        a,
                        "atributo " + a.nombre()
                );

                if (campos.putIfAbsent(a.nombre(), a.tipo()) != null) {
                    error(a, "Atributo duplicado: " + a.nombre());
                }

            } else if (miembro instanceof AstZ.Metodo m) {

                validarTipoDeclarado(
                        m.tipoRetorno(),
                        true,
                        m,
                        "retorno de " + m.nombre()
                );

                validarParametros(m.parametros());

                metodos.add(m);

                firma(
                        firmas,
                        m.nombre(),
                        m.parametros(),
                        m
                );

            } else if (miembro instanceof AstZ.Constructor c) {

                validarParametros(c.parametros());

                constructores.add(c);

                if (!clase.equals(c.nombre())) {
                    error(c, "Nombre de constructor incorrecto");
                }

                firma(
                        firmas,
                        "<init>",
                        c.parametros(),
                        c
                );
            }
        }

        revisarHerencia();

        for (var miembro : programa.clase().miembros()) {

            if (miembro instanceof AstZ.Atributo a
                    && a.inicializador() != null) {

                inicializar(
                        a.tipo(),
                        a.inicializador(),
                        Map.of()
                );
            }

            if (miembro instanceof AstZ.Metodo m) {
                cuerpo(
                        m.tipoRetorno(),
                        m.parametros(),
                        m.bloque()
                );
            }

            if (miembro instanceof AstZ.Constructor c) {
                cuerpo(
                        "void",
                        c.parametros(),
                        c.bloque()
                );
            }
        }

        return List.copyOf(errores);
    }

    private void firma(Set<String> firmas, String nombre, List<AstZ.Parametro> parametros, Ast.Nodo nodo) {
        String firma = nombre + parametros.stream().map(AstZ.Parametro::tipo).toList();
        if (!firmas.add(firma)) error(nodo, "Firma duplicada: " + firma);
    }

    private void cuerpo(String tipo, List<AstZ.Parametro> parametros, Ast.Bloque bloque) {
        retorno = tipo;
        var locales = new HashMap<String,String>();
        for (var p : parametros)
            if (locales.putIfAbsent(p.nombre(), p.tipo()) != null) error(p, "Parametro duplicado: " + p.nombre());
        boolean retorna = sentencia(bloque, locales);
        if (!tipo.equals("void") && !retorna) error(bloque, "Verificar retorno en todos los caminos");
    }

    private boolean sentencia(Ast.Nodo nodo, Map<String,String> locales) {
        if (nodo instanceof AstZ.Instruccion i) return sentencia(i.contenido(), locales);
        if (nodo instanceof Ast.Bloque b) {
            var interior = new HashMap<>(locales);
            boolean retorna = false;
            for (var s : b.sentencias()) retorna |= sentencia(s, interior);
            return retorna;
        }
        if (nodo instanceof Ast.Expresion e) { tipo(e, locales); return false; }
        if (!(nodo instanceof AstZ.Rama r)) return false;
        var hijos = r.hijos();
        String et = r.etiqueta();
        if (et.startsWith("Declaracion ")) {
            String nombre = et.substring(12);
            String declarado = ((AstZ.Rama) hijos.getFirst()).etiqueta();
            if (hijos.size() > 1) inicializar(declarado, hijos.get(1), locales);
            if (locales.putIfAbsent(nombre, declarado) != null) error(r, "Variable duplicada: " + nombre);
            return false;
        }
        switch (et) {
            case "return" -> {
                String valor = hijos.isEmpty() ? "void" : tipo(hijos.getFirst(), locales);
                exigir(retorno, valor, r);
                return true;
            }
            case "if" -> {
                exigir("boolean", tipo(hijos.getFirst(), locales), hijos.getFirst());
                boolean si = sentencia(hijos.get(1), new HashMap<>(locales));
                boolean sino = hijos.size() > 2 && sentencia(hijos.get(2), new HashMap<>(locales));
                return si && sino;
            }
            case "else" -> { return sentencia(hijos.getFirst(), locales); }
            case "while", "do while", "for" -> {
                ciclos++;
                var interior = new HashMap<>(locales);
                for (int i = 0; i < hijos.size(); i++) {
                    var hijo = hijos.get(i);
                    if ((et.equals("while") && i == 0) || (et.equals("do while") && i == 1))
                        exigir("boolean", tipo(hijo, interior), hijo);
                    else sentencia(hijo, interior);
                }
                ciclos--;
            }
            case "Condicion" -> {
                if (!hijos.isEmpty()) exigir("boolean", tipo(hijos.getFirst(), locales), hijos.getFirst());
            }
            case "switch" -> {
                selecciones++;
                var interior = new HashMap<>(locales);
                for (var hijo : hijos) sentencia(hijo, interior);
                selecciones--;
            }
            case "break" -> { if (ciclos + selecciones == 0) error(r, "break fuera de contexto"); }
            case "continue" -> { if (ciclos == 0) error(r, "continue fuera de ciclo"); }
            default -> { for (var hijo : hijos) sentencia(hijo, locales); }
        }
        return false;
    }

    private void inicializar(String esperado, Ast.Nodo valor, Map<String,String> locales) {
        if (valor instanceof AstZ.Rama r && r.etiqueta().equals("Valores")) {
            if (!esperado.endsWith("[]")) { error(r, "Se esperaba un tipo arreglo"); return; }
            for (var hijo : r.hijos()) inicializar(elemento(esperado), hijo, locales);
        } else exigir(esperado, tipo(valor, locales), valor);
    }

    private String tipo(Ast.Nodo n, Map<String,String> l) {
        return switch (n) {
            case Ast.Entero x -> "int";
            case Ast.Decimal x -> "double";
            case Ast.Texto x -> "String";
            case Ast.Booleano x -> "boolean";
            case Ast.Caracter x -> "char";
            case Ast.Nulo x -> "null";
            case Ast.Identificador id -> nombre(id.nombre(), l, id);
            case Ast.Campo c -> {
                String base = tipo(c.base(), l);
                yield base.equals("?") ? "?" : campo(base, c.nombre(), c);
            }
            case Ast.Indice i -> {
                String base = tipo(i.base(), l);
                exigir("int", tipo(i.indice(), l), i.indice());
                yield base.endsWith("[]") ? elemento(base) : fallo(i, "Se esperaba un arreglo");
            }
            case Ast.OperacionBinaria b -> operador(b.operador(), tipo(b.izquierda(), l), tipo(b.derecha(), l), b);
            case Ast.OperacionUnaria u -> {
                String t = tipo(u.operando(), l);
                if (u.operador().equals("!")) { exigir("boolean", t, u); yield "boolean"; }
                yield numerico(t) ? t : fallo(u, "Operando no numerico");
            }
            case Ast.Cambio c -> {
                String t = tipo(c.operando(), l);
                if (!(c.operando() instanceof Ast.Identificador || c.operando() instanceof Ast.Campo || c.operando() instanceof Ast.Indice))
                    error(c, "Se requiere un destino modificable");
                yield numerico(t) ? t : fallo(c, "Cambio requiere operando numerico");
            }
            case Ast.Asignacion a -> { String t = nombre(a.nombre(), l, a); exigir(t,tipo(a.valor(),l),a); yield t; }
            case Ast.Escritura a -> { String t = tipo(a.destino(),l); exigir(t,tipo(a.valor(),l),a); yield t; }
            case AstZ.AsignacionCompuesta a -> {
                String t = tipo(a.destino(),l);
                operador(a.operador().substring(0,1), t, tipo(a.valor(),l), a);
                yield t;
            }
            case AstZ.Ternaria t -> {
                exigir("boolean", tipo(t.condicion(),l), t.condicion());
                String a = tipo(t.siVerdadero(),l), b = tipo(t.siFalso(),l);
                if (compatible(a,b)) yield a;
                if (compatible(b,a)) yield b;
                yield fallo(t,"Alternativas incompatibles");
            }
            case AstZ.NuevoArreglo a -> {
                for (var d : a.dimensiones()) exigir("int",tipo(d,l),d);
                yield a.tipo() + "[]".repeat(a.dimensiones().size());
            }
            case Ast.Nuevo a -> {
                var args = a.argumentos().stream().map(e -> tipo(e,l)).toList();
                var destino = resolver(a.clase(), actual);
                if (destino == null) yield fallo(a, "Clase no encontrada: " + a.clase());
                var cs = destino.clase().miembros().stream().filter(AstZ.Constructor.class::isInstance).map(AstZ.Constructor.class::cast).toList();
                if (!(args.isEmpty() && cs.isEmpty()) && cs.stream().noneMatch(c -> acceso(c.acceso(), destino) && acepta(c.parametros(),args)))
                    error(a,"Constructor incompatible: " + a.clase() + args);
                yield a.clase();
            }
            case Ast.Llamada a -> llamada(a,l);
            default -> fallo(n,"Nodo pendiente: " + n.getClass().getSimpleName());
        };
    }

    private String llamada(Ast.Llamada a, Map<String,String> l) {
        String nombre;
        String receptor = clase;
        if (a.destino() instanceof Ast.Identificador id) nombre = id.nombre();
        else if (a.destino() instanceof Ast.Campo c) {
            receptor = tipo(c.base(),l);
            nombre = c.nombre();
        } else return fallo(a,"Destino de llamada invalido");
        var args = a.argumentos().stream().map(e -> tipo(e,l)).toList();
        if (nombre.equals("println") || nombre.equals("print")) return "void";
        if (nombre.equals("readln")) return "String";
        var candidatas = buscarMetodos(resolver(receptor, actual), nombre).stream().filter(x -> acceso(x.metodo().acceso(), x.propietario())).map(MetodoVisible::metodo).filter(m -> acepta(m.parametros(),args)).toList();
        for (var m : candidatas)
            if (m.parametros().stream().map(AstZ.Parametro::tipo).toList().equals(args)) return m.tipoRetorno();
        if (candidatas.size() == 1) return candidatas.getFirst().tipoRetorno();
        return fallo(a,"Llamada incompatible o ambigua: " + nombre + args);
    }

    private boolean acepta(List<AstZ.Parametro> parametros, List<String> args) {
        if (parametros.size() != args.size()) return false;
        for (int i=0; i<args.size(); i++) if (!compatible(parametros.get(i).tipo(),args.get(i))) return false;
        return true;
    }

    private String nombre(String id, Map<String,String> l, Ast.Nodo n) {
        if (id.equals("this")) return clase;
        String tipo = l.getOrDefault(id,campos.get(id));
        return tipo == null ? campo(clase, id, n) : tipo;
    }

    private String operador(String op, String a, String b, Ast.Nodo n) {
        if (a.equals("?") || b.equals("?")) return "?";
        boolean nums = numerico(a) && numerico(b);
        return switch (op) {
            case "==","!=" -> compatible(a,b) || compatible(b,a) ? "boolean" : fallo(n,"Comparacion incompatible");
            case "<",">","<=",">=" -> nums ? "boolean" : fallo(n,"Comparacion requiere numeros");
            case "&&","||" -> a.equals("boolean") && b.equals("boolean") ? "boolean" : fallo(n,"Se esperaban booleanos");
            default -> {
                if (op.equals("+") && (a.equals("String") || b.equals("String"))) yield "String";
                yield nums ? (a.equals("double") || b.equals("double") ? "double" : "int") : fallo(n,"Operacion incompatible: " + op);
            }
        };
    }

    private boolean compatible(String destino,String origen) {
        if (destino.equals(origen) || origen.equals("?") || destino.equals("?")) return true;
        if (destino.equals("double") && numerico(origen)) return true;
        if (destino.equals("int") && origen.equals("char")) return true;
        var base = resolver(destino, actual);
        var derivada = resolver(origen, actual);
        if (base != null && derivada != null && cadena(derivada).contains(base)) return true;
        return origen.equals("null") && !numerico(destino) && !Set.of("boolean","void").contains(destino);
    }

    private void exigir(String esperado,String obtenido,Ast.Nodo nodo) {
        if (!compatible(esperado,obtenido)) error(nodo,"Se esperaba " + esperado + " y se obtuvo " + obtenido);
    }

    private boolean numerico(String t) { return Set.of("char","int","double").contains(t); }
    private String elemento(String t) { return t.substring(0,t.length()-2); }
    private String fallo(Ast.Nodo n,String texto) { error(n,texto); return "?"; }
    private void error(Ast.Nodo n,String texto) {
        errores.add(new ErrorSemantico(texto,n.posicion().linea(),n.posicion().columna()));
    }

    private String tipoBase(String tipo) {
        String base = tipo;

        while (base.endsWith("[]")) {
            base = base.substring(0, base.length() - 2);
        }

        return base;
    }

    private boolean tipoDeclaradoValido(
            String tipo,
            boolean permiteVoid
    ) {
        if (tipo == null || tipo.isBlank()) {
            return false;
        }

        String base = tipoBase(tipo);

        if (base.equals("void")) {
            return permiteVoid && tipo.equals("void");
        }

        if (Set.of(
                "int",
                "double",
                "char",
                "boolean",
                "String"
        ).contains(base)) {
            return true;
        }

        return resolver(base, actual) != null;
    }

    private void validarTipoDeclarado(
            String tipo,
            boolean permiteVoid,
            Ast.Nodo nodo,
            String contexto
    ) {
        if (!tipoDeclaradoValido(tipo, permiteVoid)) {
            error(
                    nodo,
                    "Tipo desconocido en " + contexto + ": " + tipo
            );
        }
    }

    private void validarParametros(
            List<AstZ.Parametro> parametros
    ) {
        for (var parametro : parametros) {
            validarTipoDeclarado(
                    parametro.tipo(),
                    false,
                    parametro,
                    "parametro " + parametro.nombre()
            );
        }
    }
}
