%estructuras
estructura Caja:
    entero puntos[3]
%funciones
definir sumar([] entero datos, entero n) -> entero:
    entero total = 0
    para (entero i = 0; i < n; i++):
        total = total + datos[i]
    retornar total
definir factorial(entero n) -> entero:
    si (n <= 1) entonces
        retornar 1
    retornar n * factorial(n - 1)
