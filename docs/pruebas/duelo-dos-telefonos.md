# Pruebas de duelo en dos teléfonos (T-76)

Requisitos: **RF-23 a RF-32**, **RNF-03** (avance del rival en menos de 1 s) y **RNF-12** (señal de
vida y desconexión). Las reglas del duelo ya tienen pruebas automáticas (`npm test` en
`pruebas-reglas/` y `PartidaDueloViewModelTest`); aquí se prueba el duelo de verdad, con red real.

## Preparación

- Dos teléfonos (o un teléfono y el emulador) con el mismo APK, **A** y **B**, cada uno con su cuenta.
- A y B son amigos (12 Amigos → código de amigo).
- Las reglas desplegadas: `firebase deploy --only firestore`.
- Un tercer teléfono o una cámara para grabar las dos pantallas a la vez (para RNF-03).

## Casos

| # | Pasos | Resultado esperado | Requisito | ¿Pasa? |
|---|---|---|---|---|
| D-01 | A: Duelos → Nuevo duelo → elige a B y 4×4. | B ve el desafío en Mis duelos (y el aviso con la app abierta). A lo ve en «Enviados». | RF-23 | |
| D-02 | B no responde durante 2 min. | El desafío se cancela solo en los dos teléfonos. | RF-24 | |
| D-03 | A reta otra vez; B rechaza. | A ve «Rechazado». | RF-24 | |
| D-04 | A reta; B acepta; los dos tocan «Listo». | Los dos pasan a la cuenta regresiva y ven **el mismo tablero** con la misma imagen. | RF-25, RF-26 | |
| D-05 | Durante el duelo, A mueve piezas. Grabar las dos pantallas. | En B, la tarjeta «Actividad del rival» y la barra de A cambian **en menos de 1 s** (contar cuadros del video). | RF-27, RNF-03 | |
| D-06 | A pone el teléfono en modo avión 8 s y lo quita. | A ve 08c «Sin conexión». B ve 08b «Rival sin conexión · duelo continúa» con «Esperando rival · N s». Al volver A, el duelo sigue. | RF-28, RNF-12 | |
| D-07 | A pone el modo avión y no lo quita. | A los 20 s (5 s sin señal y 15 s de espera) B gana por abandono y recibe 30 trofeos. | RF-29, RNF-12 | |
| D-08 | A manda la app a segundo plano 25 s. | Igual que D-07: cuenta como desconexión. | RNF-12 | |
| D-09 | Los dos ponen el modo avión a la vez más de 20 s. | El duelo se cancela sin ganador ni trofeos. | RF-29 | |
| D-10 | A toca «Abandonar duelo». | B gana por abandono; A ve el resultado sin trofeos. | RF-29 | |
| D-11 | Los dos completan el puzzle. | Gana quien tenga más puntos; con los mismos puntos, quien tardó menos. Los dos ven el mismo ganador en 09. | RF-30 | |
| D-12 | Solo A completa; B se queda sin tiempo. | Gana A aunque B tenga más piezas. | RF-30 | |
| D-13 | Al terminar, revisar 09 en los dos. | Desglose de tiempo, movimientos, pistas y puntos de ambos; el estado pasa de «Validando» a «✓ Confirmado»; trofeos: 30 al ganador, 10 en empate. | RF-31, RNF-16 | |
| D-14 | En 09, A toca «Pedir revancha». | B recibe un desafío nuevo con la misma dificultad. | RF-31 | |
| D-15 | A y B: Duelos → «Rival al azar» con la misma dificultad, casi a la vez. | Se emparejan en menos de 30 s y entran a la sala, aunque no sean amigos (probar con una cuenta C que no sea amiga). | RF-32 | |
| D-16 | Solo A busca un rival al azar. | A los 30 s se avisa que no hubo rival y se puede reintentar. | RF-32 | |
| D-17 | Después de D-11 a D-13: abrir 10 Perfil y 11 Ranking → Duelos VS. | «Últimos duelos» muestra el duelo con su marcador; las victorias VS y los trofeos del mes coinciden. | RF-45, RF-47, RF-42 | |

## Resultados

| Fecha | Teléfono A | Teléfono B | Red | Casos que pasan | Fallos (y tarjeta del arreglo) |
|---|---|---|---|---|---|
| | | | | | |

Para D-05, anotar los tiempos medidos (en ms) de 5 movimientos:

| Movimiento | 1 | 2 | 3 | 4 | 5 | Promedio |
|---|---|---|---|---|---|---|
| Retraso en B | | | | | | |
