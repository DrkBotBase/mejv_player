<div align="center">

<img src="design/mejv-logo.png" width="140" alt="MEJV Player">

# MEJV Player

**Tu música, refractada.**<br>
Un cliente gratuito de YouTube Music para móviles y TV Android, construido sobre [Prism](https://github.com/Yigder/Prism).

<sub>[English](README.md) · Español</sub>

[![Última versión](https://img.shields.io/github/v/release/DrkBotBase/mejv_player?label=descargar&color=7c4dff)](../../releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84?logo=android&logoColor=white)
[![Licencia: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue)](LICENSE)

### [⬇ Descargar MEJVPlayer.apk](../../releases/latest/download/MEJVPlayer.apk)

[Sitio web](https://mejv.pro/player) · [Código fuente](https://github.com/DrkBotBase/mejv_player) · [Todos los cambios](CHANGELOG.md)

</div>

MEJV Player es un fork independiente y modificado de Prism. Conserva las funciones de Prism (letras palabra por
palabra, mixes en el dispositivo, Sing, modo DJ, Replay, Android Auto y más) y sus temas basados en Looks, con su
propio nombre y paquete.

**Esta es una app no oficial.** No está afiliada, respaldada ni conectada con Google, YouTube, YouTube Music ni el
proyecto Prism. Todas las marcas pertenecen a sus dueños.

## Capturas

<table>
  <tr>
    <td align="center"><img src="screenshots/mejv_home.jpg" width="230" alt="Inicio"><br><sub>Inicio</sub></td>
    <td align="center"><img src="screenshots/mejv_player_audio.jpg" width="230" alt="Reproductor"><br><sub>Reproductor</sub></td>
    <td align="center"><img src="screenshots/mejv_player_video.jpg" width="230" alt="Vídeo"><br><sub>Vídeo</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/mejv_lyric.jpg" width="230" alt="Letras"><br><sub>Letras</sub></td>
    <td align="center"><img src="screenshots/mejv_import_playlist.jpg" width="230" alt="Importar playlist"><br><sub>Importar playlist</sub></td>
    <td align="center"><img src="screenshots/mejv_music_recognition.jpg" width="230" alt="Reconocimiento"><br><sub>Reconocimiento</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/mejv_rewind.jpg" width="230" alt="Replay"><br><sub>Replay</sub></td>
    <td align="center"><img src="screenshots/tv-home.jpg" width="230" alt="Inicio en Android TV"><br><sub>Android TV</sub></td>
    <td align="center"><img src="screenshots/tv-player.jpg" width="230" alt="Reproductor en Android TV"><br><sub>Reproductor de TV</sub></td>
  </tr>
</table>

## Novedades en 2.0.0

- **Escucha desde un navegador.** La página de MEJV Connect tiene un reproductor **Listen here**: el teléfono sigue con la canción (silenciado) y el navegador reproduce el mismo audio por la red local, con su propio progreso, play/pausa, anterior/siguiente y un interruptor para silenciar el teléfono. Funciona en un PC o un iPhone en la misma Wi-Fi.
- **MEJV Pro.** Prueba de 7 días y luego un desbloqueo de pago único: clave atada al dispositivo, hasta 3 dispositivos, comprobación sin conexión, renovación silenciosa y opción de liberar un dispositivo. Ajustes → MEJV Pro. La TV tiene el mismo desbloqueo.
- La imagen de compartir se guarda como `mejv-share.png`.

## Novedades en 1.0.2

- **Prueba de 7 días y luego desbloqueo de pago único de 5 USD.** La prueba la lleva el servidor de MEJV, una por dispositivo, así que reinstalar la app no la reinicia. Después, se activa una clave en MEJV Pro.
- **MEJV Pro** (Ajustes → MEJV Pro): días restantes, dispositivos en uso (3 por compra) y la opción de liberar este dispositivo para usar la clave en otro. La clave se comprueba sin conexión con un token firmado y se renueva en silencio.
- La TV tiene el mismo desbloqueo, con QR para comprar y la clave escrita con el mando.
- Comprar abre `mejv.pro/shop`.
- El código sigue siendo libre bajo la GPL; comprar el APK oficial apoya el proyecto.

## Novedades en 1.0.1

- **Importa una playlist de Spotify desde su enlace**, sin cuenta: Biblioteca → Importar playlists → Desde un enlace.
- El enlace se envía a la API de MEJV en `mejv.pro` para leer los metadatos públicos de la playlist (nombre, canciones,
  artistas y duraciones). No se envía nada sobre ti y no se usa el inicio de sesión de Spotify. La API lee la página
  pública de embed de Spotify y nunca devuelve un enlace de audio.
- Cada canción se busca en YouTube Music y las coincidencias se guardan como playlist de MEJV. Solo se guardan las
  coincidencias seguras; el resumen lista las canciones por revisar y las no encontradas.
- El embed público de Spotify envía como máximo 100 canciones, así que una playlist más larga se importa solo en parte,
  y la app avisa cuando puede estar truncada.

## Instalar

1. Descarga **[MEJVPlayer.apk](../../releases/latest/download/MEJVPlayer.apk)** en tu móvil (Android 8.0 o superior).
2. Ábrelo y permite las instalaciones desde tu navegador o gestor de archivos.

En Android TV o Google TV, instala la app **Downloader** e introduce el código **1180023**. También puedes abrir el
instalador de TV desde el móvil (Ajustes → Altavoces, TVs y navegador) y escribir la dirección que muestra en el
navegador o Downloader de la TV.

**Si Play Protect dice que la app no es segura**, es el aviso normal de cualquier app instalada fuera de Play Store: el
paquete es nuevo y Google todavía no tiene historial de descargas. Toca **Más detalles → Instalar de todos modos**. El
APK está compilado a partir del código de este repositorio y cada versión publica su SHA-256. Las actualizaciones
firmadas con la misma clave se instalan sin el aviso.

## Apoyar

MEJV Player es gratis y no tiene anuncios. Si te resulta útil, puedes ayudar a que siga adelante:

- [Ko-fi](https://ko-fi.com/mejv_)
- [PayPal](https://www.paypal.com/donate/?business=marziosincro%40gmail.com&currency_code=USD) (también desde Colombia)

## Licencia y atribución

MEJV Player es software libre bajo la **GNU General Public License v3.0 o posterior** (ver [LICENSE](LICENSE)).

- Trabajo original: Prism, Copyright (C) 2026 Yigder, https://github.com/Yigder/Prism
- Modificaciones de MEJV Player: Copyright (C) 2026 los colaboradores de MEJV Player

Al ser un fork distribuido bajo la GPL, el código fuente completo de MEJV Player está disponible en este repositorio.
Los archivos modificados conservan sus avisos de copyright originales, y este proyecto se distribuye sin garantía.
