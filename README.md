# ZoroPlay

Android music player built with Kotlin, Jetpack Compose, and Media3. Made by **@I914900HX**.

## Download
Grab the latest signed APK from the [Releases](https://github.com/THEZORTHIX/ZoroPlay/releases) page (Android 7.0+ / API 24+).

## Screenshots
<p align="center">
  <img src="docs/screenshots/screenshot-1.png" width="220" alt="ZoroPlay screenshot 1" />
  <img src="docs/screenshots/screenshot-2.png" width="220" alt="ZoroPlay screenshot 2" />
  <img src="docs/screenshots/screenshot-3.png" width="220" alt="ZoroPlay screenshot 3" />
</p>
<p align="center">
  <img src="docs/screenshots/screenshot-4.png" width="220" alt="ZoroPlay screenshot 4" />
  <img src="docs/screenshots/screenshot-5.png" width="220" alt="ZoroPlay screenshot 5" />
  <img src="docs/screenshots/screenshot-6.png" width="220" alt="ZoroPlay screenshot 6" />
</p>

## What it does
- **Streaming & caching:** On-device stream extraction via `NewPipeExtractor`, Media3/ExoPlayer background playback, 512 MB LRU cache, and automatic retry on transient HTTP errors.
- **Lyrics:** Synced lyrics from LRCLIB with title/artist cleanup and a `lyrics.ovh` fallback for plain lyrics. Tap any line to seek.
- **Library & downloads:** Liked songs, local playlists, and offline downloads stored in app-private storage (Room DB).
- **Search & radio:** Live debounced search with filters (`All`, `Songs`, `Albums`, `Artists`), a top result card, and an auto-generated related queue.
- **Themes:** 7 presets (dark, light, AMOLED, etc.), optional frosted surfaces, and dynamic backdrop colors pulled from album art (`Palette`).
- **Google sign-in (optional):** In-app WebView login to sync YouTube Music liked songs and playlists. Cookies stay on the device.
- **Listen Together:** Create (host) or join a room over WebSockets to keep playback in sync with friends.
- **Playback controls & settings:** Shuffle, repeat, sleep timer, playback speed (`0.5x–2.0x`), device equalizer shortcut, audio quality (`High` / `Medium` / `Data Saver`), skip silence, auto-play radio, cache size + clear, and an optional self-hosted Python stream resolver toggle.

## Project layout
```
app/            Android UI, Room database, Media3 service
innertube/      Kotlin/JVM module (InnerTube client + NewPipeExtractor)
listen-server/  Optional FastAPI server for Listen Together & yt-dlp resolver
```

## Build
Requires JDK 21 (or Android Studio with Gradle 8.9).

```powershell
gradle assembleDebug
```

For a signed release build, create a local `keystore.properties` (gitignored):
```properties
storeFile=zoroplay-release.jks
storePassword=YOUR_PASSWORD
keyAlias=zoroplay
keyPassword=YOUR_PASSWORD
```
Then run `gradle assembleRelease`.

## Optional server (`listen-server/`)
Used if you want to host **Listen Together** rooms over mobile data or use a self-hosted `yt-dlp` stream resolver.

**Local:**
```powershell
cd listen-server
pip install -r requirements.txt
uvicorn server:app --host 0.0.0.0 --port 8765
```

**Free cloud deploy (Render / Railway / Fly.io):**
`listen-server/` includes a ready-to-use `Dockerfile` and `render.yaml`. Point Render to this repo and it will deploy automatically with health check `/health`. Use `wss://<your-app>.onrender.com` for **Listen Together**.

## License
MIT — see [LICENSE](LICENSE).

## Notes
Not affiliated with Google or YouTube.
