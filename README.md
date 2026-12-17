<div align="center">

<img src="design/mejv-logo.png" width="140" alt="MEJV Player">

# MEJV Player

**Your music, refracted.**<br>
A free YouTube Music client for Android phones and TVs, built on [Prism](https://github.com/Yigder/Prism).

<sub>English · [Español](README.es.md)</sub>

[![Latest release](https://img.shields.io/github/v/release/DrkBotBase/mejv_player?label=download&color=7c4dff)](../../releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84?logo=android&logoColor=white)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue)](LICENSE)

### [⬇ Download MEJVPlayer.apk](../../releases/latest/download/MEJVPlayer.apk)

[Website](https://mejv.pro/player) · [Source](https://github.com/DrkBotBase/mejv_player) · [All changes](CHANGELOG.md)

</div>

MEJV Player is an independent, modified fork of Prism. It keeps Prism's features (lyrics word by word, on-device
mixes, Sing, DJ mode, Replay, Android Auto and more) and its Look-based theming, under its own name and package.

**This is an unofficial app.** It is not affiliated with, endorsed by, or connected to Google, YouTube, YouTube Music,
or the Prism project. All trademarks belong to their owners.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="screenshots/mejv_home.jpg" width="230" alt="Home"><br><sub>Home</sub></td>
    <td align="center"><img src="screenshots/mejv_player_audio.jpg" width="230" alt="Player"><br><sub>Player</sub></td>
    <td align="center"><img src="screenshots/mejv_player_video.jpg" width="230" alt="Video"><br><sub>Video</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/mejv_lyric.jpg" width="230" alt="Lyrics"><br><sub>Lyrics</sub></td>
    <td align="center"><img src="screenshots/mejv_import_playlist.jpg" width="230" alt="Import a playlist"><br><sub>Import a playlist</sub></td>
    <td align="center"><img src="screenshots/mejv_music_recognition.jpg" width="230" alt="Recognition"><br><sub>Recognition</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/mejv_rewind.jpg" width="230" alt="Replay"><br><sub>Replay</sub></td>
    <td align="center"><img src="screenshots/tv-home.jpg" width="230" alt="Android TV home"><br><sub>Android TV</sub></td>
    <td align="center"><img src="screenshots/tv-player.jpg" width="230" alt="Android TV player"><br><sub>Android TV player</sub></td>
  </tr>
</table>

## What's new in 2.0.0

- **Listen from a browser.** MEJV Connect's page has a **Listen here** player: the phone keeps the song going (muted) and the browser plays the same audio over the local network, with its own progress, play/pause, previous/next and a switch to mute the phone. It works on a PC or an iPhone on the same Wi-Fi.
- **MEJV Pro.** A 7-day trial, then a one-time unlock: a key bound to the device, up to 3 devices, checked offline, renewed quietly and with the option to free a device. Settings → MEJV Pro. The TV has the same unlock.
- The share image is saved as `mejv-share.png`.

## What's new in 1.0.2

- **A 7-day trial, then a one-time US$5 unlock.** The trial is kept by MEJV's server, one per device, so reinstalling the app doesn't start it again. After it, activate a licence key in MEJV Pro.
- **MEJV Pro** (Settings → MEJV Pro): the days left, the devices in use (3 per purchase) and the option to free this device to use the key on another one. The key is checked offline with a signed token and renewed quietly.
- The TV has the same unlock, with a QR to buy and the key typed with the remote.
- Buying opens `mejv.pro/shop`.
- The source stays free under the GPL; buying the official APK supports the project.

## What's new in 1.0.1

- **Import a Spotify playlist from its link**, no account needed: Library → Import playlists → From a link.
- The link is sent to MEJV's API at `mejv.pro` to read the playlist's public metadata (name, songs, artists and
  lengths). Nothing about you is sent, and no Spotify sign-in is used. The API reads Spotify's public embed page and
  never returns an audio link.
- Each song is looked up on YouTube Music and the matches are saved as a MEJV playlist. Only sure matches are saved;
  the summary lists the songs to review and the ones not found.
- Spotify's public embed sends at most 100 songs, so a longer playlist is imported only in part, and the app says when
  it may be truncated.

## Install

1. Download **[MEJVPlayer.apk](../../releases/latest/download/MEJVPlayer.apk)** on your phone (Android 8.0 or newer).
2. Open it and allow installs from your browser or file manager.

On Android TV or Google TV, install the **Downloader** app and enter code **1180023**. You can also open the TV
installer from your phone (Settings → Speakers, TVs & browser) and type the address it shows into the TV's browser or
Downloader app.

**If Play Protect says the app isn't safe**, that's the normal warning for any app installed outside Play Store: this
package is new, so Google has no download history for it yet. Tap **More details → Install anyway**. The APK is built
from this repository's source, and every release publishes its SHA-256. Updates signed with the same key install
without the warning.

## Support

MEJV Player is free and has no ads. If it's useful to you, you can help keep it going:

- [Ko-fi](https://ko-fi.com/mejv_)
- [PayPal](https://www.paypal.com/donate/?business=marziosincro%40gmail.com&currency_code=USD) (also from Colombia)

## License and attribution

MEJV Player is free software under the **GNU General Public License v3.0 or later** (see [LICENSE](LICENSE)).

- Original work: Prism, Copyright (C) 2026 Yigder, https://github.com/Yigder/Prism
- Modifications for MEJV Player: Copyright (C) 2026 the MEJV Player contributors

Because this is a fork distributed under the GPL, the complete source code of MEJV Player is available in this
repository. Modified files keep their original copyright notices, and this project is distributed without any
warranty.
