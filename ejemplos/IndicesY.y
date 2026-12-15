%estructuras
estructura Persona:
    entero edad
estructura Curso:
    entero notas[3]
%funciones
definir obtenerEdad([] Persona personas, entero i) -> entero:
    retornar personas[i].edad
definir obtenerNota({} Curso curso, entero i) -> entero:
    retornar curso.notas[i]
definir indiceIncorrecto([] Persona personas) -> entero:
    retornar personas["uno"].edad
definir baseIncorrecta({} Persona docente) -> entero:
    retornar docente[0].edad