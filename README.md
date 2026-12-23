# Display Tracker

Клиентский Fabric-мод для записи анимации `Item Display` (Display Entity) в Minecraft и экспорта в JSON. Мод не привязан к конкретному серверу, ресурспаку или набору оружия: он записывает стандартные transform-данные любых `item_display` в загруженном мире.

- Minecraft: **1.21.11**
- Loader: **Fabric**
- Язык: **Java 21**
- Mapping: **Yarn**
- Сборка: **Gradle (Loom)**
- Mod ID: `displaytracker`

## Возможности

- Клиентские команды `/displayrec ...`
- Выбор ближайшего `item_display`, всех `item_display` в радиусе или конкретного по UUID
- Запись каждый клиентский тик (20 TPS):
  - `translation` (x, y, z)
  - `left_rotation` (x, y, z, w)
  - `scale` (x, y, z)
  - `right_rotation` (x, y, z, w)
- Дополнительные поля: `entity_pos`, `entity_yaw`, `entity_pitch`, а также метаданные модели/предмета
- Запись позиции камеры игрока (`camera_pos`, `camera_yaw`, `camera_pitch`) и позиции камеры относительно каждого дисплея (`camera_rel` = camera - entity_pos) в каждом sample
- Опциональная дедупликация неизменившихся кадров
- Экспорт в `<game>/display-recordings/<name>-<yyyyMMdd-HHmmss>.json`
- Безопасная работа с пропавшими сущностями: если сущность выгрузилась, запись продолжается, а факт пропажи отмечается в метаданных

## Команды

- `/displayrec start [name] [radius]` — начать запись (по умолчанию ближайший `item_display`, радиус 6 блоков)
- `/displayrec stop` — остановить запись и сохранить JSON
- `/displayrec status` — показать текущий статус, длительность, тики, сущности и сэмплы
- `/displayrec list [radius]` — показать `item_display` рядом с игроком
- `/displayrec track nearest [radius]` — добавить ближайший `item_display`
- `/displayrec track all [radius]` — добавить все `item_display` в радиусе
- `/displayrec track uuid <uuid>` — добавить `item_display` по UUID
- `/displayrec dedupe on|off` — включить/выключить дедупликацию
- `/displayrec cam nearest [radius]` — показать позицию камеры игрока относительно ближайшего Item Display
- `/displayrec cam all [radius]` — показать позицию камеры относительно всех `item_display` в радиусе
- `/displayrec cam uuid <uuid>` — показать позицию камеры относительно конкретного Item Display
- `/displayrec cam tracked` — показать позицию камеры относительно всех отслеживаемых дисплеев

Мод работает только на клиенте; установка на сервер не требуется.

## Формат экспорта

Файл: `display-recordings/<name>-<yyyyMMdd-HHmmss>.json`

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
        "entity_pitch": 0.0
      },
      "samples": [
        {
          "tick": 0,
          "time_ms": 0,
          "translation": [0.0, 0.0, 0.0],
          "left_rotation": [0.0, 0.0, 0.0, 1.0],
          "scale": [1.0, 1.0, 1.0],
          "right_rotation": [0.0, 0.0, 0.0, 1.0],
          "entity_pos": [10.5, 65.0, -3.5],
          "entity_yaw": 0.0,
          "entity_pitch": 0.0
        }
      ]
    }
  ]
}
```

## Сборка

Требования:
- JDK 21+
- Fabric Loom / Gradle 8+

```bash
./gradlew build
```

Готовый jar: `build/libs/displaytracker-<version>.jar`

## Установка

1. Установите Fabric Loader для Minecraft 1.21.11.
2. Установите Fabric API.
3. Скопируйте `displaytracker-<version>.jar` в папку `mods`.
4. Запустите клиент.

## Проверка в игре

1. Зайдите в мир и создайте `item_display`, например:
   `/summon minecraft:item_display ~ ~1 ~ {item:{id:"minecraft:diamond_sword",count:1}}`
2. Начните запись: `/displayrec start test 8`
3. Проиграйте анимацию.
4. Остановите запись: `/displayrec stop`
5. JSON появится в `display-recordings/` внутри директории игры.

## Заметки для конвертации в glTF/GLB

- Minecraft: +X восток, +Y вверх, +Z юг. Обычно требуется конвертация осей под glTF.
- 1 блок Minecraft = 1 метр (удобно принять 1:1).
- Частота записи — 20 тиков/сек; время в секундах: `tick / 20.0` или `time_ms / 1000.0`.
- Кватернионы записаны в порядке `[x, y, z, w]`.
- `translation / left_rotation / scale / right_rotation` — нативный transform Display-сущности.
- `entity_pos / entity_yaw / entity_pitch` — мировая позиция и ориентация сущности.
- При включённой дедупликации в `samples` попадают только изменившиеся кадры и начальный кадр.

## Структура кода

- `client/DisplayTrackerClient.java` — точка входа клиентского мода
- `client/command/DisplayRecCommands.java` — регистрация команд `/displayrec`
- `client/recording/RecordingManager.java` — состояние записи, сбор сэмплов, сохранение
- `client/recording/TrackedEntity.java` — состояние отслеживаемой сущности
- `client/model/EntityRecording.java`, `RecordingFile.java`, `TransformSample.java` — модель JSON-экспорта
- `client/util/TransformUtil.java` — чтение transform-данных и утилиты
