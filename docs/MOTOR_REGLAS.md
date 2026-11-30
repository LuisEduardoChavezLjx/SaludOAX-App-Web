# Motor de reglas de triage

Cuando la IA (Groq) no responde, SaludOAX calcula la gravedad de cada cita con un cálculo sin IA. Antes ese cálculo tenía los umbrales escritos directamente en Java. Ahora el administrador escribe las reglas en un lenguaje propio desde **Administración → Reglas de triage**. La aplicación las compila y las ejecuta en una máquina virtual.

```
SI presion_sistolica >= 180 O presion_diastolica >= 120 ENTONCES GRAVEDAD URGENTE
SI edad >= 65 ENTONCES GRAVEDAD MODERADA
SINO GRAVEDAD LEVE
```

Las reglas se evalúan de arriba hacia abajo y **gana la primera que se cumple**. Si ninguna se cumple, se aplica el `SINO`.

## Arquitectura

El procesamiento del lenguaje está separado de la ejecución, y el paquete `com.saludoax.backend.reglas` es Java puro, sin Spring:

```
fuente ──► Léxico ──► tokens ──► Sintáctico ──► AST ──► Semántico ──► AST validado
                                                                          │
         resultado ◄── Máquina virtual ◄── código optimizado ◄── Optimizador ◄── Generador de código
```

| Fase | Clase |
|---|---|
| Análisis léxico (AFD) | `reglas/lexico/AnalizadorLexico.java` |
| Análisis sintáctico (descendente recursivo) | `reglas/sintactico/AnalizadorSintactico.java` |
| AST | `reglas/sintactico/Expr.java`, `Programa.java` |
| Tabla de símbolos | `reglas/semantico/TablaSimbolos.java` |
| Análisis semántico | `reglas/semantico/AnalizadorSemantico.java` |
| Generación de código intermedio | `reglas/intermedio/GeneradorCodigo.java` |
| Optimización | `reglas/optimizacion/Optimizador.java` |
| Máquina virtual | `reglas/vm/MaquinaVirtual.java` |
| Orquestación de fases | `reglas/CompiladorReglas.java` |
| Integración con la app | `service/MotorReglasService.java`, `service/FallbackEstimacionService.java` |

Si una fase encuentra errores, las siguientes no se ejecutan.

---

## 1. Análisis léxico (Lenguajes y Autómatas I)

### Componentes léxicos

| Token | Patrón | Ejemplo |
|---|---|---|
| Palabras reservadas | `SI ENTONCES SINO GRAVEDAD Y O NO VERDADERO FALSO` (sin distinguir mayúsculas) | `SI` |
| `NIVEL` | `LEVE` \| `MODERADA` \| `URGENTE` | `URGENTE` |
| `IDENTIFICADOR` | `[A-Za-z_][A-Za-z0-9_]*` que no sea palabra reservada | `presion_sistolica` |
| `NUMERO` | `[0-9]+(\.[0-9]+)?` | `37.5` |
| Relacionales | `>` `>=` `<` `<=` `==` `!=` | `>=` |
| Aritméticos | `+` `-` `*` `/` | `+` |
| Delimitadores | `(` `)` salto de línea | `(` |
| Comentario | `#` hasta fin de línea (se descarta) | `# nota` |

### Autómata finito determinista

Estados de aceptación entre corchetes. Σ = letras, dígitos, operadores y espacios.

| Estado | letra / `_` | dígito | `.` | `>` `<` | `=` | `!` | `#` | otro operador | espacio / fin |
|---|---|---|---|---|---|---|---|---|---|
| **Q0** inicio | Q1 | Q2 | error | Q5 / Q6 | Q7 | Q8 | Q9 | emite token | Q0 |
| **[Q1]** identificador | Q1 | Q1 | emite | emite | emite | emite | emite | emite | emite |
| **[Q2]** entero | error (número pegado a letras) | Q2 | Q3 | emite | emite | emite | emite | emite | emite |
| **Q3** punto | error | Q4 | error | error | error | error | error | error | error |
| **[Q4]** decimal | emite | Q4 | error (dos puntos) | emite | emite | emite | emite | emite | emite |
| **[Q5]** `>` / **[Q6]** `<` | emite | emite | emite | emite | `>=` / `<=` | emite | emite | emite | emite |
| **Q7** `=` | error: usa `==` | | | | `==` | | | | error |
| **Q8** `!` | error: usa `!=` | | | | `!=` | | | | error |
| **Q9** comentario | Q9 | Q9 | Q9 | Q9 | Q9 | Q9 | Q9 | Q9 | Q0 al salto de línea |

