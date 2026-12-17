# Pruebas sin conexión y errores de red (T-68)

Requisitos: **RNF-13** (Clásico y Contrarreloj se juegan sin conexión y sus resultados se suben una
sola vez al volver la red) y **RNF-11** (la partida se guarda al salir o pausar y se retoma con
«Continuar»; no aplica a duelos).

## Pruebas automáticas

| Requisito | Prueba | Qué comprueba |
|---|---|---|
| RNF-13 | `SincronizacionTest` (T-35) | Una partida sin conexión de la temporada actual se sube; si la temporada ya cerró, no suma; no suben las del invitado, las de fotos propias, las sin completar ni las alteradas; las de otra cuenta esperan a que esa cuenta inicie sesión. La temporada se cuenta en hora de Colombia. |
| RNF-13 | `androidTest/.../SinConexionTest` | En una base en archivo, como la de la app: las partidas pendientes quedan en orden; la que ya subió no vuelve a estar pendiente; al cerrar y abrir la app la pendiente sigue ahí y no se duplica. |
| RNF-11 | `PausaYGuardadoTest` (T-30) e `InicioViewModelTest` | Al pausar o salir se guarda el tablero, los movimientos y el tiempo; Inicio ofrece «Continuar». |
| RNF-11 | `androidTest/.../SinConexionTest` | La partida en curso sigue en la base después de cerrar y abrir la app. |
| T-59 | `androidTest/.../SinConexionTest` | Un logro se guarda una sola vez por cuenta, aunque se cumpla otra vez sin conexión. |
| Duelo | `PartidaDueloViewModelTest` (T-38 a T-41) | Sin red, mi señal no llega y se ve «Sin conexión · tu jugada se enviará al volver»; el resultado se reintenta solo (1, 2, 4 y 8 s) y se puede reintentar a mano. |

```bash
./gradlew :app:testDebugUnitTest
./gradlew connectedDebugAndroidTest   # con un teléfono o emulador conectado
```

## Casos en el teléfono

Preparación: una cuenta con sesión iniciada que ya haya jugado al menos una vez con red, para que el
catálogo y algunas imágenes queden en la caché.

| # | Pasos | Resultado esperado | Requisito | ¿Pasa? |
|---|---|---|---|---|
| SC-01 | Activar modo avión. Abrir la app. | Abre en Inicio sin errores; la racha y los récords se ven. | RNF-13 | |
| SC-02 | En modo avión, jugar un Clásico 3×3 con una imagen ya descargada. | Se juega completo y se ve 06 Resultado con los puntos. | RNF-13 | |
| SC-03 | En modo avión, jugar un Contrarreloj y terminarlo a tiempo. | Igual que SC-02; si se cumple, se anuncia «Contra el reloj». | RNF-13, RF-46 | |
| SC-04 | En modo avión, jugar con una foto propia de Mis fotos. | Se juega; la partida no suma al ranking (RNF-15). | RNF-13 | |
| SC-05 | En modo avión, elegir una imagen que nunca se descargó. | Se avisa que la imagen necesita conexión; no se queda cargando. | RNF-13 | |
| SC-06 | Desactivar el modo avión con la app abierta. | En menos de un minuto las partidas de SC-02 y SC-03 aparecen en 11 Ranking (Global, mes actual). | RNF-13 | |
| SC-07 | Repetir SC-06: activar y desactivar el modo avión dos veces. | Los puntos del ranking no cambian: cada partida se subió una sola vez. | RNF-13 | |
| SC-08 | Jugar sin conexión el último día del mes y conectar el día 1 del mes siguiente (o cambiar la fecha del teléfono). | La partida no suma a ningún mes: la temporada ya cerró. | RNF-13 | |
| SC-09 | A mitad de una partida, cerrar la app desde recientes. Abrirla de nuevo. | Inicio ofrece «Continuar» con el mismo tablero, movimientos y tiempo. | RNF-11 | |
| SC-10 | Pausar una partida, apagar la pantalla 5 min y volver. | Sigue en pausa con el tiempo detenido. | RNF-11 | |
| SC-11 | Sin conexión, intentar iniciar sesión, buscar un amigo, abrir Ranking, retar a un duelo y guardar «Editar perfil». | Cada pantalla muestra un mensaje de conexión, sin cerrarse ni quedarse cargando. | Errores de red | |
| SC-12 | Durante un duelo, activar el modo avión 10 s y desactivarlo. | Se ve 08c «Sin conexión · tu jugada se enviará al volver»; al volver, el duelo sigue. | RF-28 | |

## Resultados

| Fecha | Equipo | Casos que pasan | Casos que fallan (y tarjeta del arreglo) |
|---|---|---|---|
| | | | |
