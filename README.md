# Puzzle — Univalle

App Android de rompecabezas deslizante (3×3, 4×4 y 5×5) con modos Clásico, Contrarreloj, Mis fotos y Duelo VS.
Proyecto del curso de Desarrollo de Aplicaciones Móviles, Universidad del Valle.

## Equipo

- Daniel Hernández Ramírez
- Jhon Sebastián Londoño
- Joseph Lerma
- Juan David Agudelo
- Jorman Alexis Botero Gaviria

Las tareas se reparten en el tablero de Trello; cada tarjeta va en su rama `feature/T-XX-...` desde `develop` y entra por PR revisado.

- Repositorio: https://github.com/Daniel8854/Puzzle-App
- Tablero: https://trello.com/b/tdm4XrDy/puzzle-univalle
- Diseño: https://www.figma.com/design/CWRLAkvJDLQRWRzQkH1QgX

## Tecnologías

- Kotlin + Jetpack Compose (Material 3), arquitectura MVVM (pantalla → ViewModel con `StateFlow` → repositorio)
- Navigation Compose
- Room + DataStore (datos locales y modo sin conexión)
- Firebase en plan Spark, sin costo: Authentication (correo y Google) y Firestore (ver `docs/plan-spark.md`)
- Pruebas unitarias con JUnit

## Estructura

```
app/         Android (MVVM)
  ui/        Pantallas Compose y sus ViewModels
  dominio/   Reglas y modelos de la app
  datos/     Repositorios (Room, DataStore y Firebase)
motor/       Lógica pura del puzzle (sin Android), probada con JUnit
```

Regla MVVM del equipo: una pantalla nunca crea repositorios ni lanza corrutinas por su cuenta;
dibuja el estado que expone su ViewModel y le avisa de las acciones del usuario.

## Cómo abrir el proyecto

1. Instalar Android Studio (versión reciente) con el SDK de Android 37.
2. `File → Open` y elegir la carpeta del repositorio.
3. Esperar a que Gradle sincronice. Android Studio crea `local.properties` solo (no se sube al repositorio).
4. Ejecutar la configuración `app` en un emulador o teléfono.

### Imágenes en línea (Pixabay)

Al elegir imagen (modos y duelos) hay una pestaña «En línea» con fotos de Pixabay. Necesita una clave
gratuita: créala en <https://pixabay.com/api/docs/> y agrégala en `local.properties` (no se sube al repositorio):

```
PIXABAY_API_KEY=tu_clave_aqui
```

También se lee de la variable de entorno `PIXABAY_API_KEY`. Sin clave la app funciona igual con las
imágenes incluidas y con las fotos propias; la pestaña «En línea» solo avisa que falta la clave.

### Firebase (cuando se configure en T-13)

El archivo `app/google-services.json` **no se sube** al repositorio. Cada integrante lo descarga desde
la consola de Firebase (Configuración del proyecto → Tus apps → Android) y lo copia en la carpeta `app/`.

## Pruebas

```
./gradlew test
```

## Flujo de trabajo

- Git Flow: `main` (entregas), `develop` (integración) y una rama `feature/T-XX-descripcion-corta` por tarjeta de Trello, creada desde `develop`.
- Commits en español con el ID de la tarjeta: `T-24: mover pieza adyacente a la vacía`.
- Todo entra a `develop` por Pull Request revisado por otro integrante; `main` recibe `develop` al cerrar cada sprint.
- Antes de abrir un PR: el proyecto compila y pasan las pruebas.
