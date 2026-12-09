# Pruebas de privacidad y seguridad (T-77)

Requisitos: **RNF-14** (contraseñas), **RNF-15** (fotos propias privadas), **RNF-17** (Ley 1581 de
2012), **RNF-18** (HTTPS) y **RF-07** (eliminar la cuenta).

## Pruebas automáticas

| Requisito | Prueba | Qué comprueba |
|---|---|---|
| RNF-14 | `pruebas-reglas` · «ninguna contraseña se guarda en la base» | Las reglas rechazan un campo de contraseña en el perfil y en los datos privados. Los datos privados solo aceptan correo y consentimiento. |
| RNF-14 | `ConfiguracionSeguraTest` | Ningún archivo de la app escribe un campo `contrasena`, `password` o `clave`. La contraseña la guarda Firebase Authentication, que usa hash con sal, y quien entra con Google no tiene contraseña. |
| RNF-15 | `pruebas-reglas` · «las fotos propias no se suben a la nube» | No existe ninguna colección donde subir fotos; solo se acepta la miniatura del avatar (T-58), de 24.000 caracteres como máximo. |
| RNF-15 | `pruebas-reglas` · «no cuentan fotos propias» (T-79) | Una partida con una foto propia no sube al ranking. |
| RNF-15 | `ConfiguracionSeguraTest` | La carpeta de fotos queda fuera de las copias de seguridad de Android. |
| RNF-15 | `androidTest/.../BaseDatosPuzzleTest` | Dos cuentas en el mismo teléfono no ven las fotos ni los datos de la otra. |
| RNF-17 | `AvisoPrivacidadTest` (T-16) | No hay registro sin aceptar el aviso y declarar la mayoría de edad. |
| RNF-18 | `ConfiguracionSeguraTest` | El manifiesto usa la configuración de red que bloquea el tráfico sin cifrar, sin excepciones por dominio. |
| RF-07 | `pruebas-reglas` · «Eliminar cuenta» (T-20) | Quien elimina su cuenta borra perfil, nombre, código, amistades, solicitudes, totales y marcas, y nadie más puede borrarlos. |
| General | `pruebas-reglas` · «cada uno solo lee sus datos privados», «lo que no tiene regla está cerrado» | Nadie lee los datos privados de otro, ni sin sesión; cualquier ruta sin regla está cerrada. |

### Lo que se corrigió con estas pruebas

Los datos privados (`usuarios/{uid}/privado`) aceptaban cualquier campo de su dueño. Ahora solo aceptan
`correo`, `avisoVersion`, `avisoAceptadoEn` y `mayorDeEdad`. **Hay que desplegar las reglas**
(`firebase deploy --only firestore`).

## Casos en el teléfono

| # | Pasos | Resultado esperado | Requisito | ¿Pasa? |
|---|---|---|---|---|
| PS-01 | Consola de Firebase → Firestore: revisar `usuarios/{uid}` y `privado/datos` de una cuenta de prueba. | No hay ningún campo de contraseña. | RNF-14 | |
| PS-02 | Consola de Firebase → Authentication. | Las cuentas de correo existen ahí; la consola no muestra contraseñas. | RNF-14 | |
| PS-03 | Agregar una foto en Mis fotos con la cuenta A. Iniciar sesión con B en el mismo teléfono. | B no ve la foto de A. | RNF-15 | |
| PS-04 | Jugar un duelo y un ranking con A después de agregar fotos. | Las fotos propias no aparecen como imagen del duelo ni del ranking. | RNF-15 | |
| PS-05 | Abrir Registro y tratar de crear la cuenta sin aceptar el aviso. | No deja continuar; el aviso se puede leer completo. | RNF-17 | |
| PS-06 | Configuración → Aviso de privacidad. | Se abre el mismo aviso aceptado al registrarse. | RNF-17 | |
| PS-07 | Configuración → Eliminar cuenta, con confirmación. | Vuelve al inicio de sesión; con esa cuenta ya no se puede entrar; su nombre no aparece en el ranking ni en la lista de amigos de B; sus fotos ya no están en el teléfono. | RF-07 | |
| PS-08 | Capturar el tráfico del emulador (Android Studio → *Network Inspector*, o un proxy) mientras se inicia sesión y se juega. | Todas las peticiones son HTTPS; no hay ninguna HTTP. | RNF-18 | |

## Resultados

| Fecha | Equipo | Casos que pasan | Fallos (y tarjeta del arreglo) |
|---|---|---|---|
| | | | |
