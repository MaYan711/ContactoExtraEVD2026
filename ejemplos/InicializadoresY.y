%estructuras
estructura Persona:
    cadena nombre
    entero edad
%funciones
definir consultar() -> entero:
    Persona docente = {"Ana", 30}
    entero matriz[2][2] = {{1, 2}, {3, 4}}
    matriz[0][1] = docente.edad
    retornar matriz[0][1]