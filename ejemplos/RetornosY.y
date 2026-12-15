%estructuras
estructura Persona:
    cadena nombre
    entero edad
estructura Curso:
    Persona docente
%funciones
definir obtenerEdad({} Persona docente) -> entero:
    retornar docente.edad
definir edadDelCurso({} Curso curso) -> entero:
    retornar curso.docente.edad
definir campoIncorrecto({} Persona docente) -> entero:
    retornar docente.altura
definir retornoIncorrecto({} Persona docente) -> entero:
    retornar docente.nombre