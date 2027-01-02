(() => {
  const ACCENTS = {
    mint: { name: 'Matrix Mint', lightMeta: '#006B54', darkMeta: '#0E1512' },
    indigo: { name: 'Electric Indigo', lightMeta: '#4F46E5', darkMeta: '#131319' },
    coral: { name: 'Coral Pulse', lightMeta: '#B32843', darkMeta: '#191112' },
    amber: { name: 'Amber Sun', lightMeta: '#8B5000', darkMeta: '#19120C' },
  };
  const ACCENT_ORDER = ['mint', 'indigo', 'coral', 'amber'];
  const QUICK_REACTIONS = ['👍', '❤️', '🔥', '😂', '🎉', '👀'];

  const I18N = {
    ru: {
      pageTitle: 'Secuex — Matrix-клиент в дизайне Material 3 Expressive',
      'nav.about': 'О проекте',
      'nav.features': 'Возможности',
      'nav.lab': 'Интерактив',
      'nav.download': 'Скачать',
      'nav.cta': 'APK',
      'hero.eyebrow': 'Material 3 Expressive · Android 8.0+ · {version}',
      'hero.title': 'Matrix-клиент с vodozemac E2EE и характером M3E',
      'hero.subtitle':
        '<strong>Secuex</strong> — современный Matrix-клиент для Android в стиле <strong>Material 3 Expressive</strong>: полноценное шифрование <strong>matrix-sdk-crypto (vodozemac)</strong> с совместимостью с Element Classic, офлайн-расшифровка голосовых на <strong>TinyASR</strong>, черновики чатов, полное меню реакций, категоризированные настройки и настроенный <strong>LRA-виброотклик</strong>.',
      'hero.download': 'Релизы на GitHub',
      'hero.tryLab': 'Интерактивное демо',
      'hero.github': 'GitHub',
      'stats.engineLabel': 'E2EE',
      'stats.asrLabel': 'Офлайн-ASR',
      'stats.uiLabel': 'Дизайн',
      'demo.statusTyping': 'Печатает… · E2EE',
      'demo.statusOnline': '4 участн. · M3E',
      'demo.statusPublic': '128 участн. · v3 sync',
      'demo.syncLive': 'Онлайн',
      'demo.placeholder': 'Сообщение…',
      'demo.hint': 'Нажмите на сообщение для реакции или ответа · отправка оптимистичная',
      'demo.replyBtn': 'Ответить',
      'demo.sending': 'Отправляется…',
      'demo.sent': 'Отправлено ✓',
      'demo.you': 'Вы',
      'accent.label': 'Палитра:',
      'features.kicker': 'Возможности',
      'features.title': 'Всё нужное для Matrix — безопасно, быстро и на устройстве',
      'features.lead':
        'Secuex объединяет проверенную криптографию vodozemac, локальную расшифровку речи, живой Material 3 Expressive и внимание к ежедневным деталям.',
      'features.e2eeTitle': 'Полноценное Matrix E2EE (vodozemac)',
      'features.e2eeText':
        'В v0.4.0 самописный Olm/Megolm и Bouncy Castle заменены на официальный <strong><code>org.matrix.rustcomponents:crypto-android:26.12.17</code></strong> (<code>OlmMachine</code>, <code>arm64-v8a</code>, выравнивание <code>16 KB</code>). Полная двусторонняя совместимость с <strong>Element Classic</strong>, зашифрованное SQLite-хранилище (32-байтный ключ в <code>EncryptedSharedPreferences</code>), проверка подписей, ротация Megolm (7 дней / 100 сообщений и при выходе/бане) и запрет автопересылки ключей неподтверждённым устройствам.',
      'features.secTitle': 'Усиленная безопасность',
      'features.secText':
        'Только HTTPS (<code>usesCleartextTraffic="false"</code>, <code>network_security_config.xml</code>), без облачного бэкапа (<code>allowBackup="false"</code>), без отката на открытые <code>SharedPreferences</code>, обязательная проверка <code>hashes.sha256</code> для вложений в лёгком <code>AttachmentCrypto</code> (<code>A256CTR</code>) и вырезание <code>Log.v/d/i</code> в release.',
      'features.voiceTitle': 'Голосовые сообщения',
      'features.voiceText':
        'Запись с живой формой волны (<code>.m4a</code> AAC, 48 kHz mono), воспроизведение с перемоткой по волне и переключением скорости <code>1× / 1.5× / 2×</code>. Работает и в зашифрованных E2EE-чатах.',
      'features.asrTitle': 'Офлайн-расшифровка голосовых (TinyASR v10)',
      'features.asrText':
        'Распознавание речи полностью на устройстве без облаков (<code>libsecuex_asr.so</code>, <strong>2.0 МБ</strong>, <code>arm64-v8a</code>, <code>16 KB</code>, привязка к большим ядрам). Поддерживает <strong>E2EE-голосовые</strong>, кнопку <code>→A</code> в пузырьке с волнистым прогрессом, копирование / повтор / удаление и локальный кеш. В APK изначально <strong>0 МБ моделей</strong> — по требованию доступны <strong>38 INT4-паков</strong> (~29–38 МБ) + опциональные <code>tinylid</code> (автоопределение языка) и <code>tinypar</code> (абзацы).',
      'features.asrChip': '0 МБ в APK',
      'features.chatTitle': 'Реакции, черновики и свайпы',
      'features.chatText':
        'Оптимистичная отправка, свайп для ответа, редактирование и удаление. В пилюле быстрых реакций (до 8 своих + двойной тап) — стрелка в <strong>полное меню из 4 категорий</strong> (<em>Смайлы</em>, <em>Жесты</em>, <em>Сердца</em>, <em>Предметы</em>). Постоянные <strong>черновики</strong> для каждого чата сохраняются между перезапусками.',
      'features.syncTitle': 'Всегда онлайн и уведомления',
      'features.syncText':
        'Фоновый <code>MatrixSyncService</code> (<code>remoteMessaging</code>, <code>START_STICKY</code>) с <code>NetworkCallback</code>, автозапуском после перезагрузки, <code>set_presence=online</code>, 3 каналами уведомлений, кнопкой «Прочитано» и расшифровкой превью E2EE.',
      'features.customTitle': 'Папки, настройки и аватарки',
      'features.customText':
        'Настройки разнесены на <strong>5 разделов M3E</strong> с плавной навигацией назад. Свои папки с иконками, отключение вкладок, локальные и глобальные названия (с авто-фолбэком при <code>403</code>) и локальные аватарки.',
      'features.mediaTitle': 'Медиа, GIF и файлы',
      'features.mediaText':
        'Встроенные превью фото и анимированных GIF через <code>Coil</code>, просмотрщик медиа M3E с масштабированием и сохранение файлов в <code>Downloads/Secuex</code> с сохранением исходного формата.',
      'features.hapticsTitle': 'Настроенный виброотклик (LRA Haptics)',
      'features.hapticsText':
        'Построен на HD-примитивах <code>VibrationEffect.Composition</code> (<code>LOW_TICK</code>, <code>TICK</code>, <code>CLICK</code>, <code>THUD</code>, <code>QUICK_RISE</code>) через <code>USAGE_TOUCH</code>. На устройствах без примитивов (например, <strong>Sony Xperia 5 IV</strong> на Android 14 с <code>mSupportedBraking=[]</code>) автоматически переходит на аппаратные <code>TEXTURE_TICK</code> / <code>EFFECT_TICK</code>. В настройках есть 3 уровня силы, тест эффектов и ползунок шага прокрутки <code>48–240 dp</code>.',
      'features.hapticsChip3': '3 уровня силы',
      'features.i18nTitle': 'RU / EN без моргания',
      'features.i18nText':
        'Переключение <strong>Система / English / Русский</strong> обновляет <code>LocalContext</code>, <code>LocalConfiguration</code> и <code>LocalResources</code> прямо на лету — без пересоздания <code>MainActivity</code>.',
      'features.adaptiveTitle': 'Адаптивный M3E и тёмный Monet',
      'features.adaptiveText':
        'Динамические цвета с улучшенным контрастом расшифровок и цитат в тёмной Monet-палитре, 4 пресета, органические формы (<code>Cookie4Sided</code>, <code>Cookie9Sided</code>, <code>Clover4Leaf</code>) и двухпанельный режим list-detail для планшетов и складных экранов.',
      'features.authTitle': 'Discovery, SSO и Demo-режим',
      'features.authText':
        'Поиск сервера через <code>.well-known</code>, вход по паролю, регистрация (в том числе по токену), SSO-редирект (<code>secuex://auth</code>) и локальный Demo-режим без создания аккаунта.',
      'lab.kicker': 'Интерактивный обзор',
      'lab.title': 'Интерфейс, виброотклик и устройство проекта',
      'lab.lead':
        'Переключайте вкладки ниже, чтобы осмотреть макеты экранов, протестировать модель LRA-импульсов и изучить стек и структуру кода.',
      'lab.tabScreens': 'Экраны M3E',
      'lab.tabChangelog': 'Что нового',
      'lab.tabHaptics': 'LRA Haptics',
      'lab.tabArch': 'Стек и код',
      'cl.latestBadge': 'Актуальный релиз',
      'cl.v040List':
        '<li><strong>Настоящее Matrix E2EE на <code>matrix-sdk-crypto</code> (<code>vodozemac</code>):</strong> замена самописного Olm/Megolm и <code>bouncycastle-bcprov</code> на <code>crypto-android:26.12.17</code> (<code>OlmMachine</code>, <code>16 KB</code>) с проверенной совместимостью с <strong>Element Classic</strong>, зашифрованным SQLite-хранилищем и ротацией Megolm.</li>' +
        '<li><strong>Усиление безопасности:</strong> без отката на открытые <code>SharedPreferences</code>, HTTPS-only, <code>allowBackup="false"</code>, обязательный <code>hashes.sha256</code> для вложений в <code>AttachmentCrypto</code>, вырезание <code>Log.v/d/i</code> в release.</li>' +
        '<li><strong>Переписка и UI:</strong> полное меню эмодзи-реакций (4 категории), 5 разделов настроек M3E, постоянные черновики для каждого чата и улучшенный контраст в тёмной Monet-палитре.</li>',
      'cl.v030List':
        '<li><strong>Офлайн-расшифровка голосовых (TinyASR v10):</strong> <code>libsecuex_asr.so</code> (2.0 МБ, <code>16 KB</code>), работа с E2EE-голосовыми, декодирование <code>.m4a</code> / <code>.ogg</code> в 16 kHz mono PCM.</li>' +
        '<li><strong>38 INT4 языковых паков по требованию</strong> (~29–38 МБ, изначально 0 МБ в APK), поиск, прогресс, отмена и удаление + опциональные <code>tinylid</code> (~3.7 МБ), <code>tinypar</code> (~0.7 МБ) и авто-<code>silero_vad.onnx</code> (~1.9 МБ).</li>' +
        '<li><strong>Кнопка <code>→A</code> в пузырьке</strong> с карточкой расшифровки, локальным кешем и экраном настроек Voice transcription.</li>',
      'cl.v020List':
        '<li>Голосовые сообщения: запись с живой формой волны, воспроизведение с перемоткой и скоростью <code>1× / 1.5× / 2×</code>.</li>' +
        '<li>Настраиваемая реакция по двойному тапу, доработанная шторка действий и LRA-виброотклик с интервалом толчков.</li>',
      'cl.v010List':
        '<li>Первый публичный релиз: Matrix-переписка, дизайн Material 3 Expressive, свои папки, мгновенная смена языка, фоновый онлайн и уведомления.</li>',
      'shots.lead':
        'Нажмите на любой экран, чтобы открыть его в полном размере. Скриншоты автоматически переключаются между светлой и тёмной темой сайта.',
      'shots.s0Title': 'Чаты, поиск и вкладки',
      'shots.s0Desc': 'Плавающий поиск со статусом «Онлайн», аватары MaterialShapes, чипы категорий и extended FAB «Новый чат».',
      'shots.s1Title': 'Переписка и E2EE',
      'shots.s1Desc': 'Плавающая шапка с шифрованием, догрузка ранних сообщений, группировка пузырей и композер с органической кнопкой вложений.',
      'shots.s2Title': 'Новый чат и переключатель E2EE',
      'shots.s2Desc': 'Bottom sheet для личного чата, создания или входа в комнату с тумблером сквозного шифрования (vodozemac).',
      'haptics.title': 'Симулятор профилей SecuexHaptics.kt',
      'haptics.desc':
        'Выберите силу и нажмите на тип события — график покажет точный паттерн HD-примитивов (и задержку замедляющихся тиков прокрутки). На поддерживаемых Android-браузерах также сработает <code>navigator.vibrate</code>.',
      'haptics.strengthLabel': 'Сила отклика (scale)',
      'haptics.subtle': 'Мягкий · 0.60×',
      'haptics.balanced': 'Средний · 0.82×',
      'haptics.crisp': 'Чёткий · 1.00×',
      'haptics.effectsLabel': 'Предпросмотр эффектов',
      'haptics.tick': 'Тик',
      'haptics.click': 'Клик',
      'haptics.swipe': 'Свайп',
      'haptics.reaction': 'Реакция',
      'haptics.confirm': 'Двойной',
      'haptics.scroll': 'Прокрутка',
      'haptics.intervalLabel': 'Интервал тиков при пролистывании',
      'haptics.noteDefault':
        'Fallback на устройствах без Composition (Sony Xperia 5 IV, Android 14): аппаратные SEGMENT_FREQUENT_TICK → TEXTURE_TICK / EFFECT_TICK с активным торможением.',
      'arch.stackTitle': 'Технологический стек',
      'arch.colLayer': 'Слой',
      'arch.colTech': 'Технология',
      'arch.lLang': 'Язык',
      'arch.lUi': 'Интерфейс',
      'arch.lNet': 'Сеть',
      'arch.lAsync': 'Асинхронность',
      'arch.lMedia': 'Медиа',
      'arch.lCrypto': 'Криптография и хранение',
      'arch.lTest': 'Тестирование',
      'arch.treeTitle': 'Модульная структура',
      'arch.permsTitle': 'Разрешения Android',
      'dl.kicker': 'Скачать и собрать',
      'dl.title': 'Попробуйте Secuex на Android',
      'dl.text':
        'Проверьте последний релиз на GitHub или соберите APK локально за одну команду. Для знакомства с интерфейсом не нужен даже аккаунт — встроен интерактивный Demo-режим.',
      'dl.cta': 'Скачать app-release.apk',
      'dl.copyBtn': 'Копировать команду сборки',
      'dl.copied': 'Скопировано!',
      'dl.repoBtn': 'Исходный код',
      'dl.step1Title': 'Клонируйте репозиторий',
      'dl.step2Title': 'Запустите тесты и сборку',
      'dl.step2Text': 'Выполните <code>./gradlew testDebugUnitTest assembleDebug</code> (нужен JDK 17+ и Android SDK API 37).',
      'dl.step3Title': 'Подключите сервер или Demo',
      'dl.step3Text': 'Укажите свой Matrix homeserver (поддерживается <code>.well-known</code> и SSO) или откройте встроенный Demo-workspace.',
      'footer.repo': 'Репозиторий',
      'footer.releases': 'Релизы',
      'footer.license': 'Лицензия MIT',
    },
    en: {
      pageTitle: 'Secuex — Matrix Client with vodozemac E2EE & Material 3 Expressive',
      'nav.about': 'Overview',
      'nav.features': 'Features',
      'nav.lab': 'Interactive',
      'nav.download': 'Download',
      'nav.cta': 'APK',
      'hero.eyebrow': 'Material 3 Expressive · Android 8.0+ · {version}',
      'hero.title': 'Matrix client with vodozemac E2EE & M3E craft',
      'hero.subtitle':
        '<strong>Secuex</strong> is a modern Android Matrix client designed in <strong>Material 3 Expressive</strong>: real <strong>matrix-sdk-crypto (vodozemac)</strong> encryption compatible with Element Classic, offline <strong>TinyASR</strong> voice transcription, persistent drafts, full emoji reactions, categorized settings, and tuned <strong>LRA haptics</strong>.',
      'hero.download': 'GitHub Releases',
      'hero.tryLab': 'Interactive demo',
      'hero.github': 'GitHub',
      'stats.engineLabel': 'E2EE',
      'stats.asrLabel': 'Offline ASR',
      'stats.uiLabel': 'Design',
      'demo.statusTyping': 'Typing… · E2EE',
      'demo.statusOnline': '4 members · M3E',
      'demo.statusPublic': '128 members · v3 sync',
      'demo.syncLive': 'Live',
      'demo.placeholder': 'Message…',
      'demo.hint': 'Tap any message to react or reply · sends optimistically',
      'demo.replyBtn': 'Reply',
      'demo.sending': 'Sending…',
      'demo.sent': 'Sent ✓',
      'demo.you': 'You',
      'accent.label': 'Accent:',
      'features.kicker': 'Features',
      'features.title': 'Everything you need for Matrix — secure, fast, and on-device',
      'features.lead':
        'Secuex combines audited vodozemac cryptography, local speech transcription, lively Material 3 Expressive design, and thoughtful daily-driver polish.',
      'features.e2eeTitle': 'Real Matrix E2EE (vodozemac)',
      'features.e2eeText':
        'In v0.4.0, custom Olm/Megolm and Bouncy Castle were replaced by official <strong><code>org.matrix.rustcomponents:crypto-android:26.12.17</code></strong> (<code>OlmMachine</code>, <code>arm64-v8a</code>, <code>16 KB</code> aligned). Verified two-way interoperability with <strong>Element Classic</strong>, encrypted SQLite store (32-byte key in <code>EncryptedSharedPreferences</code>), signature checks, Megolm rotation (7 days / 100 msgs &amp; on leave/ban), and no auto-forwarding keys to unverified devices.',
      'features.secTitle': 'Security hardening',
      'features.secText':
        'HTTPS-only (<code>usesCleartextTraffic="false"</code>, <code>network_security_config.xml</code>), cloud backups disabled (<code>allowBackup="false"</code>), no silent plaintext <code>SharedPreferences</code> fallback, mandatory <code>hashes.sha256</code> check for encrypted attachments in <code>AttachmentCrypto</code> (<code>A256CTR</code>), and <code>Log.v/d/i</code> stripped in release.',
      'features.voiceTitle': 'Voice messages',
      'features.voiceText':
        'Record with live waveform (<code>.m4a</code> AAC, 48 kHz mono), play back with waveform scrubbing and <code>1× / 1.5× / 2×</code> speed control. Works seamlessly in E2EE chats.',
      'features.asrTitle': 'Offline voice transcription (TinyASR v10)',
      'features.asrText':
        'On-device speech recognition with zero cloud dependency (<code>libsecuex_asr.so</code>, <strong>2.0 MB</strong>, <code>arm64-v8a</code>, <code>16 KB</code> aligned, big-core pinning). Supports <strong>E2EE voice notes</strong>, <code>→A</code> button inside bubbles with wavy progress, copy / re-transcribe / delete, and local cache. <strong>0 MB models bundled</strong> — download only what you need from <strong>38 INT4 packs</strong> (~29–38 MB) plus optional <code>tinylid</code> and <code>tinypar</code>.',
      'features.asrChip': '0 MB bundled',
      'features.chatTitle': 'Reactions, drafts & swipes',
      'features.chatText':
        'Optimistic sending, swipe-to-reply, edit, and redact. The quick reaction pill (up to 8 custom + double-tap) expands into a <strong>4-category emoji picker</strong> (<em>Smileys</em>, <em>Gestures</em>, <em>Hearts</em>, <em>Objects</em>). <strong>Persistent per-room drafts</strong> survive switching chats and app restarts.',
      'features.syncTitle': 'Always-online sync & notifications',
      'features.syncText':
        'Persistent <code>MatrixSyncService</code> (<code>remoteMessaging</code>, <code>START_STICKY</code>) with <code>NetworkCallback</code>, boot restart, <code>set_presence=online</code>, 3 notification channels, Mark read action, and decrypted E2EE previews.',
      'features.customTitle': 'Folders, settings & local avatars',
      'features.customText':
        'Settings reorganized into <strong>5 M3E sections</strong> with smooth back navigation. Custom folders with icons, toggleable tabs, global or local room renaming (auto-fallback on <code>403</code>), and local avatar overrides.',
      'features.mediaTitle': 'Media, GIFs & Downloads',
      'features.mediaText':
        'Inline photo & animated GIF previews via <code>Coil</code>, zoomable M3E media viewer, and file downloads saved to <code>Downloads/Secuex</code> with original format preserved.',
      'features.hapticsTitle': 'Tuned LRA Haptics Engine',
      'features.hapticsText':
        'Built on <code>VibrationEffect.Composition</code> HD primitives (<code>LOW_TICK</code>, <code>TICK</code>, <code>CLICK</code>, <code>THUD</code>, <code>QUICK_RISE</code>) via <code>USAGE_TOUCH</code>. On devices without primitives (such as <strong>Sony Xperia 5 IV</strong> on Android 14 with <code>mSupportedBraking=[]</code>), automatically switches to hardware-baked <code>TEXTURE_TICK</code> / <code>EFFECT_TICK</code>. Includes 3 strength presets, effect previews, and a <code>48–240 dp</code> scroll tick slider.',
      'features.hapticsChip3': '3 strength presets',
      'features.i18nTitle': 'Flicker-free RU / EN switching',
      'features.i18nText':
        'Switching <strong>System / English / Русский</strong> updates <code>LocalContext</code>, <code>LocalConfiguration</code>, and <code>LocalResources</code> in place without recreating <code>MainActivity</code>.',
      'features.adaptiveTitle': 'Adaptive M3E & Dark Monet',
      'features.adaptiveText':
        'Dynamic Color with improved transcript & reply quote contrast in dark Monet palettes, 4 accent presets, expressive shapes (<code>Cookie4Sided</code>, <code>Cookie9Sided</code>, <code>Clover4Leaf</code>), and two-pane list-detail layout on tablets & foldables.',
      'features.authTitle': 'Discovery, SSO & Demo mode',
      'features.authText':
        '<code>.well-known</code> homeserver lookup, password login, registration (including token-based), SSO redirect (<code>secuex://auth</code>), and a local Demo workspace with no account required.',
      'lab.kicker': 'Interactive Tour',
      'lab.title': 'UI previews, haptics feel & architecture',
      'lab.lead':
        'Switch tabs below to explore screen mockups, preview the LRA impulse timing model, and inspect the exact stack and module layout.',
      'lab.tabScreens': 'M3E Screens',
      'lab.tabChangelog': 'What\'s New',
      'lab.tabHaptics': 'LRA Haptics',
      'lab.tabArch': 'Stack & Code',
      'cl.latestBadge': 'Latest release',
      'cl.v040List':
        '<li><strong>Real Matrix E2EE via <code>matrix-sdk-crypto</code> (<code>vodozemac</code>):</strong> replaced custom Olm/Megolm and <code>bouncycastle-bcprov</code> with <code>crypto-android:26.12.17</code> (<code>OlmMachine</code>, <code>16 KB</code>) verified against <strong>Element Classic</strong>, with encrypted SQLite store and Megolm rotation.</li>' +
        '<li><strong>Security hardening:</strong> no plaintext <code>SharedPreferences</code> fallback, HTTPS-only, <code>allowBackup="false"</code>, mandatory <code>hashes.sha256</code> checks in <code>AttachmentCrypto</code>, and <code>Log.v/d/i</code> stripped in release builds.</li>' +
        '<li><strong>Messaging &amp; UI:</strong> full 4-category emoji reaction picker, 5 categorized M3E settings sections, persistent per-room drafts, and dark Monet contrast fixes.</li>',
      'cl.v030List':
        '<li><strong>Offline voice transcription (TinyASR v10):</strong> <code>libsecuex_asr.so</code> (2.0 MB, <code>16 KB</code>), supports E2EE voice notes, decodes <code>.m4a</code> / <code>.ogg</code> to 16 kHz mono PCM.</li>' +
        '<li><strong>38 on-demand INT4 language packs</strong> (~29–38 MB, 0 MB initially bundled), search, wavy progress, cancel &amp; delete + optional <code>tinylid</code> (~3.7 MB), <code>tinypar</code> (~0.7 MB), and auto <code>silero_vad.onnx</code> (~1.9 MB).</li>' +
        '<li><strong>In-bubble <code>→A</code> button</strong> with expandable transcript card, local cache, and Voice transcription settings.</li>',
      'cl.v020List':
        '<li>Voice messages: recording with live waveform, playback with scrubbing and <code>1× / 1.5× / 2×</code> speed control.</li>' +
        '<li>Customizable double-tap reaction, refined message action sheet, and tuned LRA scroll ticks.</li>',
      'cl.v010List':
        '<li>Initial public release: Matrix messaging, Material 3 Expressive design, custom folders, instant language switching, and background sync with notifications.</li>',
      'shots.lead':
        'Tap any screen to inspect it full-size. Screenshots automatically switch between light and dark themes.',
      'shots.s0Title': 'Chats, Search & Tabs',
      'shots.s0Desc': 'Floating search bar with Online status pill, MaterialShapes avatars, category chips, and New chat extended FAB.',
      'shots.s1Title': 'Encrypted Timeline & E2EE',
      'shots.s1Desc': 'Floating encrypted header, history pagination, grouped bubbles, and composer with organic attachment button.',
      'shots.s2Title': 'New Chat & E2EE Toggle',
      'shots.s2Desc': 'Bottom sheet for direct chats, creating or joining rooms, with a toggle for vodozemac encryption.',
      'haptics.title': 'SecuexHaptics.kt Profile Simulator',
      'haptics.desc':
        'Pick a strength preset and trigger any cue — the scope plots exact HD primitive timing (and decelerating scroll ticks). On supported Android browsers it also invokes <code>navigator.vibrate</code>.',
      'haptics.strengthLabel': 'Strength preset (scale)',
      'haptics.subtle': 'Subtle · 0.60×',
      'haptics.balanced': 'Balanced · 0.82×',
      'haptics.crisp': 'Crisp · 1.00×',
      'haptics.effectsLabel': 'Preview effects',
      'haptics.tick': 'Tick',
      'haptics.click': 'Click',
      'haptics.swipe': 'Swipe',
      'haptics.reaction': 'Reaction',
      'haptics.confirm': 'Double',
      'haptics.scroll': 'Scroll',
      'haptics.intervalLabel': 'Scroll tick interval',
      'haptics.noteDefault':
        'Fallback on devices without Composition (Sony Xperia 5 IV, Android 14): hardware-baked SEGMENT_FREQUENT_TICK → TEXTURE_TICK / EFFECT_TICK with active braking.',
      'arch.stackTitle': 'Tech Stack',
      'arch.colLayer': 'Layer',
      'arch.colTech': 'Technology',
      'arch.lLang': 'Language',
      'arch.lUi': 'UI',
      'arch.lNet': 'Networking',
      'arch.lAsync': 'Concurrency',
      'arch.lMedia': 'Media',
      'arch.lCrypto': 'Crypto & Storage',
      'arch.lTest': 'Testing',
      'arch.treeTitle': 'Project Structure',
      'arch.permsTitle': 'Android Permissions',
      'dl.kicker': 'Download & Build',
      'dl.title': 'Try Secuex on Android',
      'dl.text':
        'Grab the latest release on GitHub or build the APK locally in a single command. You do not even need a Matrix account to explore — interactive Demo mode is built in.',
      'dl.cta': 'Download app-release.apk',
      'dl.copyBtn': 'Copy build command',
      'dl.copied': 'Copied!',
      'dl.repoBtn': 'Source code',
      'dl.step1Title': 'Clone the repository',
      'dl.step2Title': 'Run tests & build APK',
      'dl.step2Text': 'Run <code>./gradlew testDebugUnitTest assembleDebug</code> (requires JDK 17+ and Android SDK API 37).',
      'dl.step3Title': 'Connect your server or Demo',
      'dl.step3Text': 'Enter your Matrix homeserver (<code>.well-known</code> and SSO supported) or launch the built-in Demo workspace.',
      'footer.repo': 'Repository',
      'footer.releases': 'Releases',
      'footer.license': 'MIT License',
    },
  };

  const RICH_KEYS = new Set([
    'hero.subtitle',
    'features.e2eeText',
    'features.secText',
    'features.voiceText',
    'features.asrText',
    'features.chatText',
    'features.syncText',
    'features.customText',
    'features.mediaText',
    'features.hapticsText',
    'features.i18nText',
    'features.adaptiveText',
    'features.authText',
    'cl.v040List',
    'cl.v030List',
    'cl.v020List',
    'cl.v010List',
    'haptics.desc',
    'dl.step2Text',
    'dl.step3Text',
  ]);

  const DEMO_ROOMS = {
    alice: {
      name: 'Alice',
      initial: 'A',
      avatarClass: 'm3-avatar--cookie',
      encrypted: true,
      statusKey: 'demo.statusTyping',
      messages: {
        ru: [
          {
            id: 'a1',
            in: true,
            sender: 'Alice',
            text: 'Привет! Уже пробовал сборку Secuex в Material 3 Expressive?',
            reactions: [],
          },
          {
            id: 'a2',
            in: false,
            sender: 'Вы',
            text: 'Только что запустил — пружинная физика и морфинг форм ощущаются очень живо.',
            reactions: [
              { emoji: '🔥', count: 1, mine: false },
              { emoji: '❤️', count: 1, mine: true },
            ],
          },
          {
            id: 'a3',
            in: true,
            sender: 'Alice',
            text: 'А ещё ответы и быстрые реакции работают прямо inline ✨',
            replyTo: { sender: 'Вы', text: 'пружинная физика и морфинг форм…' },
            reactions: [],
          },
        ],
        en: [
          {
            id: 'a1',
            in: true,
            sender: 'Alice',
            text: 'Hey! Have you tried the new Material 3 Expressive build of Secuex?',
            reactions: [],
          },
          {
            id: 'a2',
            in: false,
            sender: 'You',
            text: 'Just launched it — spring physics and morphing shapes feel super snappy.',
            reactions: [
              { emoji: '🔥', count: 1, mine: false },
              { emoji: '❤️', count: 1, mine: true },
            ],
          },
          {
            id: 'a3',
            in: true,
            sender: 'Alice',
            text: 'Also inline replies and reactions work right inside the bubble ✨',
            replyTo: { sender: 'You', text: 'spring physics and morphing shapes…' },
            reactions: [],
          },
        ],
      },
    },
    design: {
      name: 'Secuex M3E Design',
      initial: 'S',
      avatarClass: 'm3-avatar--clover',
      encrypted: false,
      statusKey: 'demo.statusOnline',
      messages: {
        ru: [
          {
            id: 'd1',
            in: true,
            sender: 'Leo',
            text: 'Залил новые токены пузырей: 22dp внешний радиус, 6dp сгруппированный внутренний.',
            reactions: [],
          },
          {
            id: 'd2',
            in: true,
            grouped: true,
            sender: 'Sara',
            text: 'А аватары MaterialShapes + волнистый индикатор синхронизации сразу узнаются!',
            reactions: [
              { emoji: '👍', count: 3, mine: true },
              { emoji: '🎨', count: 2, mine: false },
            ],
          },
          {
            id: 'd3',
            in: false,
            sender: 'Вы',
            text: 'Переключите палитру ниже — вся тема и чат обновятся на лету.',
            reactions: [],
          },
        ],
        en: [
          {
            id: 'd1',
            in: true,
            sender: 'Leo',
            text: 'Uploaded new M3E tokens: 22dp outer bubble radius, 6dp grouped inner radius.',
            reactions: [],
          },
          {
            id: 'd2',
            in: true,
            grouped: true,
            sender: 'Sara',
            text: 'And MaterialShapes avatars + wavy sync indicator look unmistakable!',
            reactions: [
              { emoji: '👍', count: 3, mine: true },
              { emoji: '🎨', count: 2, mine: false },
            ],
          },
          {
            id: 'd3',
            in: false,
            sender: 'You',
            text: 'Try the accent swatches below — the whole site & chat re-theme live.',
            reactions: [],
          },
        ],
      },
    },
    hq: {
      name: 'Matrix HQ',
      initial: '#',
      avatarClass: 'm3-avatar--squircle',
      encrypted: false,
      statusKey: 'demo.statusPublic',
      messages: {
        ru: [
          {
            id: 'h1',
            in: true,
            sender: 'Sara',
            text: 'Добро пожаловать в Matrix HQ! Работает vodozemac E2EE и офлайн-ASR TinyASR.',
            reactions: [{ emoji: '🎉', count: 2, mine: false }],
          },
          {
            id: 'h2',
            in: true,
            grouped: true,
            sender: 'Leo',
            text: 'Фоновый сервис держит онлайн и переподключается сразу при появлении сети.',
            reactions: [],
          },
        ],
        en: [
          {
            id: 'h1',
            in: true,
            sender: 'Sara',
            text: 'Welcome to Matrix HQ! vodozemac E2EE and offline TinyASR are live.',
            reactions: [{ emoji: '🎉', count: 2, mine: false }],
          },
          {
            id: 'h2',
            in: true,
            grouped: true,
            sender: 'Leo',
            text: 'Background service keeps presence online and reconnects as soon as network returns.',
            reactions: [],
          },
        ],
      },
    },
  };

  // Clone user-added messages separately so language switch doesn't lose them
  const roomState = {};
  function getMessages(roomId) {
    if (!roomState[roomId]) {
      roomState[roomId] = { ru: structuredClone(DEMO_ROOMS[roomId].messages.ru), en: structuredClone(DEMO_ROOMS[roomId].messages.en) };
    }
    return roomState[roomId][currentLang];
  }

  const darkMediaQuery = window.matchMedia('(prefers-color-scheme: dark)');
  const DEFAULT_VERSION = 'v0.4.0';
  const LATEST_RELEASE_API = 'https://api.github.com/repos/semyqofu/secuex/releases/latest';
  const VERSION_CACHE_KEY = 'secuex-latest-release';
  const VERSION_CACHE_TTL_MS = 10 * 60 * 1000;

  let currentLang = 'ru';
  let latestVersion = DEFAULT_VERSION;
  let currentRoom = 'alice';
  let selectedMsgId = null;
  let replyDraft = null;
  let currentHapticKey = 'scroll';
  let currentStrengthScale = 0.82;
  let hapticStepDp = 96;
  let hapticAnimId = null;

  // DOM refs
  const langToggle = document.getElementById('langToggle');
  const langLabel = document.getElementById('langLabel');
  const themeToggle = document.getElementById('themeToggle');
  const accentCycleBtn = document.getElementById('accentCycleBtn');
  const accentNameEl = document.getElementById('accentName');
  const metaThemeColor = document.getElementById('metaThemeColor');

  const demoAvatar = document.getElementById('demoAvatar');
  const demoAvatarText = document.getElementById('demoAvatarText');
  const demoRoomName = document.getElementById('demoRoomName');
  const demoRoomStatus = document.getElementById('demoRoomStatus');
  const demoTimeline = document.getElementById('demoTimeline');
  const reactionPicker = document.getElementById('reactionPicker');
  const demoReplyBar = document.getElementById('demoReplyBar');
  const demoReplySender = document.getElementById('demoReplySender');
  const demoReplyText = document.getElementById('demoReplyText');
  const demoReplyCancel = document.getElementById('demoReplyCancel');
  const demoComposer = document.getElementById('demoComposer');
  const demoInput = document.getElementById('demoInput');

  const hapticCanvas = document.getElementById('hapticCanvas');
  const hapticScopeTitle = document.getElementById('hapticScopeTitle');
  const hapticScopeMeta = document.getElementById('hapticScopeMeta');
  const hapticStepSlider = document.getElementById('hapticStepSlider');
  const hapticStepValue = document.getElementById('hapticStepValue');

  const copyBuildBtn = document.getElementById('copyBuildBtn');
  const copyBuildLabel = document.getElementById('copyBuildLabel');

  function getActiveTheme() {
    const explicit = document.documentElement.getAttribute('data-theme');
    if (explicit === 'dark' || explicit === 'light') return explicit;
    return darkMediaQuery.matches ? 'dark' : 'light';
  }

  function getActiveAccent() {
    const acc = document.documentElement.getAttribute('data-accent');
    return ACCENTS[acc] ? acc : 'mint';
  }

  function updateMetaThemeColor() {
    const accent = ACCENTS[getActiveAccent()];
    metaThemeColor.setAttribute('content', getActiveTheme() === 'dark' ? accent.darkMeta : accent.lightMeta);
  }

  function applyAccent(accentKey) {
    const key = ACCENTS[accentKey] ? accentKey : 'mint';
    document.documentElement.setAttribute('data-accent', key);
    if (accentNameEl) accentNameEl.textContent = ACCENTS[key].name;
    document.querySelectorAll('[data-accent-pick]').forEach((btn) => {
      const isMatch = btn.getAttribute('data-accent-pick') === key;
      btn.classList.toggle('is-active', isMatch);
      btn.setAttribute('aria-pressed', String(isMatch));
    });
    try {
      localStorage.setItem('secuex-accent', key);
    } catch (_) {
      // ignore
    }
    updateMetaThemeColor();
    drawHapticScope(currentHapticKey, 1);
  }

  function applyLanguage(lang) {
    currentLang = lang;
    document.documentElement.lang = lang;
    const dict = I18N[lang];
    document.title = dict.pageTitle;
    langLabel.textContent = lang === 'ru' ? 'EN' : 'RU';

    document.querySelectorAll('[data-i18n]').forEach((el) => {
      const key = el.getAttribute('data-i18n');
      if (dict[key] === undefined) return;
      const value = key === 'hero.eyebrow' ? dict[key].replace('{version}', latestVersion) : dict[key];
      if (RICH_KEYS.has(key)) {
        el.innerHTML = value;
      } else {
        el.textContent = value;
      }
    });

    document.querySelectorAll('[data-i18n-placeholder]').forEach((el) => {
      const key = el.getAttribute('data-i18n-placeholder');
      if (dict[key] !== undefined) el.setAttribute('placeholder', dict[key]);
    });

    selectedMsgId = null;
    reactionPicker.hidden = true;
    renderRoom();
    updateScreenshots();
  }

  // ---- Interactive Phone Demo ----
  function renderRoomHeader() {
    const room = DEMO_ROOMS[currentRoom];
    demoAvatar.className = `m3-avatar ${room.avatarClass}`;
    demoAvatarText.textContent = room.initial;
    const lock = demoAvatar.querySelector('.m3-avatar__lock');
    if (lock) lock.hidden = !room.encrypted;
    demoRoomName.textContent = room.name;

    const statusSpan = demoRoomStatus.querySelector('[data-i18n]');
    if (statusSpan) {
      statusSpan.setAttribute('data-i18n', room.statusKey);
      statusSpan.textContent = I18N[currentLang][room.statusKey];
    }
  }

  function toggleReaction(msgId, emoji) {
    const msgs = getMessages(currentRoom);
    const target = msgs.find((m) => m.id === msgId);
    if (!target) return;
    const existing = target.reactions.find((r) => r.emoji === emoji);
    if (existing) {
      if (existing.mine) {
        existing.count -= 1;
        existing.mine = false;
        if (existing.count <= 0) {
          target.reactions = target.reactions.filter((r) => r.emoji !== emoji);
        }
      } else {
        existing.count += 1;
        existing.mine = true;
      }
    } else {
      target.reactions.push({ emoji, count: 1, mine: true });
    }
    reactionPicker.hidden = true;
    selectedMsgId = null;
    renderTimeline();
  }

  function openPickerFor(msgId) {
    if (selectedMsgId === msgId && !reactionPicker.hidden) {
      reactionPicker.hidden = true;
      selectedMsgId = null;
      return;
    }
    selectedMsgId = msgId;
    reactionPicker.innerHTML = '';
    QUICK_REACTIONS.forEach((emoji) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'rx-pick-btn';
      btn.textContent = emoji;
      btn.setAttribute('aria-label', emoji);
      btn.addEventListener('click', () => toggleReaction(msgId, emoji));
      reactionPicker.appendChild(btn);
    });
    const replyBtn = document.createElement('button');
    replyBtn.type = 'button';
    replyBtn.className = 'rx-pick-btn rx-pick-btn--reply';
    replyBtn.textContent = I18N[currentLang]['demo.replyBtn'];
    replyBtn.addEventListener('click', () => {
      const msg = getMessages(currentRoom).find((m) => m.id === msgId);
      if (msg) {
        replyDraft = { sender: msg.sender, text: msg.text.slice(0, 48) };
        demoReplySender.textContent = replyDraft.sender;
        demoReplyText.textContent = replyDraft.text;
        demoReplyBar.hidden = false;
        demoInput.focus();
      }
      reactionPicker.hidden = true;
      selectedMsgId = null;
    });
    reactionPicker.appendChild(replyBtn);
    reactionPicker.hidden = false;
  }

  function renderTimeline() {
    const msgs = getMessages(currentRoom);
    demoTimeline.innerHTML = '';
    msgs.forEach((m) => {
      const wrap = document.createElement('div');
      wrap.className = `msg-wrap ${m.in ? 'msg-wrap--in' : 'msg-wrap--out'}${m.grouped ? ' is-grouped' : ''}`;

      if (m.in && !m.grouped && currentRoom !== 'alice') {
        const sender = document.createElement('span');
        sender.className = 'msg-sender';
        sender.textContent = m.sender;
        wrap.appendChild(sender);
      }

      const bubble = document.createElement('button');
      bubble.type = 'button';
      bubble.className = 'msg-bubble';
      bubble.addEventListener('click', () => openPickerFor(m.id));

      if (m.replyTo) {
        const quote = document.createElement('span');
        quote.className = 'msg-reply-quote';
        quote.textContent = `${m.replyTo.sender}: ${m.replyTo.text}`;
        bubble.appendChild(quote);
      }

      const body = document.createElement('span');
      body.textContent = m.text;
      bubble.appendChild(body);
      wrap.appendChild(bubble);

      if (m.reactions.length > 0) {
        const rxRow = document.createElement('div');
        rxRow.className = 'msg-reactions';
        m.reactions.forEach((rx) => {
          const chip = document.createElement('button');
          chip.type = 'button';
          chip.className = `rx-chip${rx.mine ? ' is-mine' : ''}`;
          chip.textContent = `${rx.emoji} ${rx.count}`;
          chip.addEventListener('click', () => toggleReaction(m.id, rx.emoji));
          rxRow.appendChild(chip);
        });
        wrap.appendChild(rxRow);
      }

      if (m.status) {
        const meta = document.createElement('span');
        meta.className = 'msg-meta';
        meta.textContent = I18N[currentLang][m.status === 'sending' ? 'demo.sending' : 'demo.sent'];
        wrap.appendChild(meta);
      }

      demoTimeline.appendChild(wrap);
    });
    demoTimeline.scrollTop = demoTimeline.scrollHeight;
  }

  function renderRoom() {
    renderRoomHeader();
    renderTimeline();
  }

  document.querySelectorAll('.room-pill').forEach((pill) => {
    pill.addEventListener('click', () => {
      const next = pill.getAttribute('data-room');
      if (!next || !DEMO_ROOMS[next]) return;
      currentRoom = next;
      selectedMsgId = null;
      reactionPicker.hidden = true;
      document.querySelectorAll('.room-pill').forEach((p) => {
        const active = p === pill;
        p.classList.toggle('is-active', active);
        p.setAttribute('aria-selected', String(active));
      });
      renderRoom();
    });
  });

  demoReplyCancel.addEventListener('click', () => {
    replyDraft = null;
    demoReplyBar.hidden = true;
  });

  demoComposer.addEventListener('submit', (e) => {
    e.preventDefault();
    const text = demoInput.value.trim();
    if (!text) return;
    const msgs = getMessages(currentRoom);
    const id = `local-${Date.now()}`;
    const entry = {
      id,
      in: false,
      sender: I18N[currentLang]['demo.you'],
      text,
      replyTo: replyDraft ? { ...replyDraft } : null,
      reactions: [],
      status: 'sending',
    };
    msgs.push(entry);
    demoInput.value = '';
    replyDraft = null;
    demoReplyBar.hidden = true;
    renderTimeline();

    window.setTimeout(() => {
      entry.status = 'sent';
      renderTimeline();
    }, 650);
  });

  // ---- Interactive Lab Tabs ----
  const labTabs = Array.from(document.querySelectorAll('.lab-tab'));
  function activateTab(tab) {
    const target = tab.getAttribute('data-tab');
    labTabs.forEach((t) => {
      const isActive = t === tab;
      t.classList.toggle('is-active', isActive);
      t.setAttribute('aria-selected', String(isActive));
      const panel = document.getElementById(t.getAttribute('aria-controls'));
      if (panel) panel.hidden = !isActive;
    });
    if (target === 'haptics') {
      drawHapticScope(currentHapticKey, 1);
    }
  }

  labTabs.forEach((tab, idx) => {
    tab.addEventListener('click', () => activateTab(tab));
    tab.addEventListener('keydown', (e) => {
      let nextIdx = null;
      if (e.key === 'ArrowRight') nextIdx = (idx + 1) % labTabs.length;
      if (e.key === 'ArrowLeft') nextIdx = (idx - 1 + labTabs.length) % labTabs.length;
      if (e.key === 'Home') nextIdx = 0;
      if (e.key === 'End') nextIdx = labTabs.length - 1;
      if (nextIdx !== null) {
        e.preventDefault();
        labTabs[nextIdx].focus();
        activateTab(labTabs[nextIdx]);
      }
    });
  });

  // ---- LRA Haptics Scope Visualizer (matches SecuexHaptics.kt) ----
  const HAPTIC_PROFILES = {
    tick: {
      fn: 'tick()',
      meta: 'PRIMITIVE_LOW_TICK',
      duration: 140,
      pulses: [{ t: 20, amp: 0.68, w: 18, label: 'LOW_TICK' }],
      vibrate: [12],
    },
    click: {
      fn: 'click()',
      meta: 'PRIMITIVE_CLICK',
      duration: 160,
      pulses: [{ t: 24, amp: 0.72, w: 22, label: 'CLICK' }],
      vibrate: [18],
    },
    swipe: {
      fn: 'swipeLatch()',
      meta: 'THUD + TICK (+10ms)',
      duration: 200,
      pulses: [
        { t: 22, amp: 0.58, w: 24, label: 'THUD' },
        { t: 56, amp: 0.80, w: 16, label: 'TICK' },
      ],
      vibrate: [18, 12, 10],
    },
    reaction: {
      fn: 'reaction()',
      meta: 'TICK + CLICK (+32ms)',
      duration: 220,
      pulses: [
        { t: 22, amp: 0.52, w: 16, label: 'TICK' },
        { t: 70, amp: 0.64, w: 20, label: 'CLICK' },
      ],
      vibrate: [12, 24, 14],
    },
    confirm: {
      fn: 'confirm()',
      meta: 'CLICK × 2 (+48ms)',
      duration: 240,
      pulses: [
        { t: 22, amp: 0.58, w: 20, label: 'CLICK' },
        { t: 90, amp: 0.86, w: 24, label: 'CLICK' },
      ],
      vibrate: [16, 36, 20],
    },
    scroll: {
      fn: 'scrollDecelPreview()',
      meta: 'PRIMITIVE_LOW_TICK × 5',
      duration: 720,
      pulses: [
        { t: 20, amp: 0.70, w: 18, label: '0ms' },
        { t: 104, amp: 0.58, w: 17, label: '+72' },
        { t: 226, amp: 0.46, w: 16, label: '+108' },
        { t: 406, amp: 0.34, w: 15, label: '+160' },
        { t: 646, amp: 0.24, w: 14, label: '+230' },
      ],
      vibrate: [10, 72, 9, 108, 8, 160, 7],
    },
  };

  function getScaledScrollPulses() {
    const ratio = hapticStepDp / 96;
    const base = [0, 72, 180, 340, 570];
    const amps = [0.70, 0.58, 0.46, 0.34, 0.24];
    const maxT = Math.max(480, 20 + base[4] * ratio + 80);
    return {
      duration: maxT,
      pulses: base.map((t, i) => ({
        t: 24 + t * ratio,
        amp: amps[i],
        w: 18 - i,
        label: i === 0 ? '0ms' : `+${Math.round((base[i] - base[i - 1]) * ratio)}`,
      })),
    };
  }

  function drawHapticScope(key, progress = 1) {
    if (!hapticCanvas) return;
    const ctx = hapticCanvas.getContext('2d');
    const w = hapticCanvas.width;
    const h = hapticCanvas.height;
    const cs = getComputedStyle(document.documentElement);
    const primary = cs.getPropertyValue('--md-sys-color-primary').trim() || '#006b54';
    const primaryContainer = cs.getPropertyValue('--md-sys-color-primary-container').trim() || '#8ef7d4';
    const muted = cs.getPropertyValue('--md-sys-color-on-surface-variant').trim() || '#4f5a55';
    const outline = cs.getPropertyValue('--md-sys-color-outline-variant').trim() || '#bfc9c3';

    const profile = HAPTIC_PROFILES[key] || HAPTIC_PROFILES.scroll;
    const data = key === 'scroll' ? getScaledScrollPulses() : profile;

    hapticScopeTitle.textContent = profile.fn;
    hapticScopeMeta.textContent = key === 'scroll' ? `${profile.meta} · ${hapticStepDp} dp` : `${profile.meta} · ${Math.round(currentStrengthScale * 100)}%`;

    ctx.clearRect(0, 0, w, h);

    // Subtle baseline & grid lines
    const midY = h * 0.62;
    ctx.strokeStyle = outline;
    ctx.globalAlpha = 0.45;
    ctx.lineWidth = 1;
    for (let y = 36; y < h - 24; y += 36) {
      ctx.beginPath();
      ctx.moveTo(16, y);
      ctx.lineTo(w - 16, y);
      ctx.stroke();
    }
    ctx.globalAlpha = 1;

    ctx.strokeStyle = outline;
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(16, midY);
    ctx.lineTo(w - 16, midY);
    ctx.stroke();

    const plotW = w - 48;
    const playX = 24 + plotW * progress;

    // Draw each actively-braked LRA envelope pulse
    data.pulses.forEach((p) => {
      const cx = 24 + (p.t / data.duration) * plotW;
      const amp = Math.min(1, p.amp * currentStrengthScale);
      const peakH = amp * 82;
      const active = cx <= playX + 8;

      if (active) {
        // Soft glow fill
        ctx.fillStyle = primaryContainer;
        ctx.globalAlpha = 0.55;
        ctx.beginPath();
        ctx.roundRect(cx - p.w * 0.6, midY - peakH, p.w * 1.2, peakH + 6, 8);
        ctx.fill();
        ctx.globalAlpha = 1;

        // Crisp damped oscillation waveform
        ctx.strokeStyle = primary;
        ctx.lineWidth = 2.6;
        ctx.beginPath();
        const half = p.w * 0.9;
        for (let dx = -half; dx <= half; dx += 1) {
          const norm = dx / half;
          const env = Math.exp(-norm * norm * 3.8);
          const wave = Math.cos(norm * Math.PI * 2.5) * env * peakH;
          const px = cx + dx;
          const py = midY - Math.abs(wave) * 0.85 - wave * 0.25;
          if (dx === -half) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        }
        ctx.stroke();

        // Peak cap dot
        ctx.fillStyle = primary;
        ctx.beginPath();
        ctx.arc(cx, midY - peakH + 2, 3.5, 0, Math.PI * 2);
        ctx.fill();
      }

      // Label
      ctx.fillStyle = muted;
      ctx.font = '600 11px Roboto Flex, system-ui, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(p.label, cx, h - 14);
    });

    // Sweep cursor while animating
    if (progress < 1) {
      ctx.strokeStyle = primary;
      ctx.globalAlpha = 0.55;
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.moveTo(playX, 18);
      ctx.lineTo(playX, h - 30);
      ctx.stroke();
      ctx.globalAlpha = 1;
    }
  }

  function triggerHapticPreview(key) {
    currentHapticKey = key;
    if (hapticAnimId) cancelAnimationFrame(hapticAnimId);
    const profile = HAPTIC_PROFILES[key] || HAPTIC_PROFILES.scroll;
    const data = key === 'scroll' ? getScaledScrollPulses() : profile;

    if (typeof navigator.vibrate === 'function') {
      try {
        navigator.vibrate(profile.vibrate.map((ms) => Math.max(4, Math.round(ms * currentStrengthScale))));
      } catch (_) {
        // ignore vibration permission errors
      }
    }

    const start = performance.now();
    const totalMs = Math.max(260, Math.min(900, data.duration));
    const step = (now) => {
      const progress = Math.min(1, (now - start) / totalMs);
      drawHapticScope(key, progress);
      if (progress < 1) {
        hapticAnimId = requestAnimationFrame(step);
      }
    };
    hapticAnimId = requestAnimationFrame(step);
  }

  document.querySelectorAll('[data-strength]').forEach((btn) => {
    btn.addEventListener('click', () => {
      currentStrengthScale = Number(btn.getAttribute('data-scale')) || 0.82;
      document.querySelectorAll('[data-strength]').forEach((b) => b.classList.toggle('is-active', b === btn));
      triggerHapticPreview(currentHapticKey);
    });
  });

  document.querySelectorAll('[data-haptic]').forEach((btn) => {
    btn.addEventListener('click', () => {
      triggerHapticPreview(btn.getAttribute('data-haptic'));
    });
  });

  if (hapticStepSlider) {
    hapticStepSlider.addEventListener('input', () => {
      hapticStepDp = Number(hapticStepSlider.value);
      hapticStepValue.textContent = `${hapticStepDp} dp`;
      currentHapticKey = 'scroll';
      drawHapticScope('scroll', 1);
    });
  }

  // ---- Theme-Aware Screenshots & Lightbox ----
  const SHOTS = [
    { key: 'rooms', titleKey: 'shots.s0Title', descKey: 'shots.s0Desc' },
    { key: 'chat', titleKey: 'shots.s1Title', descKey: 'shots.s1Desc' },
    { key: 'newchat', titleKey: 'shots.s2Title', descKey: 'shots.s2Desc' },
  ];
  let activeShotIndex = 0;
  const lightbox = document.getElementById('lightbox');
  const lightboxImg = document.getElementById('lightboxImg');
  const lightboxTitle = document.getElementById('lightboxTitle');
  const lightboxDesc = document.getElementById('lightboxDesc');
  const lightboxClose = document.getElementById('lightboxClose');
  const lightboxPrev = document.getElementById('lightboxPrev');
  const lightboxNext = document.getElementById('lightboxNext');

  function getShotSrc(key) {
    return `assets/screenshots/screen-${key}-${getActiveTheme()}.webp`;
  }

  function renderLightbox(index) {
    if (!lightbox) return;
    activeShotIndex = (index + SHOTS.length) % SHOTS.length;
    const shot = SHOTS[activeShotIndex];
    const dict = I18N[currentLang];
    lightboxImg.src = getShotSrc(shot.key);
    lightboxImg.alt = dict[shot.titleKey];
    lightboxTitle.textContent = dict[shot.titleKey];
    lightboxDesc.textContent = dict[shot.descKey];
  }

  function updateScreenshots() {
    const dict = I18N[currentLang];
    document.querySelectorAll('.shot-card__trigger').forEach((btn) => {
      const idx = Number(btn.getAttribute('data-shot-index'));
      const shot = SHOTS[idx];
      const img = btn.querySelector('img');
      if (shot && img) {
        img.src = getShotSrc(shot.key);
        img.alt = dict[shot.titleKey];
      }
    });
    if (lightbox && lightbox.open) {
      renderLightbox(activeShotIndex);
    }
  }

  document.querySelectorAll('.shot-card__trigger').forEach((btn) => {
    btn.addEventListener('click', () => {
      const idx = Number(btn.getAttribute('data-shot-index')) || 0;
      renderLightbox(idx);
      if (lightbox) lightbox.showModal();
    });
  });

  if (lightbox) {
    lightboxClose.addEventListener('click', () => lightbox.close());
    lightboxPrev.addEventListener('click', () => renderLightbox(activeShotIndex - 1));
    lightboxNext.addEventListener('click', () => renderLightbox(activeShotIndex + 1));
    lightbox.addEventListener('click', (event) => {
      if (event.target === lightbox) lightbox.close();
    });
    lightbox.addEventListener('keydown', (event) => {
      if (event.key === 'ArrowLeft') renderLightbox(activeShotIndex - 1);
      if (event.key === 'ArrowRight') renderLightbox(activeShotIndex + 1);
    });
  }

  // ---- Top Bar Controls ----
  langToggle.addEventListener('click', () => {
    applyLanguage(currentLang === 'ru' ? 'en' : 'ru');
  });

  themeToggle.addEventListener('click', () => {
    const nextTheme = getActiveTheme() === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', nextTheme);
    try {
      localStorage.setItem('secuex-theme', nextTheme);
    } catch (_) {
      // ignore
    }
    updateMetaThemeColor();
    updateScreenshots();
    drawHapticScope(currentHapticKey, 1);
  });

  accentCycleBtn.addEventListener('click', () => {
    const idx = ACCENT_ORDER.indexOf(getActiveAccent());
    applyAccent(ACCENT_ORDER[(idx + 1) % ACCENT_ORDER.length]);
  });

  document.querySelectorAll('[data-accent-pick]').forEach((btn) => {
    btn.addEventListener('click', () => {
      applyAccent(btn.getAttribute('data-accent-pick'));
    });
  });

  darkMediaQuery.addEventListener('change', () => {
    if (!document.documentElement.getAttribute('data-theme')) {
      updateMetaThemeColor();
      updateScreenshots();
      drawHapticScope(currentHapticKey, 1);
    }
  });

  // ---- Copy Build Command ----
  if (copyBuildBtn) {
    const BUILD_CMD = 'git clone https://github.com/semyqofu/secuex.git && cd secuex && ./gradlew testDebugUnitTest assembleDebug';
    copyBuildBtn.addEventListener('click', async () => {
      try {
        await navigator.clipboard.writeText(BUILD_CMD);
        copyBuildLabel.textContent = I18N[currentLang]['dl.copied'];
        window.setTimeout(() => {
          copyBuildLabel.textContent = I18N[currentLang]['dl.copyBtn'];
        }, 1800);
      } catch (_) {
        // Fallback prompt-free selection ignored
      }
    });
  }

  // ---- Dynamic Latest Release Version from GitHub ----
  const apkDownloadBtn = document.getElementById('apkDownloadBtn');

  function formatVersionTag(rawTag) {
    const clean = String(rawTag || '').trim();
    if (!clean) return DEFAULT_VERSION;
    return /^[vV]/.test(clean) ? clean : `v${clean}`;
  }

  function applyLatestRelease(version, apkUrl) {
    latestVersion = formatVersionTag(version);
    document.querySelectorAll('[data-latest-version]').forEach((el) => {
      el.textContent = latestVersion;
    });
    const eyebrowEl = document.querySelector('[data-i18n="hero.eyebrow"]');
    if (eyebrowEl && I18N[currentLang]['hero.eyebrow']) {
      eyebrowEl.textContent = I18N[currentLang]['hero.eyebrow'].replace('{version}', latestVersion);
    }
    if (apkDownloadBtn && typeof apkUrl === 'string' && /^https:\/\/github\.com\//.test(apkUrl)) {
      apkDownloadBtn.href = apkUrl;
    }
  }

  async function syncLatestRelease() {
    try {
      const cachedRaw = localStorage.getItem(VERSION_CACHE_KEY);
      if (cachedRaw) {
        const cached = JSON.parse(cachedRaw);
        if (cached && cached.version) {
          applyLatestRelease(cached.version, cached.apkUrl);
          if (Date.now() - (cached.ts || 0) < VERSION_CACHE_TTL_MS) {
            return;
          }
        }
      }
    } catch (_) {
      // ignore storage/parse errors
    }

    const controller = typeof AbortController === 'function' ? new AbortController() : null;
    const timer = controller ? window.setTimeout(() => controller.abort(), 6000) : null;

    try {
      const res = await fetch(LATEST_RELEASE_API, {
        headers: { Accept: 'application/vnd.github+json' },
        signal: controller ? controller.signal : undefined,
      });
      if (!res.ok) return;
      const data = await res.json();
      if (!data || !data.tag_name) return;

      const assets = Array.isArray(data.assets) ? data.assets : [];
      const preferredApk =
        assets.find((a) => a && a.name === 'app-release.apk' && a.browser_download_url) ||
        assets.find((a) => a && typeof a.name === 'string' && a.name.endsWith('.apk') && a.browser_download_url);
      const apkUrl = preferredApk ? preferredApk.browser_download_url : null;

      applyLatestRelease(data.tag_name, apkUrl);
      try {
        localStorage.setItem(
          VERSION_CACHE_KEY,
          JSON.stringify({ version: data.tag_name, apkUrl, ts: Date.now() })
        );
      } catch (_) {
        // ignore storage errors
      }
    } catch (_) {
      // offline or rate-limited — keep fallback/cached version
    } finally {
      if (timer) window.clearTimeout(timer);
    }
  }

  // ---- Init ----
  applyLatestRelease(latestVersion, null);
  applyAccent(getActiveAccent());
  renderRoom();
  updateScreenshots();
  drawHapticScope('scroll', 1);
  syncLatestRelease();
})();
