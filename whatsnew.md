## v0.4.0

- **Real Matrix E2EE powered by `matrix-sdk-crypto` (`vodozemac`):**
  - Replaced the custom Kotlin Olm/Megolm implementation and removed `bouncycastle-bcprov` in favor of **`org.matrix.rustcomponents:crypto-android:26.12.17`** (`OlmMachine`, 16 KB page-aligned `arm64-v8a` library).
  - Full interoperability with **Element Classic** and other standard Matrix clients (verified both directions: Secuex ↔ Element Classic).
  - Encrypted SQLite crypto store protected by a random 32-byte passphrase in `EncryptedSharedPreferences`.
  - Proper signature checks, sender/room binding, automatic Megolm key rotation (7 days / 100 messages + on member leave/ban), and no automatic room-key forwarding to unverified devices.
  - Fixed `/keys/upload` `null` top-level fields (`device_keys must not be null`), `receiveSyncChanges` `ToDevice` wrapper format, and `DecryptedEvent.clearEvent` envelope merging.
- **Security hardening:**
  - Removed silent fallback to plaintext `SharedPreferences` when Keystore/encrypted prefs fail.
  - Disabled cleartext HTTP traffic (`usesCleartextTraffic="false"`, `network_security_config.xml`, HTTPS-only non-loopback check in `normalizeServerUrl`) and disabled cloud backups (`allowBackup="false"`, `data_extraction_rules.xml`).
  - Made `hashes.sha256` verification mandatory for encrypted attachments (`v2`, `A256CTR`, `oct`, 32-byte key, 16-byte IV) in a lightweight JDK-only `AttachmentCrypto` helper.
  - Removed response-body logging for `/register` and stripped `Log.v`/`d`/`i` in release builds.
- **Messaging & UI improvements:**
  - **Full reaction emoji picker:** added an expandable arrow button inside the quick reaction pill revealing 4 categorized emoji tabs (*Smileys*, *Gestures*, *Hearts & Fun*, *Objects*).
  - **Categorized Settings:** reorganized Settings into 5 Material 3 Expressive sections (*Appearance & language*, *Chats & reactions*, *Notifications & haptics*, *Voice & transcription*, *Security & sync*) with smooth transitions and back navigation.
  - **Persistent per-room drafts:** unsent drafts survive switching chats, returning to the room list, and restarting the app; shown as a `Draft: …` preview in the chat list and preserved when editing messages.
  - **Dark Monet contrast fixes:** improved readability of voice-message transcripts and quoted reply blocks inside outgoing `primaryContainer` bubbles.

**Release APK:** `17.0 MiB` (`arm64-v8a`, `17,833,877 bytes`).

---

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
