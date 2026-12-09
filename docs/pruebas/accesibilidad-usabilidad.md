# Pruebas de accesibilidad y usabilidad (T-67)

Requisitos: **RNF-19** (primer 3×3 sin ayuda en menos de 5 min), **RNF-20** (toques de 44×44 y
contraste AA) y **RNF-07** (Android 9+ y pantallas de 4,7" a 6,9").

## Pruebas automáticas

| Requisito | Prueba | Qué comprueba |
|---|---|---|
| RNF-20 contraste | `app/src/test/.../calidad/ContrasteTest` | Texto principal y secundario, botones, enlaces, errores y estados del duelo cumplen 4.5:1 sobre el fondo y las tarjetas. |
| RNF-20 tamaño | `app/src/androidTest/.../calidad/TamanoTactilTest` | Encabezado, selector de avatar, casillas y botones tienen un área táctil de 44×44 dp o más. Se corre con `./gradlew connectedDebugAndroidTest`. |
| TalkBack | `app/src/androidTest/.../calidad/TableroAccesibleTest` | Cada pieza dice su número, fila y columna; solo las que se pueden mover tienen la acción «Mover», y esa acción mueve la pieza. |

### Lo que se corrigió con estas pruebas

- **Ganaste, Perdiste y Empate**, la cabecera del resultado (09) y los estados de la sala usaban
  verde, rojo y naranja claros, con un contraste entre 2:1 y 3,2:1. Ahora el texto usa `VerdeTexto`,
  `RojoTexto` y `NaranjaTexto`, que pasan de 4.5:1. Los tonos claros del Figma quedan para puntos,
  barras y bordes, donde basta 3:1.
- **El rojo de error** (`RojoError`) pasó de `#E0384C` (4,3:1) a `#C42B3F` (5,6:1).
- **Los colores para elegir avatar** en «Editar perfil» medían 34 dp. Ahora miden 44 dp y van en dos
  filas de 4, para que quepan en una pantalla de 4,7".
- **El tablero** era un solo dibujo sin etiquetas, así que no se podía jugar con TalkBack. Ahora cada
  pieza tiene su descripción y la acción «Mover».

## Revisión con Accessibility Scanner

1. Instalar **Accessibility Scanner** (Google) en el teléfono y activarlo.
2. Recorrer estas pantallas y tocar el botón del Scanner en cada una: 01 Login, 02 Registro,
   03 Inicio, 04 Modos, 05 Partida, 06 Resultado, 07 Sala, 08 Duelo, 09 Resultado VS, 10 Perfil,
   Editar perfil, 11 Ranking, 12 Amigos, 14 Configuración y Mis duelos.
3. Anotar cada aviso de **tamaño del objetivo táctil** o **contraste**. Los de «etiqueta del
   elemento» se revisan también, aunque RNF-20 no los pide.

| Pantalla | Avisos | Corregido en |
|---|---|---|
| | | |

## TalkBack (revisión rápida)

Con TalkBack activo, en 05 Partida cada pieza dice «Pieza 8, fila 3, columna 2» y si se puede mover;
con doble toque se mueve. En 08 Duelo, la
tarjeta «Actividad del rival» se anuncia sola cuando cambia, sin tener que tocarla. En 09 Resultado
VS y en 06 Resultado se anuncia el logro desbloqueado.

## RNF-07 · Equipos y pantallas

| Equipo o emulador | Android | Pantalla | ¿Se ve todo sin cortes? | Notas |
|---|---|---|---|---|
| Emulador 4,7" (Nexus 4 o similar, 768×1280) | 9 (API 28) | 4,7" | | |
| Emulador `Puzzle_Pixel` | 16 | 6,3" | | |
| Teléfono de un integrante | | | | |
| Emulador 6,9" (Pixel 9 Pro XL o similar) | 15 | 6,8"–6,9" | | |

En cada uno, revisar: 02 Registro con el teclado abierto, 05 Partida en 5×5, 08 Duelo, 09 Resultado
VS, 10 Perfil (con logros e historial) y 11 Ranking.

## RNF-19 · Prueba con usuarios

Seguir `docs/prueba-usabilidad.md` (T-09), pero con la **app instalada** en lugar del prototipo de
Figma: 5 personas que no conozcan el proyecto y la tarea 3 («Arma el puzzle hasta terminarlo»).
Se cumple si al menos 4 de 5 lo terminan sin ayuda en menos de 5 minutos.

| # | Edad aprox. | ¿Terminó sin ayuda? | Tiempo | Dónde dudó |
|---|---|---|---|---|
| 1 | | | | |
| 2 | | | | |
| 3 | | | | |
| 4 | | | | |
| 5 | | | | |
