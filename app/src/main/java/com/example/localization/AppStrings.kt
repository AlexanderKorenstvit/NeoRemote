package com.example.localization

class AppStrings(val language: AppLanguage) {

    private fun tr(he: String, ru: String, en: String): String = when (language) {
        AppLanguage.HEBREW -> he
        AppLanguage.RUSSIAN -> ru
        AppLanguage.ENGLISH -> en
    }
    val isHe = language == AppLanguage.HEBREW
    val isRu = language == AppLanguage.RUSSIAN

    val webBrowser = tr("דפדפן אינטרנט", "Веб-браузер", "Web Browser")
    val tvSettings = tr("הגדרות טלוויזיה", "Настройки ТВ", "TV Settings")
    // App & Nav Tabs
    val appName = "NeoRemote"
    val tabNav = tr("ניווט", "Пульт", "Nav")
    val tabMouse = tr("עכבר", "Трекпад", "Mouse")
    val tabMedia = tr("מדיה", "Медиа", "Media")
    val tabKeypad = tr("מקשים", "Цифры", "Keypad")
    val tabApps = tr("אפליקציות", "Приложения", "Apps")
    val tabSetup = tr("הגדרות", "Настройки", "Setup")

    // Settings Categories
    val settingsCatGeneral = tr("שפה ורטט", "Язык и вибро", "General & Haptics")
    val settingsCatStyle = tr("תאורה ומראה", "Стиль и цвет", "Style & Theme")
    val settingsCatDiagnostics = tr("אבחון ובדיקה", "Диагностика", "Diagnostics & Link")

    // Theme Mode (Dark / Light / System Default)
    val themeModeLabel = tr("מצב תצוגה", "Тема оформления", "Display Theme")
    val themeModeSub = tr("בחירה בין מצב כהה, בהיר או לפי הגדרות הטלפון", "Тёмная, светлая или системная тема", "Dark, bright or follow phone system default")
    val themeModeSystem = tr("מערכת", "Системная", "System")
    val themeModeSystemFull = tr("לפי הגדרת המכשיר (ברירת מחדל)", "По умолчанию системы", "System Default")
    val themeModeDark = tr("מצב כהה", "Тёмная", "Dark Mode")
    val themeModeLight = tr("מצב בהיר", "Светлая", "Bright Mode")

    // Top Header
    val powerTooltip = tr("הפעלה / כיבוי", "Вкл / Выкл питание", "Power On/Off")
    val pairScreen = tr("צמד מסך", "Подключить ТВ", "Pair Screen")
    val visibleToTv = tr("גלוי לטלוויזיה", "Виден для ТВ", "Visible to TV")
    val inputSource = tr("מקור שידור (Input)", "Источник сигнала", "TV Input Source")
    val hdmi1Current = tr("HDMI 1 (נוכחי)", "HDMI 1 (текущий)", "HDMI 1 (Current)")
    val hdmi2 = "HDMI 2"
    val cycleNextSource = tr("מעבר למקור הבא", "Следующий источник", "Cycle Next Source")
    val openTvKeyboard = tr("מקלדת טלוויזיה", "Клавиатура ТВ", "Open TV Keyboard")
    val languageLabel = tr("שפת ממשק", "Язык интерфейса", "Interface Language")

    // TV HUD
    val noScreenPaired = tr("אין מסך מחובר", "Экран не подключен", "No Screen Paired")
    val connectedTv = tr("טלוויזיה מחוברת", "ТВ подключен", "Connected TV")
    val bluetoothConnected = tr("מחובר בבלוטוס", "Bluetooth подключен", "Bluetooth Connected")
    val bluetoothPrefix = tr("בלוטוס", "Bluetooth", "Bluetooth")
    val verifyTvPill = tr("אימות שידור", "Проверка связи", "Verify TV")
    val liveStatus = tr("חי", "ОНЛАЙН", "LIVE")
    val screenStandby = tr("מסך בהמתנה (לחץ להפעלה)", "ТВ в режиме ожидания (нажмите для включения)", "SCREEN STANDBY (Power to wake)")
    val volumeLabel = tr("עוצמת שמע", "Громкость", "VOL")
    val muted = tr("מושתק", "Без звука", "Muted")

