# Secuex

**Matrix**-клиент для Android в дизайне **Material 3 Expressive (M3E)** — с оптимистичной отправкой сообщений, экспериментальным E2EE (Olm/Megolm на чистом Kotlin), **офлайн-расшифровкой голосовых сообщений (TinyASR)**, фоновым онлайном с уведомлениями, своими папками, мгновенной сменой языка без моргания и настроенным LRA-виброоткликом.

![Platform](https://img.shields.io/badge/Platform-Android_8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack_Compose-M3_Expressive-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

> **English:** See [README.md](README.md) for the English documentation.

---

## Возможности

### Matrix и сообщения
- **Поиск сервера и вход:** `.well-known`, вход по паролю, регистрация (открытая или по токену), SSO (`secuex://auth`) и локальный **демо-режим** без аккаунта.
- **Оптимистичная отправка:** сообщения появляются в чате сразу и досылаются в фоне.
- **Взаимодействие с перепиской:** свайп для ответа (влево на входящих, вправо на исходящих), редактирование, удаление (redaction), отметки о прочтении, индикатор печати и подгрузка ранней истории.
- **Реакции:** быстрые реакции (до 8 своих эмодзи) и отдельная реакция по двойному тапу настраиваются в **Настройках**.
- **Голосовые сообщения:** запись с живой формой волны (`.m4a` AAC, 48 kHz mono), воспроизведение с перемоткой по волне и скоростью `1× / 1.5× / 2×`.
- **Медиа и файлы:** превью изображений, анимации GIF (`Coil`), полноэкранный M3E-просмотрщик, сохранение файлов в `Downloads/Secuex` с оригинальным форматом и повторным открытием из кеша.

### Офлайн-расшифровка голосовых (TinyASR)
- Работает полностью **на устройстве** на базе **[dkaraush/tinyasr](https://github.com/dkaraush/tinyasr)** v10 (`libsecuex_asr.so`, **2.0 МБ**, `arm64-v8a`, выравнивание `16 KB`) с привязкой рабочего потока к большим ядрам процессора.
- Декодирует `.m4a`/AAC, `.ogg`/Opus и другие поддерживаемые Android форматы в `16 kHz mono float32 PCM` через штатные `MediaExtractor` + `MediaCodec`.
- Поддерживает **E2EE-зашифрованные голосовые** (переиспользует расшифровку вложений).
- **Модели не вшиты в APK** — изначально ничего не скачивается. Доступны **38 квантованных INT4-паков** (~29–38 МБ) из `TelegramMessenger/TinyASR` с поиском, рекомендациями по языку, прогрессом `LinearWavyProgressIndicator`, отменой и удалением.
- **Опциональные дополнения:** **`tinylid`** (~3.7 МБ) для автоопределения языка речи и **`tinypar`** (~0.7 МБ) для разбивки длинных текстов на абзацы. `silero_vad.onnx` (~1.9 МБ) подтягивается автоматически вместе с первым паком и удаляется вместе с последним.
- Расшифровки кешируются локально по `eventId`; в карточке доступны копирование, повторная расшифровка и удаление.

### E2EE на чистом Kotlin
- Реализовано на Kotlin с помощью **Bouncy Castle** (`bcprov-jdk18on`) — без Rust Matrix SDK.
- Поддерживает **Olm**, **Megolm**-сессии комнат, шифрование вложений (`AES-256-CTR`), запрос и пересылку ключей между устройствами (`m.room_key_request` / `m.forwarded_room_key`), отображение отпечатка Ed25519 и повторную выгрузку ключей в Настройках.

> **Важно о безопасности:** реализация E2EE в Secuex является экспериментальной и **не** проходила независимый аудит безопасности. Не используйте её для критически важной переписки.

### Дизайн Material 3 Expressive
- Динамические цвета (**Material You**), встроенные цветовые пресеты и светлая/тёмная/системная темы.
- Выразительные формы (`Cookie4Sided`, `Cookie9Sided`, морфинг пилюль категорий), пружинные анимации, плавающий заголовок и панель ввода, монохромная адаптивная иконка.
- Адаптивный двухпанельный интерфейс (list-detail) для планшетов и складных устройств (`WindowSizeClass`).

### Настройка и удобство
- **Локальное и глобальное переименование чатов:** меняет имя на сервере (с автоматическим локальным откатом при `403` / `M_FORBIDDEN`) или только на вашем устройстве.
- **Локальные и глобальные аватары:** загрузка аватара профиля/комнаты на сервер или локальная подмена.
- **Категории и свои папки:** скрытие встроенных вкладок (`Все`, `Непрочитанные`, `Личные`, `Комнаты`, `Приглашения`) и создание собственных папок с иконками.
- **Мгновенная смена языка без моргания:** **Системный / English / Русский** обновляют `LocalContext`, `LocalConfiguration` и `LocalResources` на лету без пересоздания `MainActivity`.

### Фоновый онлайн и уведомления
- Foreground-сервис (`MatrixSyncService`, `foregroundServiceType="remoteMessaging"`) с `START_STICKY` и `ConnectivityManager.NetworkCallback` для мгновенного переподключения.
- Отправляет `set_presence=online` на `/_matrix/client/v3/sync`.
- Автозапуск после перезагрузки и обновления приложения через `BootReceiver`.
- Три локализованных канала уведомлений: тихий статус подключения, `MessagingStyle` для сообщений (с кнопкой **«Прочитано»** и переходом прямо в чат) и приглашения в комнаты.
- Не присылает уведомления для открытого сейчас чата и расшифровывает превью E2EE-сообщений.

### Настроенный LRA-виброотклик
- Использует HD-примитивы `VibrationEffect.Composition` (`PRIMITIVE_LOW_TICK`, `PRIMITIVE_TICK`, `PRIMITIVE_CLICK`, `PRIMITIVE_THUD`, `PRIMITIVE_QUICK_RISE`) через `VibrationAttributes.USAGE_TOUCH`.
- На устройствах без поддержки композиции (например, **Sony Xperia 5 IV** на Android 14 с `mSupportedBraking=[]`) автоматически переключается на аппаратные эффекты (`TEXTURE_TICK`, `EFFECT_TICK`, `EFFECT_CLICK`, `EFFECT_HEAVY_CLICK`, `EFFECT_DOUBLE_CLICK`).
- Отдельные отклики для нажатий, свайпов, долгого нажатия, реакций, отправки, вложений, подтверждений и замедляющихся **толчков при пролистывании чата** с настройкой шага `48–240 dp` и 3 пресетами силы.

---

## Стек технологий

| Слой | Технологии |
| --- | --- |
| Язык | Kotlin `2.4.21` (JVM 17), C++17 / JNI |
| UI | Jetpack Compose (`compose-bom:2026.12.00`), Material 3 `1.5.0` (Expressive), `graphics-shapes:1.0.1` |
| Сеть и данные | OkHttp `5.5.1`, Gson `2.15.0` |
| Асинхронность | Kotlin Coroutines `1.11.0`, AndroidX Lifecycle `2.11.1`, Activity Compose `1.13.0` |
| Медиа | Coil `2.7.0` (`coil-compose`, `coil-gif`), `MediaExtractor` / `MediaCodec` |
| ASR | TinyASR v10 (`libtinyasr.a` → `libsecuex_asr.so`, `arm64-v8a`, `16 KB` page size) |
| Криптография и хранение | Bouncy Castle `1.79` (`bcprov-jdk18on`), AndroidX Security Crypto `1.1.0` |
| Тестирование | JUnit `4.13.2`, `kotlinx-coroutines-test`, OkHttp `mockwebserver` |
| Android SDK | `minSdk 26` (Android 8.0), `targetSdk 37`, `compileSdk 37.1`, AGP `9.5.1` |

---

## Структура проекта

```text
app/src/main/
├── cpp/
│   ├── CMakeLists.txt                # Линковка libtinyasr.a в libsecuex_asr.so
│   ├── secuex_asr_jni.cpp            # JNI-мост к TinyASR / tinylid (v10)
│   ├── tinyasr.h / tinylid.h         # Заголовки C API TinyASR
│   └── prebuilt/                     # Локально собранные libtinyasr.a (в .gitignore)
└── java/com/semyqofu/secuex/
    ├── SecuexApp.kt                  # Инициализация репозитория, уведомлений и ASR
    ├── MainActivity.kt               # Edge-to-edge, deep links (SSO, уведомления)
    ├── MainViewModel.kt              # UI-состояние, папки, медиа и расшифровка голосовых
    ├── asr/
    │   ├── TinyAsrModels.kt          # Каталог 38 паков, загрузчик и распаковщик моделей
    │   ├── AudioPcmDecoder.kt        # Декодирование в 16 kHz mono float32 PCM
    │   ├── TinyAsrNative.kt          # Объявления JNI-методов
    │   ├── TinyAsrEngine.kt          # Однопоточный движок с кешем модели и tinylid
    │   └── VoiceTranscriptStore.kt   # Постоянный кеш расшифровок по eventId
    ├── matrix/                       # Matrix API, /sync, E2EE (Olm/Megolm), хранилище
    ├── service/                      # MatrixSyncService, уведомления, BootReceiver
    └── ui/                           # SecuexRoot, M3E-экраны, компоненты, LRA-вибро, аудио
scripts/
└── build-tinyasr.sh                  # Сборка libtinyasr.a (~750 КБ исходников, без models/)
```

---

## Сборка и тесты

### Требования
- Android Studio / JDK **17+** и Android SDK с платформой API 37
- *Для нативной расшифровки голосовых (TinyASR):* `rustup`, `cargo-ndk`, таргет `aarch64-linux-android`, **NDK (Side by side)** и **CMake**

### Команды

```bash
# Собрать нативную библиотеку TinyASR (подтягивает только ~750 КБ исходников, без models/)
./scripts/build-tinyasr.sh arm64-v8a

# Прогнать unit-тесты
./gradlew testDebugUnitTest

# Собрать debug APK
./gradlew assembleDebug

# Собрать release APK (сейчас подписан debug-ключом для локального тестирования)
./gradlew assembleRelease
```

> **Примечание:** если `app/src/main/cpp/prebuilt/arm64-v8a/libtinyasr.a` ещё не собран, `app/build.gradle.kts` автоматически пропускает CMake — приложение всё равно соберётся (в UI будет показан статус, что нативный движок не собран).

---

## Разрешения

| Разрешение | Назначение |
| --- | --- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Работа с сервером Matrix, скачивание языковых паков и переподключение |
| `RECORD_AUDIO` | Запись голосовых сообщений |
| `POST_NOTIFICATIONS` | Уведомления о сообщениях и приглашениях (Android 13+) |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_REMOTE_MESSAGING` | Постоянная фоновая синхронизация |
| `RECEIVE_BOOT_COMPLETED` | Автозапуск синхронизации после перезагрузки или обновления |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Опциональное отключение оптимизации батареи в Настройках |
| `VIBRATE` | Тактильный виброотклик |

---

## Лицензия

Проект распространяется под лицензией **MIT** — см. [LICENSE](LICENSE).
