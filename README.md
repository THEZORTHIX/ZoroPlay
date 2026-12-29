# ZoroPlay

Android music app built with Kotlin, Jetpack Compose, and Media3. Made by **@I914900HX**.

## Download
Get the latest signed APK from [Releases](https://github.com/THEZORTHIX/ZoroPlay/releases) (Android 7.0+ / API 24+). From `v0.4.1` onward, updates show up automatically inside the app.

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

## What's in it
- **Playback & cache:** Streams on-device with `NewPipeExtractor` and Media3/ExoPlayer, 512 MB LRU cache, retry fallbacks, Safe Playback mode, Opus toggle, skip silence, playback speed (`0.5x–2.0x`), and sleep timer (with *End of song*).
- **Karaoke Mode:** Live center-channel vocal reduction slider (keeps bass/kick intact), key/pitch shift (`-6` to `+6` semitones), large synced lyrics view, and a 1-tap swap to a YouTube Music instrumental/karaoke track while keeping the original song's lyrics.
- **Lyrics:** Synced lyrics from LRCLIB (plus `lyrics.ovh` fallback), tap-to-seek, `-0.5s / +0.5s` timing offset, and manual lyrics search when auto-match grabs the wrong version.
- **Search, artists & albums:** Live search with history and a top result card, plus dedicated artist and album pages with Play all and Shuffle.
- **Library & My Recap:** Liked songs, local playlists (create, rename, delete), offline downloads, YouTube Music playlist import (works logged out too), and **My Recap** local listening stats (week / month / all-time).
- **Backup & restore:** Export/import liked songs, playlists, listening stats, search history, and hidden tracks as a `.json` file.
- **Deep links:** Open `music.youtube.com` / `youtube.com` song or playlist links straight in ZoroPlay.
- **Themes & player styles:** 7 themes, translucency slider, optional animations, and 3 player layouts (*Classic*, *Disc Arc*, *Editorial Oval*).
- **Google login (optional):** WebView sign-in to sync YouTube Music liked songs and playlists. Cookies stay on your phone.
- **Listen Together:** Host or join a room over WebSockets to play music in sync.

## Project layout
```
app/            Android UI, Room database, Media3 service
innertube/      Kotlin/JVM module (InnerTube client + NewPipeExtractor)
listen-server/  Optional FastAPI server for Listen Together & yt-dlp resolver
```

## Build
Needs JDK 21 and Gradle 8.9 (or Android Studio).

```powershell
gradle assembleDebug
```

For a signed release build, add a local `keystore.properties` (gitignored):
```properties
storeFile=zoroplay-release.jks
storePassword=YOUR_PASSWORD
keyAlias=zoroplay
keyPassword=YOUR_PASSWORD
```
Then run `gradle assembleRelease`.

## Optional server (`listen-server/`)
Only needed if you want to host **Listen Together** rooms over mobile data or use a self-hosted `yt-dlp` stream resolver.

```powershell
cd listen-server
pip install -r requirements.txt
uvicorn server:app --host 0.0.0.0 --port 8765
```

`listen-server/` also includes a `Dockerfile` and `render.yaml` for free deploys (health check `/health`, use `wss://<your-app>.onrender.com` for Listen Together).

## License
MIT — see [LICENSE](LICENSE).

## Note
Not affiliated with Google or YouTube.
