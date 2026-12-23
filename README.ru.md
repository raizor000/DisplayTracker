# Display Tracker

[English](README.md)

Клиентский Fabric-мод для записи анимации `Item Display` (Display Entity) в Minecraft и экспорта в JSON. Мод не привязан к конкретному серверу, ресурспаку или набору оружия: он записывает стандартные transform-данные любых `item_display` в загруженном мире.

- Minecraft: **1.21.11**
- Loader: **Fabric**
- Java: **21**
- Mapping: **Yarn**
- Сборка: **Gradle (Loom)**
- Mod ID: `displaytracker`
- Настройка: **Mod Menu** (опционально) + `config/displaytracker.json`

## Возможности

- Клиентские команды `/displayrec ...`
- Отслеживание ближайшего `item_display`, всех `item_display` в радиусе или конкретного по UUID
- Сэмпл каждый клиентский тик (20 TPS):
  - `translation` (x, y, z)
  - `left_rotation` (x, y, z, w)
  - `scale` (x, y, z)
  - `right_rotation` (x, y, z, w)
- Дополнительные поля: `entity_pos`, `entity_yaw`, `entity_pitch`, а также метаданные предмета/модели
- Опциональные данные камеры в каждом сэмпле: `camera_pos`, `camera_rel`, `camera_yaw`, `camera_pitch`
- Опциональная дедупликация неизменившихся кадров
- Экспорт JSON в настраиваемую папку (по умолчанию: `<game>/display-recordings`)
- Безопасная работа с выгруженными/пропавшими сущностями: запись продолжается, факт пропажи отмечается в метаданных
- Проверка обновлений по GitHub Releases с уведомлением в чате и значком обновления в Mod Menu

## Настройка

Откройте **Mod Menu → Display Tracker → Configure**, если установлен Mod Menu. Настройки сохраняются в `config/displaytracker.json`.

| Настройка | По умолчанию | Описание |
| --- | --- | --- |
| Папка сохранения | `display-recordings` | Папка для записей и отчётов камеры. Относительный путь считается от папки игры; поддерживаются абсолютные пути и `~`. |
| Язык мода | `English` | Язык сообщений мода и экрана настроек (`English` / `Русский`). |
| Радиус по умолчанию | `6.0` | Радиус поиска для команд без явно указанного радиуса. Диапазон: `0.5`–`256`. |
| Пропускать неизменившиеся кадры | `ВКЛ` | Начальное состояние дедупликации (`dedupe`). |
| Записывать данные камеры | `ВКЛ` | Добавлять поля камеры в сэмплы. |
| Проверять обновления | `ВКЛ` | Проверять GitHub Releases на наличие новой версии мода при запуске и в Mod Menu. |

Mod Menu не обязателен — без него мод работает на значениях по умолчанию, а файл конфигурации создаётся автоматически.

## Команды

- `/displayrec start [name] [radius]` — начать запись (по умолчанию: ближайший `item_display`, радиус из конфига)
- `/displayrec stop` — остановить запись и сохранить JSON
- `/displayrec status` — статус, длительность, тики, сущности, сэмплы
- `/displayrec list [radius]` — список `item_display` рядом
- `/displayrec track nearest [radius]` — отслеживать ближайший `item_display`
- `/displayrec track all [radius]` — отслеживать все `item_display` в радиусе
- `/displayrec track uuid <uuid>` — отслеживать `item_display` по UUID
- `/displayrec cam nearest [radius]` — позиция камеры относительно ближайшего Item Display
- `/displayrec cam all [radius]` — позиция камеры относительно всех Item Display в радиусе
- `/displayrec cam uuid <uuid>` — позиция камеры относительно конкретного Item Display
- `/displayrec cam tracked` — позиция камеры относительно всех отслеживаемых дисплеев
- `/displayrec dedupe on|off` — включить/выключить дедупликацию на время сессии

Мод работает только на клиенте; установка на сервер не требуется.

## Проверка обновлений

