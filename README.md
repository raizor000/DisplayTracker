# CherryAnimRecorder (Display Recorder)

Клиентский Fabric-мод для записи анимации `Item Display` (Display Entity) в Minecraft и экспорта в JSON для последующей конвертации в GLB.

Проект уже настроен под:
- Minecraft: **1.21.11**
- Loader: **Fabric**
- Язык: **Java 21**
- Mapping: **Yarn**
- Сборка: **Gradle (Loom)**

## Что делает мод

- Регистрирует клиентские команды `/displayrec ...`
- Находит ближайший `Item Display` (или выбранные по UUID/в радиусе)
- Каждый клиентский тик (20 TPS) снимает transform сущности:
  - `translation` (x, y, z)
  - `left_rotation` (кватернион x, y, z, w)
  - `scale` (x, y, z)
  - `right_rotation` (кватернион x, y, z, w)
- Дополнительно пишет `entity_pos`, `entity_yaw`, `entity_pitch` (полезно для конвертации)
- Дедуплицирует кадры (если transform не изменился), можно выключить
- Экспортирует JSON в `<game>/display-recordings/<name>-<timestamp>.json`
- Записывает позицию камеры игрока (`camera_pos`, `camera_yaw`, `camera_pitch`) и позицию камеры относительно каждого дисплея (`camera_rel` = camera - entity_pos) в каждом sample

## Команды (client-side)

- `/displayrec start [name] [radius]` — начать запись (по умолчанию ближайший `item_display` в радиусе 6 блоков)
- `/displayrec stop` — остановить запись и сохранить JSON
- `/displayrec status` — статус записи (идёт/нет, длительность, тики, сущности, samples)
- `/displayrec track nearest [radius]` — добавить/выбрать ближайший `item_display`
- `/displayrec track all [radius]` — добавить все `item_display` в радиусе
- `/displayrec track uuid <uuid>` — добавить конкретный `item_display` по UUID
- `/displayrec dedupe on|off` — включить/выключить дедупликацию неизменившихся кадров
- `/displayrec cam nearest [radius]` - показать позицию камеры игрока относительно ближайшего Item Display
- `/displayrec cam all [radius]` - показать позицию камеры относительно всех item_display в радиусе
- `/displayrec cam uuid <uuid>` - показать позицию камеры относительно конкретного Item Display
- `/displayrec cam tracked` - показать позицию камеры относительно всех отслеживаемых дисплеев

> Примечание: команды клиентские (Fabric Client Command API). Серверная установка не требуется.

## Формат экспорта

Файл: `display-recordings/<name>-<yyyyMMdd-HHmmss>.json`

Пример:

```json
{
  "format": "cm2-display-rec-v1",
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
        "teleport_duration": 0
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
- JDK 21+ (в проекте target = 21)
- Доступ к Maven репозиториям Fabric/Gradle (для зависимостей)

Сборка:

```bash
gradle build
```

Если в системе нет Gradle, можно использовать локально установленный Gradle или добавить Gradle Wrapper (`gradle wrapper`) и запускать `./gradlew build`.

Готовый jar появится в:
- `build/libs/`

## Установка

1. Установите Fabric Loader для Minecraft 1.21.11.
2. Установите Fabric API (подходящей версии).
3. Скопируйте jar мода в папку `mods`.
4. Запустите клиент.

## Как протестировать в игре

1. Зайдите в мир (singleplayer достаточно).
2. Создайте/найдите `item_display` (например, через `/summon minecraft:item_display ~ ~ ~ {item:{id:"minecraft:diamond_sword",Count:1}}`).
3. Запустите запись:
   - `/displayrec start sword_test 8`
4. Анимируйте display (командами / datapack / другим модом), подождите несколько секунд.
5. Остановите:
   - `/displayrec stop`
6. Проверьте JSON в папке `display-recordings` внутри директории игры.

## Заметки по конвертации в GLB (Minecraft -> glTF)

- В Minecraft оси: **+X восток, +Y вверх, +Z юг**. В glTF: **+X вправо, +Y вверх, +Z к зрителю/вперёд (в зависимости от конвенции экспортера)**. Обычно нужна конверсия осей (часто инвертируется Z и/или меняется знак вращения).
- Единицы масштаба: 1 блок Minecraft = 1 метр в glTF (обычно удобно принять 1:1).
- Время: запись идёт с частотой **20 тиков/сек**. Для кадров используйте `tick / 20.0` секунд или `time_ms / 1000.0`.
- Порядок кватерниона в экспорте: `[x, y, z, w]`.
- `translation/left_rotation/scale/right_rotation` — это нативный transform Display-сущности. Для финальной анимации модели может понадобиться учитывать также `entity_pos` (позиция сущности в мире) как отдельный канал.
- Если дедупликация включена, в JSON будут только ключевые изменения (и начальный кадр). Для glTF это нормально (keyframes), но при необходимости можно отключить дедупликацию: `/displayrec dedupe off`.

## Структура кода

- `client/command/DisplayRecCommands.java` — регистрация команд
- `client/recording/RecordingManager.java` — состояние записи, сбор сэмплов, сохранение
- `client/recording/TrackedEntity.java` — состояние отслеживаемой сущности
- `client/model/*` — модель JSON-экспорта
- `client/util/TransformUtil.java` — чтение transform/метаданных, утилиты
