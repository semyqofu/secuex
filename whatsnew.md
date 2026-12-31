## v0.3.0

- **Offline voice transcription (TinyASR v10):**
  - Transcribe voice messages directly on-device with no cloud dependency (`.m4a`/AAC, `.ogg`/Opus, and other Android-supported formats decoded to 16 kHz mono PCM via `MediaExtractor` + `MediaCodec`).
  - Works with **E2EE encrypted voice messages** using Secuex's existing decryption pipeline.
  - Built-in native engine (`libsecuex_asr.so`, **2.0 MB**, `arm64-v8a`, 16 KB page-size aligned) with automatic big-core thread pinning.
- **On-demand language packs (0 MB downloaded initially):**
  - Full catalog of **38 quantized INT4 language packs** (~29–38 MB each) from `TelegramMessenger/TinyASR` with search, locale-based recommendations, wavy progress indicator, cancellation, and deletion.
  - Optional add-ons: **`tinylid`** (~3.7 MB) for automatic spoken-language detection and **`tinypar`** (~0.7 MB) for paragraph formatting.
  - `silero_vad.onnx` (~1.9 MB) downloads automatically with the first pack and is cleaned up when the last pack is removed.
- **Material 3 Expressive UI:**
  - Compact **`→A`** button inside voice message bubbles with wavy progress, expandable transcript card, language badge, copy / re-transcribe / delete actions, and persistent local caching per message.
  - New **Settings → Voice transcription** card (storage usage, default language chips, auto-detect, paragraph formatting, and fast `beam=1` mode).
  - Full **English** and **Russian** localization.
- **Build & Tooling:**
  - Added `scripts/build-tinyasr.sh` (fetches only the ~750 KB `tinyasr` source files without `models/`).
  - `app/build.gradle.kts` auto-detects the installed NDK and enables CMake when `libtinyasr.a` is present.
  - Updated `.gitignore` to ignore `.cache/` and `app/src/main/cpp/prebuilt/`.

**Release APK:** `6.6 MB` (`arm64-v8a`).

---

## v0.2.0

- Added voice messages (recording with live waveform, playback with scrubbing and speed control `1× / 1.5× / 2×`).
- Added customizable double-tap reaction and refined message action sheet.
- Improved tuned LRA haptics with configurable scroll tick interval and strength presets.
- General stability and E2EE sync fixes.

---

## v0.1.0

- Initial public release of Secuex: Matrix messaging, pure-Kotlin Olm/Megolm E2EE, Material 3 Expressive design, custom folders, instant language switching, background sync with notifications, and LRA haptics.
