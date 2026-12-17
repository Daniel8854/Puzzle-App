# Licencias de imágenes, avatares y sonidos

| Recurso | Autor | Origen | Licencia |
|---|---|---|---|
| Imágenes incluidas (`app/src/main/assets/catalogo/*.jpg`) | Equipo Puzzle Univalle | Generadas por código | Propia |
| Avatares (`res/drawable/avatar_1..8.xml`) | Equipo Puzzle Univalle | Diseño propio | Propia |
| Sonidos (`res/raw/sonido_*.wav`) | Equipo Puzzle Univalle | Sintetizados por código | Propia |

## Imágenes en línea (API de Pixabay)

La pestaña «En línea» de Elegir imagen usa la API de Pixabay (https://pixabay.com/api/docs/). Las imágenes que el
jugador elige se guardan en el teléfono (hasta 40) y se muestran con el crédito «Imágenes de Pixabay». La clave de la
API es personal de cada integrante y vive en `local.properties`.

## Catálogo (Pixabay)

Las imágenes del catálogo salen de Pixabay (Pixabay Content License: uso libre, sin atribución obligatoria, pero la registramos igual).
Cada una se anota en `herramientas/catalogo/catalogo.json` con su autor y enlace, y `preparar.js` la deja dentro de la app (`assets/catalogo/`).

| Título | Autor | Enlace |
|---|---|---|
| (se llena al elegir las imágenes) | | |