"Emite" significa que el autómata reconoce el lexema más largo, emite el token y regresa a Q0 sin consumir el carácter. Al encontrar un error, se registra con su línea y columna y el análisis continúa, así se reportan todos los errores de una vez.

```
SI edad >= 6@5 ENTONCES GRAVEDAD LEVE
Error léxico (línea 1, columna 13): Carácter '@' no reconocido
```

La validación de contraseñas del registro (`^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$`) es otra aplicación de los lenguajes regulares que ya existía en el proyecto.

---

## 2. Análisis sintáctico

### Gramática (EBNF)

```ebnf
programa    = { SALTO } { regla fin { SALTO } } [ sino fin { SALTO } ] FIN ;
regla       = "SI" expresion "ENTONCES" "GRAVEDAD" nivel ;
sino        = "SINO" "GRAVEDAD" nivel ;
expresion   = conjuncion { "O" conjuncion } ;
conjuncion  = negacion { "Y" negacion } ;
negacion    = "NO" negacion | comparacion ;
comparacion = suma [ oprel suma ] ;
suma        = producto { ( "+" | "-" ) producto } ;
producto    = unario { ( "*" | "/" ) unario } ;
unario      = "-" unario | primario ;
primario    = NUMERO | IDENTIFICADOR | "VERDADERO" | "FALSO" | "(" expresion ")" ;
oprel       = ">" | ">=" | "<" | "<=" | "==" | "!=" ;
nivel       = "LEVE" | "MODERADA" | "URGENTE" ;
fin         = SALTO | FIN ;
```

Precedencia, de menor a mayor: `O` < `Y` < `NO` < comparación < `+ -` < `* /` < `-` unario. Las comparaciones no se encadenan (`a < b < c` es error). El `SINO` es opcional y, si aparece, debe ser la última línea.

El parser es **descendente recursivo**: cada no terminal es un método. La gramática no tiene recursión por la izquierda, porque las repeticiones `{ }` se implementan con ciclos. Así que es LL(1): basta un token de anticipación para decidir qué producción usar.

**Recuperación de errores (modo pánico):** al encontrar un error, se registra, se descartan tokens hasta el siguiente salto de línea y se continúa con la siguiente regla.

```
SI edad >= 65 GRAVEDAD MODERADA      → Se esperaba ENTONCES después de la condición, se encontró 'GRAVEDAD'
SI peso > 100 ENTONCES GRAVEDAD      → Se esperaba un nivel de gravedad (LEVE, MODERADA o URGENTE)
SI ENTONCES GRAVEDAD URGENTE         → Falta la condición después de SI
```

### Árbol sintáctico abstracto

`SI edad >= 65 Y presion_sistolica >= 140 ENTONCES GRAVEDAD URGENTE`

```
Programa
└── Regla 1
    ├── SI
    │   └── Y
    │       ├── >=
    │       │   ├── edad
    │       │   └── 65
    │       └── >=
    │           ├── presion_sistolica
    │           └── 140
    └── ENTONCES GRAVEDAD URGENTE
```

---

## 3. Análisis semántico (Unidad 1)

### Tabla de símbolos

El usuario no declara variables. La tabla se carga con las variables clínicas disponibles y registra cuántas veces se usa cada una.

| Nombre | Tipo | Rango válido | Origen del dato |
|---|---|---|---|
| `edad` | NUMERO | 0 – 120 años | `pacientes.fecha_nacimiento` |
| `presion_sistolica` | NUMERO | 50 – 300 mmHg | `citas.presion_sistolica` |
| `presion_diastolica` | NUMERO | 30 – 200 mmHg | `citas.presion_diastolica` |
| `peso` | NUMERO | 1 – 400 kg | `citas.peso_kg` |