    // D-Pad & Controls
    val back = tr("חזרה", "Назад", "Back")
    val home = tr("בית", "Домой", "Home")
    val menu = tr("תפריט", "Меню", "Menu")
    val exit = tr("יציאה", "Выход", "Exit")
    val ok = tr("אישור", "OK", "OK")
    val googleAssistant = tr("עוזרת קולית", "Google Ассистент", "Google Assistant")
    val info = tr("מידע", "Инфо", "Info")
    val navUp = tr("למעלה", "Вверх", "Navigate Up")
    val navDown = tr("למטה", "Вниз", "Navigate Down")
    val navLeft = tr("שמאלה", "Влево", "Navigate Left")
    val navRight = tr("ימינה", "Вправо", "Navigate Right")

    // Volume & Channel Rockers
    val volume = tr("ווליום", "ГРОМКОСТЬ", "VOLUME")
    val channel = tr("ערוץ", "КАНАЛ", "CHANNEL")
    val currentCh = tr("ערוץ נוכחי", "ТЕКУЩИЙ КАНАЛ", "CURRENT CH")
    val recall = tr("קודם", "ПРЕДЫДУЩИЙ", "RECALL")

    // Trackpad / Air Mouse
    val airMouseTitle = tr("עכבר אוויר / משטח מגע", "АЭРОМЫШЬ / ТРЕКПАД", "AIR MOUSE / TRACKPAD")
    val speed = tr("מהירות: ", "Скорость: ", "Speed: ")
    val slideToMove = tr("החלק אצבע להזזת הסמן", "Проведите пальцем для курсора", "Slide to Move Cursor")
    val tapHoldInstructions = tr("הקשה: לחיצה  •  לחיצה ממושכת: תפריט", "Касание: Клик  •  Удержание: Меню", "Tap: Click  •  Hold: Right-Click")
    val scroll = tr("גלילה", "ПРОКРУТКА", "SCROLL")
    val leftClick = tr("לחיצה שמאלית (בחירה)", "ЛЕВЫЙ КЛИК (Выбор)", "LEFT CLICK (Select)")
    val rightClick = tr("לחיצה ימנית", "ПРАВЫЙ КЛИК", "RIGHT CLICK")

    // Media
    val rewind10 = "-10s"
    val fastForward10 = "+10s"
    val previous = tr("קודם", "Предыдущий", "Previous")
    val next = tr("הבא", "Следующий", "Next")
    val stop = tr("עצור", "Стоп", "Stop")
    val tvVolume = tr("ווליום טלוויזיה", "ГРОМКОСТЬ ТВ", "TV VOLUME")
    val subtitles = tr("כתוביות", "Субтитры", "Subtitles")
    val audio = tr("ערוץ שמע", "Аудиодорожка", "Audio")
    val aspectRatio = tr("יחס מסך", "Формат экрана", "Aspect Ratio")

    // Numpad & Colors
    val redColor = tr("אדום (A)", "КРАСНЫЙ (A)", "RED (A)")
    val greenColor = tr("ירוק (B)", "ЗЕЛЕНЫЙ (B)", "GREEN (B)")
    val yellowColor = tr("צהוב (C)", "ЖЕЛТЫЙ (C)", "YELLOW (C)")
    val blueColor = tr("כחול (D)", "СИНИЙ (D)", "BLUE (D)")
    val openTvGuide = tr("פתיחת לוח שידורים (EPG)", "ТЕЛЕГИД ПРОГРАММ (EPG)", "OPEN TV GUIDE (EPG)")

    // Quick Apps
    val quickAppsTitle = tr("משגר אפליקציות טלוויזיה מהיר", "БЫСТРЫЙ ЗАПУСК ПРИЛОЖЕНИЙ ТВ", "1-CLICK TV APP LAUNCHERS")

    // Keyboard Dialog
    val keyboardTitle = tr("שליחת טקסט לטלוויזיה", "Ввод текста на ТВ", "Send Text to TV")
    val keyboardSubtitle = tr("הקלד בטלפון ושדר ישירות למסך", "Печатайте на телефоне для экрана ТВ", "Type on phone, display on TV")
    val keyboardPlaceholder = tr("הקלד חיפוש, סיסמה או תוכן...", "Введите запрос или пароль...", "Type search or password...")
    val quickSuggestions = tr("הצעות מהירות", "БЫСТРЫЙ ПОИСК", "QUICK SUGGESTIONS")
    val transmitToTv = tr("שדר למסך הטלוויזיה", "Отправить на экран ТВ", "Transmit to TV Screen")

