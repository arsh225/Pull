# Pull

**Reels in, files out.**  
Download any YouTube video, Short, Instagram Reel, Instagram photo post, or Spotify track as MP4, MP3, or JPG — entirely on your phone, no cloud, no accounts, no ads.

<p align="center">
  <img src="screenshots/pull.png" alt="Pull tab" width="200"/>
  <img src="screenshots/pull-loaded.png" alt="URL loaded" width="200"/>
  <img src="screenshots/progress.png" alt="Downloading" width="200"/>
  <img src="screenshots/done.png" alt="Complete" width="200"/>
  <img src="screenshots/mp3.png" alt="MP3 option" width="200"/>
  <img src="screenshots/photos.png" alt="Instagram photo option" width="200"/>
  <img src="screenshots/library.png" alt="Library" width="200"/>
  <img src="screenshots/library-full.png" alt="Library with downloads" width="200"/>
  <img src="screenshots/library-photos.png" alt="Library, Instagram photos" width="200"/>
  <img src="screenshots/settings.png" alt="Settings" width="200"/>
  <img src="screenshots/pull-dark.png" alt="Dark mode, Pull tab" width="200"/>
  <img src="screenshots/library-dark.png" alt="Dark mode, Library" width="200"/>
</p>

---

## Why Pull exists

You see a Reel or Short you want to keep. You don't want to screen-record it, you don't want a watermark, and you don't want to paste the link into a shady website that serves five pop-ups.

Pull solves this: open the app, paste the link (or share directly from YouTube/Instagram), choose MP4, MP3, or JPG, pick a quality, and hit download. The file lands in your `Downloads/Pull` folder — playable in any app, shareable anywhere, yours forever.

No login. No subscription. No "processing in the cloud." The extraction runs locally on your device using **yt-dlp**, the same open-source engine trusted by developers worldwide.

---

## Designed to feel intentional

| Aspect | Choice |
|--------|--------|
| **Color** | Warm paper `#F4F1E8`, deep ink `#14130F`, signal orange `#E8471C` |
| **Type** | Archivo for UI, JetBrains Mono for technical bits |
| **Mode** | Automatic light + dark, following your system theme |
| **Icon** | Adaptive, with day/night colorways drawn from the brand |
| **Motion** | Sliding nav indicator, progress ring, staggered list entrance |
| **Layout** | Three tabs — Pull, Library, Settings — custom bottom bar |

Every screen is built in Jetpack Compose with a single goal: make the action obvious. No hamburger menus, no nested settings, no onboarding carousel. You open it, you know what to do.

---

## How it works

### 1. Get the link
- Paste a YouTube / Shorts / Instagram Reel / Instagram photo post / Spotify track URL into the pull tab, **or**
- Share → Pull from the YouTube or Instagram app

**Instagram photos:** links to `/p/` posts offer a third **JPG** format. Photo carousels save every image, not just the first. Instagram often wants a logged-in session for these, so import your `cookies.txt` in **Settings → Cookies file** if a post comes back empty.

**Spotify:** Spotify streams are DRM-protected and can't be saved directly. Pull reads the track's public metadata (title, artist, artwork) and downloads the best matching result from YouTube — the same song, matched automatically. It is not a copy of the Spotify stream.

### 2. Choose format & quality
| Format | Qualities |
|--------|-----------|
| **MP4** (video + audio) | Best · 1080p · 720p · 480p |
| **MP3** (audio only) | Best available |
| **JPG** (Instagram photos) | Original |

### 3. Download
- Runs in a foreground service — survives app close, screen off, even a reboot
- Live progress in the notification shade
- Cancel anytime with a tap

### 4. Find your file
- Opens automatically when done
- Also in **Library** tab — thumbnails, open/share/delete
- Stored at `Downloads/Pull/` via MediaStore (visible to all apps, no storage permission needed)

### 5. Keep the engine fresh
YouTube/Instagram change their internals often. Pull bundles yt-dlp and lets you update it with one tap: **Settings → Update extractor**. It fetches the latest signed binary from GitHub, verifies the hash, and swaps it in. If you're offline, you get a clear message instead of a cryptic error.