Para agregar una variable nueva basta añadirla a `TablaSimbolos` y a `MotorReglasService.contextoDe`.

### Reglas de tipos

| Operación | Operandos | Resultado |
|---|---|---|
| `+ - * /`, `-` unario | NUMERO | NUMERO |
| `> >= < <= == !=` | NUMERO | BOOLEANO |
| `Y O NO` | BOOLEANO | BOOLEANO |
| Condición de `SI` | — | debe ser BOOLEANO |

### Comprobaciones

**Errores** (impiden guardar):
- La variable no existe en la tabla de símbolos. Se sugiere la más parecida: `presion` → `presion_sistolica`.
- Tipos incompatibles: `SI edad + 5 ENTONCES ...` (la condición es un número), `edad >= 65 Y 3`.
- División entre cero literal.

**Advertencias** (permiten guardar):
- Comparación fuera del rango clínico: `presion_sistolica > 1800` nunca se cumple, casi seguro es un error de captura.
- Condición repetida: la segunda regla nunca se aplicará.
- Falta `SINO`: se usa `LEVE`.

### Acciones semánticas

Por cada regla, el analizador ejecuta y registra acciones que se pueden ver en la pestaña *Acciones semánticas*:

```
Regla 1 (línea 5):
  verificarVariable("presion_sistolica") = NUMERO en mmHg
  verificarOperacion(>=, NUMERO, NUMERO) = BOOLEANO
  verificarTipo(condicion) = BOOLEANO
  construirRegla(tipo=REGLA_TRIAGE, condicion=(presion_sistolica >= 180), nivel=URGENTE)
```

---

## 4. Código intermedio (Unidad 2)

Es código para una **máquina de pila**. Las expresiones se traducen recorriendo el AST en postorden, así que cada condición queda en notación polaca inversa.

| Instrucción | Efecto |
|---|---|
| `LOAD v` | apila el valor de la variable `v` (NULO si no se registró) |
| `PUSH c` | apila la constante `c` (número, `VERDADERO` o `FALSO`) |
| `ADD SUB MUL DIV NEG` | aritmética sobre el tope de la pila |
| `GT GE LT LE EQ NE` | comparación; con NULO el resultado es FALSO |
| `AND OR NOT` | lógica booleana |
| `JMPF L` | desapila; si es FALSO salta a `L` |
| `JMP L` | salto incondicional |
| `L:` | etiqueta |
| `SET_GRAVEDAD g` | fija el resultado |
| `HALT` | termina |

Esquema de traducción:

```
SI cond ENTONCES GRAVEDAD g   ⇒   [cond]  JMPF Ln  SET_GRAVEDAD g  HALT  Ln:
SINO GRAVEDAD d               ⇒   SET_GRAVEDAD d  HALT
```

Ejemplo: `SI edad >= 65 ENTONCES GRAVEDAD MODERADA` / `SINO GRAVEDAD LEVE`

```
000  LOAD edad
001  PUSH 65
002  GE
003  JMPF L1
004  SET_GRAVEDAD MODERADA
005  HALT
006  L1:
007  SET_GRAVEDAD LEVE
008  HALT
```

---

## 5. Optimización (Unidad 3)

El optimizador trabaja sobre las instrucciones intermedias y repite sus pasadas hasta que ninguna cambia nada (punto fijo).

### Por qué las optimizaciones conservan el comportamiento

En este lenguaje **ninguna instrucción tiene efectos externos**: `LOAD` solo lee datos de la cita, las operaciones son funciones puras y el único resultado observable es cuál `SET_GRAVEDAD` se alcanza primero. Por lo tanto, una transformación es válida si, para cualquier paciente, se sigue alcanzando el mismo `SET_GRAVEDAD`. Si existiera un comando con efectos (por ejemplo, enviar un correo), no se podría eliminar ni reordenar.