    // Verification Dialog
    val verifyDialogTitle = tr("בדיקת תקשורת עם המסך", "Проверка связи с экраном ТВ", "TV Communication Check")
    val verifyActiveSuccess = tr("תקשורת אומתה ופעילה בהצלחה!", "СВЯЗЬ С ТВ ПОДТВЕРЖДЕНА И АКТИВНА!", "COMMUNICATION VERIFIED & ACTIVE!")
    val verifyTesting = tr("שולח מקש בדיקה לטלוויזיה...", "ОТПРАВКА СИГНАЛА НА ТВ...", "SENDING VERIFICATION TEST KEY...")
    val verifyFailedTitle = tr("הטלוויזיה עדיין לא מקבלת פקודות", "ТВ ПОКА НЕ ПРИНИМАЕТ СИГНАЛЫ", "NOT YET RECEIVING COMMANDS")
    val activeProtocolLabel = tr("פרוטוקול פעיל:", "АКТИВНЫЙ ПРОТОКОЛ:", "ACTIVE PROTOCOL:")
    val tapToVerifySubtitle = tr("לחץ על מקש בדיקה למטה כדי לוודא תגובה במסך הטלוויזיה.", "Нажмите тестовую кнопку ниже, чтобы проверить отклик телевизора.", "Tap a test button below to verify if your TV reacts to signals.")
    val transmitLiveTestKey = tr("שדר מקש בדיקה חי למסך:", "ОТПРАВИТЬ СИГНАЛ НА ТВ:", "TRANSMIT LIVE TEST KEY TO TV:")
    val testVolPlus = tr("ווליום +", "Громкость +", "Vol +")
    val testOkSelect = tr("אישור / בחירה", "OK / Выбрать", "OK / Select")
    val testBack = tr("חזרה", "Назад", "Back")
    val confirmTvWorking = tr("הטלוויזיה הגיבה! אשר ושמור", "ТВ реагирует! Подтвердить и сохранить", "TV Responded! Confirm & Save")
    val troubleWithBt = tr("בעיה בבלוטוס? השתמש בחיבור ישיר דרך Wi-Fi", "Проблемы с Bluetooth? Подключитесь по Wi-Fi", "Trouble with Bluetooth? Use Wi-Fi Direct Link")
    val hideWifiDirect = tr("הסתר חיבור Wi-Fi", "Скрыть подключение Wi-Fi", "Hide Wi-Fi Direct Link")
    val connectByLocalIp = tr("חיבור לפי כתובת IP מקומית של הטלוויזיה (באותו Wi-Fi)", "Подключение по локальному IP адресу ТВ (в той же сети Wi-Fi)", "Connect by TV Local IP (Same Wi-Fi)")
    val link = tr("חבר", "Подключить", "Link")

