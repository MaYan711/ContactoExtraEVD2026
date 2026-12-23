import Apoyo.y
import Doble.z
MAIOR>
    series datos[3] : numerus {2, 3, 4};
    esto ficha : Caja {datos};
    series objetos[1] : Doble;
    objetos[0] = novus Doble();
    >> objetos[0].aplicar(sumar(ficha.puntos, 3));
    >> " | " >> factorial(5);
    series matriz[2][2] : numerus {{1, 2}, {3, 4}};
    >> " | " >> matriz[1][0];
FINIS;
