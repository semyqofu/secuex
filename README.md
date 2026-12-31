# Secuex

A pure-Kotlin **Matrix** client for Android designed in **Material 3 Expressive (M3E)** — featuring optimistic messaging, pure-Kotlin Olm/Megolm E2EE, persistent background sync with notifications, custom folders, instant flicker-free localization, and tuned LRA haptics.

![Platform](https://img.shields.io/badge/Platform-Android_8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack_Compose-M3_Expressive-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

> **Русский:** Полная документация на русском языке доступна в [README.ru.md](README.ru.md).

---

## Features

### Matrix & Messaging
- **Homeserver discovery & authentication:** `.well-known` lookup, password sign-in, account registration (with optional registration token), SSO redirect (`secuex://auth`), and a local **Demo mode** for trying the UI without an account.
- **Optimistic sending:** messages appear immediately in the timeline while being sent in the background.
- **Rich chat interactions:** swipe-to-reply (left on incoming, right on outgoing), message editing, deletion (redaction), read receipts, typing indicators, and pagination for older history.
- **Customizable quick reactions:** pick from presets or add your own custom emoji (up to 8) directly in Settings; shown in the M3E long-press message action sheet.
- **Voice messages:** record with a live waveform (`.m4a` AAC, 48 kHz mono), play back with waveform scrubbing and `1× / 1.5× / 2×` speed control.
- **Images & file attachments:** inline previews, animated GIF support (`Coil`), M3E media viewer, and file downloads saved directly to `Downloads/Secuex` with original format preservation and cached open-if-downloaded behavior.

### Offline Voice Transcription (TinyASR)
- Runs entirely **on-device** using **[dkaraush/tinyasr](https://github.com/dkaraush/tinyasr)** v10 (`libsecuex_asr.so`, **2.0 MB**, `arm64-v8a`, 16 KB page-size aligned) with big-core thread pinning.
- Decodes `.m4a`/AAC, `.ogg`/Opus, and other Android-supported audio formats to `16 kHz mono float32 PCM` via built-in `MediaExtractor` + `MediaCodec`.
- Works with **E2EE encrypted voice messages** by reusing Secuex's existing attachment decryption pipeline.
- **No models are bundled in the APK** — nothing is downloaded initially. Choose only what you need from **38 quantized INT4 language packs** (~29–38 MB each) hosted at `TelegramMessenger/TinyASR`, with search, locale-based recommendations, `LinearWavyProgressIndicator`, cancellation, and deletion.
- Optional add-ons: **`tinylid`** (~3.7 MB) for automatic spoken-language detection and **`tinypar`** (~0.7 MB) for paragraph formatting. `silero_vad.onnx` (~1.9 MB) downloads automatically with the first pack and is deleted when the last pack is removed.
- Transcripts are cached locally per `eventId` with copy, re-transcribe, and delete actions.

### Pure-Kotlin End-to-End Encryption (E2EE)
- Implemented in Kotlin using **Bouncy Castle** (`bcprov-jdk18on`) — no native Rust SDK dependency.
- Supports **Olm**, **Megolm** room sessions, encrypted attachments (`AES-256-CTR`), multi-device key requests/forwarding (`m.room_key_request` / `m.forwarded_room_key`), Ed25519 fingerprint display, and one-tap key re-upload in Settings.

> **Security notice:** Secuex's E2EE stack is an experimental pure-Kotlin implementation and has **not** undergone an independent security audit. Do not rely on it for high-stakes or life-critical communications.

### Material 3 Expressive Design
- Dynamic color (**Material You**) plus built-in accent presets and light/dark/system theme modes.
- Expressive shapes (`Cookie4Sided`, `Cookie9Sided`, morphing category pills), spring-based transitions, floating chat header and composer bar, and monochrome adaptive launcher icon.
- Adaptive two-pane list-detail layout for tablets and foldables (`WindowSizeClass`).

### Customization & Quality of Life
- **Local & global chat renaming:** rename rooms globally on the server (with automatic local fallback on `403` / `M_FORBIDDEN`) or override chat names locally only on your device.
- **Local & global avatars:** upload profile/room avatars to the server or assign local-only overrides.
- **Categories & custom folders:** toggle which built-in tabs (`All`, `Unread`, `People`, `Rooms`, `Invites`) appear on the home screen and create custom folders with icons and selected chats.
- **Instant, flicker-free language switching:** **System / English / Русский** updates `LocalContext`, `LocalConfiguration`, and `LocalResources` in place without recreating `MainActivity`.

### Always-Online Background Sync & Notifications
- Foreground sync service (`MatrixSyncService`, `foregroundServiceType="remoteMessaging"`) with `START_STICKY` and `ConnectivityManager.NetworkCallback` to reconnect immediately when network returns.
- Sends `set_presence=online` on `/_matrix/client/v3/sync`.
- Auto-restarts after reboot or app update via `BootReceiver`.
- Three localized notification channels: silent background connection status, `MessagingStyle` message notifications (with **Mark read** action and direct chat deep linking), and room invites.
- Suppresses notifications for the currently visible chat in the foreground and decrypts E2EE message previews before posting.
- In-app shortcuts for granting `POST_NOTIFICATIONS` (Android 13+) and disabling battery optimization.

### Tuned LRA Haptics
- Built around `VibrationEffect.Composition` HD primitives (`PRIMITIVE_LOW_TICK`, `PRIMITIVE_TICK`, `PRIMITIVE_CLICK`, `PRIMITIVE_THUD`, `PRIMITIVE_QUICK_RISE`) routed via `VibrationAttributes.USAGE_TOUCH`.
- On devices without composition primitives (such as **Sony Xperia 5 IV** on Android 14 where `mSupportedBraking=[]`), automatically uses hardware-baked, actively-braked predefined effects (`SEGMENT_FREQUENT_TICK` → `TEXTURE_TICK`, `EFFECT_TICK`, `EFFECT_CLICK`, `EFFECT_HEAVY_CLICK`, `EFFECT_DOUBLE_CLICK`) so pulses stay dry and crisp instead of rattling.
- Distinct cues for taps, swipes, long-presses, reactions, message sends, attach toggle, confirmations, and decelerating **chat scroll ticks** with a configurable `48–240 dp` interval slider, 3 strength presets, and live preview buttons.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin `2.4.21` (JVM 17) |
| UI | Jetpack Compose (`compose-bom:2026.12.00`), Material 3 `1.5.0` (Expressive), `graphics-shapes:1.0.1` |
| Networking | OkHttp `5.5.1`, Gson `2.15.0` |
| Concurrency & Lifecycle | Kotlin Coroutines `1.11.0`, AndroidX Lifecycle `2.11.1`, Activity Compose `1.13.0` |
| Media | Coil `2.7.0` (`coil-compose`, `coil-gif`) |
| Cryptography & Storage | Bouncy Castle `1.79` (`bcprov-jdk18on`), AndroidX Security Crypto `1.1.0` |
| Testing | JUnit `4.13.2`, `kotlinx-coroutines-test`, OkHttp `mockwebserver` |
| Android SDK | `minSdk 26` (Android 8.0), `targetSdk 37`, `compileSdk 37.1`, AGP `9.5.1` |

---

## Project Structure

```text
app/src/main/java/com/semyqofu/secuex/
├── SecuexApp.kt                      # Application, repository & notification event wiring
├── MainActivity.kt                   # Edge-to-edge host, SSO & notification deep links, locale migration
├── MainViewModel.kt                  # Reactive UI state, filters/folders, media & preferences actions
├── matrix/
│   ├── MatrixApiClient.kt            # Matrix Client-Server API (/v3/sync, rooms, media, auth, presence)
│   ├── MatrixModels.kt               # Session, room, message, sync & notification models
│   ├── MatrixRepository.kt           # Sync loop, optimistic queue, E2EE hook, local overrides
│   ├── MatrixSyncParser.kt           # Incremental /sync JSON parser
│   ├── MxcUrlResolver.kt             # mxc:// URL resolver
│   ├── SessionStorage.kt             # EncryptedSharedPreferences + JSON snapshot storage
│   ├── DemoMatrixData.kt             # Local demo workspace
│   └── e2ee/
│       ├── E2eeManager.kt            # Key lifecycle, to-device processing, room encryption
│       ├── OlmCrypto.kt              # Pure-Kotlin Olm/Megolm & AES-256-CTR primitives
│       └── MatrixCanonicalJson.kt    # Canonical JSON signing helper
├── service/
│   ├── MatrixSyncService.kt          # Persistent remoteMessaging foreground sync service
│   ├── SecuexNotificationHelper.kt   # Channels, MessagingStyle & localized notifications
│   ├── BootReceiver.kt               # Restart sync after boot or app update
│   └── NotificationActionReceiver.kt # "Mark read" notification action
└── ui/
    ├── SecuexRoot.kt                 # Adaptive navigation, instant locale provider & permissions
    ├── haptics/SecuexHaptics.kt      # Composition / hardware-baked LRA haptic engine
    ├── theme/                        # Material 3 Expressive colors, tokens & theme presets
    ├── components/                   # Reusable M3E components & media viewer
    └── screens/                      # Login, RoomList, ChatTimeline, RoomDialogs, Settings
```

---

## Build & Test

### Prerequisites
- Android Studio with **JDK 17+** (or JBR)
- Android SDK with API 37 platform installed

### Commands

```bash
# Build native TinyASR static library (fetches only ~750 KB of source, no models/)
./scripts/build-tinyasr.sh arm64-v8a

# Run unit tests (OlmMegolmTest, MatrixApiClientTest, MatrixSyncParserTest, TinyAsrModelsTest)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified release APK (currently signed with debug key for local testing)
./gradlew assembleRelease
```

> **Note for public releases:** `app/build.gradle.kts` currently configures `release` with `signingConfigs.getByName("debug")`. Replace this with your own release keystore before publishing signed APKs.

---

## Permissions

| Permission | Purpose |
| --- | --- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Matrix server communication, on-demand ASR pack downloads & reconnect detection |
| `RECORD_AUDIO` | Voice message recording |
| `POST_NOTIFICATIONS` | Incoming message & invite alerts (Android 13+) |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_REMOTE_MESSAGING` | Persistent background sync to stay online |
| `RECEIVE_BOOT_COMPLETED` | Restart background sync after reboot or update |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Optional user-triggered Doze exemption in Settings |
| `VIBRATE` | Tactile haptic feedback |

---

## License

This project is licensed under the **MIT License** — see [LICENSE](LICENSE) for details.
