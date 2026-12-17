# Pruebas de rendimiento (T-66)

Requisitos: **RNF-01** a **RNF-05**. Cada uno tiene una parte automática (se corre en cada PR) y una
medición en un teléfono de gama media que se anota en la tabla de resultados.

## Pruebas automáticas

| Requisito | Prueba | Qué comprueba |
|---|---|---|
| RNF-01 | `motor/.../RendimientoMotorTest` | Un movimiento en 5×5 tarda menos de 1 ms en promedio (20.000 movimientos). El presupuesto es de 100 ms, así que casi todo queda para el dibujo. |
| RNF-02 | `motor/.../RendimientoMotorTest` | Generar y mezclar un 5×5 tarda menos de 50 ms en el peor de 100 casos. El resto de los 2 s es para descargar la imagen. |
| RNF-03 | `PartidaDueloViewModelTest` (T-39) | El avance se envía como mucho cada 300 ms (`ActividadRival.ENVIO_MIN_MS`). Con la latencia de Firestore queda por debajo de 1 s. |
| RNF-05 | `CompresionTest` (T-48) | Toda foto queda con su lado mayor en 1080 px como máximo y con 500 KB o menos. |

```bash
./gradlew :motor:test :app:testDebugUnitTest
```

## Mediciones en el teléfono

Usar un equipo de gama media con Android 9 o superior, con el APK **release** (`./gradlew assembleRelease`).
El emulador sirve para practicar, pero sus números no cuentan para el criterio.

### RNF-01 · 100 ms por movimiento y 60 fps

1. En Android Studio: *Profiler* → *CPU* → *System Trace*, con la app abierta en un 5×5.
2. Mover 20 piezas seguidas.
3. En el trazo, revisar en *Frames* que ningún cuadro pase de 16,7 ms. En *Interaction* el toque debe
   llegar al cuadro siguiente en menos de 100 ms.
4. También se puede usar *Opciones de desarrollador* → *Representación GPU del perfil* → «En pantalla
   como barras»: ninguna barra debe pasar la línea verde.

### RNF-02 · Tablero en menos de 2 s en 4G

1. Borrar la caché de imágenes (Configuración → Almacenamiento → Borrar caché) para forzar la descarga.
2. Limitar la red: en el emulador `-netspeed lte`. En un teléfono, usar datos móviles 4G reales.
3. Grabar la pantalla y contar desde el toque en «Jugar» hasta el tablero mezclado.
4. Repetir 5 veces con imágenes distintas y anotar el promedio.

### RNF-03 · Avance del rival en menos de 1 s

Se mide en la prueba de dos teléfonos (`duelo-dos-telefonos.md`, caso D-05).

### RNF-04 · Splash a Inicio en menos de 3 s

La pantalla de Inicio avisa «pantalla lista» con `ReportDrawn()`. Con una sesión ya iniciada:

```bash
adb shell am force-stop co.edu.univalle.puzzle
adb logcat -c
adb shell am start -W -n co.edu.univalle.puzzle/.MainActivity
adb logcat -d | grep "Fully drawn"
```

`TotalTime` es el tiempo hasta el primer cuadro (la splash). «Fully drawn» es el tiempo hasta ver Inicio.
Repetir 5 veces y promediar «Fully drawn».

### RNF-05 · Fotos de 1080 px y 500 KB como máximo

Tomar una foto con la cámara en máxima resolución y agregarla en Mis fotos. Después:

```bash
adb shell run-as co.edu.univalle.puzzle ls -l files/fotos
```

Ningún archivo debe pasar de 512.000 bytes.

## Resultados

| Requisito | Equipo | Mediciones | Promedio | ¿Cumple? |
|---|---|---|---|---|
| RNF-01 | | | | |
| RNF-02 | | | | |
| RNF-03 | | | | |
| RNF-04 | | | | |
| RNF-05 | | | | |

Referencia del emulador `Puzzle_Pixel` (Android 16, GPU por software, sin cuenta iniciada), del
4 de diciembre de 2026: primer cuadro (`TotalTime`) en 2.964, 2.637, 2.404, 2.297 y 2.354 ms, unos
2,53 s en promedio. No reemplaza la medición en un teléfono de gama media.
