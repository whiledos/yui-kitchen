# YuiPeachy — особиста кулінарна книга (Android)

Нативний застосунок для Android 14+ (minSdk 34). Повністю офлайн, весь інтерфейс українською.
Назва в інтерфейсі — **YuiPeachy**. Технічний пакет залишився `com.kitchen.app`
(зміна applicationId створила б «інший» застосунок: втрата даних і оновлень поверх).

## Стек

| Що | Версія / бібліотека |
|---|---|
| Мова, UI | Kotlin 2.4.21, Jetpack Compose (BOM 2026.09.00), Material 3 1.4 |
| Збірка | Gradle 9.8.2, AGP 9.5.0, Kotlin DSL + version catalog (`gradle/libs.versions.toml`) |
| БД | Room 2.8.5 (KSP), `exportSchema = true`, схеми в `app/schemas` |
| Налаштування | DataStore Preferences (тема, прапорець онбордингу) |
| Навігація | Navigation Compose 2.10 (типізовані маршрути), shared element фото |
| Зображення | Coil 3 |
| Перетягування кроків | `sh.calvin.reorderable` |
| Форми | `androidx.graphics:graphics-shapes` («печивинки»), власний wavy-прогрес |
| Шрифти (у `res/font`, з кирилицею) | Lobster (лише лого), Rubik (заголовки), Nunito (текст) |

## Екрани

Заставка (анімований борщ) → онбординг (3 сторінки, лише перший запуск) → 4 вкладки:
**Рецепти**, **Улюблені**, **Кошик**, **Налаштування**; далі: сторінка рецепта,
форма додавання/редагування, режим приготування.

- **Рецепти:** плитки категорій з переносом, випадковий порядок (стабільний, поки відкритий застосунок), пошук (без урахування регістра й апострофів, підсвічування збігів), фільтри.
- **Сторінка рецепта:** усе на одній сторінці; стрілка «почати приготування» й PDF — під фото; «Готово!» — внизу.
- **Категорії:** 10 штук, у рецепта їх може бути кілька (зберігаються кодами через кому).
- **Температура:** необов'язкове поле поруч із часом («25 хв · 180 °C»).
- **Кошик:** групи за рецептами, «Куплено», зведення кількості при повторах, swipe-видалення з поверненням.

## Дані та перенесення

- Фото: копіюються у `files/photos` (JPEG ≤1600 px), в БД — лише ім'я файлу.
- **Налаштування → Перенесення даних:** «Експортувати» (ZIP: `recipes.json` + `images/`), «Надіслати файлом», «Імпортувати» (додати до наявних / замінити все). Повтори розпізнаються за uuid.
- **PDF рецепта** (A4, без бібліотек): шапка, фото, інгредієнти, кроки, нотатки, водяний знак «YuiPeachy» на кожній сторінці.
- Міграції Room: 1→2 (колонка `temperatureCelsius`), `fallbackToDestructiveMigration` не використовується.

## Структура

```
app/src/main/java/com/kitchen/app/
  KitchenApp.kt, MainActivity.kt
  data/     Room (Entities, Daos, KitchenDatabase), KitchenRepository,
            BackupManager, RecipePdfExporter, PhotoStorage, SettingsStore
  domain/   Models (Category, UnitType, фільтри), Search, Formatting
  ui/       theme, components, nav, home, favorites, details, edit,
            cooking, cart, settings, intro
app/src/main/res/  values/strings.xml (усі тексти), font/, xml/
app/src/test/      юніт-тести пошуку, фільтрів, кількостей, категорій
```

## Дизайн-бібліотека yui-design

Тема, палітра, шрифти (Rubik/Nunito/Lobster), кнопки, поля, чіпи, порожній стан, форми-«печивинки», хвилястий прогрес і модифікатори анімацій винесені в окремий приватний репозиторій `whileAI/yui-design` (пакет `xyz.whiledo.yui.design`). Підключено як git submodule `yui-design/` + `includeBuild("yui-design")`. Шрифти з коду застосунку: `xyz.whiledo.yui.design.R.font.*`. Після `git clone` потрібен `--recurse-submodules`. Зміни в бібліотеці: коміт і push у `yui-design`, потім коміт нового вказівника сабмодуля тут.

## Збірка

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug testDebugUnitTest
.\gradlew.bat assembleRelease        # потрібні змінні YUIPEACHY_KEYSTORE, YUIPEACHY_KEYSTORE_PASSWORD
```

APK: `app/build/outputs/apk/release/app-release.apk`.

## Підпис релізу

- Ключ (спільний для YuiPeachy): `C:\Users\AeiAe\.android\yuipeachy.jks` (alias `yuipeachy`).
- Шлях і пароль — у змінних середовища користувача `YUIPEACHY_KEYSTORE` та `YUIPEACHY_KEYSTORE_PASSWORD`; у файлах проєкту пароля немає.
- Раніше застосунок підписувався ключем `kitchen-signing\kitchen-release.jks` (alias `kitchen`). Версії, підписані ним, не оновлюються поверх підписаних новим ключем — потрібне перевстановлення.
- **Без цього ключа й пароля оновити встановлений застосунок неможливо** — лише перевстановити з втратою даних. Резервної копії ключа поки немає.

## Відомі нюанси

- У `RecipeCard` не можна використовувати `IntrinsicSize`: Coil вантажить фото через SubcomposeLayout, і список падає. Розміри фото задані явно.
- Material 3 1.4.0 не відкриває `MaterialExpressiveTheme`/`MotionScheme` (internal); Expressive-акценти (форма кнопок при натисканні, хвилястий прогрес, «печивинки») зроблені вручну.
- Видалення карточки рецепта не торкається кошика (немає зовнішнього ключа).
- Вихід із рецепта: лише затухання, без `scaleOut` (інакше при жесті «назад» сторінка стискається).