    // Bluetooth Device Sheet
    val btSheetTitle = tr("חיבור בלוטוס למסכים וטלוויזיות", "Подключение Bluetooth к ТВ", "Bluetooth TV Connection")
    val permissionsNeeded = tr("נדרשות הרשאות בלוטוס", "Требуются разрешения Bluetooth", "Permissions needed")
    val btIsOff = tr("הבלוטוס כבוי", "Bluetooth выключен", "Bluetooth is off")
    val visibleBroadcastActive = tr("גלוי לטלוויזיה (שידור פעיל)", "Виден для ТВ (Трансляция активна)", "Visible to TV (Broadcast Active)")
    val scanningAirwaves = tr("סורק תדרי רדיו בסביבה...", "Поиск устройств Bluetooth поблизости...", "Scanning nearby Bluetooth spectrum...")
    val pairedAndConnected = tr("מצומד ומחובר", "Сопряжено и подключено", "Paired & Connected")
    val scanOrMakeDiscoverable = tr("סרוק או הפוך טלפון לגלוי", "Сканируйте или сделайте телефон видимым", "Scan or make phone discoverable")
    val permBannerText = tr("נדרשות הרשאות סריקה וחיבור בלוטוס כדי לגלות את הטלוויזיה.", "Требуются разрешения Bluetooth для обнаружения вашего телевизора.", "Bluetooth Scan & Connect permissions required to discover your TV.")
    val grant = tr("אשר", "Разрешить", "Grant")
    val btDisabledBannerText = tr("הבלוטוס כבוי במכשיר זה.", "Bluetooth выключен на этом телефоне.", "Bluetooth is turned off on this device.")
    val turnOn = tr("הפעל", "Включить", "Turn On")
    val way1Scan = tr("דרך 1: סריקה", "СПОСОБ 1: ПОИСК", "WAY 1: SCAN")
    val way1Sub = tr("הטלפון סורק טלוויזיות", "Телефон ищет телевизор", "Phone scans for TV")
    val scanNow = tr("סרוק עכשיו", "Искать сейчас", "Scan Now")
    val stopScan = tr("עצור", "Остановить", "Stop")
    val way2Visible = tr("דרך 2: שידור גלוי", "СПОСОБ 2: СДЕЛАТЬ ВИДИМЫМ", "WAY 2: BE VISIBLE")
    val way2Sub = tr("הטלוויזיה סורקת את הטלפון", "ТВ ищет этот телефон", "TV scans this phone")
    val makeVisible = tr("הפוך לגלוי", "Сделать видимым", "Make Visible")
    val visibleToTvActive = tr("גלוי למסך", "Виден на ТВ", "Visible to TV")
    val currentlyConnected = tr("מסך מחובר כעת", "ТЕКУЩИЙ ПОДКЛЮЧЕННЫЙ ЭКРАН", "CURRENTLY CONNECTED SCREEN")
    val disconnect = tr("התנתק", "Отключить", "Disconnect")
    val discoveredNearby = tr("מכשירים שאותרו בסביבה", "НАЙДЕННЫЕ УСТРОЙСТВА ПОБЛИЗОСТИ", "DISCOVERED NEARBY DEVICES")
    val pairedOnPhone = tr("מכשירים מצומדים בטלפון זה", "СОПРЯЖЕННЫЕ BLUETOOTH УСТРОЙСТВА", "PAIRED BLUETOOTH DEVICES ON THIS PHONE")
    val noDevicesDetected = tr("לא אותרו מכשירים בסביבה. לחץ 'סרוק עכשיו' או לחץ 'הפוך לגלוי' וסרוק מהטלוויזיה.", "Устройства пока не найдены. Нажмите 'Искать сейчас' или сделайте телефон видимым и найдите его на ТВ.", "No devices detected yet. Tap 'Scan Now' or tap 'Make Visible' and scan from your TV.")
    val noPairedDevices = tr("אין עדיין מכשירי בלוטוס מצומדים בטלפון זה.", "Нет сопряженных Bluetooth устройств на этом телефоне.", "No paired Bluetooth devices yet on this phone.")
    val pairAndConnect = tr("צמד וחבר", "Сопрячь и подключить", "Pair & Connect")
    val connect = tr("חבר", "Подключить", "Connect")
    val connectedPill = tr("מחובר", "ПОДКЛЮЧЕНО", "CONNECTED")
    val pairedStatus = tr("מצומד", "Сопряжено", "Paired")
    val unpairedStatus = tr("לא מצומד", "Не сопряжено", "Unpaired")

    // Pairing Guide
    val guideTitle = tr("כיצד לחבר לכל מסך / Android TV:", "КАК ПОДКЛЮЧИТЬ К ЛЮБОМУ ANDROID TV:", "HOW TO CONNECT WITH ANY ANDROID TV:")
    val step1 = tr("1. לחץ על כפתור 'הפוך לגלוי' למעלה (הטלפון משדר כעת לטלוויזיה).", "1. Нажмите кнопку 'Сделать видимым' выше (телефон станет доступен для поиска).", "1. Tap 'Make Visible' button above (Phone is now discoverable).")
    val step2 = tr("2. בטלוויזיה: פתח הגדרות (גלגל שיניים ⚙️).", "2. На телевизоре: откройте Настройки (Шестерёнка ⚙️).", "2. On your Android TV, open Settings (Gear ⚙️).")
    val step3 = tr("3. היכנס ל-'שלטים ואביזרים' ➔ 'הוסף אביזר'.", "3. Перейдите в 'Пульты и аксессуары' ➔ 'Добавить аксессуар'.", "3. Go to 'Remotes & Accessories' ➔ 'Add accessory'.")
    val step4 = tr("4. הטלפון יופיע במסך הטלוויזיה — לחץ עליו כדי לאשר צימוד!", "4. Телефон появится на экране ТВ — выберите его для сопряжения!", "4. Your phone will appear on the TV screen — click it to pair!")
    val step5 = tr("5. לחילופין: שים את הטלוויזיה במצב צימוד ולחץ כאן 'סרוק עכשיו'.", "5. Либо: включите сопряжение на ТВ и нажмите здесь 'Искать сейчас'.", "5. OR: Put TV in pairing mode and tap 'Scan Now' to connect from phone.")

