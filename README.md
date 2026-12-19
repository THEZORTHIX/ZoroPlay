# ZoroPlay

Android music player built with Kotlin, Jetpack Compose, and Media3. Made by **@I914900HX**.

## Download
Grab the latest APK from the [Releases](https://github.com/THEZORTHIX/ZoroPlay/releases) page (Android 7.0+ / API 24+).

## What it does
- **Streaming & caching:** On-device stream extraction via `NewPipeExtractor`, Media3/ExoPlayer background playback, 512 MB LRU cache, and automatic retry on transient HTTP errors.
- **Lyrics:** Synced lyrics from LRCLIB with title/artist cleanup and a `lyrics.ovh` fallback for plain lyrics. Tap any line to seek.
- **Library & downloads:** Liked songs, local playlists, and offline downloads stored in app-private storage (Room DB).
- **Search & radio:** Live debounced search with filters (`All`, `Songs`, `Albums`, `Artists`), a top result card, and an auto-generated related queue.
- **Themes:** 7 presets (dark, light, AMOLED, etc.), optional frosted surfaces, and dynamic backdrop colors pulled from album art (`Palette`).
- **Google sign-in (optional):** In-app WebView login to sync YouTube Music liked songs and playlists. Cookies stay on the device.
- **Listen Together:** Create or join a room over WebSockets to keep playback in sync with friends.
- **Settings:** Audio quality (`High` / `Medium` / `Data Saver`), skip silence, auto-play radio, cache size + clear, and an optional self-hosted Python stream resolver toggle.

## Project layout
```
app/            Android UI, Room database, Media3 service
innertube/      Kotlin/JVM module (InnerTube client + NewPipeExtractor)
listen-server/  Optional FastAPI server for Listen Together & yt-dlp resolver
```

## Build
Requires JDK 21 (or Android Studio with Gradle 8.9).

```powershell
# Open the repo in Android Studio and hit Run, or:
gradle assembleDebug
```

## Optional server (`listen-server/`)
Used if you want to host **Listen Together** rooms or switch playback to a self-hosted `yt-dlp` resolver in Settings.

```powershell
cd listen-server
pip install fastapi uvicorn yt-dlp
uvicorn server:app --host 0.0.0.0 --port 8765
```

- Listen Together URL: `ws://<PC_LAN_IP>:8765`
- Resolver URL: `http://<PC_LAN_IP>:8765`

## Notes
- Not affiliated with Google or YouTube.
- `v0.1.0` currently ships a debug-signed APK; a properly signed release build + Windows desktop edition are planned next.