При запуске (и через систему проверки обновлений Mod Menu, если он установлен) мод запрашивает `https://github.com/raizor000/DisplayTracker/releases/latest` и сравнивает тег последнего релиза с установленной версией. Если доступен более новый релиз, после входа в мир один раз показывается сообщение в чате со ссылкой на скачивание; Mod Menu также показывает значок обновления. Персональные данные не отправляются. Проверку можно отключить в настройках мода (`checkForUpdates` в `config/displaytracker.json`).

## Формат экспорта

Файл: `<папка сохранения>/<name>-<yyyyMMdd-HHmmss>.json` (по умолчанию: `display-recordings/`). Отчёты камеры сохраняются как `camera-relative-<yyyyMMdd-HHmmss>.txt` в той же папке.

```json
{
  "format": "display-rec-v1",
  "mc_version": "1.21.11",
  "loader": "fabric",
  "recording_name": "sword_swing",
  "created_at_iso": "2026-12-16T12:34:56Z",
  "tps_assumed": 20,
  "deduplicate_transforms": true,
  "entities": [
    {
      "uuid": "123e4567-e89b-12d3-a456-426614174000",
      "type": "minecraft:item_display",
      "custom_name": "weapon_anim",
      "metadata": {
        "billboard": "FIXED",
        "interpolation_duration": 0,
        "teleport_duration": 0,
        "displayed_item": "minecraft:diamond_sword",
        "item_model": "minecraft:diamond_sword"
      },
      "initial": {
        "tick": 0,
        "time_ms": 0,
        "translation": [0.0, 0.0, 0.0],
        "left_rotation": [0.0, 0.0, 0.0, 1.0],
        "scale": [1.0, 1.0, 1.0],
        "right_rotation": [0.0, 0.0, 0.0, 1.0],
        "entity_pos": [10.5, 65.0, -3.5],
        "entity_yaw": 0.0,
        "entity_pitch": 0.0,
        "camera_pos": [10.5, 66.62, -3.5],
        "camera_rel": [0.0, 1.62, 0.0],
        "camera_yaw": 0.0,
        "camera_pitch": 0.0
      },
      "samples": []
    }
  ]
}
```

## Сборка

Требования:
- JDK 21+
- Доступ к Maven-репозиториям Fabric/Terraformers

```bash
./gradlew build
```

Готовый jar: `build/libs/displaytracker-<version>.jar`

## Установка

1. Установите Fabric Loader для Minecraft 1.21.11.
2. Установите Fabric API.
3. (Опционально) Установите Mod Menu для настройки мода в игре.
4. Скопируйте `displaytracker-<version>.jar` в папку `mods`.
5. Запустите клиент.

## Проверка в игре

1. Зайдите в мир и создайте `item_display`:
   `/summon minecraft:item_display ~ ~1 ~ {item:{id:"minecraft:diamond_sword",count:1}}`
2. Начните запись: `/displayrec start test 8`
3. Проиграйте анимацию.
4. Остановите запись: `/displayrec stop`
5. JSON появится в настроенной папке (по умолчанию: `display-recordings/` внутри директории игры).

## Структура кода

- `client/DisplayTrackerClient.java` — точка входа клиентского мода
- `client/command/DisplayRecCommands.java` — регистрация команд `/displayrec`
- `client/recording/RecordingManager.java` — состояние записи, сбор сэмплов, сохранение
- `client/recording/TrackedEntity.java` — состояние отслеживаемой сущности
- `client/model/*` — модели JSON-экспорта
- `client/util/TransformUtil.java` — чтение transform-данных и утилиты
- `client/config/*` — конфигурация и языки мода
- `client/i18n/Localization.java` — сообщения мода (English/Русский)
- `client/gui/DisplayTrackerConfigScreen.java` — экран настроек
- `client/integration/DisplayTrackerModMenuIntegration.java` — интеграция с Mod Menu и проверка обновлений
- `client/update/VersionChecker.java` — проверка версии по GitHub Releases и уведомление

## Лицензия

MIT License. См. [LICENSE](LICENSE).
