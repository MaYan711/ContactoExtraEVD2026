package ir;

import java.util.List;

public final class ImpresorCuartetas {

    public String imprimir(List<Cuarteta> cuartetas) {
        if (cuartetas == null || cuartetas.isEmpty()) {
            return "";
        }

        var texto = new StringBuilder();

        for (int i = 0; i < cuartetas.size(); i++) {
            texto.append(i)
                    .append(": ")
                    .append(cuartetas.get(i).formatoC3D());

            if (i + 1 < cuartetas.size()) {
                texto.append(System.lineSeparator());
            }
        }

        return texto.toString();
    }
}