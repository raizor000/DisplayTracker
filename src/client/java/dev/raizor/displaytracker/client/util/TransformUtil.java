package dev.raizor.displaytracker.client.util;

import dev.raizor.displaytracker.client.model.TransformSample;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.math.AffineTransformation;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class TransformUtil {
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)
            .withZone(ZoneOffset.UTC);

    private TransformUtil() {
    }

    public static TransformSample capture(DisplayEntity entity, int tick, long timeMs) {
        return capture(entity, tick, timeMs, null, Float.NaN, Float.NaN);
    }

    public static TransformSample capture(DisplayEntity entity, int tick, long timeMs, Vec3d cameraPos, float cameraYaw, float cameraPitch) {
        AffineTransformation t = DisplayEntity.getTransformation(entity.getDataTracker());

        TransformSample s = new TransformSample();
        s.tick = tick;
        s.time_ms = timeMs;

        Vector3fc translation = t.getTranslation();
        Quaternionfc leftRot = t.getLeftRotation();
        Vector3fc scale = t.getScale();
        Quaternionfc rightRot = t.getRightRotation();

        s.translation = new double[]{translation.x(), translation.y(), translation.z()};
        s.left_rotation = new float[]{leftRot.x(), leftRot.y(), leftRot.z(), leftRot.w()};
        s.scale = new double[]{scale.x(), scale.y(), scale.z()};
        s.right_rotation = new float[]{rightRot.x(), rightRot.y(), rightRot.z(), rightRot.w()};

        s.entity_pos = new double[]{entity.getX(), entity.getY(), entity.getZ()};
        s.entity_yaw = entity.getYaw();
        s.entity_pitch = entity.getPitch();

        if (cameraPos != null) {
            s.camera_pos = new double[]{cameraPos.x, cameraPos.y, cameraPos.z};
            s.camera_rel = new double[]{
                    cameraPos.x - entity.getX(),
                    cameraPos.y - entity.getY(),
                    cameraPos.z - entity.getZ()
            };
            s.camera_yaw = cameraYaw;
            s.camera_pitch = cameraPitch;
        }
        return s;
    }

    public static boolean sameTransform(TransformSample a, TransformSample b) {
        if (a == null || b == null) return false;
        return sameVec(a.translation, b.translation)
                && sameQuat(a.left_rotation, b.left_rotation)
                && sameVec(a.scale, b.scale)
                && sameQuat(a.right_rotation, b.right_rotation)
                && sameVec(a.entity_pos, b.entity_pos)
                && a.entity_yaw == b.entity_yaw
                && a.entity_pitch == b.entity_pitch;
    }

    public static boolean sameCamera(TransformSample a, TransformSample b) {
        if (a == null || b == null) return false;
        return sameVec(a.camera_pos, b.camera_pos)
                && sameVec(a.camera_rel, b.camera_rel)
                && sameNullableFloat(a.camera_yaw, b.camera_yaw)
                && sameNullableFloat(a.camera_pitch, b.camera_pitch);
    }

    private static boolean sameNullableFloat(Float a, Float b) {
        if (a == null || b == null) return a == b;
        return Float.floatToIntBits(a) == Float.floatToIntBits(b);
    }

    /**
     * Best-effort metadata from native Display entity NBT/data.
     * Optional fields; failures are ignored.
     */
    public static Map<String, Object> readDisplayMetadata(DisplayEntity entity) {
        Map<String, Object> meta = new LinkedHashMap<>();
        try {
            meta.put("billboard", entity.getBillboardMode().name());
        } catch (Throwable ignored) {
            // optional
        }
        try {
            NbtWriteView view = NbtWriteView.create(ErrorReporter.EMPTY);
            entity.saveData(view);
            NbtCompound nbt = view.getNbt();
            putString(meta, nbt, "billboard");
            putInt(meta, nbt, "interpolation_duration");
            putInt(meta, nbt, "teleport_duration");
            putInt(meta, nbt, "start_interpolation");
            putFloat(meta, nbt, "view_range");
            putFloat(meta, nbt, "shadow_radius");
            putFloat(meta, nbt, "shadow_strength");
            putFloat(meta, nbt, "width");
            putFloat(meta, nbt, "height");
        } catch (Throwable ignored) {
            // Metadata is optional; recording must continue.
        }
        return meta;
    }

    private static void putString(Map<String, Object> meta, NbtCompound nbt, String key) {
        if (nbt.contains(key)) {
            meta.put(key, nbt.getString(key, ""));
        }
    }

    private static void putInt(Map<String, Object> meta, NbtCompound nbt, String key) {
        if (nbt.contains(key)) {
            meta.put(key, nbt.getInt(key, 0));
        }
    }

    private static void putFloat(Map<String, Object> meta, NbtCompound nbt, String key) {
        if (nbt.contains(key)) {
            meta.put(key, nbt.getFloat(key, 0.0f));
        }
    }

    private static boolean sameVec(double[] a, double[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) {
            if (Double.doubleToLongBits(a[i]) != Double.doubleToLongBits(b[i])) return false;
        }
        return true;
    }

    private static boolean sameQuat(float[] a, float[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) {
            if (Float.floatToIntBits(a[i]) != Float.floatToIntBits(b[i])) return false;
        }
        return true;
    }

    public static String sanitizeName(String name) {
        if (name == null || name.isBlank()) return "recording";
        String sanitized = name.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
        sanitized = sanitized.replaceAll("_+", "_");
        if (sanitized.isBlank() || "_".equals(sanitized)) return "recording";
        if (sanitized.length() > 64) sanitized = sanitized.substring(0, 64);
        return sanitized;
    }

    public static String fileTimestamp(Instant instant) {
        return FILE_TS.format(instant);
    }

    public static String isoTimestamp(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant);
    }
}
