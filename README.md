<div align="center">

<br/>

<img src="Logo.png" alt="SolanoMusic app icon" width="200" />

# SolanoMusic

### The aesthetic YouTube Music client you can make your own

Lossless playback · a player that changes shape · themes you can draw · hand off to your PC

<br/>

[![License: GPL v3](https://img.shields.io/badge/license-GPLv3-blue.svg?style=flat-square)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](#download)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](#build-from-source)
[![Languages](https://img.shields.io/badge/languages-18-orange?style=flat-square)](#)

<br/>

[**Download**](#download) · [**Highlights**](#highlights) · [**Features**](#features) · [**Build**](#build-from-source) · [**Contributing**](#contributing) · [**Disclaimer**](#disclaimer)

<br/>

</div>

> [!IMPORTANT]
> SolanoMusic is not affiliated with, endorsed by, or connected to YouTube or Google in any way. Use it at your own discretion.

---

<div align="center">

<img src="Banner.png" alt="SolanoMusic banner" width="100%" />

</div>

<!--
  Screenshots: drop your images in a "screenshots" folder and uncomment.
  <p align="center">
    <img src="screenshots/flow.png" width="23%" />
    <img src="screenshots/turntable.png" width="23%" />
    <img src="screenshots/timeline.png" width="23%" />
    <img src="screenshots/wheel.png" width="23%" />
  </p>
-->

## Highlights

| | |
|---|---|
| 🎛️ **Eight player styles** | Flow, Turntable, Poster, Timeline, Lyrics stage, Big clock, Click wheel, plus the classic screen. Long-press an empty spot in the player to switch on the fly. |
| 🎨 **Themes without code** | Install, download or draw your own theme with a single `manifest.json`: stickers, cover frames, title plates, image progress bars, lyric boxes. |
| 🪞 **Looks** | One snapshot of theme, colours, player and icons. Share it as a code or a `.prismlook` file. |
| 🖥️ **Hand off to your PC** | Send the song and your queue to a paired PC over Wi-Fi, bring it back, and control the PC's volume mixer from the phone. Needs a companion program on the PC. |
| 💿 **Hi-Res lossless** | FLAC/ALAC from a module source, bit-perfect USB DAC output, crossfade, Automix. |
| 🪪 **SolanoMusic Pass** | A collectible listening ID with tiers, printed only on your device. |

---

<div align="center">

<h1><a id="features"></a>Features</h1>

</div>

### 🎛️ Player styles

Pick how the full-screen player looks in **Settings → Appearance → Player**. Every style keeps lyrics, the queue and every menu working.

| Style | What it does |
|---|---|
| **Default** | The usual player: cover card, title and controls. |
| **Flow** | Full-screen cover, big synced lyrics on top, the controls in a column on the right. |
| **Turntable** | The cover becomes the record label, the arm is the progress bar. Drag the record to seek. |
| **Poster** | The cover cropped into a big circle with a progress ring around it and big lyrics below. |
| **Timeline** | The screen splits between what you heard and what is left, with the times on the line. Drag it to seek. |
| **Lyrics stage** | The lyrics take the whole stage; the cover and controls stay discreet. |
| **Big clock** | A calm, oversized clock for the bedside, with the song small underneath. |
| **Click wheel** | A tiny screen and a wheel: spin your finger around it to seek, tap its sides to play, skip or open the menu. |

Also in the player:

- **Cover skins**: dress the cover as a **vinyl record**, a **cassette** or a **little TV**. When a video or canvas is the cover, the skin steps aside so nothing goes black.
- **Eight progress bar styles**: Thin, Pill, Classic, Thread, Bold, Indicator, Waveform and Ribbons. Or choose **Follow the theme** and let the theme decide the style, height and images.
- **Transport button styles**: Prism, Classic disc and Outlined ring, with your own button colour on top of any theme.
- Your chosen style always wins over the theme, so a framed polaroid theme never fights a layout.

### 🎨 Themes

A theme is a folder with a `manifest.json` and some images. **No code ever runs.**

- **Theme hub** with three tabs: *My themes*, *Download* and *Customize*.
- **Styles carousel** in Settings: swipe through the normal look and every installed theme, then tap **Set** or **Edit**.
- **Built-in themes**: Noche, Claro, AMOLED and Spot.
- **Community catalog**: browse and install themes from the [solano-temas](https://github.com/SolanoMaster26/solano-temas) gallery.
- **Visual editor** that exports your theme as a zip.
- What a theme can change:
  - floating stickers, anchored to any edge or corner of the screen, GIF/WebP animation included
  - cover **shape, glow, scale, rotation and offset**, and the **cover frame** (a polaroid, for example)
  - **title and artist plates**, the **controls dock**, a custom **lyric strip** and **lyric panel** shape
  - **progress bar images**, play button colour and background
- Two complete examples live in [`examples/themes`](examples/themes): `solano_noche` and `vivarium_zine`.

### 🪞 Looks and appearance

- **Looks**: named snapshots of theme, colours, player, text and icons. Apply a built-in one or browse the **Prism community** gallery.
- **Share anywhere**: copy a look as a `PRISMLOOK1:` code, paste one from the clipboard, or import and export `.prismlook` files (assets are size- and hash-verified).
- **Theme & colours**: light, dark or pure black, and an accent taken from the artwork, a custom colour, or the system.
- **Icons page**: choose the icon pack, weight, fill, rounded corners and the "liked" star.
- **Custom background**: your own image, animated GIF/WebP or a short muted looping video behind the whole app, with an adjustable dim so text stays readable.
- **Home greeting**: a warm hello with your first name and a kind phrase that stays put until you reopen the app.

### 🖥️ PC audio

SolanoMusic talks to its desktop companions over your local network (found automatically via mDNS, paired with a 6-digit code).

> [!NOTE]
> These features need a companion program running on your PC. It is not included in the APK or in this repository.

- **Handoff** (experimental): send the current song and the rest of your queue to a paired PC, or bring it back to the phone. Shuffle, repeat and PC volume are controlled from the phone. Quick Settings tile included.
- **PC mixer** (Solano Volume): master volume, per-app volume, output device and microphone, all from the phone. Connect by discovery or by typing the address and PIN.
- In a **Listen Together** party you can lower the app's own level without touching the system volume.

### 🪪 SolanoMusic Pass

Your listening identity as a pass: pick the name it shows, even when you are signed in, and watch the tier change (Silver, Gold, Black, plus Founder and Creator badges). It is printed only on your device.

### 🎧 Playback

- **Search, browse and play** anything available on YouTube Music.
- **Hi-Res lossless audio**: FLAC/ALAC from a configured module source, with YouTube Music as fallback.
- **Bit-perfect USB exclusive output**: sends lossless tracks to a USB DAC unchanged, at each track's own rate and bit depth. Thanks to [Mornye](https://github.com/mornyeapp/Mornye) for the reference.
- **Gapless playback with true crossfade**, adjustable 0–12 s.
- **Automix [Beta]**: DJ-style transitions with beat-matching and tempo-stretching.
- **Offline downloads** with embedded metadata, and **local music library** integration.
- **Playlist import** from .m3u, .m3u8 and Exportify .csv files; CSV tracks are matched against the available music catalog.
- **Playback speed** (0.5×–2.0×), **skip silence**, **sleep timer** and **system equalizer**.
- **Per-network audio quality**: separate ceilings for Wi-Fi and mobile data.
- **Queue undo**: changed the queue by mistake? Undo it.
- **Stats for nerds**: codec, bit depth, sample rate and more on the now-playing screen.
- **DSD playback** for high-resolution audio files.
- **Spatial audio** that widens stereo tracks for a more immersive feel.
- **Background playback** through a proper foreground media session, **Cast** and **Android Auto** support.
- **Home-screen widgets** in three shapes (square, wide and pill) and a **Quick Settings tile** to control playback.

### 📝 Lyrics

- **Word-synced lyrics** with word/syllable-level highlighting from multiple providers.
- **Karaoke mode** with vocal separation and controls for vocals, drums, bass and other instruments. Processing runs on the phone, may be unavailable on lower-powered devices, and pauses Automix while active.
- **Lyrics on the lock screen**: show the synced lyrics when the phone locks during playback. Enable the option in Settings and grant the required Android display-over-other-apps and full-screen notification permissions.
- **Apple-like lyrics animation**, credit to [binimum](https://github.com/binimum/am-lyrics).
- **On-demand translation** with timing projection, see [Lyrics Translation](docs/LYRICS_TRANSLATION.md).
- **Providers**: [lrc.red](https://lrc.red), [BiniLyrics](https://github.com/binimum), [BetterLyrics](https://github.com/better-lyrics/better-lyrics), [LyricsPlus](https://github.com/ibratabian17/YouLyPlus), [SimpMusic](https://github.com/maxrave-dev/SimpMusic), [Unison](https://unison.boidu.dev), [Megalobiz](https://www.megalobiz.com), [KuGou](https://www.kugou.com), [LRCLIB](https://lrclib.net) and [Genius](https://genius.com).

### 🔗 Connectivity and accounts

- **Sign in with your Google account** for personalized content.
- **Spotify integration**: play your playlists and Liked Songs.
- **Discord Rich Presence** with in-app login, live track, artist, album and progress.
- **Scrobbling** to Last.fm and ListenBrainz.
- **Listen Together**: play in sync with friends. The party server is in [`backend`](backend/README.md).
- **Pluggable sources**: add, edit, test and health-check module sources. Module sources run in a sandbox, and add-on sources talk to a server you choose.
- **More places to listen from**: JioSaavn, your **WebDAV** server (with uploads), **SMB** network shares and your local library.
- **Google Drive backup** for your data, and an **update checker** built into Settings.

### ✨ Experience

- **Animated album canvas**: motion artwork on the now-playing screen, including the looping video some releases ship instead of a still sleeve.
- **Dynamic, artwork-driven theming**: a Material palette extracted from album art.
- **Frosted-glass UI**: translucent bars via Haze, Material 3 theming.
- **18 languages**: English plus Deutsch, Español, Français, עברית, हिन्दी, Bahasa Indonesia, Italiano, 日本語, 한국어, Polski, Português, Русский, ไทย, Türkçe, Tiếng Việt and Chinese (Simplified and Traditional).

### 📱 Beyond the phone

This repository carries every SolanoMusic client, not only the phone app.

- **📺 SolanoMusic TV** ([`tv`](tv)): an Android TV / Google TV interface built for the remote, with home, library, search, settings, a full-screen now-playing view with synced lyrics, display refresh-rate switching, spatial audio and QR-code sign-in.
- **⌚ SolanoMusic for Wear OS** ([`wearos`](wearos)): a watch remote with now playing, play/pause with a progress ring, skip, Up Next, shuffle, repeat, the phone's volume on the crown or bezel and an always-on player. The watch can also be the speaker, with no network or account of its own.
- **🌐 SolanoMusic Web** ([`web`](web)): a web player (React, TypeScript, Vite) plus a companion browser extension for Chromium and Firefox.
- **🎉 Listen Together server** ([`backend`](backend)): the Go party server behind synced listening. Create a six-character code and up to five signed-in devices play the same thing at the same time, and anyone in the party can control it.

---

<div align="center">

<h1><a id="download"></a>Download</h1>

<a href="https://github.com/SolanoMaster26/solanomusic1.10/releases" target="_blank" rel="noopener noreferrer"><img src="https://cdn.jsdelivr.net/gh/JMcrafter26/badges@main/src/assets/supported/android/cozy.svg" alt="Download for Android" height="55"/></a>

Grab the latest signed APK from the [Releases](https://github.com/SolanoMaster26/solanomusic1.10/releases) page. Sideloading requires enabling "Install unknown apps" for whichever app you download it with.

</div>

---

<h1><a id="build-from-source"></a>Build from source</h1>

Requirements: Android Studio (recent stable) and JDK 17.

```bash
git clone https://github.com/SolanoMaster26/solanomusic1.10.git
cd solanomusic1.10
./gradlew :app:assembleProdDebug
```

The project has two variants so that you can test a build next to your stable one:

| Variant | Package | App name |
|---|---|---|
| `prod` | `com.music.solanomusic` | SolanoMusic |
| `dev` | `com.dev.solanomusic` | SolanoMusic Dev |

Use `:app:assembleDevDebug` to install the dev build alongside the production app without overwriting it. For signed release builds, copy `keystore.properties.example` to `keystore.properties` and fill it in.

---

<div align="center">

<h1><a id="contributing"></a>Contributing</h1>

We welcome contributions to SolanoMusic! Please review our [Contributing Guide](CONTRIBUTING.md) and [Code of Conduct](CODE_OF_CONDUCT.md) before submitting a Pull Request.

Want to share a theme? Make one following [`examples/themes`](examples/themes) and the notes in [`docs`](docs).

[**Contributing Guide**](CONTRIBUTING.md) · [**Code of Conduct**](CODE_OF_CONDUCT.md) · [**Maintainers**](MAINTAINERS.md) · [**Additional Docs**](ADDITIONAL.md)

</div>

---

<div align="center">

<h1><a id="disclaimer"></a>Disclaimer &amp; Legal Notice</h1>

SolanoMusic is an independent, community-driven third-party audio player and client. It is **not** associated with Google LLC, YouTube Music, Deezer, Telegram, or any of their parent companies.

* **No Media Hosting:** SolanoMusic does not host, upload, or store copyrighted music files. It operates strictly as an interface to scan local device storage or stream media directly from public, public-facing, or user-authenticated APIs.
* **Fair Use & API Usage:** This software is created solely for personal research, educational, and fair-use purposes. The user is entirely responsible for ensuring their usage aligns with their local copyright laws and YouTube Terms of Service.
* **No Ad-Blocking Guarantee:** While SolanoMusic focuses on providing a clean listening environment, it does not guarantee permanent bypasses or modifications to commercial third-party platform conditions.
* **Copyleft:** SolanoMusic is free software under the GPLv3. The license does not let anyone forbid others from selling or redistributing copies, but any distribution must come with the Corresponding Source under the same license.

</div>

---

<div align="center">

<h1><a id="license"></a>License</h1>

This project is licensed under the **GNU General Public License v3.0 (GPLv3)**. See the [LICENSE](LICENSE) file for details.

</div>

---

<div align="center">

<sub>SolanoMusic is a fork of <a href="https://github.com/kushagrasinghx/BitChord">BitChord</a> by Kushagra Singh, released under the GPLv3.</sub>

</div>
