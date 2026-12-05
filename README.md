<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/fusion-banner-dark.svg">
    <img alt="Fusion. Privacy-first YouTube and YouTube Music for Android, with recommendations that stay on your phone." src="Assets/readme/fusion-banner-light.svg" width="100%">
  </picture>

  <h3>A privacy-respecting YouTube and YouTube Music client for Android with a local recommendation engine.</h3>

  <p>
    <a href="https://github.com/codingwithasar/AsarTube/releases/latest">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/pill-github-dark.svg">
        <img alt="Get it on GitHub" src="Assets/readme/pill-github-light.svg" height="60">
      </picture>
    </a>
    <a href="https://github.com/codingwithasar/AsarTube/releases">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/pill-apk-dark.svg">
        <img alt="Download Signed APK" src="Assets/readme/pill-apk-light.svg" height="60">
      </picture>
    </a>
    <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/codingwithasar/AsarTube/">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/pill-obtainium-dark.svg">
        <img alt="Get it on Obtainium" src="Assets/readme/pill-obtainium-light.svg" height="60">
      </picture>
    </a>
  </p>

  <p>
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/split-android-dark.svg">
      <img alt="Android 8.0+" src="Assets/readme/split-android-light.svg" height="32">
    </picture>
    <a href="https://github.com/codingwithasar/AsarTube/releases/latest">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/split-release-dark.svg">
        <img alt="Latest release" src="Assets/readme/split-release-light.svg" height="32">
      </picture>
    </a>
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/split-arch-dark.svg">
      <img alt="Build: arm64-v8a" src="Assets/readme/split-arch-light.svg" height="32">
    </picture>
    <a href="License">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/split-license-dark.svg">
        <img alt="License: GPL-3.0" src="Assets/readme/split-license-light.svg" height="32">
      </picture>
    </a>
    <a href="#requirements">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/split-signed-dark.svg">
        <img alt="Signed: SHA-256" src="Assets/readme/split-signed-light.svg" height="32">
      </picture>
    </a>
  </p>

  <p>
    <b>Fusion</b> is a YouTube client built with Jetpack Compose and Material 3.<br>
    It includes a local on-device recommendation engine — no Google account, no ads, no tracking, and no data leaves your phone.
  </p>

  <p>
    <a href="https://github.com/codingwithasar/AsarTube/releases"><b>Download APK</b></a> ·
    <a href="#features"><b>Features</b></a> ·
    <a href="#screenshots"><b>Screenshots</b></a> ·
    <a href="#acknowledgments"><b>Acknowledgments</b></a> ·
    <a href="https://github.com/codingwithasar"><b>Developer</b></a>
  </p>
</div>

---

## Why Fusion?

Most open-source YouTube clients give you playback but no way to discover new content. You either use the official app and get tracked, or you use an alternative and lose recommendations entirely.

**Fusion** gives you both — with a clean, distraction-free Home feed and flagship-grade smoothness. The recommendation engine learns what you like by analyzing your watch behavior locally on your device. It never leaves your phone, and you can inspect, adjust, or wipe it at any time.

---

## Features

### Video
- High-quality playback via ExoPlayer (Media3) with resolution switching (1080p, 720p, 480p, 360p)
- **Clean Home Feed** — long-form videos only, with Shorts clutter completely removed from Home
- **SponsorBlock** — automatically skips sponsors, intros, outros, and filler
- **DeArrow** — replaces clickbait thumbnails and titles with community-sourced alternatives
- **Return YouTube Dislike (RYD)**
- Background playback — listen to audio with the screen off
- Picture-in-Picture — keep watching while using other apps
- Casting to smart TVs and streaming devices
- Playback speed control (0.25x to 2x) & video chapters with seek jumping
- Gesture controls for brightness, volume, and seeking
- Subtitles with customizable font size, color, and background
- Offline downloads with VP9, AV1, and standard format support
- Resume playback from where you left off

### Shorts
- Watch-habit-driven personalized Shorts feed tuned to what you actually watch
- Smooth exact-card open and center-shrink close transitions
- Prewarmed instant playback with zero poster ghosting

### Music
- Dedicated music player with album art, audio visualizations, and synchronized lyrics
- Queue management with add, remove, reorder, shuffle, and repeat (single/all)
- Persistent mini player across the app
- Fetches tracks from YouTube Music with playback speed control

### Recommendations (On-Device Engine)
- Runs 100% on-device — no server, no telemetry, no account needed
- Learns from what you watch, skip, like, dislike, search for, and how long you watch
- Built-in local content filter across Home, Chips, Search, and Shorts
- Prevents your feed from collapsing into the same 2–3 topics
- Export/import your entire recommendation profile as a local file

### Library & Privacy
- No Google account required — no ads, analytics, or tracking
- Local watch history, favorites, custom playlists, and saved Shorts
- Continue watching shelf and cached subscription feeds
- Import subscriptions and history from NewPipe
- Export or delete everything at any time

### Appearance & Smoothness
- Built entirely with Jetpack Compose and Material 3
- GPU-accelerated frosted glass bottom navigation bar with buttery tab switching
- Instant cold start with pre-hydrated Home chips and smooth thumbnail loading
- Multiple built-in themes: Light, Dark, OLED Black, Ocean Blue, Forest Green, and more

---

## Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center"><b>Home Feed</b><br><img src="Assets/Home.jpeg" width="240"></td>
      <td align="center"><b>Video Player</b><br><img src="Assets/VideoPlayer.jpeg" width="240"></td>
      <td align="center"><b>Shorts</b><br><img src="Assets/Shorts.jpeg" width="240"></td>
    </tr>
  </table>
  <details>
    <summary><b>More screenshots</b></summary>
    <table>
      <tr>
        <td align="center"><b>Subscriptions</b><br><img src="Assets/Subscriptions.jpeg" width="240"></td>
        <td align="center"><b>Channel View</b><br><img src="Assets/Channel.jpeg" width="240"></td>
        <td align="center"><b>Playlist</b><br><img src="Assets/Playlist.jpeg" width="240"></td>
      </tr>
      <tr>
        <td align="center"><b>Music Hub</b><br><img src="Assets/Music.jpeg" width="240"></td>
        <td align="center"><b>Music Player</b><br><img src="Assets/MusicPlayer.jpeg" width="240"></td>
        <td align="center"><b>Lyrics</b><br><img src="Assets/Lyrics.jpeg" width="240"></td>
      </tr>
      <tr>
        <td align="center"><b>Artist Page</b><br><img src="Assets/Artist.jpeg" width="240"></td>
        <td align="center"><b>Album</b><br><img src="Assets/Album.jpeg" width="240"></td>
        <td align="center"><b>Your Library</b><br><img src="Assets/Library.jpeg" width="240"></td>
      </tr>
    </table>
  </details>
</div>

---

## Download

### Signed Release

<div align="center">
  <a href="https://github.com/codingwithasar/AsarTube/releases/latest">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/pill-github-dark.svg">
      <img alt="Get it on GitHub" src="Assets/readme/pill-github-light.svg" height="60">
    </picture>
  </a>
  <a href="https://github.com/codingwithasar/AsarTube/releases">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/pill-apk-dark.svg">
      <img alt="Download Signed APK" src="Assets/readme/pill-apk-light.svg" height="60">
    </picture>
  </a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/codingwithasar/AsarTube/">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/pill-obtainium-dark.svg">
      <img alt="Get it on Obtainium" src="Assets/readme/pill-obtainium-light.svg" height="60">
    </picture>
  </a>
</div>

#### Which APK should I download?

| Your device | Release APK |
| :--- | :--- |
| Modern 64-bit phones & tablets (`arm64-v8a`) | `Fusion-signed-arm64.apk` |

- **Signed Release:** Built and signed automatically via GitHub Actions for smooth in-place updates.

<a id="requirements"></a>
### Requirements
- **Minimum Requirement:** Android 8.0+ (API 26)

---

## ⭐ Support Development

If you enjoy using **Fusion**, leaving a star on the repository helps support ongoing polish and performance updates!

<div align="center">
  <a href="https://github.com/codingwithasar/AsarTube">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/pill-star-dark.svg">
      <img alt="Star on GitHub" src="Assets/readme/pill-star-light.svg" height="60">
    </picture>
  </a>
</div>

---

## 🙏 Acknowledgments

**Fusion** stands on the shoulders of open-source giants. Special thanks to:

* **[Flow (A-EDev)](https://github.com/Flow-Tube/Flow):** The original upstream project and on-device `FlowNeuroEngine` foundation on which Fusion is built.
* **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor):** For data extraction foundations and relative-date word lists.
* **[NewPipe](https://github.com/TeamNewPipe/NewPipe):** For inspiration on privacy-first YouTube data handling.
* **[PipePipe](https://codeberg.org/NullPointerException/PipePipe):** For SABR and InnerTube streaming pipeline guidance.
* **[MetroList](https://github.com/MetrolistGroup/Metrolist):** Inspiration for hybrid music fetching and lyrics handling.
* **[LibreTube](https://github.com/LibreTube/LibreTube):** Inspiration for SponsorBlock and DeArrow integration.
* **[ExoPlayer / Media3](https://developer.android.com/media/media3):** The gold standard for Android media playback.
* **[Jetpack Compose](https://developer.android.com/jetpack/compose)** & **[Material Design 3](https://m3.material.io/):** For the modern UI toolkit.

---

## 📄 License & Copyright

**Fusion** is Free Software: You can use, study, share, and improve it at your will.
It is distributed under the **GNU General Public License v3 (GPLv3)**.

- **Maintained & Customized by:** **Asar** ([@codingwithasar](https://github.com/codingwithasar))
- **Upstream Base:** Flow — Copyright © 2025-2026 A-EDev

> 🚨 **For Developers:**
> This license requires that any project using this source code (including the `FlowNeuroEngine` algorithm) must also be **Open Source** under the GPLv3 license. You may not use this code in a proprietary or closed-source application.

---

## Star History

<a href="https://star-history.com/#codingwithasar/AsarTube&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=codingwithasar/AsarTube&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=codingwithasar/AsarTube&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=codingwithasar/AsarTube&type=Date" width="100%" />
  </picture>
</a>

---

<div align="center">
  <a href="https://github.com/codingwithasar">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="Assets/readme/pill-ecosystem-dark.svg">
      <img alt="Built & Maintained by Asar · Fusion" src="Assets/readme/pill-ecosystem-light.svg" height="60">
    </picture>
  </a>
  <br><br>
  <sub>Made with ❤️ by <b>Asar</b> (<a href="https://github.com/codingwithasar">@codingwithasar</a>)</sub>
</div>
