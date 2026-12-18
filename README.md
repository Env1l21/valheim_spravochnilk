# Valheim Справочник

Мобильное приложение для Android: справочник по игре *Valheim* на русском языке — биомы, боссы, существа, предметы и точки интереса, плюс личные заметки игрока с фото и напоминаниями.

Данные справочника — 164 статьи с иллюстрациями — подготовлены по материалам [Valheim Wiki](https://ru.valheim.weirdgloop.org) (лицензия CC BY-NC-SA 3.0) и встроены в приложение, поэтому справочник работает полностью офлайн.

## Возможности

| Раздел | Что умеет |
|---|---|
| Вход | Регистрация, вход по логину и паролю, гостевой режим, восстановление пароля по кодовому слову |
| Справочник | Биомы в порядке прохождения, категории, карточка статьи (описание, призыв, атаки, советы, характеристики, добыча), переходы по ссылкам между статьями |
| Поиск, фильтр, сортировка | Поиск по названию и описанию (без учёта регистра и «ё»), фильтр внутри категории, сортировка: А–Я, Я–А, по биому, по типу |
| Мои заметки (CRUD) | Создание, просмотр, редактирование, удаление; привязка к статье; фото из галереи или с камеры; напоминание на дату и время; поиск и сортировка; экспорт в JSON |
| Новое на вики | Последние правки вики через MediaWiki API; кэш в SQLite — без сети показываются сохранённые данные |
| Уведомления | Локальные напоминания из заметок, «Статья дня» каждый день в 10:00; восстанавливаются после перезагрузки |
| Настройки | Профиль и выход, тёмная/светлая тема, размер текста, показ картинок, случайная статья при запуске |
| Интерфейс | Тёмная тема, вертикальная и горизонтальная ориентация (в альбомной — меню в две колонки, списки в две колонки) |

Роли: **гость** (весь справочник, избранное) и **зарегистрированный пользователь** (плюс заметки, у каждого пользователя свои).

## Запуск

1. Android Studio (последняя версия), JDK 17+ (подойдёт встроенный в Android Studio).
2. Открыть папку проекта, дождаться синхронизации Gradle.
3. Запустить конфигурацию `app` на эмуляторе или устройстве с Android 7.0 (API 24) и новее.

Из командной строки:

```bash
./gradlew assembleDebug             # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest         # юнит-тесты
./gradlew connectedDebugAndroidTest # интеграционные тесты (нужен эмулятор/устройство)
```

Тестовый аккаунт для демонстрации (создаётся через «Регистрация» на чистой установке):
логин `test_viking`, пароль `odin123`, кодовое слово `mjolnir`.

## Технологии

- Kotlin, Android SDK 37, minSdk 24
- Navigation Component (single activity, 15 экранов), ViewBinding
- ViewModel + StateFlow + Coroutines (MVVM)
- SQLite (`SQLiteOpenHelper`) — пользователи, заметки, кэш API
- SharedPreferences / DataStore — сессия, настройки, избранное
- Gson — разбор данных справочника и ответа API
- HttpURLConnection — запросы к MediaWiki API
- AlarmManager + BroadcastReceiver + NotificationCompat — уведомления
- FileProvider, Activity Result API — камера, галерея, сохранение файла
- PBKDF2 (соль + 10 000 итераций) — хранение паролей
- JUnit 4, AndroidX Test — тесты

## Архитектура

Три слоя: **UI** (фрагменты и ViewModel), **domain** (чистая логика без Android, покрыта юнит-тестами), **data** (репозитории, DAO, API, хранилища).

```mermaid
flowchart TD
    subgraph UI["UI — ui/*"]
        F[Fragments<br/>Login, Main, Notes, NoteEdit,<br/>EntryList, Detail, Wiki, Settings…]
        VM[ViewModels<br/>AuthVM, NotesVM, NoteEditVM,<br/>EntryListVM, WikiChangesVM]
        F -- события --> VM
        VM -- StateFlow --> F
    end
    subgraph DOMAIN["Domain — domain/*"]
        D[EntryFilter · NoteFilter<br/>Validators · PasswordHasher · LinkText]
    end
    subgraph DATA["Data — data/*"]
        R[Repositories<br/>AuthRepository · NotesRepository · WikiRepository]
        G[GuideRepository<br/>assets/data/valheim.json]
        DAO[DAO<br/>UserDao · NoteDao · WikiCacheDao]
        DB[(SQLite<br/>valheim_guide.db)]
        API[WikiApi<br/>MediaWiki API]
        P[SessionStore · SettingsStore<br/>FavoritesStore]
    end
    N[notifications/*<br/>Reminder · DailyPage · Boot receivers]

    VM --> R
    VM --> D
    F --> G
    R --> D
    R --> DAO --> DB
    R --> API
    VM --> P
    VM --> N
```

Сборка зависимостей — вручную, через `ServiceLocator`.

## База данных

```mermaid
erDiagram
    users ||--o{ notes : "владеет"
    users {
        INTEGER id PK
        TEXT login UK "без учёта регистра"
        TEXT password_hash
        TEXT password_salt
        TEXT recovery_hash
        TEXT recovery_salt
        INTEGER created_at
    }
    notes {
        INTEGER id PK
        INTEGER user_id FK "ON DELETE CASCADE"
        TEXT title
        TEXT body
        TEXT entry_id "id статьи справочника"
        TEXT photo_path
        INTEGER remind_at "epoch ms, может быть NULL"
        INTEGER created_at
        INTEGER updated_at
    }
    wiki_changes {
        INTEGER rev_id PK
        TEXT title
        TEXT timestamp
        TEXT author
        TEXT comment
        INTEGER fetched_at
    }
```

Данные справочника хранятся отдельно, в `app/src/main/assets/data/valheim.json`:

```json
{ "entries": [ {
  "id": "boss_eikthyr", "type": "BOSS", "name": "Эйктюр", "imageKey": "Эйктюр.png",
  "biomeIds": ["biome_meadows"], "summary": "…", "description": "текст со ссылками [[poi_vegvisir|Вегвизир]]",
  "sections": [ { "title": "Призыв", "text": "…" } ],
  "stats": { "Здоровье": "500" }, "drops": [ { "id": "", "name": "Твердый рог", "amount": "3" } ],
  "craft": [], "links": ["biome_meadows"]
} ] }
```

## Внешний API

`GET https://ru.valheim.weirdgloop.org/api.php?action=query&list=recentchanges&rcnamespace=0&rctype=edit|new&rcprop=title|ids|timestamp|user|comment&rclimit=30&format=json&formatversion=2`

```json
{ "query": { "recentchanges": [
  { "title": "Серебряная руда", "revid": 32655, "user": "…", "timestamp": "2026-12-13T18:01:38Z", "comment": "…" }
] } }
```

Логика `WikiRepository.load()`: при открытии экрана берётся кэш, если он есть; кнопка «Обновить» идёт в сеть и перезаписывает кэш; если сети нет — показывается кэш с пометкой времени загрузки.

## Структура проекта

```
app/src/main/java/com/example/valheim_tutorial/
├── MainActivity.kt            single activity, навигация, открытие экранов из уведомлений
├── data/
│   ├── Entry.kt               модель статьи справочника
│   ├── GuideRepository.kt     чтение valheim.json
│   ├── SessionStore.kt        текущий пользователь / гость
│   ├── SettingsStore.kt       настройки
│   ├── FavoritesStore.kt      избранное (DataStore)
│   ├── ServiceLocator.kt      создание репозиториев
│   ├── local/                 AppDatabase (SQLite), DAO
│   ├── model/                 User, Note, WikiChange
│   ├── remote/                WikiApi
│   └── repository/            Auth-, Notes-, WikiRepository
├── domain/                    поиск, фильтры, сортировка, валидация, хеширование, разбор ссылок
├── notifications/             каналы, напоминания, статья дня, восстановление после перезагрузки
└── ui/
    ├── auth/                  вход, регистрация, восстановление пароля
    ├── main/  search/  categories/  list/  biomes/  detail/  favorites/
    ├── notes/                 список и редактор заметок
    ├── wiki/                  «Новое на вики»
    └── settings/
app/src/main/res/layout-land/  альбомная разметка
app/src/test/                  юнит-тесты (28)
app/src/androidTest/           интеграционные тесты БД и репозиториев (8)
```

## Тесты

| Набор | Что проверяет |
|---|---|
| `EntryFilterTest` | поиск (регистр, «ё», приоритет совпадений в названии), фильтр по типу и биому, все режимы сортировки |
| `ValidatorsTest`, `PasswordHasherTest` | правила логина и пароля, заметок и напоминаний; хеш с солью, проверка пароля |
| `LinkTextTest`, `NoteFilterTest`, `WikiApiParseTest` | разбор ссылок `[[id|текст]]`, поиск и сортировка заметок, разбор ответа API |
| `GuideDataTest` | целостность данных: уникальные id, все ссылки и картинки существуют, порядок 9 биомов |
| `DatabaseTest` (на устройстве) | регистрация/вход/дубликаты/восстановление пароля, CRUD заметок, разделение по пользователям, кэш API и работа без сети |

## Источники

Тексты и изображения справочника — [Valheim Wiki](https://ru.valheim.weirdgloop.org), CC BY-NC-SA 3.0. Valheim © Iron Gate AB. Проект учебный и некоммерческий.
#   v a l h e i m _ s p r a v o c h n i l k  
 #   V a l h e i m _ t u t o r i a l  
 