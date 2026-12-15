%estructuras
estructura Persona:
    entero edad
%funciones
definir calcular({} Persona docente, entero n) -> entero:
    entero total = 0
    para (entero i = 0; i < n; i++):
        si (i == 2) entonces
            continuar
        total = total + docente.edad
    retornar doble(total)
definir doble(entero x) -> entero:
    retornar x * 2