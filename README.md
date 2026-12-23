# ContactoExtraEVD2026

## Entrega de cuartetas

Requiere JDK 21 o superior y Maven. Desde la raíz, ejecutar `mvn test` para
generar los analizadores con ANTLR, compilar y correr las pruebas.

Abrir el proyecto Maven en IntelliJ y ejecutar `Main`. Abrir
[Entrega.pig](ejemplos/entrega/Entrega.pig) y pulsar **Analizar**.
Mantener los archivos `Apoyo.y` y `Doble.z` junto al archivo Pig.
El editor muestra la pestaña **Cuartetas** al completar el análisis sin errores.

La demostración genera 134 cuartetas. Para comprobar el resultado esperado
`18 | 120 | 3` con el intérprete auxiliar, ejecutar
`mvn -Dtest=EjecucionCuartetasTest test`. El intérprete cubre las operaciones
usadas por las pruebas de ejecución.

La generación comienza en [AnalisisEditor](src/main/java/frontend/AnalisisEditor.java).
[GeneradorCuartetas](src/main/java/ir/GeneradorCuartetas.java) recorre el AST
y emite instrucciones con el formato `(operador, argumento1, argumento2, resultado)`.
[ImpresorCuartetas](src/main/java/ir/ImpresorCuartetas.java) numera la lista desde cero.

## Buscar y localizar errores

Con **⌘F** en macOS o **Ctrl+F** se abre el buscador. El selector permite buscar
en el código, las tablas, el AST y las cuartetas. La búsqueda es literal e ignora
mayúsculas. **Enter** avanza, **Mayús+Enter** retrocede y **Esc** cierra la barra.

En **Errores**, la columna **Paquete / carpeta** muestra el paquete declarado
en Z o la ubicación del archivo. En Y se usan las carpetas relativas al programa
principal. Pasa el cursor sobre el nombre para ver la ruta completa. Con doble clic
o **Enter** sobre una fila se abre el origen y se coloca el cursor en la posición
indicada. Si falta una importación, el diagnóstico apunta a la instrucción import.