    // Dedicated TV Scanning Screen & Pairing Flow
    val scanningTitle = tr("סריקת טלוויזיות ומסכי Android TV", "Поиск экранов и ТВ Android", "Android TV Device Scanner")
    val scanningSubtitle = tr("סורק תדרי בלוטוס ומזהה טלוויזיות חכמות בסביבה", "Поиск Smart TV и Android устройств поблизости", "Scanning Bluetooth airwaves for nearby smart screens")
    val scanningRadarActive = tr("מכ''ם סריקה פעיל... מחפש מסכים", "Радар сканирует эфир... поиск ТВ", "Radar scanning spectrum... searching")
    val scanFinished = tr("הסריקה הושלמה", "Поиск завершен", "Scan completed")
    val filterAll = tr("הכל", "Все", "All")
    val filterAndroidTv = tr("טלוויזיות Android TV", "Android TV", "Android TVs")
    val filterPaired = tr("היסטוריית חיבורים באפליקציה", "История подключений", "App Connection History")
    val sectionNearbyReal = tr("מכשירים שנקלטו כעת בסביבה", "Устройства поблизости сейчас", "Devices In Range Now")
    val sectionAppHistory = tr("התחברו דרך האפליקציה בעבר", "Ранее подключались через приложение", "Previously Connected in App")
    val noNearbyDevices = tr("לא אותרו מכשירים המשדרים כעת בסביבה. וודא שהטלוויזיה דולקת וגלגל שיניים ➔ הוסף אביזר פתוח.", "Нет активных устройств поблизости. Включите ТВ и откройте 'Добавить аксессуар'.", "No active devices broadcasting in range. Ensure TV is on and in pairing mode.")
    val noAppHistory = tr("עדיין לא התחברת לאף מסך דרך האפליקציה.", "Вы еще не подключали ТВ через приложение.", "No devices connected via this app yet.")
    val searchTvPlaceholder = tr("חפש טלוויזיה לפי שם או דגם...", "Поиск ТВ по названию...", "Search TV by name or model...")
    val signalStrong = tr("קליטה מעולה", "Отличный сигнал", "Strong")
    val signalGood = tr("קליטה טובה", "Хороший сигнал", "Good")
    val signalFair = tr("קליטה בינונית", "Средний сигнал", "Fair")
    val readyToPair = tr("מוכן לצימוד", "Готов к подключению", "Ready to pair")
    val connectingNow = tr("מתחבר כעת...", "Подключение...", "Connecting now...")
    val pairingStageStep = tr("שלב צימוד: ", "Этап подключения: ", "Pairing stage: ")
    val cancelPairing = tr("בטל", "Отмена", "Cancel")
    val rescan = tr("סרוק שוב", "Искать заново", "Rescan")
    val troubleFindingTv = tr("לא רואה את הטלוויזיה שלך ברשימה?", "Не нашли свой телевизор?", "Don't see your TV in the list?")
    val troubleTip1 = tr("1. וודא שהטלוויזיה דולקת ואינה במצב המתנה.", "1. Убедитесь, что ТВ включен (не в спящем режиме).", "1. Ensure TV is powered on (not in standby).")
    val troubleTip2 = tr("2. בטלוויזיה: פתח הגדרות ➔ שלטים ואביזרים ➔ הוסף אביזר.", "2. На ТВ: Настройки ➔ Пульты и аксессуары ➔ Добавить.", "2. On TV: Open Settings ➔ Remotes & Accessories ➔ Add.")
    val troubleTip3 = tr("3. לחץ על 'הפוך לגלוי' למטה כדי שהטלוויזיה תראה את הטלפון.", "3. Нажмите 'Сделать видимым' ниже, чтобы ТВ увидел телефон.", "3. Tap 'Make Discoverable' below so TV can scan this phone.")
    val troubleWifiOption = tr("או חבר ישירות דרך כתובת Wi-Fi מקומית", "Или подключитесь по локальному Wi-Fi IP", "Or link directly via local Wi-Fi IP")
    val demoTvBadge = tr("מכשיר בדיקה", "Тестовый ТВ", "Test Device")
    val tipTvCheck = tr("וודא שהטלוויזיה דולקת ואינה במצב שינה, והתקרב לטווח של 5 מטרים.", "Убедитесь, что ТВ включен, и подойдите ближе 5 метров.", "Make sure TV is turned on and stay within 5 meters.")

