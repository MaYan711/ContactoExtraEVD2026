parser grammar PigLatinParser;

options {
    tokenVocab = PigLatinLexer;
}

// Estructura del archivo

archivo
    : importacion* seccionVariables? seccionPrincipal EOF
    ;

importacion
    : KW_IMPORT rutaImportacion PUNTO_COMA?
    ;

rutaImportacion
    : IDENTIFICADOR (PUNTO IDENTIFICADOR)* PUNTO extensionImportacion
    ;

extensionImportacion
    : IDENTIFICADOR
    ;

seccionVariables
    : SECCION_VARIABLES declaracionGlobal+
    ;

seccionPrincipal
    : SECCION_PRINCIPAL sentencia* FIN_PROGRAMA PUNTO_COMA
    ;

// declaraciones de variables, estructuras y objetos

declaracionGlobal
    : declaracionVariable
    | declaracionArreglo
    ;

declaracionVariable
    : KW_ESTO IDENTIFICADOR DOS_PUNTOS definicionVariable PUNTO_COMA
    ;

definicionVariable
    : tipoDato expresion?
    | KW_NOVUS IDENTIFICADOR argumentos (DOS_PUNTOS IDENTIFICADOR)?
    | KW_NULL DOS_PUNTOS IDENTIFICADOR
    | IDENTIFICADOR inicializadorCompuesto?
    ;

tipoDato
    : TYPE_NUMERUS
    | TYPE_DECIMALIS
    | TYPE_TEXTUM
    | TYPE_LITTERA
    | TYPE_BOOL
    ;

// Arreglos e inicializadores

declaracionArreglo
    : KW_SERIES IDENTIFICADOR dimensionDeclaracion+
      DOS_PUNTOS tipoDatoArreglo inicializadorCompuesto? PUNTO_COMA
    ;

dimensionDeclaracion
    : CORCHETE_ABRE expresion CORCHETE_CIERRA
    ;

tipoDatoArreglo
    : tipoDato
    | IDENTIFICADOR
    ;

inicializadorCompuesto
    : LLAVE_ABRE (inicializador (COMA inicializador)*)? LLAVE_CIERRA
    ;

inicializador
    : expresion
    | inicializadorCompuesto
    ;

// Instrucciones y bloques

sentencia
    : declaracionVariable
    | declaracionArreglo
    | sentenciaSi
    | sentenciaMientras
    | sentenciaHacerMientras
    | sentenciaPara
    | sentenciaEntrada
    | sentenciaSalida
    | sentenciaInterrupcion
    | sentenciaExpresion
    ;

bloque
    : LLAVE_ABRE sentencia* LLAVE_CIERRA
    ;

sentenciaExpresion
    : expresion PUNTO_COMA
    ;

// Entrada y salida

sentenciaEntrada
    : accesoAsignable? LEER PUNTO_COMA
    ;

sentenciaSalida
    : IMPRIMIR expresion (IMPRIMIR expresion)* PUNTO_COMA
    ;

// Condicionales

sentenciaSi
    : KW_SI PARENTESIS_ABRE expresion PARENTESIS_CIERRA
      bloque ramaAliter*
    ;

ramaAliter
    : KW_ALITER (PARENTESIS_ABRE expresion PARENTESIS_CIERRA)? bloque
    ;

// Ciclos e interrupciones

sentenciaMientras
    : KW_DUM PARENTESIS_ABRE expresion PARENTESIS_CIERRA bloque
    ;

sentenciaHacerMientras
    : KW_FACERE bloque
      KW_DUM PARENTESIS_ABRE expresion PARENTESIS_CIERRA PUNTO_COMA
    ;

sentenciaPara
    : KW_PER PARENTESIS_ABRE
      inicializacionPara? PUNTO_COMA
      condicion=expresion? PUNTO_COMA
      actualizacion=expresion?
      PARENTESIS_CIERRA bloque
    ;

inicializacionPara
    : declaracionPara
    | expresion
    ;

declaracionPara
    : KW_ESTO IDENTIFICADOR DOS_PUNTOS definicionVariableSinFin
    ;

definicionVariableSinFin
    : tipoDato expresion?
    | KW_NOVUS IDENTIFICADOR argumentos (DOS_PUNTOS IDENTIFICADOR)?
    | KW_NULL DOS_PUNTOS IDENTIFICADOR
    | IDENTIFICADOR inicializadorCompuesto?
    ;

sentenciaInterrupcion
    : (KW_PERGE | KW_INTERRUMPE) PUNTO_COMA?
    ;

// Expresiones por nivel de precedencia

expresion
    : expresionAsignacion
    ;

expresionAsignacion
    : expresionOr (ASIGNACION expresionAsignacion)?
    ;

expresionOr
    : expresionAnd (OR expresionAnd)*
    ;

expresionAnd
    : expresionIgualdad (AND expresionIgualdad)*
    ;

expresionIgualdad
    : expresionRelacional ((IGUALDAD | DIFERENTE) expresionRelacional)*
    ;

expresionRelacional
    : expresionAditiva
      ((MENOR | MAYOR | MENOR_IGUAL | MAYOR_IGUAL) expresionAditiva)*
    ;

expresionAditiva
    : expresionMultiplicativa
      ((SUMA | RESTA) expresionMultiplicativa)*
    ;

expresionMultiplicativa
    : expresionUnaria
      ((MULTIPLICACION | DIVISION) expresionUnaria)*
    ;

expresionUnaria
    : (NEGACION | SUMA | RESTA | INCREMENTO | DECREMENTO) expresionUnaria
    | expresionPostfija
    ;

expresionPostfija
    : primaria sufijoPostfijo* (INCREMENTO | DECREMENTO)?
    ;

sufijoPostfijo
    : argumentos
    | CORCHETE_ABRE expresion CORCHETE_CIERRA
    | PUNTO IDENTIFICADOR
    ;

primaria
    : ENTERO
    | DECIMAL
    | CADENA
    | CARACTER
    | BOOL_VERUM
    | BOOL_FALSUS
    | KW_NULL
    | IDENTIFICADOR
    | creacionObjeto
    | PARENTESIS_ABRE expresion PARENTESIS_CIERRA
    ;

// Creacion de objetos y argumentos de llamadas

creacionObjeto
    : KW_NOVUS IDENTIFICADOR argumentos
    ;

argumentos
    : PARENTESIS_ABRE listaArgumentos? PARENTESIS_CIERRA
    ;

listaArgumentos
    : expresion (COMA expresion)*
    ;

// Destinos de lectura

accesoAsignable
    : IDENTIFICADOR sufijoAsignable*
    ;

sufijoAsignable
    : CORCHETE_ABRE expresion CORCHETE_CIERRA
    | PUNTO IDENTIFICADOR
    ;