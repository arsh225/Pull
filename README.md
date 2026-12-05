# Pull

**Reels in, files out.** A premium Android app that downloads YouTube and Instagram Reels as MP4 or MP3 — no cloud, no ads, no tracking. Everything runs on-device using yt-dlp and FFmpeg.

<p align="center">
  <img src="screenshots/pull.png" alt="Pull tab" width="200"/>
  <img src="screenshots/pull-loaded.png" alt="Pull with URL loaded" width="200"/>
  <img src="screenshots/progress.png" alt="Download progress" width="200"/>
  <img src="screenshots/done.png" alt="Download complete" width="200"/>
  <img src="screenshots/mp3.png" alt="MP3 format selection" width="200"/>
  <img src="screenshots/library.png" alt="Library tab" width="200"/>
  <img src="screenshots/library-full.png" alt="Library with downloads" width="200"/>
  <img src="screenshots/settings.png" alt="Settings tab" width="200"/>
</p>

---

## Features

| Feature | Details |
|---------|---------|
| **Sources** | YouTube videos, YouTube Shorts, Instagram Reels |
| **Formats** | MP4 (video + audio) or MP3 (audio only) |
| **Quality** | Best / 1080p / 720p / 480p / Audio-only |
| **Engine** | yt-dlp 0.18.1 (bundled) + FFmpeg |
| **Updates** | Built-in "Update extractor" fetches latest yt-dlp from GitHub |
| **Library** | Persistent history with thumbnails, open/share/delete |
| **Share sheet** | Appears in YouTube/Instagram share menus (`text/*`) |
| **Storage** | Files saved to `Downloads/Pull/` via MediaStore |
| **No cloud** | Zero network calls except the page you paste + yt-dlp update |
| **No ads/tracking** | No analytics, no accounts, no Firebase, no crash reporters |

---

## Design

- **Warm editorial theme** — paper `#F4F1E8`, ink `#14130F`, signal orange `#E8471C`
- **Typography** — Archivo (headings/UI) + JetBrains Mono (code/mono)
- **Forced light mode** — consistent look day/night
- **Custom adaptive icon** — day/night colorways from `icon-preview.png`
- **Smooth animations** — sliding nav indicator, progress ring, staggered list entry
- **Three tabs** — Pull / Library / Settings with custom bottom nav

---

## Build

### Prerequisites
- JDK 17 (Temurin / Zulu / Oracle)
- Android SDK (API 35, build-tools 35.0.0)
- `ANDROID_HOME` set, `adb` on PATH

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=$HOME/Library/Android/sdk   # macOS default
# or: export ANDROID_HOME=$HOME/Android/Sdk       # Linux default

cd pull-app
./gradlew :app:assembleRelease :app:bundleRelease
```

Outputs:
- `app/build/outputs/apk/release/app-release.apk` (74 MB, arm64-v8a)
- `app/build/outputs/bundle/release/app-release.aab` (59 MB)

### Debug build
```bash
./gradlew :app:assembleDebug
```

### Run tests
```bash
./gradlew :app:testDebugUnitTest :app:lintRelease
```

---

## Signing (release)

The build is configured to sign with a keystore defined in `keystore.properties` (excluded from git). Create that file locally:

```properties
# keystore.properties (DO NOT COMMIT)
storeFile=keystore/pull.jks
storePassword=your_store_password
keyAlias=pull
keyPassword=your_key_password
```

Generate a keystore once:
```bash
keytool -genkeypair -v \
  -keystore keystore/pull.jks \
  -alias pull \
  -keyalg RSA -keysize 4096 \
  -validity 10000 \
  -storepass <store_password> \
  -keypass <key_password> \
  -dname "CN=Pull, OU=Personal, O=Pull, L=, ST=, C=US"
```

**Keep this keystore forever.** Losing it means you cannot update the app on devices or Play Console.

---

## Installation

### Direct APK (sideload)
```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```
Or download the latest APK from [Releases](https://github.com/arsh225/Pull/releases) and open it on your phone.

### From source (debug)
```bash
./gradlew :app:installDebug
```

---

## Permissions

| Permission | Reason |
|------------|--------|
| `INTERNET` | Fetch page metadata; download yt-dlp update from GitHub |
| `POST_NOTIFICATIONS` | Download progress / completion notifications (Android 13+) |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_DATA_SYNC` | Background download survives app close |
| `WAKE_LOCK` | Keep CPU alive during long downloads |

**No dangerous permissions.** No storage permission — files go to public `Downloads/Pull/` via MediaStore.

---

## Architecture

