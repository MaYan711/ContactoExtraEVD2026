%estructuras
estructura Ficha:
    entero notas[1 + 2]
%funciones
definir consultar() -> flotante:
    estructura Par:
        entero valor
    Par dato = {7}
    Ficha ficha = {{4, 5, 6}}
    entero matriz[2][2] = {{1, 2}, {3, 4}}
    retornar dato.valor + ficha.notas[0] + matriz[1][0]
definir otra() -> cadena:
    estructura Par:
        cadena texto
    Par dato = {"hola"}
    retornar dato.texto