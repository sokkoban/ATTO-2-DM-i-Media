# ATTO 2 DM-i Media

Форк на [Fermata](https://github.com/AndreyPavlenko/Fermata), GPL-3.0. Клон за работа: `atto` (основен в GitHub); `main` следва upstream.

## Верига
ATTO 2 Media (телефон) → Android Auto → aa-proxy-wireless (същият телефон) → дисплеят на колата. В колата не се инсталира нищо.

## Решения
- **aa-proxy-wireless не се форкува.** Компилацията му иска Android Auto сертификати и ключове, които нямаме. Ползва се официалният APK; „Video in motion“ е настройка в него и по подразбиране е изключена.
- **Сменен е само `applicationId`.** Същите имена са записани и в `EmbeddedUiService`, `AppUpdater`, `CompanionActivity`, `MirrorPrefs`, `Mirror` и манифестите; сменят се заедно.
- **`rootProject.name` остава `Fermata`**, защото от него идват имената на файла с настройки и папките. Видимото име е `app_name`.
- **Имената на APK файловете остават `Fermata*`**, защото `AppUpdater` и тестовете му разпознават версиите по тях.

## Компилация и подпис
GitHub Actions, `android.yml`. Ключът е в GitHub secrets (`ANDROID_*`). Без тях се подписва с публичния тестов ключ на upstream. При смяна на ключа инсталираното приложение трябва да се изтрие.

## Непроверено
- Работата с BYD ATTO 2 DM-i: няма потвърден тест нито във Fermata, нито в проксито.
- Услуги със защитено съдържание (DRM) може да дадат черен екран.

Репото е публично: без M3U адреси, пароли и ключове.
