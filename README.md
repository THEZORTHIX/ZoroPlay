# ZoroPlay (Android Edition)

**By @I914900HX**

A fast, open-source Android music player with an original **Liquid Glass** Jetpack Compose UI, on-device playback, synced lyrics, offline downloads, and real-time Listen Together rooms.

## Features
- **Full-length on-device playback** — powered by `NewPipeExtractor v0.27.1`, Media3 `ExoPlayer`, and a 512 MB LRU `SimpleCache` (with automatic fresh-stream retry on HTTP errors)
- **Optional Python Resolver** — toggle between on-device extraction and a self-hosted `yt-dlp` resolver inside Settings
- **Liquid Glass UI & 7 Themes** — toggleable frosted glass design with *Midnight Glass*, *Pure Light*, *AMOLED Black*, *Aurora*, *Sunset Velvet*, *Cyber Neon*, and *Oceanic Depth*, plus dynamic album-art tinting (`Palette`)
- **Clean, separated Home & Library** — mood filter chips, 3×2 Jump back in grid, Recent spin carousel, Explore by vibe cards, 2×2 Smart Collection tiles, and streamlined 3-tab bottom bar
- **Instant Live Search** — debounced search-as-you-type with `All` / `Songs` / `Albums` / `Artists` filters and a prominent **Top result** card
- **Smart Radio Queue** — automatically queues related songs when playing from Home/Search (deduplicated by title + artist)
- **Synced Lyrics** — smart title/artist cleaning + LRCLIB cascade (synced & plain) with `lyrics.ovh` fallback, auto-scroll, and tap-to-seek
- **Playlists & Offline Vault** — create/delete local playlists, add/remove tracks, download songs for offline listening, and delete downloads
- **Optional Google Sign-In & Sync** — in-app WebView login (stored locally on-device) to sync liked songs & playlists
- **Listen Together** — Host (**Create Room** with 6-char code & one-tap copy) or **Join Room** over WebSockets
- **Full Settings Screen** — Liquid Glass toggle, Dynamic Album Colors, Themes, Audio Quality (`High`/`Medium`/`Data Saver`), Auto-Play Radio, Skip Silence, Cache size & Clear Cache, Stream Engine, and Account

## Project Structure
- **`:app`** — Android app (Kotlin, Jetpack Compose, Material 3, Media3, Room, Coil 3, Ktor)
- **`:innertube`** — Pure Kotlin/JVM module (`NewPipeExtractor`, InnerTube client, Rhino decipherer) kept isolated for a future Windows Desktop edition
- **`listen-server/`** — Optional Python FastAPI server (Listen Together WebSocket relay + optional `yt-dlp` stream resolver)

## Build from Source
1. Open the root folder in **Android Studio** (JDK 21 / Gradle 8.9).
2. Let Gradle sync, then run the **`app`** configuration on an Android 7.0+ (API 24+) device or emulator.

Or from the command line:
```powershell
gradle assembleDebug
```

## Optional Companion Server
```powershell
cd listen-server
pip install fastapi uvicorn yt-dlp
uvicorn server:app --host 0.0.0.0 --port 8765
```
Use `ws://<PC_LAN_IP>:8765` for **Listen Together**, or `http://<PC_LAN_IP>:8765` if you enable **Python Resolver** in Settings.

## Disclaimer
ZoroPlay is an independent educational/open-source project and is not affiliated with Google or YouTube. Users are responsible for complying with applicable terms of service and copyright laws.
