package dev.raizor.displaytracker.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class ModConfig {
    public static final String DEFAULT_OUTPUT_DIRECTORY = "display-recordings";
    public static final double DEFAULT_RADIUS = 6.0;
    public static final String DEFAULT_LANGUAGE = "en";

    private static final Logger LOGGER = LoggerFactory.getLogger("displaytracker");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static ModConfig instance = new ModConfig();

    public String outputDirectory = DEFAULT_OUTPUT_DIRECTORY;
    public String language = DEFAULT_LANGUAGE;
    public double defaultRadius = DEFAULT_RADIUS;
    public boolean dedupeByDefault = true;
    public boolean includeCamera = true;
    public boolean checkForUpdates = true;

    private ModConfig() {
    }

    public static ModConfig get() {
        return instance;
    }

    public static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("displaytracker.json");
    }

    public static void load() {
        Path path = configPath();
        if (!Files.exists(path)) {
            instance = new ModConfig();
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
            instance = loaded != null ? loaded : new ModConfig();
        } catch (Exception e) {
            LOGGER.warn("[DisplayTracker] Failed to read config {}; using defaults", path, e);
            instance = new ModConfig();
        }
        instance.validate();
    }

    public static boolean save() {
        instance.validate();
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
            return true;
        } catch (IOException e) {
            LOGGER.error("[DisplayTracker] Failed to save config {}", path, e);
            return false;
        }
    }

    public void validate() {
        if (outputDirectory == null || outputDirectory.isBlank()) {
            outputDirectory = DEFAULT_OUTPUT_DIRECTORY;
        } else {
            outputDirectory = outputDirectory.trim();
        }
        language = ModLanguage.fromCode(language).code;
        if (!Double.isFinite(defaultRadius)) {
            defaultRadius = DEFAULT_RADIUS;
        }
        defaultRadius = Math.max(0.5, Math.min(256.0, defaultRadius));
    }

    public ModLanguage getLanguage() {
        return ModLanguage.fromCode(language);
    }

    public double getDefaultRadius() {
        validate();
        return defaultRadius;
    }

    public Path resolveOutputDirectory() {
        validate();
        String raw = outputDirectory;
        if (raw.equals("~") || raw.startsWith("~/")) {
            raw = System.getProperty("user.home", ".") + raw.substring(1);
        }
        try {
            Path path = Paths.get(raw);
            if (!path.isAbsolute()) {
                path = FabricLoader.getInstance().getGameDir().resolve(path);
            }
            return path.normalize();
        } catch (InvalidPathException e) {
            LOGGER.warn("[DisplayTracker] Invalid output directory '{}'; falling back to default", raw);
            return FabricLoader.getInstance().getGameDir().resolve(DEFAULT_OUTPUT_DIRECTORY).normalize();
        }
    }
}
