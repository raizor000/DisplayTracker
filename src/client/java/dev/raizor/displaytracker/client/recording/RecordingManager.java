package dev.raizor.displaytracker.client.recording;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.raizor.displaytracker.client.config.ModConfig;
import dev.raizor.displaytracker.client.i18n.Localization;
import dev.raizor.displaytracker.client.model.EntityRecording;
import dev.raizor.displaytracker.client.model.RecordingFile;
import dev.raizor.displaytracker.client.model.TransformSample;
import dev.raizor.displaytracker.client.util.TransformUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
import net.minecraft.world.level.entity.EntityTypeTest;

public final class RecordingManager {
    public static final Logger LOGGER = LoggerFactory.getLogger("displaytracker");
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

    public static void start(Minecraft client, String name, double radius) {
        if (recording) {
            sendFeedback(client, Localization.tr("already_recording"));
            return;
        }
        if (client.player == null || client.level == null) {
            sendFeedback(client, Localization.tr("no_world_player"));
            return;
        }

        Display.ItemDisplay target = findNearestItemDisplay(client, radius);
        if (target == null) {
            sendFeedback(client, Localization.tr("no_item_display_radius", radius));
            return;
        }

        resetState();
        recording = true;
        recordingName = TransformUtil.sanitizeName(name);
        startedAt = Instant.now();
        startMillis = System.currentTimeMillis();
        tickIndex = 0;
        totalSamplesWritten = 0;

        addTrack(target, client.level);

        // Capture initial sample (tick 0)
        sampleAll(client, true);

        sendFeedback(client, Localization.tr("recording_started", recordingName, tracks.size(), dedupe));
    }