    // Wi-Fi Mode & Local Network Strings
    val wifiModeTitle = tr("חיבור Wi-Fi לרשת ביתית", "Wi-Fi подключение к ТВ", "Wi-Fi Home Network Mode")
    val wifiModeSubtitle = tr("שליטה ישירה בטלוויזיה דרך רשת ה-Wi-Fi המקומית", "Прямое управление ТВ через домашний Wi-Fi", "Direct TV control via local home Wi-Fi network")
    val wifiModeEnabledLabel = tr("חיבור Wi-Fi פעיל", "Wi-Fi включен", "Wi-Fi Mode Active")
    val wifiModeDisabledLabel = tr("חיבור Wi-Fi כבוי (בלוטוס בלבד)", "Wi-Fi выключен (только Bluetooth)", "Wi-Fi Disabled (Bluetooth only)")
    val toggleWifiPrompt = tr("הפעלת Wi-Fi מאפשרת לאתר טלוויזיות ברשת הביתית ולשלוח פקודות ישירות.", "Включение Wi-Fi позволяет находить ТВ в сети и отправлять команды напрямую.", "Enabling Wi-Fi allows finding TVs on home network and sending direct commands.")
    val scanSubnetNow = tr("סרוק רשת מקומית (LAN) לאיתור טלוויזיות", "Сканировать локальную сеть (LAN)", "Scan Local Network (LAN) for TVs")
    val scanningSubnet = tr("סורק כתובות IP ברשת המקומית...", "Поиск IP адресов в локальной сети...", "Scanning local network IPs...")
    val tvIpLabel = tr("כתובת IP של הטלוויזיה", "IP адрес телевизора", "TV IP Address")
    val tvPortLabel = tr("פורט (Port)", "Порт", "Port")
    val testPingButton = tr("בדוק חיבור (Ping)", "Проверить (Ping)", "Test Link (Ping)")
    val pingSuccess = tr("החיבור הצליח! תגובה ב-%dms", "Связь есть! Отклик %dms", "Connected! Response in %dms")
    val pingFailed = tr("אין מענה בכתובת זו. וודא שהטלוויזיה באותו ה-Wi-Fi.", "Нет ответа. Проверьте сеть Wi-Fi и адрес.", "No response. Check IP & same Wi-Fi.")
    val phoneNotConnectedToWifiTitle = tr("הטלפון אינו מחובר לרשת Wi-Fi מקומית", "Телефон не подключен к локальной сети Wi-Fi", "Phone is not connected to a local Wi-Fi network")
    val phoneNotConnectedToWifiDesc = tr("חבר את הטלפון לרשת ה-Wi-Fi הביתית כדי לגלות ולשלוט בטלוויזיות ברשת המקומית (LAN). חיבור זה לא סורק ראוטרים אלא רק מזהה מסכים ברשת.", "Подключите телефон к домашней сети Wi-Fi для управления ТВ в локальной сети (LAN). Поиск не сканирует роутеры, а находит только ТВ в сети.", "Connect your phone to your home Wi-Fi network to discover and control TVs on the local network (LAN). This does not scan Wi-Fi routers, only discovers TVs on your network.")
    val wifiLanOnlyNotice = tr("סריקת רשת מקומית (LAN בלבד) - ללא סריקת Wi-Fi חיצוני", "Сканирование локальной сети (только LAN)", "Local Network Sweep (LAN only - no Wi-Fi AP scanning)")


