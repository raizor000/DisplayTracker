package dev.raizor.cherryanimrecorder.client.recording;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.raizor.cherryanimrecorder.client.model.EntityRecording;
import dev.raizor.cherryanimrecorder.client.model.RecordingFile;
import dev.raizor.cherryanimrecorder.client.model.TransformSample;
import dev.raizor.cherryanimrecorder.client.util.TransformUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RecordingManager {
    public static final Logger LOGGER = LoggerFactory.getLogger("cherryanimrecorder");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static boolean recording = false;
    private static String recordingName = "recording";
    private static Instant startedAt;
    private static long startMillis;
    private static int tickIndex;
    private static boolean dedupe = true;
    private static final Map<UUID, TrackedEntity> tracks = new LinkedHashMap<>();
    private static int totalSamplesWritten = 0;

    private RecordingManager() {
    }

    public static boolean isRecording() {
        return recording;
    }

    public static boolean isDedupe() {
        return dedupe;
    }

    public static void setDedupe(boolean value) {
        dedupe = value;
    }

    public static int getTickIndex() {
        return tickIndex;
    }

    public static int getTrackedCount() {
        return tracks.size();
    }

    public static int getTotalSamplesWritten() {
        return totalSamplesWritten;
    }

    public static long getDurationMs() {
        if (!recording) return 0;
        return System.currentTimeMillis() - startMillis;
    }

    public static void start(MinecraftClient client, String name, double radius) {
        if (recording) {
            sendFeedback(client, "§c[DisplayRec] Recording is already running. Use /displayrec status or /displayrec stop.");
            return;
        }
        if (client.player == null || client.world == null) {
            sendFeedback(client, "§c[DisplayRec] No client world/player available.");
            return;
        }

        DisplayEntity.ItemDisplayEntity target = findNearestItemDisplay(client, radius);
        if (target == null) {
            sendFeedback(client, "§c[DisplayRec] No Item Display found within radius " + radius + " blocks.");
            return;
        }

        resetState();
        recording = true;
        recordingName = TransformUtil.sanitizeName(name);
        startedAt = Instant.now();
        startMillis = System.currentTimeMillis();
        tickIndex = 0;
        totalSamplesWritten = 0;

        addTrack(target, client.world);

        // Capture initial sample (tick 0)
        sampleAll(client, true);

        sendFeedback(client, "§a[DisplayRec] Recording started: §f" + recordingName
                + "§a, tracking §f" + tracks.size() + "§a item display(s), dedupe=" + dedupe + ".");
    }

    public static void stop(MinecraftClient client) {
        if (!recording) {
            sendFeedback(client, "§c[DisplayRec] No active recording.");
            return;
        }

        // Capture a final sample on stop to include end pose.
        sampleAll(client, false);

        RecordingFile file = buildExport();
        Path outPath;
        try {
            outPath = save(file);
        } catch (Exception e) {
            LOGGER.error("[DisplayRec] Failed to save recording", e);
            sendFeedback(client, "§c[DisplayRec] Failed to save recording: " + e.getMessage());
            resetState();
            recording = false;
            return;
        }

        long durationMs = System.currentTimeMillis() - startMillis;
        int entityCount = file.entities.size();
        int sampleCount = 0;
        for (EntityRecording er : file.entities) {
            sampleCount += er.samples.size();
        }

        sendFeedback(client, "§a[DisplayRec] Saved recording to: §f" + outPath.toAbsolutePath());
        sendFeedback(client, "§a[DisplayRec] Duration: §f" + durationMs + " ms§a, entities: §f" + entityCount
                + "§a, samples: §f" + sampleCount + "§a, ticks: §f" + tickIndex + "§a.");
        LOGGER.info("[DisplayRec] Saved recording '{}' to {} ({} ms, {} entities, {} samples, {} ticks)",
                recordingName, outPath.toAbsolutePath(), durationMs, entityCount, sampleCount, tickIndex);

        resetState();
        recording = false;
    }

    public static void status(MinecraftClient client) {
        if (!recording) {
            sendFeedback(client, "§e[DisplayRec] Status: not recording. dedupe=" + dedupe);
            return;
        }
        long durationMs = getDurationMs();
        int samples = countSamples();
        sendFeedback(client, "§e[DisplayRec] Status: recording §f" + recordingName
                + "§e, duration=§f" + durationMs + "ms"
                + "§e, ticks=§f" + tickIndex
                + "§e, entities=§f" + tracks.size()
                + "§e, samples=§f" + samples
                + "§e, dedupe=§f" + dedupe);
        for (TrackedEntity t : tracks.values()) {
            String name = t.recording.custom_name == null ? "<unnamed>" : t.recording.custom_name;
            Object item = t.recording.metadata.get("displayed_item");
            String itemStr = item == null ? "<unknown>" : item.toString();
            sendFeedback(client, "§7 - " + t.uuid + " name=" + name + " item=" + itemStr
                    + (t.missing ? " §c[MISSING]" : " §a[OK]")
                    + " §7samples=" + t.recording.samples.size());
        }
    }

    public static void trackNearest(MinecraftClient client, double radius) {
        if (client.player == null || client.world == null) {
            sendFeedback(client, "§c[DisplayRec] No client world/player available.");
            return;
        }
        DisplayEntity.ItemDisplayEntity target = findNearestItemDisplay(client, radius);
        if (target == null) {
            sendFeedback(client, "§c[DisplayRec] No Item Display found within radius " + radius + " blocks.");
            return;
        }
        addTrackAndReport(client, target);
    }

    public static void trackUuid(MinecraftClient client, String uuidStr) {
        if (client.world == null) {
            sendFeedback(client, "§c[DisplayRec] No client world available.");
            return;
        }
        UUID uuid;
        try {
            uuid = UUID.fromString(uuidStr);
        } catch (IllegalArgumentException e) {
            sendFeedback(client, "§c[DisplayRec] Invalid UUID: " + uuidStr);
            return;
        }
        // Search loaded entities by UUID.
        DisplayEntity.ItemDisplayEntity found = null;
        for (net.minecraft.entity.Entity e : client.world.getEntities()) {
            if (e instanceof DisplayEntity.ItemDisplayEntity ide && ide.getUuid().equals(uuid)) {
                found = ide;
                break;
            }
        }
        if (found == null) {
            sendFeedback(client, "§c[DisplayRec] Item Display with UUID " + uuid + " not found in loaded client world.");
            return;
        }
        addTrackAndReport(client, found);
    }

    public static void listNearby(MinecraftClient client, double radius) {
        if (client.player == null || client.world == null) {
            sendFeedback(client, "§c[DisplayRec] No client world/player available.");
            return;
        }
        List<DisplayEntity.ItemDisplayEntity> list = findItemDisplays(client, radius);
        if (list.isEmpty()) {
            sendFeedback(client, "§e[DisplayRec] No Item Displays found within radius " + radius + " blocks.");
            return;
        }
        sendFeedback(client, "§a[DisplayRec] Found " + list.size() + " item display(s) within " + radius + " blocks:");
        for (DisplayEntity.ItemDisplayEntity e : list) {
            String name = e.getCustomName() != null ? e.getCustomName().getString() : "<unnamed>";
            String itemId = getDisplayedItemId(e);
            String modelId = getItemModelId(e);
            double dist = Math.sqrt(e.squaredDistanceTo(client.player));
            boolean tracked = tracks.containsKey(e.getUuid());
            String modelPart = modelId != null ? " §7model=§f" + modelId : "";
            sendFeedback(client, String.format("§7- §f%s §7dist=%.2f name=§f%s §7item=§f%s%s%s",
                    e.getUuid(), dist, name, itemId, modelPart, tracked ? " §a[TRACKED]" : ""));
        }
    }

    public static void trackAll(MinecraftClient client, double radius) {
        if (client.player == null || client.world == null) {
            sendFeedback(client, "§c[DisplayRec] No client world/player available.");
            return;
        }
        List<DisplayEntity.ItemDisplayEntity> list = findItemDisplays(client, radius);
        if (list.isEmpty()) {
            sendFeedback(client, "§c[DisplayRec] No Item Displays found within radius " + radius + " blocks.");
            return;
        }
        CameraSnapshot cam = cameraSnapshot(client);
        int added = 0;
        for (DisplayEntity.ItemDisplayEntity e : list) {
            if (!tracks.containsKey(e.getUuid())) {
                addTrack(e, client.world);
                // Capture initial for newly tracked entity if already recording.
                if (recording) {
                    TrackedEntity t = tracks.get(e.getUuid());
                    TransformSample s = TransformUtil.capture(e, tickIndex, getRelativeMs(), cam.pos, cam.yaw, cam.pitch);
                    t.recording.initial = copySample(s);
                    t.recording.samples.add(s);
                    t.lastSample = s;
                    t.lastSeenTick = tickIndex;
                    totalSamplesWritten++;
                }
                added++;
            }
        }
        sendFeedback(client, "§a[DisplayRec] Tracking " + tracks.size() + " item display(s) total (added " + added + ").");
    }

    public static void onEndClientTick(MinecraftClient client) {
        if (!recording) return;
        if (client.world == null || client.player == null) return;
        tickIndex++;
        sampleAll(client, false);
    }

    public static void camNearest(MinecraftClient client, double radius) {
        if (client.player == null || client.world == null) {
            sendFeedback(client, "\u00a7c[DisplayRec] No client world/player available.");
            return;
        }
        DisplayEntity.ItemDisplayEntity target = findNearestItemDisplay(client, radius);
        if (target == null) {
            sendFeedback(client, "\u00a7c[DisplayRec] No Item Display found within radius " + radius + " blocks.");
            return;
        }
        reportCameraRelative(client, List.of(target));
    }

    public static void camAll(MinecraftClient client, double radius) {
        if (client.player == null || client.world == null) {
            sendFeedback(client, "\u00a7c[DisplayRec] No client world/player available.");
            return;
        }
        List<DisplayEntity.ItemDisplayEntity> list = findItemDisplays(client, radius);
        if (list.isEmpty()) {
            sendFeedback(client, "\u00a7c[DisplayRec] No Item Displays found within radius " + radius + " blocks.");
            return;
        }
        reportCameraRelative(client, list);
    }

    public static void camUuid(MinecraftClient client, String uuidStr) {
        if (client.world == null) {
            sendFeedback(client, "\u00a7c[DisplayRec] No client world available.");
            return;
        }
        UUID uuid;
        try {
            uuid = UUID.fromString(uuidStr);
        } catch (IllegalArgumentException e) {
            sendFeedback(client, "\u00a7c[DisplayRec] Invalid UUID: " + uuidStr);
            return;
        }
        DisplayEntity.ItemDisplayEntity found = findTrackedDisplay(client.world, uuid);
        if (found == null) {
            sendFeedback(client, "\u00a7c[DisplayRec] Item Display with UUID " + uuid + " not found in loaded client world.");
            return;
        }
        reportCameraRelative(client, List.of(found));
    }

    public static void camTracked(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            sendFeedback(client, "\u00a7c[DisplayRec] No client world/player available.");
            return;
        }
        if (tracks.isEmpty()) {
            sendFeedback(client, "\u00a7e[DisplayRec] No tracked entities. Use /displayrec track ... first.");
            return;
        }
        List<DisplayEntity.ItemDisplayEntity> list = new ArrayList<>();
        for (UUID uuid : tracks.keySet()) {
            DisplayEntity.ItemDisplayEntity found = findTrackedDisplay(client.world, uuid);
            if (found != null) list.add(found);
        }
        if (list.isEmpty()) {
            sendFeedback(client, "\u00a7c[DisplayRec] Tracked entities are not currently loaded.");
            return;
        }
        reportCameraRelative(client, list);
    }

    private static void reportCameraRelative(MinecraftClient client, List<DisplayEntity.ItemDisplayEntity> targets) {
        CameraSnapshot cam = cameraSnapshot(client);
        if (!cam.hasPos()) {
            sendFeedback(client, "\u00a7c[DisplayRec] Camera position is not available.");
            return;
        }
        List<String> lines = new ArrayList<>();
        String header = String.format("Camera: [%.3f, %.3f, %.3f] yaw=%.2f pitch=%.2f",
                cam.pos.x, cam.pos.y, cam.pos.z, cam.yaw, cam.pitch);
        lines.add(header);
        sendFeedback(client, String.format("\u00a7a[DisplayRec] Camera: \u00a7f[%.3f, %.3f, %.3f] \u00a7ayaw=\u00a7f%.2f \u00a7apitch=\u00a7f%.2f",
                cam.pos.x, cam.pos.y, cam.pos.z, cam.yaw, cam.pitch));
        for (DisplayEntity.ItemDisplayEntity e : targets) {
            double rx = cam.pos.x - e.getX();
            double ry = cam.pos.y - e.getY();
            double rz = cam.pos.z - e.getZ();
            double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
            String name = e.getCustomName() != null ? e.getCustomName().getString() : "<unnamed>";
            String modelId = getItemModelId(e);
            String modelPart = modelId != null ? " model=" + modelId : "";
            lines.add(String.format("- %s (%s%s)", e.getUuid(), name, modelPart));
            lines.add(String.format("  entity_pos=[%.3f, %.3f, %.3f] cam_rel=[%.3f, %.3f, %.3f] dist=%.3f",
                    e.getX(), e.getY(), e.getZ(), rx, ry, rz, dist));
            sendFeedback(client, String.format("\u00a77- %s (%s%s)", e.getUuid(), name, modelPart));
            sendFeedback(client, String.format("\u00a77  entity_pos=\u00a7f[%.3f, %.3f, %.3f] \u00a77cam_rel=\u00a7f[%.3f, %.3f, %.3f] \u00a77dist=%.3f",
                    e.getX(), e.getY(), e.getZ(), rx, ry, rz, dist));
        }
        try {
            Path out = saveCameraLog(lines);
            sendFeedback(client, "\u00a7a[DisplayRec] Saved camera report: \u00a7f" + out.toAbsolutePath());
        } catch (Exception ex) {
            LOGGER.warn("[DisplayRec] Failed to save camera report", ex);
            sendFeedback(client, "\u00a7c[DisplayRec] Failed to save camera report: " + ex.getMessage());
        }
    }

    private static Path saveCameraLog(List<String> lines) throws IOException {
        String base = "camera-relative-" + TransformUtil.fileTimestamp(Instant.now());
        Path dir = FabricLoader.getInstance().getGameDir();
        Path out = dir.resolve(base + ".txt");
        int i = 1;
        while (Files.exists(out)) {
            out = dir.resolve(base + "-" + i + ".txt");
            i++;
        }
        Files.write(out, lines, StandardCharsets.UTF_8);
        return out;
    }

    private static void addTrackAndReport(MinecraftClient client, DisplayEntity.ItemDisplayEntity target) {
        if (tracks.containsKey(target.getUuid())) {
            sendFeedback(client, "§e[DisplayRec] Entity already tracked: " + target.getUuid());
            return;
        }
        addTrack(target, client.world);
        if (recording) {
            TrackedEntity t = tracks.get(target.getUuid());
            CameraSnapshot cam = cameraSnapshot(client);
            TransformSample s = TransformUtil.capture(target, tickIndex, getRelativeMs(), cam.pos, cam.yaw, cam.pitch);
            t.recording.initial = copySample(s);
            t.recording.samples.add(s);
            t.lastSample = s;
            t.lastSeenTick = tickIndex;
            totalSamplesWritten++;
        }
        String name = target.getCustomName() != null ? target.getCustomName().getString() : "<unnamed>";
        sendFeedback(client, "§a[DisplayRec] Now tracking: §f" + target.getUuid() + "§a (" + name + "). Total: " + tracks.size());
    }

    private static void addTrack(DisplayEntity.ItemDisplayEntity entity, ClientWorld world) {
        EntityRecording rec = new EntityRecording();
        rec.uuid = entity.getUuid().toString();
        rec.type = "minecraft:item_display";
        rec.custom_name = entity.getCustomName() != null ? entity.getCustomName().getString() : null;
        rec.metadata.put("entity_id", entity.getId());
        rec.metadata.put("dimension", world.getRegistryKey().getValue().toString());
        putItemIdentity(rec.metadata, entity);
        try {
            rec.metadata.put("item_display_context", entity.getItemDisplayContext().name());
        } catch (Throwable ignored) {
            // optional
        }
        rec.metadata.putAll(TransformUtil.readDisplayMetadata(entity));
        rec.metadata.put("tracked_at_tick", tickIndex);

        TrackedEntity tracked = new TrackedEntity(entity.getUuid(), rec);
        tracks.put(entity.getUuid(), tracked);
    }

    private static void sampleAll(MinecraftClient client, boolean isInitial) {
        ClientWorld world = client.world;
        if (world == null) return;
        long nowMs = getRelativeMs();
        CameraSnapshot cam = cameraSnapshot(client);

        for (TrackedEntity tracked : tracks.values()) {
            DisplayEntity.ItemDisplayEntity display = findTrackedDisplay(world, tracked.uuid);
            if (display == null) {
                handleMissing(tracked);
                continue;
            }
            if (tracked.missing) {
                // Entity came back; log and continue.
                LOGGER.info("[DisplayRec] Entity {} reappeared at tick {}", tracked.uuid, tickIndex);
                tracked.recording.metadata.put("reappeared_at_tick", tickIndex);
                tracked.missing = false;
            }
            tracked.lastSeenTick = tickIndex;

            TransformSample sample = TransformUtil.capture(display, tickIndex, nowMs, cam.pos, cam.yaw, cam.pitch);
            if (isInitial || tracked.recording.initial == null) {
                tracked.recording.initial = copySample(sample);
            }

            if (dedupe && !isInitial && tracked.lastSample != null
                    && TransformUtil.sameTransform(tracked.lastSample, sample)
                    && TransformUtil.sameCamera(tracked.lastSample, sample)) {
                continue;
            }

            // For initial capture, always store. For non-initial, store if changed or not deduped.
            if (isInitial) {
                // avoid double-adding if called twice at same tick
                if (tracked.recording.samples.isEmpty()) {
                    tracked.recording.samples.add(sample);
                    tracked.lastSample = sample;
                    totalSamplesWritten++;
                } else if (!TransformUtil.sameTransform(tracked.lastSample, sample)
                        || !TransformUtil.sameCamera(tracked.lastSample, sample)) {
                    tracked.recording.samples.add(sample);
                    tracked.lastSample = sample;
                    totalSamplesWritten++;
                }
                continue;
            }

            tracked.recording.samples.add(sample);
            tracked.lastSample = sample;
            totalSamplesWritten++;
        }
    }

    private static void handleMissing(TrackedEntity tracked) {
        if (!tracked.missing) {
            tracked.missing = true;
            tracked.recording.metadata.put("missing_since_tick", tickIndex);
            LOGGER.warn("[DisplayRec] Tracked entity {} disappeared at tick {}", tracked.uuid, tickIndex);
        }
        if (!tracked.missingLogged) {
            tracked.missingLogged = true;
        }
    }

    private static RecordingFile buildExport() {
        RecordingFile file = new RecordingFile();
        file.mc_version = FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
        file.loader = "fabric";
        file.recording_name = recordingName;
        file.created_at_iso = TransformUtil.isoTimestamp(startedAt != null ? startedAt : Instant.now());
        file.tps_assumed = 20;
        file.deduplicate_transforms = dedupe;
        file.entities = new ArrayList<>();
        for (TrackedEntity t : tracks.values()) {
            file.entities.add(t.recording);
        }
        return file;
    }

    private static Path save(RecordingFile file) throws IOException {
        Path dir = FabricLoader.getInstance().getGameDir().resolve("display-recordings");
        Files.createDirectories(dir);
        String base = TransformUtil.sanitizeName(recordingName) + "-" + TransformUtil.fileTimestamp(startedAt != null ? startedAt : Instant.now());
        Path out = dir.resolve(base + ".json");
        int i = 1;
        while (Files.exists(out)) {
            out = dir.resolve(base + "-" + i + ".json");
            i++;
        }
        try (Writer w = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            GSON.toJson(file, w);
        }
        return out;
    }

    private static String getDisplayedItemId(DisplayEntity.ItemDisplayEntity entity) {
        try {
            net.minecraft.item.ItemStack stack = entity.getItemStack();
            if (stack == null || stack.isEmpty()) return "<empty>";
            return net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).toString();
        } catch (Throwable t) {
            return "<unknown>";
        }
    }

    private static void putItemIdentity(Map<String, Object> meta, DisplayEntity.ItemDisplayEntity entity) {
        try {
            net.minecraft.item.ItemStack stack = entity.getItemStack();
            if (stack == null || stack.isEmpty()) {
                meta.put("displayed_item", "<empty>");
                return;
            }
            meta.put("displayed_item", net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).toString());

            // 1.21+ resource pack model key (assets/<ns>/items/<id>.json) - best match for RP geometry
            try {
                net.minecraft.util.Identifier model = stack.get(net.minecraft.component.DataComponentTypes.ITEM_MODEL);
                if (model != null) {
                    meta.put("item_model", model.toString());
                }
            } catch (Throwable ignored) {
            }

            // Legacy/custom model data (if present)
            try {
                net.minecraft.component.type.CustomModelDataComponent cmd =
                        stack.get(net.minecraft.component.DataComponentTypes.CUSTOM_MODEL_DATA);
                if (cmd != null) {
                    meta.put("custom_model_data", String.valueOf(cmd));
                }
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            meta.put("displayed_item", "<unknown>");
        }
    }

    private static String getItemModelId(DisplayEntity.ItemDisplayEntity entity) {
        try {
            net.minecraft.item.ItemStack stack = entity.getItemStack();
            if (stack == null || stack.isEmpty()) return null;
            net.minecraft.util.Identifier model = stack.get(net.minecraft.component.DataComponentTypes.ITEM_MODEL);
            return model != null ? model.toString() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static DisplayEntity.ItemDisplayEntity findTrackedDisplay(ClientWorld world, UUID uuid) {
        for (net.minecraft.entity.Entity e : world.getEntities()) {
            if (e instanceof DisplayEntity.ItemDisplayEntity ide && ide.getUuid().equals(uuid)) {
                return ide;
            }
        }
        return null;
    }

    private static DisplayEntity.ItemDisplayEntity findNearestItemDisplay(MinecraftClient client, double radius) {
        List<DisplayEntity.ItemDisplayEntity> list = findItemDisplays(client, radius);
        if (list.isEmpty()) return null;
        return list.get(0);
    }

    private static List<DisplayEntity.ItemDisplayEntity> findItemDisplays(MinecraftClient client, double radius) {
        if (client.player == null || client.world == null) return List.of();
        Box box = client.player.getBoundingBox().expand(radius);
        List<DisplayEntity.ItemDisplayEntity> list = new ArrayList<>(
                client.world.getEntitiesByClass(DisplayEntity.ItemDisplayEntity.class, box, e -> true));
        list.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(client.player)));
        return list;
    }

    private static long getRelativeMs() {
        return System.currentTimeMillis() - startMillis;
    }

    private static int countSamples() {
        int n = 0;
        for (TrackedEntity t : tracks.values()) n += t.recording.samples.size();
        return n;
    }

    private static TransformSample copySample(TransformSample s) {
        TransformSample c = new TransformSample();
        c.tick = s.tick;
        c.time_ms = s.time_ms;
        c.translation = s.translation.clone();
        c.left_rotation = s.left_rotation.clone();
        c.scale = s.scale.clone();
        c.right_rotation = s.right_rotation.clone();
        c.entity_pos = s.entity_pos.clone();
        c.entity_yaw = s.entity_yaw;
        c.entity_pitch = s.entity_pitch;
        c.camera_pos = s.camera_pos != null ? s.camera_pos.clone() : null;
        c.camera_rel = s.camera_rel != null ? s.camera_rel.clone() : null;
        c.camera_yaw = s.camera_yaw;
        c.camera_pitch = s.camera_pitch;
        return c;
    }

    private static void resetState() {
        tracks.clear();
        recordingName = "recording";
        startedAt = null;
        startMillis = 0;
        tickIndex = 0;
        totalSamplesWritten = 0;
    }

    private static CameraSnapshot cameraSnapshot(MinecraftClient client) {
        try {
            Camera cam = client.gameRenderer.getCamera();
            if (cam != null) {
                return new CameraSnapshot(cam.getCameraPos(), cam.getYaw(), cam.getPitch());
            }
        } catch (Throwable ignored) {
            // Fall back to player eye position below.
        }
        if (client.player != null) {
            return new CameraSnapshot(client.player.getEyePos(), client.player.getYaw(), client.player.getPitch());
        }
        return new CameraSnapshot(null, Float.NaN, Float.NaN);
    }

    public static CameraSnapshot getCameraSnapshot(MinecraftClient client) {
        return cameraSnapshot(client);
    }

    private static void sendFeedback(MinecraftClient client, String message) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal(message), false);
        } else {
            LOGGER.info(message);
        }
    }

    public record CameraSnapshot(Vec3d pos, float yaw, float pitch) {
        public boolean hasPos() {
            return pos != null;
        }
    }
}
