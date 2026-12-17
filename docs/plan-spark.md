# Plan Spark: Firebase sin costo

El equipo decidió el 25 de noviembre no pagar el plan Blaze. Firebase queda en **plan Spark**: solo
Authentication (correo y Google) y Firestore (edición Standard). No se usan Cloud Storage, Cloud
Messaging ni Cloud Functions.

Sin servidor propio, lo que el SRS pedía «en el servidor» lo hacen la app y las **reglas de Firestore**:
la app hace el trabajo y las reglas rechazan cualquier escritura que no cumpla, campo por campo
(RNF-16). Las reglas usan la hora del servidor (`request.time`), no la del teléfono.

## Sprint 1

| Tarjeta | Cómo queda en Spark |
|---|---|
| T-71 Catálogo | Las imágenes van dentro de la app (`assets/catalogo/`), no en Storage. |
| T-51 Código de amigo | La app lo genera y lo reserva en `codigos/{codigo}`; las reglas impiden repetirlo. |
| T-53 Amistades | Quien acepta crea la amistad en las dos cuentas en la misma operación. |
| T-75 Duelos | Las reglas definen las transiciones y los vencimientos de 2 min y 30 s. |
| T-62 Notificaciones | La app escucha Firestore y muestra notificaciones locales; no hay push desde un servidor. |

## Sprint 2

| Tarjeta | Lo que decía el Trello | Cómo queda en Spark |
|---|---|---|
| T-79 Validación de partidas | Función en el servidor | La partida guarda la semilla y el registro de movimientos (T-72). La app la reproduce antes de subirla y las reglas revisan que los puntos salgan de la fórmula, que el tiempo alcance para los movimientos, el límite de Contrarreloj, las pistas y la temporada. Cualquiera puede volver a reproducirla con la semilla. |
| T-80 Ganador y trofeos del duelo | Servidor | La app compara los resultados con las reglas de SRS 3.2.4 y las reglas de Firestore solo dejan cerrar el duelo con el ganador que corresponde a esos resultados. |
| T-83 Puntos y trofeos por temporada | Servidor | Cada jugador suma a su total de la temporada en la misma operación en que sube la partida (o cobra los trofeos del duelo). Las reglas exigen que lo sumado sea exactamente lo de esa partida y que no se cobre dos veces. |
| T-56 Cierre mensual | Tarea programada | Cada mes es un documento distinto (`temporadas/AAAA-MM`). Las reglas solo dejan escribir en el mes actual (hora de Colombia), así al empezar el mes la temporada anterior queda cerrada y archivada sola. |
| T-84 Fotos privadas | Subir a Cloud Storage | Las fotos se quedan solo en el teléfono, en la carpeta privada de la app y separadas por cuenta, como dice el Figma («Se guardan solo en este teléfono»). Nunca salen del teléfono ni entran en las copias de seguridad. |
| T-20 Eliminar cuenta | Borrar también en Storage | Se borran los documentos del jugador en Firestore, sus fotos y datos del teléfono y por último la cuenta de Authentication. |
| T-35 Sin conexión | Sincronizar con el servidor | Las partidas quedan en Room marcadas como pendientes y se suben cuando vuelve la conexión, una sola vez cada una. Si su temporada ya cerró, se guardan pero no suman. |

## Límites del plan gratuito

Firestore Standard en Spark permite 50.000 lecturas, 20.000 escrituras y 20.000 borrados al día, y
1 GiB guardado. Para no pasarse, las pantallas escuchan solo lo necesario y el ranking pide como
mucho los primeros 10 de cada lista.