    // Language Switcher & Persistence
    val quickLanguageBadge = when (language) {
        AppLanguage.HEBREW -> "עב"
        AppLanguage.RUSSIAN -> "РУ"
        AppLanguage.ENGLISH -> "EN"
    }
    val languageHebrew = "עברית"
    val languageRussian = "Русский"
    val languageEnglish = "English"
    val savedAutomatically = tr("השפה נשמרת אוטומטית", "Язык сохранен", "Saved automatically")

    // Settings Screen
    val interfaceLanguage = tr("שפת ממשק", "Язык приложения", "Interface Language")
    val interfaceLanguageSub = tr("עברית, רוסית או אנגלית (נשמרת אוטומטית)", "Русский, עברית или English (автосохранение)", "Hebrew, Russian or English (saved automatically)")
    val tactileHaptic = tr("רטט ומשוב מגע", "Тактильный отклик (вибрация)", "Tactile Haptics")
    val tactileHapticSub = tr("רטט מדויק בכל לחיצה על מקש", "Четкая вибрация при нажатии кнопок", "Precise vibration click feedback")
    val verifyTvLink = tr("בדיקת תגובת הטלוויזיה", "Проверка отклика ТВ", "Verify TV Response")
    val testPing = tr("בדיקה", "Тест", "Test")
    val neonAccentTheme = tr("גוון תאורת ניאון", "НЕОНОВЫЙ ЦВЕТОВОЙ АКЦЕНТ", "NEON GLOW ACCENT")
    val liveTelemetry = tr("טלמטריה חיה של פקודות", "ТЕЛЕМЕТРИЯ СИГНАЛОВ ОНЛАЙН", "LIVE TELEMETRY STREAM")
    val universalCompat = tr(
        "תואם באופן אוניברסלי לכל מסך וטלוויזיה (Android TV, Google TV, Samsung, LG, Fire TV, Xiaomi, Sony, TCL ועוד) באמצעות Bluetooth HID standard.",
        "Универсально совместимо с любыми ТВ и экранами (Android TV, Google TV, Samsung, LG, Fire TV, Xiaomi, Sony, TCL и др.) через стандартный профиль Bluetooth HID.",
        "Universally compatible with Android TV, Google TV, Samsung, LG, Fire TV, Xiaomi, Sony, TCL and PC/Mac via standard Bluetooth HID profile."
    )

    // App Categories
    val categoryVideo = tr("וידאו", "Видео", "Video")
    val categoryMovies = tr("סרטים", "Фильмы", "Movies")
    val categorySeries = tr("סדרות", "Сериалы", "Series")
    val categoryStreaming = tr("סטרימינג", "Стриминг", "Streaming")
    val categoryMusic = tr("מוזיקה", "Музыка", "Music")
    val categoryLiveStreams = tr("שידורים חיים", "Прямой эфиר", "Live Streams")
    val categoryStore = tr("חנות", "Магазин", "Store")
    val categoryInternet = tr("אינטרנט", "Браузер", "Internet")
    val categorySystem = tr("מערכת", "Система", "System")

    // Search Suggestions
    val searchSuggestions = when (language) {
        AppLanguage.HEBREW -> listOf(
            "יוטיוב שירים",
            "סרטים מדובבים",
            "סדרות מומלצות",
            "חדשות כאן 11",
            "מוזיקה מרגיעה",
            "סרטי אקשן"
        )
        AppLanguage.RUSSIAN -> listOf(
            "Ютуб музыка",
            "Новые фильмы",
            "Популярные сериалы",
            "Новости онлайн",
            "Релакс музыка 4K",
            "Фильмы боевики"
        )
        AppLanguage.ENGLISH -> listOf(
            "YouTube 4K",
            "Action Movies",
            "Comedy Series",
            "Classic Rock",
            "Relaxing Nature 8K",
            "Latest News"
        )
    }

