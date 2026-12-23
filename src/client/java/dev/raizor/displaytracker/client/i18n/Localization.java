package dev.raizor.displaytracker.client.i18n;

import dev.raizor.displaytracker.client.config.ModConfig;
import dev.raizor.displaytracker.client.config.ModLanguage;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class Localization {
    private static final Map<String, String> EN = new HashMap<>();
    private static final Map<String, String> RU = new HashMap<>();

    static {
        put("config.title", "Display Tracker Settings", "Настройки Display Tracker");
        put("config.output_dir", "Save folder", "Папка сохранения");
        put("config.output_dir.hint", "Relative to the game directory or an absolute path", "Относительно папки игры или абсолютный путь");
        put("config.language", "Mod language", "Язык мода");
        put("config.default_radius", "Default radius (blocks)", "Радиус по умолчанию (блоки)");
        put("config.dedupe", "Skip unchanged frames", "Пропускать неизменившиеся кадры");
        put("config.include_camera", "Record camera data", "Записывать данные камеры");
        put("config.check_updates", "Check for updates", "Проверять обновления");
        put("config.on", "ON", "ВКЛ");
        put("config.off", "OFF", "ВЫКЛ");
        put("config.save", "Save", "Сохранить");
        put("config.cancel", "Cancel", "Отмена");
        put("config.reset", "Defaults", "Сбросить");
        put("config.invalid_radius", "Radius must be a number between 0.5 and 256.", "Радиус должен быть числом от 0.5 до 256.");
        put("config.invalid_dir", "Save folder cannot be empty.", "Папка сохранения не может быть пустой.");
        put("config.save_failed", "Failed to save the config file.", "Не удалось сохранить файл конфигурации.");

        put("state_on", "ON", "ВКЛ");
        put("state_off", "OFF", "ВЫКЛ");
        put("unnamed", "<unnamed>", "<без имени>");
        put("empty", "<empty>", "<пусто>");
        put("unknown", "<unknown>", "<неизвестно>");

        put("no_world_player",
                "§c[DisplayRec] No client world/player available.",
                "§c[DisplayRec] Нет клиентского мира или игрока.");
        put("no_client_world",
                "§c[DisplayRec] No client world available.",
                "§c[DisplayRec] Нет клиентского мира.");
        put("no_item_display_radius",
                "§c[DisplayRec] No Item Display found within radius %s blocks.",
                "§c[DisplayRec] В радиусе %s блоков не найден Item Display.");
        put("no_item_displays_radius",
                "§c[DisplayRec] No Item Displays found within radius %s blocks.",
                "§c[DisplayRec] В радиусе %s блоков не найдено Item Display.");
        put("already_recording",
                "§c[DisplayRec] Recording is already running. Use /displayrec status or /displayrec stop.",
                "§c[DisplayRec] Запись уже идёт. Используйте /displayrec status или /displayrec stop.");
        put("recording_started",
                "§a[DisplayRec] Recording started: §f%s§a, tracking §f%d§a item display(s), dedupe=%s.",
                "§a[DisplayRec] Запись начата: §f%s§a, отслеживается §f%d§a item display, dedupe=%s.");
        put("no_active_recording",
                "§c[DisplayRec] No active recording.",
                "§c[DisplayRec] Активной записи нет.");
        put("failed_save_recording",
                "§c[DisplayRec] Failed to save recording: %s",
                "§c[DisplayRec] Не удалось сохранить запись: %s");
        put("saved_recording",
                "§a[DisplayRec] Saved recording to: §f%s",
                "§a[DisplayRec] Запись сохранена в: §f%s");
        put("saved_summary",
                "§a[DisplayRec] Duration: §f%d ms§a, entities: §f%d§a, samples: §f%d§a, ticks: §f%d§a.",
                "§a[DisplayRec] Длительность: §f%d мс§a, сущностей: §f%d§a, сэмплов: §f%d§a, тиков: §f%d§a.");
        put("status_not_recording",
                "§e[DisplayRec] Status: not recording. dedupe=%s",
                "§e[DisplayRec] Статус: запись не идёт. dedupe=%s");
        put("status_recording",
                "§e[DisplayRec] Status: recording §f%s§e, duration=§f%dms§e, ticks=§f%d§e, entities=§f%d§e, samples=§f%d§e, dedupe=§f%s",
                "§e[DisplayRec] Статус: идёт запись §f%s§e, длительность=§f%dмс§e, тики=§f%d§e, сущности=§f%d§e, сэмплы=§f%d§e, dedupe=§f%s");
        put("status_item_ok",
                "§7 - %s name=%s item=%s §a[OK] §7samples=%d",
                "§7 - %s имя=%s предмет=%s §a[OK] §7сэмплы=%d");
        put("status_item_missing",
                "§7 - %s name=%s item=%s §c[MISSING] §7samples=%d",
                "§7 - %s имя=%s предмет=%s §c[НЕТ] §7сэмплы=%d");
        put("invalid_uuid",
                "§c[DisplayRec] Invalid UUID: %s",
                "§c[DisplayRec] Некорректный UUID: %s");
        put("uuid_not_found",
                "§c[DisplayRec] Item Display with UUID %s not found in loaded client world.",
                "§c[DisplayRec] Item Display с UUID %s не найден в загруженном клиентском мире.");
        put("found_items",
                "§a[DisplayRec] Found %d item display(s) within %s blocks:",
                "§a[DisplayRec] Найдено %d item display в радиусе %s блоков:");
        put("list_item",
                "§7- §f%s §7dist=%.2f name=§f%s §7item=§f%s",
                "§7- §f%s §7дист=%.2f имя=§f%s §7предмет=§f%s");
        put("list_model", "§7model=§f%s", "§7модель=§f%s");
        put("list_tracked", "§a[TRACKED]", "§a[ОТСЛЕЖИВАЕТСЯ]");
        put("tracking_total",
                "§a[DisplayRec] Tracking %d item display(s) total (added %d).",
                "§a[DisplayRec] Всего отслеживается %d item display (добавлено %d).");
        put("already_tracked",
                "§e[DisplayRec] Entity already tracked: %s",
                "§e[DisplayRec] Сущность уже отслеживается: %s");
        put("now_tracking",
                "§a[DisplayRec] Now tracking: §f%s§a (%s). Total: %d",
                "§a[DisplayRec] Теперь отслеживается: §f%s§a (%s). Всего: %d");
        put("no_tracked_entities",
                "§e[DisplayRec] No tracked entities. Use /displayrec track ... first.",
                "§e[DisplayRec] Нет отслеживаемых сущностей. Сначала используйте /displayrec track ...");
        put("tracked_not_loaded",
                "§c[DisplayRec] Tracked entities are not currently loaded.",
                "§c[DisplayRec] Отслеживаемые сущности сейчас не загружены.");
        put("camera_unavailable",
                "§c[DisplayRec] Camera position is not available.",
                "§c[DisplayRec] Позиция камеры недоступна.");
        put("camera",
                "§a[DisplayRec] Camera: §f[%.3f, %.3f, %.3f] §ayaw=§f%.2f §apitch=§f%.2f",
                "§a[DisplayRec] Камера: §f[%.3f, %.3f, %.3f] §ayaw=§f%.2f §apitch=§f%.2f");
        put("camera_model", " model=%s", " модель=%s");
        put("camera_target",
                "§7- %s (%s%s)",
                "§7- %s (%s%s)");
        put("camera_target_pos",
                "§7  entity_pos=§f[%.3f, %.3f, %.3f] §7cam_rel=§f[%.3f, %.3f, %.3f] §7dist=%.3f",
                "§7  entity_pos=§f[%.3f, %.3f, %.3f] §7cam_rel=§f[%.3f, %.3f, %.3f] §7dist=%.3f");
        put("camera_report_saved",
                "§a[DisplayRec] Saved camera report: §f%s",
                "§a[DisplayRec] Отчёт по камере сохранён: §f%s");
        put("camera_report_failed",
                "§c[DisplayRec] Failed to save camera report: %s",
                "§c[DisplayRec] Не удалось сохранить отчёт по камере: %s");
        put("update_available",
                "Update available: %s",
                "Доступно обновление: %s");
        put("update_chat",
                "§a[DisplayTracker] New version available: §f%s§a (current: %s). Download: §f%s",
                "§a[DisplayTracker] Доступна новая версия: §f%s§a (текущая: %s). Скачать: §f%s");
        put("dedupe_on",
                "§a[DisplayRec] Transform deduplication: ON",
                "§a[DisplayRec] Дедупликация трансформов: ВКЛ");
        put("dedupe_off",
                "§e[DisplayRec] Transform deduplication: OFF",
                "§e[DisplayRec] Дедупликация трансформов: ВЫКЛ");
        put("dedupe_current",
                "§e[DisplayRec] Dedupe is currently %s",
                "§e[DisplayRec] Дедупликация сейчас: %s");
        put("track_usage",
                "§e[DisplayRec] Usage: /displayrec track nearest [radius] | track all [radius] | track uuid <uuid>",
                "§e[DisplayRec] Использование: /displayrec track nearest [radius] | track all [radius] | track uuid <uuid>");
        put("cam_usage",
                "§e[DisplayRec] Usage: /displayrec cam nearest [radius] | cam all [radius] | cam uuid <uuid> | cam tracked",
                "§e[DisplayRec] Использование: /displayrec cam nearest [radius] | cam all [radius] | cam uuid <uuid> | cam tracked");
        put("commands_help",
                "§e[DisplayRec] Commands: /displayrec start [name] [radius] | stop | status | list [radius] | track nearest|all|uuid ... | cam nearest|all|uuid|tracked ... | dedupe on|off",
                "§e[DisplayRec] Команды: /displayrec start [name] [radius] | stop | status | list [radius] | track nearest|all|uuid ... | cam nearest|all|uuid|tracked ... | dedupe on|off");
    }

    private Localization() {
    }

    private static void put(String key, String en, String ru) {
        EN.put(key, en);
        RU.put(key, ru);
    }

    public static String tr(String key, Object... args) {
        return tr(ModConfig.get().getLanguage(), key, args);
    }

    public static String tr(ModLanguage language, String key, Object... args) {
        Map<String, String> primary = language == ModLanguage.RU ? RU : EN;
        String pattern = primary.get(key);
        if (pattern == null) pattern = EN.getOrDefault(key, key);
        if (args == null || args.length == 0) return pattern;
        return String.format(Locale.ROOT, pattern, args);
    }

    public static Component text(String key, Object... args) {
        return Component.literal(tr(key, args));
    }

    public static Component text(ModLanguage language, String key, Object... args) {
        return Component.literal(tr(language, key, args));
    }
}
