<div align="center">
  <h1>⚡ Fusion</h1>
  <h3>A fast, privacy-respecting YouTube and YouTube Music client for Android with a local recommendation engine.</h3>

  <p>
    <a href="https://github.com/codingwithasar/AsarTube/releases/latest">
      <img alt="Download Latest APK" src="https://img.shields.io/badge/Download-GitHub%20Releases-181717?style=for-the-badge&logo=github&logoColor=white">
    </a>
  </p>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white">
    <a href="https://github.com/codingwithasar/AsarTube/releases/latest">
      <img alt="Latest Release" src="https://img.shields.io/github/v/release/codingwithasar/AsarTube?style=flat-square&label=Release&color=blue">
    </a>
    <a href="https://github.com/codingwithasar/AsarTube/releases">
      <img alt="Downloads" src="https://img.shields.io/github/downloads/codingwithasar/AsarTube/total?style=flat-square&label=Downloads&color=success">
    </a>
    <a href="LICENSE">
      <img alt="License: GPL-3.0" src="https://img.shields.io/badge/License-GPL--3.0-orange?style=flat-square">
    </a>
  </p>

  <p>
    <b>Fusion</b> is a lightweight, buttery-smooth YouTube client built with Jetpack Compose and Material 3.<br>
    It runs a local on-device recommendation engine — no Google account, no ads, no tracking, and no data leaves your phone.
  </p>

  <p>
    <a href="https://github.com/codingwithasar/AsarTube/releases"><b>Download APK</b></a> ·
    <a href="#features"><b>Features</b></a> ·
    <a href="#screenshots"><b>Screenshots</b></a> ·
    <a href="#acknowledgments"><b>Acknowledgments</b></a>
  </p>
</div>

---

## Why Fusion?

Most open-source YouTube clients give you playback without smart discovery. You either use the official app and get tracked, or switch to an alternative and lose personalized recommendations.

**Fusion** gives you both — with a refined, distraction-free UI and flagship-level smoothness. Its recommendation engine learns what you enjoy locally on your device, keeps your Home feed clean from Shorts clutter, and lets you inspect, adjust, or wipe your data anytime.

---

## Features

### Video
- High-quality playback via ExoPlayer (Media3) with resolution switching (1080p, 720p, 480p, 360p)
- **Clean Home Feed** — long-form videos only, with Shorts shelves completely removed from Home
- **SponsorBlock** — automatically skips sponsors, intros, outros, and filler
- **DeArrow** — replaces clickbait thumbnails and titles with community-sourced alternatives
- **Return YouTube Dislike (RYD)** support
- Background playback — listen to audio with the screen off
- Picture-in-Picture (PiP) — keep watching while using other apps
- Casting to smart TVs and streaming devices
- Playback speed control (0.25x to 2x) and video chapters with seek jumping
- Gesture controls for brightness, volume, and seeking
- Customizable subtitles and offline downloads (VP9, AV1, and standard formats)
- Resume playback from where you left off

### Shorts
- Dedicated, watch-habit-driven Shorts feed tailored to what you actually finish watching
- Smooth exact-card open and center-shrink close transitions
- Instant prewarmed playback with zero poster ghosting

### Music
- Dedicated music player with album art, audio visualizations, and synchronized lyrics
- Queue management with add, remove, reorder, shuffle, and repeat (single/all)
- Persistent mini player across the app
- Fetches tracks from YouTube Music with playback speed control

### Recommendations (On-Device Engine)
- Runs 100% on-device — no server, no telemetry, no Google login required
- Learns locally from your watch time, likes, skips, and searches
- Keeps feeds fresh by mixing related content with new discoveries
- Built-in local content filter across Home, Search, and Shorts
- Export or import your recommendation profile and data as a local file

### Library & Privacy
- Local watch history, favorites, custom playlists, and saved Shorts
- Continue watching shelf and cached subscription feeds
- Zero Google account required — no ads, analytics, or tracking
- Import subscriptions and history from NewPipe

### UI & Performance
- Built with Jetpack Compose and Material 3
- GPU-accelerated frosted glass bottom navigation bar with smooth tab transitions
- Fast cold start with instant Home chips and smooth thumbnail loading
- Multiple built-in themes including Light, Dark, and OLED Black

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

<div align="center">
  <a href="https://github.com/codingwithasar/AsarTube/releases/latest">
    <img alt="Get Fusion on GitHub" src="https://img.shields.io/badge/Get%20Fusion-GitHub%20Releases-181717?style=for-the-badge&logo=github&logoColor=white">
  </a>
</div>

| Build | Architecture | File |
| :--- | :--- | :--- |
| **Signed Release** | 64-bit Android (`arm64-v8a`) | `Fusion-signed-arm64.apk` |

### Requirements
- **Minimum Requirement:** Android 8.0 (API 26) or higher

---

## 🙏 Acknowledgments

**Fusion** is a customized fork built on top of open-source foundations. Special thanks to:

- **[Flow (A-EDev)](https://github.com/Flow-Tube/Flow):** The original upstream project and on-device `FlowNeuroEngine` foundation that Fusion is based on.
- **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor):** For data extraction foundations and relative-date word lists.
- **[NewPipe](https://github.com/TeamNewPipe/NewPipe):** For inspiration on privacy-first YouTube data handling.
- **[PipePipe](https://codeberg.org/NullPointerException/PipePipe):** For SABR and InnerTube streaming pipeline guidance.
- **[MetroList](https://github.com/MetrolistGroup/Metrolist):** For hybrid music fetching and lyrics design inspiration.
- **[LibreTube](https://github.com/LibreTube/LibreTube):** For SponsorBlock and DeArrow integration ideas.
- **[ExoPlayer / Media3](https://developer.android.com/media/media3):** For reliable Android media playback.
- **[Jetpack Compose](https://developer.android.com/jetpack/compose)** & **[Material Design 3](https://m3.material.io/):** For the modern UI toolkit.

---

## 📄 License & Copyright

**Fusion** is Free Software distributed under the **GNU General Public License v3 (GPLv3)**.

- **Modified & Maintained by:** **Asar** ([@codingwithasar](https://github.com/codingwithasar))
- **Original Upstream Project:** Flow — Copyright © 2025-2026 A-EDev

> 🚨 **License Notice:**
> In compliance with GPLv3, any project built on or redistributing this source code must also remain **Open Source** under the GNU GPLv3 license.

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
  <sub>Made with ❤️ by <b>Asar</b> (<a href="https://github.com/codingwithasar">@codingwithasar</a>)</sub>
</div>
