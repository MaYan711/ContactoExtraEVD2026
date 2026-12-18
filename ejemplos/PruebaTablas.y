%estructuras
estructura Persona:
    cadena nombre
    entero edad
estructura Curso:
    Persona docente
    entero notas[3]
%funciones
definir obtenerEdad({} Persona docente) -> entero:
    entero resultado = docente.edad
    retornar resultado
definir doble(entero x) -> entero:
    entero resultado = x * 2
    retornar resultado