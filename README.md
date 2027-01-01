<p align="center"><img src="docs/icon.png" width="160" alt="ATTO 2 DM-i Media"></p>

# ATTO 2 DM-i Media

**ТВ, видео и музика за пътниците, на дисплея на BYD ATTO 2 DM-i.**

На телефона приложението се казва **ATTO 2 Media**.

ATTO 2 DM-i Media се разработва от [sokkoban](https://github.com/sokkoban). Това е независим проект, който не е свързан с BYD или Google.

*ATTO 2 DM-i Media brings TV, video and music to the built-in display of the BYD ATTO 2 DM-i through Android Auto. Developed by sokkoban, based on [Fermata](https://github.com/AndreyPavlenko/Fermata) by Andrey Pavlenko.*

## Защо съществува

Мултимедията на ATTO 2 DM-i не позволява инсталиране на външни приложения, а в движение пътниците не могат да гледат видео на дисплея. ATTO 2 DM-i Media работи на телефона и използва Android Auto, който колата вече поддържа. В самата кола не се инсталира нищо.

```text
ATTO 2 DM-i Media (телефон) → Android Auto → aa-proxy-wireless (същият телефон) → дисплеят на колата
```

## Какво прави

- **ТВ:** M3U и Xtream списъци, програма и връщане назад, ако доставчикът го поддържа.
- **Видео и музика:** файлове от телефона, мрежови папки и плейлисти.
- **Уеб:** вграден браузър с отметки и блокиране на реклами.
- **По желание:** цял екран в колата (ATTO 2 Companion) и екранът на телефона в колата (ATTO 2 Mirror). За ТВ, видео и музика не са нужни.

Тези възможности идват от Fermata. Пълното ѝ описание е в [docs/FERMATA.md](docs/FERMATA.md).

## Какво добавяме ние

| | Състояние |
| --- | --- |
| Самостоятелно приложение със собствено име, икона, подпис и обновяване | в кода |
| Компилация и пробно издание за телефон | готово |
| Проба в BYD ATTO 2 DM-i | предстои |
| Настройки за дисплея на ATTO 2 DM-i | след пробата |
| По-бърз достъп до ТВ в колата | предстои |
| Един APK и помощник за първото пускане, без технически познания | в кода, непробвано в кола |

Промените са описани в [CHANGELOG.md](CHANGELOG.md), а решенията в [ARCHITECTURE.md](ARCHITECTURE.md).

## Инсталиране

Има [пробно издание](https://github.com/sokkoban/ATTO-2-DM-i-Media/releases/tag/proba-4), което още не е пробвано в кола. Изтеглете APK файла от него на телефона и го отворете.

Нужни са:

- телефон с Android 11 или по-нов;
- безжичен Android Auto в колата;
- [aa-proxy-wireless](https://github.com/AndreyPavlenko/aa-proxy-wireless) с включени настройки „Developer mode“ (включена е по подразбиране), за да се вижда приложението в колата, и „Video in motion“, за видео в движение.

> [!WARNING]
> Видеото в движение е само за пътниците и не бива да разсейва шофьора. Гледането на видео по време на шофиране е опасно и може да е незаконно.

## Произход и лиценз

ATTO 2 DM-i Media е форк на [Fermata](https://github.com/AndreyPavlenko/Fermata) 3.0.0 от Andrey Pavlenko, който е автор и на aa-proxy-wireless. Без неговата работа този проект нямаше да съществува. Можете да го подкрепите [тук](https://www.paypal.com/donate/?hosted_button_id=NP5Q3YDSCJ98N).

Кодът е под [GPL-3.0](LICENSE). Авторските права върху Fermata са на Andrey Pavlenko, а върху промените от 2027 г. на sokkoban. Компонентите на трети страни са в [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
