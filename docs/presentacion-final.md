# Presentación final · guion (T-69)

Duración sugerida: **15 minutos** y 5 de preguntas. Cada integrante presenta la parte que construyó.
Las diapositivas se arman en la herramienta que el equipo prefiera, a partir de este guion; las
capturas salen del Figma (pantallas numeradas) o de la app.

| # | Diapositiva | Contenido | Quién | Min |
|---|---|---|---|---|
| 1 | Portada | Puzzle Univalle · curso · integrantes · fecha | Daniel | 0,5 |
| 2 | El problema y la idea | Rompecabezas deslizante para jugar solo, sin conexión, y en duelos en vivo con amigos | Daniel | 1 |
| 3 | Requisitos | Resumen del SRS: épicas (cuenta, juego, duelo, amigos y ranking, perfil, calidad) y RF/RNF de prioridad Alta | Daniel | 1 |
| 4 | Diseño | Figma: flujo principal 01 → 03 → 05 → 06 y flujo de duelo 07 → 08 → 09; matriz Figma–SRS (`docs/matriz-figma-srs.md`) | Joseph | 1,5 |
| 5 | Arquitectura | Kotlin + Jetpack Compose, MVVM con StateFlow, Room y DataStore en el teléfono, Firebase Auth y Firestore. Módulo `motor` sin Android | Joseph | 1,5 |
| 6 | Plan Spark | Sin servidor: la app hace el trabajo y las reglas de Firestore lo validan con la hora del servidor (`docs/plan-spark.md`) | Jorman | 1,5 |
| 7 | Demo 1 · Juego | En vivo: Clásico 3×3, pista, pausa, resultado, logro; modo avión y sincronización | Jorman | 2 |
| 8 | Demo 2 · Duelo | En vivo con dos teléfonos: reto, sala, avance del rival, desconexión de 15 s, resultado y revancha | Juan | 2,5 |
| 9 | Ranking y perfil | Temporadas mensuales, Global, Amigos y Duelos VS; perfil, historial y editar perfil | Juan | 1 |
| 10 | Calidad | Pruebas: unitarias, de reglas en el emulador, instrumentadas; rendimiento, accesibilidad (contraste AA, TalkBack), sin conexión, privacidad. Cifras finales del CI | Jhon | 1,5 |
| 11 | Gestión | Scrum en 3 sprints, Trello (tarjeta → rama → PR revisado por otro integrante, RNF-22), aportes de cada uno | Jhon | 1 |
| 12 | Cierre | Qué aprendimos, qué quedó pendiente y cómo seguiría | Todos | 1 |

## Datos para la diapositiva 10

Actualizar con los números del último `develop` antes de presentar:

```bash
./gradlew :motor:test :app:testDebugUnitTest      # pruebas unitarias
cd pruebas-reglas && npm test                      # reglas de Firestore (emulador)
./gradlew connectedDebugAndroidTest                # instrumentadas (teléfono o emulador)
```

Al cerrar el Sprint 3 (rama de trabajo, 4 de diciembre de 2026) había 389 pruebas unitarias, 66 de
reglas y 7 instrumentadas, todas pasando.

## Demo: lista de verificación

- [ ] Dos teléfonos cargados, con la app instalada y una cuenta cada uno; son amigos entre sí.
- [ ] Reglas desplegadas (`firebase deploy --only firestore`).
- [ ] Wi-Fi del salón probado; plan B: datos móviles en los dos teléfonos.
- [ ] Una partida ya jugada sin conexión, para mostrar la sincronización.
- [ ] Video de respaldo de las dos demos por si falla la red.
- [ ] Pantalla del teléfono proyectada (scrcpy o la función de duplicar pantalla).

## Entregables del proyecto final

- Repositorio con `main` actualizado desde `develop` y el historial de PR revisados.
- APK de release.
- SRS, Figma y este manual (`docs/manual-usuario.md`).
- Resultados de las pruebas de `docs/pruebas/` con sus tablas llenas.