---

## What you won't find

- ❌ Ads, trackers, analytics, crash reporters
- ❌ Accounts, cloud sync, "premium" tiers
- ❌ Background data upload — the only network calls are the page you paste, the public metadata for a Spotify link, and the optional yt-dlp update from GitHub
- ❌ Storage permission — files go to public Downloads via MediaStore
- ❌ Dangerous permissions — only `INTERNET`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `WAKE_LOCK`

---

## Install

### Option A: Direct APK (recommended)
1. Go to [Releases](https://github.com/arsh225/Pull/releases/latest)
2. Download `Pull-v1.1.0.apk` on your phone
3. Open the file → Install (allow "Install unknown apps" if prompted)

### Option B: ADB
```bash
adb install -r Pull-v1.1.0.apk
```

**Requirements:** Android 10+ (API 29), arm64-v8a (virtually all phones since 2016)

---

## Verify before you trust

| Check | Value |
|-------|-------|
| SHA-256 (v1.1.0 APK) | `646ceb8ee96706ea303f05039ab96091a39c9f3b7313ec246d6897d6bcc7e512` |
| SHA-256 (v1.1.0 AAB) | `64ef3f70e317d7c9c6db795b110f4ca42b2d1dcc4fa10df4a3c1322d9f138036` |
| Certificate | RSA-4096, valid to 2054 — same key as v1.0.1 |
| Signature | APK Scheme v2 |
| Permissions | Unchanged from v1.0.1 |

VirusTotal scanned the v1.0.1 build at **0 / 67 detections**. v1.1.0 adds no new permissions, native libraries, or third-party SDKs — only app code — and is signed with the same certificate. [View the v1.0.1 scan](https://www.virustotal.com/gui/file/2f1d13defd2e6e9b89157542466136794f54edcb05bd0dd2c958a941a3692adc).

---

## Build from source

```bash
# Prerequisites: JDK 17, Android SDK (API 35), ANDROID_HOME set
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=$HOME/Library/Android/sdk

cd pull-app

# Create keystore.properties (not in repo)
cat > keystore.properties <<'EOF'
storeFile=keystore/pull.jks
storePassword=your_password
keyAlias=pull
keyPassword=your_password
EOF

# Generate keystore once
keytool -genkeypair -v -keystore keystore/pull.jks -alias pull \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass your_password -keypass your_password \
  -dname "CN=Pull, OU=Personal, O=Pull, L=, ST=, C=US"

# Build
./gradlew :app:assembleRelease :app:bundleRelease
```

Outputs: `app/build/outputs/apk/release/app-release.apk` + `app-release.aab`

---

## Privacy

**Pull collects nothing.** No user IDs, no usage stats, no crash logs. The only data that leaves your device:
1. The URL you explicitly paste/share
2. For Instagram photo posts: the post's media fetched from `instagram.com` using cookies you imported yourself
3. For Spotify links: a request to `open.spotify.com` for the track's public embed metadata (title, artist, artwork)
4. A single HTTPS request to `api.github.com` when you tap "Update extractor" (fetches the latest yt-dlp release metadata + binary)

Everything else — downloads, history, thumbnails — stays in your `Downloads/Pull/` folder and the app's private JSON library.

---

## Credits

- **yt-dlp** — the extraction engine ([github.com/yt-dlp/yt-dlp](https://github.com/yt-dlp/yt-dlp))
- **youtubedl-android** — JNI wrapper for Android ([github.com/junkfood02/youtubedl-android](https://github.com/junkfood02/youtubedl-android))
- **FFmpeg** — media conversion ([ffmpeg.org](https://ffmpeg.org/))
- **Coil** — image loading ([coil-kt.github.io/coil](https://coil-kt.github.io/coil/))
- **Archivo** + **JetBrains Mono** — fonts (Google Fonts / JetBrains)

---

## License

MIT — use it, modify it, share it. See [LICENSE](LICENSE).

---

## Security

If you find a vulnerability, open an issue or email the maintainer. This app downloads and executes a native yt-dlp binary bundled in the APK; updates are fetched from GitHub over HTTPS with hash verification.