    public static void stop(Minecraft client) {
        if (!recording) {
            sendFeedback(client, Localization.tr("no_active_recording"));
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
            sendFeedback(client, Localization.tr("failed_save_recording", e.getMessage()));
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

        sendFeedback(client, Localization.tr("saved_recording", outPath.toAbsolutePath()));
        sendFeedback(client, Localization.tr("saved_summary", durationMs, entityCount, sampleCount, tickIndex));
        LOGGER.info("[DisplayRec] Saved recording '{}' to {} ({} ms, {} entities, {} samples, {} ticks)",
                recordingName, outPath.toAbsolutePath(), durationMs, entityCount, sampleCount, tickIndex);

        resetState();
        recording = false;
    }

    public static void status(Minecraft client) {
        if (!recording) {
            sendFeedback(client, Localization.tr("status_not_recording", dedupe));
            return;
        }
        long durationMs = getDurationMs();
        int samples = countSamples();
        sendFeedback(client, Localization.tr("status_recording", recordingName, durationMs,
                tickIndex, tracks.size(), samples, dedupe));
        for (TrackedEntity t : tracks.values()) {
            String name = t.recording.custom_name == null ? Localization.tr("unnamed") : t.recording.custom_name;
            Object item = t.recording.metadata.get("displayed_item");
            String itemStr = item == null ? Localization.tr("unknown") : item.toString();
            sendFeedback(client, Localization.tr(t.missing ? "status_item_missing" : "status_item_ok",
                    t.uuid, name, itemStr, t.recording.samples.size()));
        }
    }

    public static void trackNearest(Minecraft client, double radius) {
        if (client.player == null || client.level == null) {
            sendFeedback(client, Localization.tr("no_world_player"));
            return;
        }
        Display.ItemDisplay target = findNearestItemDisplay(client, radius);
        if (target == null) {
            sendFeedback(client, Localization.tr("no_item_display_radius", radius));
            return;
        }
        addTrackAndReport(client, target);
    }

    public static void trackUuid(Minecraft client, String uuidStr) {
        if (client.level == null) {
            sendFeedback(client, Localization.tr("no_client_world"));
            return;
        }
        UUID uuid;
        try {
            uuid = UUID.fromString(uuidStr);
        } catch (IllegalArgumentException e) {
            sendFeedback(client, Localization.tr("invalid_uuid", uuidStr));
            return;
        }
        // Search loaded entities by UUID.
        Display.ItemDisplay found = findTrackedDisplay(client.level, uuid);
        if (found == null) {
            sendFeedback(client, Localization.tr("uuid_not_found", uuid));
            return;
        }
        addTrackAndReport(client, found);
    }

    public static void listNearby(Minecraft client, double radius) {
        if (client.player == null || client.level == null) {
            sendFeedback(client, Localization.tr("no_world_player"));
            return;
        }
        List<Display.ItemDisplay> list = findItemDisplays(client, radius);
        if (list.isEmpty()) {
            sendFeedback(client, Localization.tr("no_item_displays_radius", radius));
            return;
        }
        sendFeedback(client, Localization.tr("found_items", list.size(), radius));
        for (Display.ItemDisplay e : list) {
            String name = e.getCustomName() != null ? e.getCustomName().getString() : Localization.tr("unnamed");
            String itemId = getDisplayedItemId(e);
            String modelId = getItemModelId(e);
            double dist = Math.sqrt(e.distanceToSqr(client.player));
            boolean tracked = tracks.containsKey(e.getUUID());
            String line = Localization.tr("list_item", e.getUUID(), dist, name, itemId);
            if (modelId != null) line += " " + Localization.tr("list_model", modelId);
            if (tracked) line += " " + Localization.tr("list_tracked");
            sendFeedback(client, line);
        }
    }

    public static void trackAll(Minecraft client, double radius) {
        if (client.player == null || client.level == null) {
            sendFeedback(client, Localization.tr("no_world_player"));
            return;
        }
        List<Display.ItemDisplay> list = findItemDisplays(client, radius);
        if (list.isEmpty()) {
            sendFeedback(client, Localization.tr("no_item_displays_radius", radius));
            return;
        }
        CameraSnapshot cam = cameraSampleSnapshot(client);
        int added = 0;
        for (Display.ItemDisplay e : list) {
            if (!tracks.containsKey(e.getUUID())) {
                addTrack(e, client.level);
                // Capture initial for newly tracked entity if already recording.
                if (recording) {
                    TrackedEntity t = tracks.get(e.getUUID());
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
        sendFeedback(client, Localization.tr("tracking_total", tracks.size(), added));
    }

    public static void onEndClientTick(Minecraft client) {
        if (!recording) return;
        if (client.level == null || client.player == null) return;
        tickIndex++;
        sampleAll(client, false);
    }

    public static void camNearest(Minecraft client, double radius) {
        if (client.player == null || client.level == null) {
            sendFeedback(client, Localization.tr("no_world_player"));
            return;
        }
        Display.ItemDisplay target = findNearestItemDisplay(client, radius);
        if (target == null) {
            sendFeedback(client, Localization.tr("no_item_display_radius", radius));
            return;
        }
        reportCameraRelative(client, List.of(target));
    }

    public static void camAll(Minecraft client, double radius) {
        if (client.player == null || client.level == null) {
            sendFeedback(client, Localization.tr("no_world_player"));
            return;
        }
        List<Display.ItemDisplay> list = findItemDisplays(client, radius);
        if (list.isEmpty()) {
            sendFeedback(client, Localization.tr("no_item_displays_radius", radius));
            return;
        }
        reportCameraRelative(client, list);
    }

    public static void camUuid(Minecraft client, String uuidStr) {
        if (client.level == null) {
            sendFeedback(client, Localization.tr("no_client_world"));
            return;
        }
        UUID uuid;
        try {
            uuid = UUID.fromString(uuidStr);
        } catch (IllegalArgumentException e) {
            sendFeedback(client, Localization.tr("invalid_uuid", uuidStr));
            return;
        }
        Display.ItemDisplay found = findTrackedDisplay(client.level, uuid);
        if (found == null) {
            sendFeedback(client, Localization.tr("uuid_not_found", uuid));
            return;
        }
        reportCameraRelative(client, List.of(found));
    }

    public static void camTracked(Minecraft client) {
        if (client.player == null || client.level == null) {
            sendFeedback(client, Localization.tr("no_world_player"));
            return;
        }
        if (tracks.isEmpty()) {
            sendFeedback(client, Localization.tr("no_tracked_entities"));
            return;
        }
        List<Display.ItemDisplay> list = new ArrayList<>();
        for (UUID uuid : tracks.keySet()) {
            Display.ItemDisplay found = findTrackedDisplay(client.level, uuid);
            if (found != null) list.add(found);
        }
        if (list.isEmpty()) {
            sendFeedback(client, Localization.tr("tracked_not_loaded"));
            return;
        }
        reportCameraRelative(client, list);
    }

    private static void reportCameraRelative(Minecraft client, List<Display.ItemDisplay> targets) {
        CameraSnapshot cam = cameraSnapshot(client);
        if (!cam.hasPos()) {
            sendFeedback(client, Localization.tr("camera_unavailable"));
            return;
        }
        List<String> lines = new ArrayList<>();
        String header = String.format("Camera: [%.3f, %.3f, %.3f] yaw=%.2f pitch=%.2f",
                cam.pos.x, cam.pos.y, cam.pos.z, cam.yaw, cam.pitch);
        lines.add(header);
        sendFeedback(client, Localization.tr("camera", cam.pos.x, cam.pos.y, cam.pos.z, cam.yaw, cam.pitch));
        for (Display.ItemDisplay e : targets) {
            double rx = cam.pos.x - e.getX();
            double ry = cam.pos.y - e.getY();
            double rz = cam.pos.z - e.getZ();
            double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
            String name = e.getCustomName() != null ? e.getCustomName().getString() : Localization.tr("unnamed");
            String modelId = getItemModelId(e);
            String modelPart = modelId != null ? Localization.tr("camera_model", modelId) : "";
            lines.add(String.format("- %s (%s%s)", e.getUUID(), name, modelPart));
            lines.add(String.format("  entity_pos=[%.3f, %.3f, %.3f] cam_rel=[%.3f, %.3f, %.3f] dist=%.3f",
                    e.getX(), e.getY(), e.getZ(), rx, ry, rz, dist));
            sendFeedback(client, Localization.tr("camera_target", e.getUUID(), name, modelPart));
            sendFeedback(client, Localization.tr("camera_target_pos",
                    e.getX(), e.getY(), e.getZ(), rx, ry, rz, dist));
        }
        try {
            Path out = saveCameraLog(lines);
            sendFeedback(client, Localization.tr("camera_report_saved", out.toAbsolutePath()));
        } catch (Exception ex) {
            LOGGER.warn("[DisplayRec] Failed to save camera report", ex);
            sendFeedback(client, Localization.tr("camera_report_failed", ex.getMessage()));
        }
    }

    private static Path saveCameraLog(List<String> lines) throws IOException {
        String base = "camera-relative-" + TransformUtil.fileTimestamp(Instant.now());
        Path dir = ModConfig.get().resolveOutputDirectory();
        Files.createDirectories(dir);
        Path out = dir.resolve(base + ".txt");
        int i = 1;
        while (Files.exists(out)) {
            out = dir.resolve(base + "-" + i + ".txt");
            i++;
        }
        Files.write(out, lines, StandardCharsets.UTF_8);
        return out;
    }

    private static void addTrackAndReport(Minecraft client, Display.ItemDisplay target) {
        if (tracks.containsKey(target.getUUID())) {
            sendFeedback(client, Localization.tr("already_tracked", target.getUUID()));
            return;
        }
        addTrack(target, client.level);
        if (recording) {
            TrackedEntity t = tracks.get(target.getUUID());
            CameraSnapshot cam = cameraSampleSnapshot(client);
            TransformSample s = TransformUtil.capture(target, tickIndex, getRelativeMs(), cam.pos, cam.yaw, cam.pitch);
            t.recording.initial = copySample(s);
            t.recording.samples.add(s);
            t.lastSample = s;
            t.lastSeenTick = tickIndex;
            totalSamplesWritten++;
        }
        String name = target.getCustomName() != null ? target.getCustomName().getString() : Localization.tr("unnamed");
        sendFeedback(client, Localization.tr("now_tracking", target.getUUID(), name, tracks.size()));
    }

    private static void addTrack(Display.ItemDisplay entity, ClientLevel world) {
        EntityRecording rec = new EntityRecording();
        rec.uuid = entity.getUUID().toString();
        rec.type = "minecraft:item_display";
        rec.custom_name = entity.getCustomName() != null ? entity.getCustomName().getString() : null;
        rec.metadata.put("entity_id", entity.getId());
        rec.metadata.put("dimension", world.dimension().identifier().toString());
        putItemIdentity(rec.metadata, entity);
        try {
            rec.metadata.put("item_display_context", entity.getItemTransform().name());
        } catch (Throwable ignored) {
            // optional
        }
        rec.metadata.putAll(TransformUtil.readDisplayMetadata(entity));
        rec.metadata.put("tracked_at_tick", tickIndex);

        TrackedEntity tracked = new TrackedEntity(entity.getUUID(), rec);
        tracks.put(entity.getUUID(), tracked);
    }

    private static void sampleAll(Minecraft client, boolean isInitial) {
        ClientLevel world = client.level;
        if (world == null) return;
        long nowMs = getRelativeMs();
        CameraSnapshot cam = cameraSampleSnapshot(client);

        for (TrackedEntity tracked : tracks.values()) {
            Display.ItemDisplay display = findTrackedDisplay(world, tracked.uuid);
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
        Path dir = ModConfig.get().resolveOutputDirectory();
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

    private static String getDisplayedItemId(Display.ItemDisplay entity) {
        try {
            net.minecraft.world.item.ItemStack stack = entity.getItemStack();
            if (stack == null || stack.isEmpty()) return Localization.tr("empty");
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        } catch (Throwable t) {
            return Localization.tr("unknown");
        }
    }

    private static void putItemIdentity(Map<String, Object> meta, Display.ItemDisplay entity) {
        try {
            net.minecraft.world.item.ItemStack stack = entity.getItemStack();
            if (stack == null || stack.isEmpty()) {
                meta.put("displayed_item", "<empty>");
                return;
            }
            meta.put("displayed_item", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());

            // 1.21+ resource pack model key (assets/<ns>/items/<id>.json) - best match for RP geometry
            try {
                net.minecraft.resources.Identifier model = stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
                if (model != null) {
                    meta.put("item_model", model.toString());
                }
            } catch (Throwable ignored) {
            }

            // Legacy/custom model data (if present)
            try {
                net.minecraft.world.item.component.CustomModelData cmd =
                        stack.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
                if (cmd != null) {
                    meta.put("custom_model_data", String.valueOf(cmd));
                }
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            meta.put("displayed_item", "<unknown>");
        }
    }

    private static String getItemModelId(Display.ItemDisplay entity) {
        try {
            net.minecraft.world.item.ItemStack stack = entity.getItemStack();
            if (stack == null || stack.isEmpty()) return null;
            net.minecraft.resources.Identifier model = stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
            return model != null ? model.toString() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Display.ItemDisplay findTrackedDisplay(ClientLevel world, UUID uuid) {
        net.minecraft.world.entity.Entity e = world.getEntity(uuid);
        return e instanceof Display.ItemDisplay ide ? ide : null;
    }

    private static Display.ItemDisplay findNearestItemDisplay(Minecraft client, double radius) {
        List<Display.ItemDisplay> list = findItemDisplays(client, radius);
        if (list.isEmpty()) return null;
        return list.get(0);
    }

    private static List<Display.ItemDisplay> findItemDisplays(Minecraft client, double radius) {
        if (client.player == null || client.level == null) return List.of();
        AABB box = client.player.getBoundingBox().inflate(radius);
        List<Display.ItemDisplay> list = new ArrayList<>(
                client.level.getEntities(EntityTypeTest.forClass(Display.ItemDisplay.class), box, e -> true));
        list.sort(Comparator.comparingDouble(e -> e.distanceToSqr(client.player)));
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

    private static CameraSnapshot cameraSnapshot(Minecraft client) {
        try {
            Camera cam = client.gameRenderer.mainCamera;
            if (cam != null) {
                return new CameraSnapshot(cam.position(), cam.yRot(), cam.xRot());
            }
        } catch (Throwable ignored) {
            // Fall back to player eye position below.
        }
        if (client.player != null) {
            return new CameraSnapshot(client.player.getEyePosition(), client.player.getYRot(), client.player.getXRot());
        }
        return new CameraSnapshot(null, Float.NaN, Float.NaN);
    }

    public static CameraSnapshot getCameraSnapshot(Minecraft client) {
        return cameraSnapshot(client);
    }

    private static CameraSnapshot cameraSampleSnapshot(Minecraft client) {
        if (!ModConfig.get().includeCamera) {
            return new CameraSnapshot(null, Float.NaN, Float.NaN);
        }
        return cameraSnapshot(client);
    }

    private static void sendFeedback(Minecraft client, String message) {
        if (client.player != null) {
            client.player.sendSystemMessage(Component.literal(message));
        } else {
            LOGGER.info(message);
        }
    }

    public record CameraSnapshot(Vec3 pos, float yaw, float pitch) {
        public boolean hasPos() {
            return pos != null;
        }
    }
}