```
dev.arsh.pull
├── data/
│   ├── DownloadRepository.kt   # yt-dlp wrapper, update engine, singleton
│   ├── HistoryStore.kt         # JSON library at files/library.json
│   ├── MediaPublisher.kt       # MediaStore insert/open/share/delete
│   ├── Models.kt               # HistoryItem, Format, Quality, DownloadTask
│   └── Thumbnailer.kt          # MediaMetadataRetriever → scaled bitmap
├── service/
│   └── DownloadService.kt      # Foreground dataSync, progress/cancel/done
├── ui/
│   ├── screens/                # PullScreen, LibraryScreen, SettingsScreen
│   ├── components/             # PullComponents, PullIcons, PullNavBar
│   └── theme/                  # Color, Type, Theme (Compose)
├── util/
│   ├── Format.kt               # Human bytes, duration, filenames
│   └── Urls.kt                 # YouTube/Instagram detection, ID extraction
└── MainActivity.kt             # Single-activity, share-sheet intake
```

- **Single module**, Jetpack Compose, Kotlin 2.0.21, Compose BOM 2024.12.01
- **KSP** for Compose + Serialization
- **No Room** — JSON history is tiny and append-only
- **No DI framework** — manual singleton repository
- **R8/minify disabled** — native libs must stay intact

---

## Releases

| Version | Date | Notes |
|---------|------|-------|
| 1.0.1 | 2025-12-05 | Extractor update fix; dead-network error handling; Play Protect appeal prep |
| 1.0.0 | 2025-12-04 | Initial release |

Download latest: [Releases](https://github.com/arsh225/Pull/releases)

---

## Play Store Publishing (if you choose)

> ⚠️ **Policy note:** Google Play restricts apps that download from YouTube. The app may be rejected under "YouTube API / Terms of Service" or "Unauthorized use of content" policies. The security appeal (Play Protect) and the policy review are separate gates.

### Prerequisites
1. **Google Play Console account** ($25 one-time fee)
2. **Signed AAB** (not APK) — `app/build/outputs/bundle/release/app-release.aab`
3. **Same keystore** used for the APK users already have (for upgrade compatibility)
4. **Privacy Policy** URL (required for `INTERNET` + `POST_NOTIFICATIONS`)
5. **Target API 35**, 64-bit (arm64-v8a only — already satisfied)

### Store Listing Assets
- **App name:** Pull
- **Short description:** Download YouTube/Instagram reels as MP4 or MP3 — on-device, no ads.
- **Full description:** (see below)
- **Category:** Video Players & Editors / Tools
- **Icon:** 512×512 PNG (from `icon-preview.png` or `mipmap-anydpi-v26/ic_launcher.xml`)
- **Feature graphic:** 1024×500 PNG
- **Phone screenshots:** 1080×1920 to 2160×3840 (use the 9 in `screenshots/`)
- **Tablet screenshots (optional):** 1280×800+
- **Privacy Policy URL:** Host a simple page stating: no personal data collected; only network is the URL you paste + GitHub yt-dlp release fetch; files stored locally in Downloads.

### Suggested Full Description
```
Pull lets you save any YouTube video, Short, or Instagram Reel as an MP4 or MP3 —
entirely on your device, with no cloud processing, no accounts, and no ads.

• Paste a link or share directly from YouTube/Instagram
• Choose MP4 (video) or MP3 (audio only)
• Pick quality: Best / 1080p / 720p / 480p
• Built-in extractor updater pulls the latest yt-dlp from GitHub
• Library with thumbnails — open, share, delete
• Files appear in Downloads/Pull, accessible to any app
• Warm editorial UI, smooth animations, zero tracking

Permissions: Internet (for the link you paste + updater), Notifications (progress),
Foreground Service (background downloads). No storage permission needed.
```

### Release Track
1. **Internal testing** → add testers by email → verify install/upgrade from your signed APK
2. **Closed testing** → expand if needed
3. **Production** → roll out gradually (5% → 100%)

### Upgrade Path
Users who sideloaded the GitHub APK **will receive Play updates automatically** only if:
- Same package name (`dev.arsh.pull`)
- Same signing certificate (the keystore you generated)
- Play versionCode > sideloaded versionCode (2 → 3+)

### Play Protect Appeal (if flagged)
If Play Protect shows "Harmful app blocked":
1. Upload the exact release APK to VirusTotal
2. File appeal at: https://support.google.com/googleplay/android-developer/contact/protectappeals
3. Provide: package name, VirusTotal SHA-256, cert fingerprint, permission list, explanation
4. Decisions are final and not individually answered.

---

## License

MIT — see [LICENSE](LICENSE) (add one if you want).

---

## Credits

- [yt-dlp](https://github.com/yt-dlp/yt-dlp) — the extraction engine
- [youtubedl-android](https://github.com/junkfood02/youtubedl-android) — Android JNI wrapper
- [FFmpeg](https://ffmpeg.org/) — media conversion
- [Coil](https://coil-kt.github.io/coil/) — image loading
- [Archivo](https://fonts.google.com/specimen/Archivo) + [JetBrains Mono](https://www.jetbrains.com/lp/mono/) — fonts

---

## Security

This app downloads and executes a native yt-dlp binary bundled in the APK. It fetches updated binaries from `https://api.github.com/repos/yt-dlp/yt-dlp/releases/latest` over HTTPS. No other network calls. If you find a vulnerability, open an issue or email the maintainer.