    // Step-by-step Connection Wizard & Onboarding
    val quickGuideTitle = tr("מדריך חיבור מהיר ב-3 צעדים פשוטים", "Быстрое подключение в 3 шага", "Quick 3-Step TV Setup")
    val quickGuideSubtitle = tr("חבר את הטלפון לטלוויזיה תוך 30 שניות והתחל לשלוט בבטחה", "Подключите телефон к ТВ за 30 секунд", "Connect phone to TV in 30 seconds safely")
    val step1Title = tr("צעד 1: הפיכת הטלפון לגלוי", "Шаг 1: Сделать телефон видимым", "Step 1: Make Phone Discoverable")
    val step1Desc = tr("לחץ על הכפתור למטה כדי שהטלוויזיה תוכל למצוא את הטלפון שלך", "Нажмите кнопку ниже, чтобы ТВ увидел ваш телефон", "Tap button below so TV can scan your phone")
    val step2Title = tr("צעד 2: חיפוש בטלוויזיה", "Шаг 2: Поиск на ТВ", "Step 2: Scan on TV")
    val step2Desc = tr("בטלוויזיה: היכנס להגדרות ⚙️ ➔ שלטים ואביזרים ➔ הוסף אביזר", "На ТВ: Настройки ⚙️ ➔ Пульты и аксессуары ➔ Добавить", "On TV: Go to Settings ⚙️ ➔ Remotes & Accessories ➔ Add")
    val step3Title = tr("צעד 3: אישור צימוד", "Шаг 3: Сопряжение", "Step 3: Confirm Pairing")
    val step3Desc = tr("לחץ על שם הטלפון שמופיע במסך הטלוויזיה לאישור!", "Выберите телефон на экране ТВ для подключения!", "Click your phone name on the TV screen to confirm!")
    val testSignalNow = tr("לחץ לבדיקת אות 🔊", "Проверить сигнал 🔊", "Test Signal Now 🔊")
    val testSignalSuccess = tr("הטלוויזיה הגיבה בהצלחה! 🎉", "ТВ успешно откликнулся! 🎉", "TV Responded Successfully! 🎉")

    // Tab Explanations / Friendly Hints
    val hintNavTab = tr("💡 מקשי החיצים לנווט בתוכן, מקש 'אישור' במרכז לבחירה, ו'חזרה' לחזרה אחורה.", "💡 Стрелки для навигации, OK в центре для выбора, Назад для возврата.", "💡 Use arrows to navigate, OK in center to select, Back to return.")
    val hintMouseTab = tr("💡 משטח מגע להזזת הסמן במסך הטלוויזיה כמו עכבר מחשב.", "💡 Проведите пальцем для управления курсором как мышью.", "💡 Slide finger to control cursor on TV screen like a mouse.")
    val hintMediaTab = tr("💡 שליטה נוחה בניגון, עצירה, העברה קדימה/אחורה ועוצמת שמע.", "💡 Управление воспроизведением, паузой и громкостью.", "💡 Control playback, pause, skip and TV volume easily.")
    val hintKeypadTab = tr("💡 מקשי מספרים ומקשי צבעים לממיר ולטלוויזיה.", "💡 Цифровые и цветные кнопки для ТВ и приставок.", "💡 Numpad and color function buttons for cable & TV.")
    val hintAppsTab = tr("💡 לחיצה אחת על האפליקציה תפתח אותה ישירות במסך הטלוויזיה שלך.", "💡 Запуск приложений на ТВ в 1 клик.", "💡 1-click to open apps directly on your TV screen.")
    val hintSetupTab = tr("💡 התאמה אישית של שפת הממשק, הרטט, התאורה ואבחון התקשורת.", "💡 Настройки языка, вибрации, подсветки и связи.", "💡 Customize language, haptics, theme and diagnostic tests.")

    // Help Dialog
    val helpDialogTitle = tr("מדריך עזרה ושימוש בשלט", "Руководство и помощь", "Remote Usage & Help Guide")
    val helpTabConnection = tr("איך להתחבר?", "Как подключить?", "How to Connect?")
    val helpTabControls = tr("מבנה השלט", "Функции кнопок", "Remote Buttons")
    val helpTabTrouble = tr("פתרון בעיות", "Решение проблем", "Troubleshooting")

    // Toast & Realtime Feedback
    val actionSent = tr("נשלחה פקודה: ", "Отправлена команда: ", "Command Sent: ")
    val practiceModeNote = tr("💡 מצב תרגול — לחץ כאן לחבר טלוויזיה ב-30 שניות", "💡 Демо-режим — нажмите для подключения ТВ", "💡 Practice mode — click here to connect TV in 30s")
    val openHelpGuide = tr("איך להתחבר? (מדריך)", "Инструкция", "How to connect?")
    val closeHelpGuide = tr("הבנתי, תודה!", "Понятно, спасибо!", "Got it, thanks!")

    companion object {
        fun get(language: AppLanguage): AppStrings = AppStrings(language)
    }
}