| # | Técnica | Antes | Después | Justificación |
|---|---|---|---|---|
| 1 | Plegado de constantes | `PUSH 60; PUSH 5; ADD` | `PUSH 65` | Solo usa constantes; el resultado es el mismo para todo paciente. |
| 2 | Simplificación algebraica | `x; PUSH VERDADERO; AND` | `x` | `x Y VERDADERO = x`, `x O FALSO = x`, `NO NO x = x`. Las condiciones siempre son VERDADERO o FALSO, nunca NULO. |
| 3 | Salto constante | `PUSH FALSO; JMPF L3` | `JMP L3` | La condición se conoce al compilar. Con `VERDADERO` el salto se elimina. |
| 4 | Código inalcanzable | `JMP L3; SET_GRAVEDAD URGENTE; HALT` | `JMP L3` | Después de `HALT` o `JMP`, ningún salto llega a esas instrucciones. |
| 5 | Etiqueta sin uso | `L3:` | — | Una etiqueta no ejecuta nada. |
| 6 | Regla duplicada | condición de la regla 2 = condición de la regla 1 | se elimina la regla 2 | Si la condición es VERDADERO ya ganó la regla 1; si es FALSO, la 2 tampoco se cumple. |
| 7 | Regla redundante con SINO | última regla asigna `LEVE` y el SINO también | se elimina la regla | Se cumpla o no, el resultado es `LEVE`. |

**Transformación que NO se hace:** `NOT (a >= b)` → `a < b`. Con `a` = NULO, la primera da VERDADERO y la segunda FALSO, así que no son equivalentes.

### Demostración

El ejemplo "Ejemplo con optimizaciones" de la pantalla reduce 4 reglas a 1 regla (más el SINO).

Las pruebas automatizadas generan **400 programas aleatorios** y comparan, con **200 pacientes aleatorios** cada uno, el resultado del código original contra el optimizado (`MotorReglasTest.optimizadorConservaElResultado`).

---

## 6. Máquina virtual (Unidad 4)

`MaquinaVirtual` ejecuta el código optimizado con los datos de la cita. Para cada instrucción:

1. identifica la operación,
2. obtiene los operandos de la pila, de la variable clínica o del argumento,
3. los valida (tipo correcto, variable existente en la tabla, etiqueta existente, nivel válido),
4. ejecuta y avanza el contador de programa,
5. registra el paso en una traza.

Un dato no registrado es **NULO**: la aritmética con NULO da NULO y una comparación con NULO da FALSO. Esto equivale al cálculo original (`sistolica != null && sistolica >= 180`).

```
000  LOAD presion_sistolica       presion_sistolica = 150
001  PUSH 180                     pila: [150, 180]
002  GE                           150 >= 180 = FALSO
003  JMPF L1                      condición FALSO, salta a L1
...
027  SET_GRAVEDAD URGENTE         resultado = URGENTE
```

---

## Integración con la aplicación

- `FallbackEstimacionService.calcularGravedad` ahora le pide la gravedad al motor. Esto afecta tanto al cálculo sin IA como a la validación clínica de la respuesta de la IA (`EstimacionValidadorClinico`).
- Si el motor fallara por cualquier motivo, se usa el cálculo fijo original (`calcularGravedadFija`). La estimación nunca se queda sin respuesta.
- Las reglas por defecto (`ReglasPorDefecto.java`) **equivalen exactamente** al cálculo original. La prueba `reglasPorDefectoEquivalenAlCalculoOriginal` lo verifica en todos los valores frontera y en 200 000 combinaciones aleatorias. Mientras nadie edite las reglas, la app se comporta igual que antes.
- Cada guardado crea una versión nueva en la tabla `reglas_triage` (migración V12). Solo una queda activa. El programa compilado se guarda en memoria y se recompila al guardar.

### Endpoints (rol ADMIN)

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/admin/reglas` | Reglas activas (o las por defecto) |
| POST | `/api/admin/reglas/compilar` | Ejecuta todas las fases y devuelve tokens, AST, tabla de símbolos, acciones semánticas, código intermedio, código optimizado y optimizaciones |
| POST | `/api/admin/reglas/probar` | Compila y ejecuta con signos vitales de ejemplo; devuelve la gravedad y la traza |
| PUT | `/api/admin/reglas` | Guarda y activa; 422 si no compilan |
| POST | `/api/admin/reglas/restaurar` | Reactiva las reglas por defecto |

Las peticiones de ejemplo están en `backend/bruno/Reglas/`.

### Pruebas

```
cd backend
mvnw.cmd test -Dtest=MotorReglasTest
```
