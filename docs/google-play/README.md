# Google Play — всё для ручной публикации

Тексты лежат в `listing/<язык>/*.txt` (копируйте как есть), графика — в `graphics/`, пост о выходе — в `post/`.
Ниже — что вписать в каждое поле Play Console и в каком порядке.

## 0. Перед стартом

- **Нужен AAB, не APK.** Релизный workflow кладёт в GitHub Release `TheHouseOpposite-v<версия>.aab` рядом с
  `TheHouseOpposite.apk`. В v1.2.0 и раньше AAB ещё нет — он появится начиная со следующего релиза
  (v1.2.1 и дальше). Его и загружайте первым.
- **Языки.** AAB собирается без разбиения по языкам (`bundle.language.enableSplit = false`), иначе Play
  ставит только язык телефона и переключение языка в настройках перестаёт работать. Не удаляйте этот блок.
- **Регистрация имени пакета.** Play Console при создании приложения пишет «You can't use this package
  name because it hasn't been registered». Порядок
  ([справка Google](https://support.google.com/googleplay/android-developer/answer/16761053)):
  1. Play Console → **Android developer verification** → **Package names** → **Register package name** → `app.opposite`.
  2. **Select key** → ключ с SHA-256 `79bbaf3906b1b27729ba2f1816605ed2296d1c23ddfb074aa4fa5de9707d5b74`
     (сертификат CN=The House Opposite, O=Stillcraft — им подписаны все релизы, проверено по
     `TheHouseOpposite.apk` из v1.2.0).
  3. **Upload APK** → скопировать сниппет и запустить workflow **Package registration proof**
     (Actions → Run workflow → вставить сниппет). Он соберёт релизный APK с файлом
     `assets/adi-registration.properties`, подпишет тем же ключом и проверит отпечаток; APK — в артефактах запуска.
  4. Дождаться письма о регистрации, потом создавать приложение.
- **Подпись (Play App Signing).** При первой загрузке выберите **«Использовать свой ключ»** и загрузите ключ
  из того же keystore через PEPK (инструкция в самом диалоге). Тогда APK из GitHub и версия из Play
  обновляют друг друга. Если оставить «Google создаст ключ подписи», они друг на друга не встанут.
- **versionCode** берётся из номера запуска workflow (`github.run_number`), он только растёт — Play это устраивает.
- **Новый личный аккаунт разработчика** (создан после ноября 2023): перед выходом в production нужен
  закрытый тест — минимум 12 тестировщиков, которые не выходят из теста 14 дней подряд. Если аккаунт уже
  прошёл это требование с другими приложениями Stillcraft, можно сразу в production.
- **Сезонность.** Приложение про декабрь: чтобы успеть к адвенту, отправляйте на проверку как можно раньше —
  первая проверка Google занимает от нескольких дней до недели. Работает оно в любое время года (сезон
  начинается с любой даты), так что опоздание не страшно, но в карточке и посте упор на декабрь.
- **Политика конфиденциальности** — `PRIVACY.md` в корне (на двух языках). После push ссылка:
  `https://github.com/bigdevwhale/opposite/blob/main/PRIVACY.md`
- **Автозагрузка из CI** (`.github/workflows/play.yml`) — после каждого успешного Release берёт AAB из
  релиза и отправляет в Play. «What's new»: en-US — из текста релиза (раздел версии в `CHANGELOG.md`),
  ru-RU — из скрытого блока `<!-- tg ... -->` того же раздела, обрезается до 500 символов. Если такой релиз
  на треке уже есть, обновляются только заметки. До первой ручной загрузки workflow не нужен, поэтому:
  1. В репозитории Settings → Environments → создать **`google-play`** с Required reviewer (вы) —
     иначе job запустится без подтверждения сразу после релиза.
  2. Play Console → Users and permissions → пригласить `play-publisher@intense-context-514611-h3.iam.gserviceaccount.com`
     с правом выпускать релизы для The House Opposite.
  3. В Google Cloud у пула `github` (Workload Identity Federation) разрешить репозиторию
     `bigdevwhale/opposite` действовать от имени этого сервисного аккаунта — как для остальных приложений.
  Пока это не сделано, отклоняйте запуск «Google Play» после релиза (или он упадёт на авторизации — без вреда).
  По умолчанию workflow выкладывает в **production**; пока идёт закрытый тест, запускайте его вручную
  с треком `alpha` (closed testing).

## 1. Создание приложения

| Поле | Значение |
|---|---|
| App name | `The House Opposite: Advent` |
| Default language | English (United States) – en-US |
| App or game | **App** |
| Free or paid | Free |
| Declarations | обе галочки (Developer Program Policies, US export laws) |

**App, а не Game.** Суть — адвент-календарь и маленькое настоящее дело каждый вечер; загадка Тайного Деда и ёлка —
то, что держит до 24-го. Ищут «advent calendar», «адвент-календарь», и в приложениях среди календарей и уютных
привычек он заметнее, чем среди игр.

**Название.** «Advent» — то, что ищут; полное «Advent Calendar» в 30 символов не помещается. В ru-RU —
«Дом напротив: адвент-календарь» (ровно 30). Имя на иконке — The House Opposite / Дом напротив.

## 2. Store listing → Main store listing

| Поле | en-US | ru-RU (Add translations → Russian) |
|---|---|---|
| App name (≤30) | `listing/en-US/title.txt` | `listing/ru-RU/title.txt` |
| Short description (≤80) | `listing/en-US/short_description.txt` | `listing/ru-RU/short_description.txt` |
| Full description (≤4000) | `listing/en-US/full_description.txt` | `listing/ru-RU/full_description.txt` |
| App icon 512×512 | `graphics/icon-512.png` | та же |
| Feature graphic 1024×500 | `graphics/feature-graphic-en.png` | `graphics/feature-graphic-ru.png` |
| Phone screenshots (2–8) | `graphics/screenshots-en/1…6.png` | `graphics/screenshots-ru/1…6.png` |
| Tablet screenshots | можно не загружать (только телефон, портрет) | — |
| Video | пусто | — |

Длины: названия 26 и 30, короткие описания 75 и 74, полные около 2400 и 2240 символов.

Скриншоты 1080×1920 собирает `tools/play.py` из снимков README (`docs/screenshots/<язык>/*.jpg`, рендер демо-сезона
через Robolectric, `tools/shots.py`). Play не берёт картинки длиннее двух ширин, поэтому экран уходит за нижний край
под подписью (у экрана задания — наоборот, видна нижняя часть с листком «Огонёк на сегодня»). Фон — вечерний синий
приложения со снежинками и гирляндой, подписи — Lobster, кремом и золотом, под ними золотая линейка со звездой;
экран лежит открыткой с золотой каймой. Порядок: дом, огонёк на сегодня, комната, блокнот, ёлка, подарки.
Баннер и пост — нарисованный дом в сумерках. Иконка — акварельный дом с одним тёплым окном (`tools/icon_art.webp`, нарезает `tools/icon.py`): видимые две трети
адаптивной иконки, квадрат без скругления (Play скругляет сам). Как пересобрать:

```bash
./gradlew testDebugUnitTest -Prender --tests '*RenderScreens*'   # рендер экранов
python tools/shots.py                                             # снимки README
python tools/play.py                                              # графика для Play (нужен pip install pillow)
```

## 3. Store settings

| Поле | Значение |
|---|---|
| App category | App → **Lifestyle** |
| Tags (до 5) | **Lifestyle**, **Entertainment**, **Self-help**, **Calendar** |
| Email address | *ваш публичный email* — обязательно, его увидят все |
| Website | `https://bigdevwhale.github.io/stillcraft/apps/opposite/` |
| Phone | пусто |
| External marketing | можно оставить включённым |

**Теги.** Lifestyle — суть: вечерний ритуал и маленькие настоящие дела. Entertainment — загадка Тайного Деда,
комнаты с историями, ёлка. Self-help — огоньки: позвонить, выйти во двор, сказать спасибо; свечи вместо стриков.
Calendar — это адвент-календарь, окно в день. Не брать Casual, Puzzle и Adventure — это теги игр, а приложение
заведено как App; Notebook, Productivity и Habit-трекеры — мимо: задач и привычек как таковых тут нет.

**Имя разработчика** (Settings → Developer account) — **Stillcraft**, одинаковое для всех приложений:
тогда Play сам покажет под карточкой «Другие приложения этого разработчика».

## 4. App content (Policy → App content)

**Privacy policy** — URL выше.

**App access** — *All functionality is available without any access restrictions.* (Аккаунтов нет.)

Если ревьюер спросит, почему окна не открываются: они загораются только после заката и по одному в вечер.
Ответ: «It is an advent calendar: one window lights per evening, after the local sunset, once the user taps
"Done — light the window" on that evening's small task. Before sunset the house is grey on purpose. The season can
start on any date (Settings → New season → Tonight or a date in the calendar). Earlier windows that were missed
become "dark" and can be relit with a candle; one candle is given at the start and one more for each Sunday.»

**Ads** — *No, my app does not contain ads.*

**Content rating** (анкета IARC)
- Email — ваш; категория — **All Other App Types** (это не игра).
- Насилия, страха, сексуального контента, ненормативной лексики, наркотиков — **No**. Загадка — кто носит подарки,
  а не преступление.
- **Gambling / simulated gambling** — **No**.
- **Users interact / share content** — **No**. **Shares location** — **No** (место для заката остаётся в телефоне).
- **Digital purchases** — No. **Web browser / unrestricted internet** — No.
- Ожидаемый результат: Everyone / PEGI 3 / 0+.

**Target audience and content**
- Target age: **13–15, 16–17, 18 and over**. Младше 13 не отмечать: иначе действует политика Families с
  отдельными требованиями.
- *Could your store listing unintentionally appeal to children?* → **No**: это адвент-календарь для взрослых — огоньки
  вроде «позвоните тому, кому давно собирались» или «лягте на час раньше», подарки близким, акварельный дом.
  Если Google не согласится, ответ меняется на Yes без последствий: рекламы, покупок и сбора данных нет.

**News apps** — No. **COVID-19** — My app is not a publicly available COVID-19 app.
**Government apps** — No. **Health apps** — No. **Financial features** — My app doesn't provide any financial features.

**Data safety**

Здесь честный ответ — «ничего»: у приложения нет даже разрешения на интернет, с телефона ничего не уходит.

- *Does your app collect or share any of the required user data types?* → **No**.
- Итог в карточке: «No data collected», «No data shared with third parties».
- Местоположение: приблизительные координаты нужны только для расчёта заката на самом телефоне и никуда не
  передаются — по определению Google это не сбор (данные не покидают устройство).
- Ссылки сообщества в настройках просто открывают Telegram или браузер по нажатию — это не передача данных
  приложением.

**Advertising ID** — *No* (рекламы и SDK аналитики нет, разрешения `AD_ID` в сборке нет).

**Разрешения** — особых деклараций не нужно. В release-сборке: `ACCESS_COARSE_LOCATION` (по желанию, только пока
приложение открыто — для настоящего заката; фонового доступа нет, поэтому формы Location permissions не будет),
`POST_NOTIFICATIONS` (напоминание на закате), `RECEIVE_BOOT_COMPLETED` (вернуть напоминание после перезагрузки).
Интернета, точных будильников, контактов, SMS, фоновых служб и `QUERY_ALL_PACKAGES` нет.

## 5. Pricing & distribution

- Countries / regions: все доступные.
- Free, без встроенных покупок.

## 6. Релиз

1. Testing → **Closed testing** (для нового аккаунта; иначе сразу Production или Internal testing) → Create new release.
2. Загрузить `TheHouseOpposite-v<версия>.aab` из GitHub Release (первый — из релиза после v1.2.0).
3. Release name — номер версии. Release notes:

```
<en-US>
(listing/en-US/release_notes.txt)
</en-US>
<ru-RU>
(listing/ru-RU/release_notes.txt)
</ru-RU>
```

   В `release_notes.txt` сейчас «First release on Google Play» и главное из 1.1–1.2 (≤500 символов).
4. Review release → Start rollout.
5. После установки из Play проверьте: Настройки → Язык → Русский/English — экран переключается сразу; дом, ёлка
   и комната помещаются на экран; разрешение на место даёт «По вашему месту» в строке «Закат»; напоминание на
   закате приходит; после заката окно зажигается огоньком, а пропущенное — свечой.

## Следующие версии

- Ничего отдельно писать не нужно: `play.yml` берёт «What's new» из раздела версии в `CHANGELOG.md`
  (en-US — видимый текст, ru-RU — блок `<!-- tg -->`). Релиз уходит в Play после подтверждения в
  окружении `google-play`. Для версий с `<!-- tg skip -->` ru-RU заметок не будет — пишите обычный блок.
- Скриншоты переснимать, только если поменялись показанные экраны: рендер → `tools/shots.py` → `tools/play.py`.

## После публикации

Добавьте в README бейдж и ссылку `https://play.google.com/store/apps/details?id=app.opposite`, строку
«Get it on Google Play» — в заметки релиза (`release.yml`, как в Glow и Windup), ссылку — на страницу сайта.
Пост о выходе — `post/en.md`, `post/ru.md` с картинками `graphics/post-en.png`, `graphics/post-ru.png`.
