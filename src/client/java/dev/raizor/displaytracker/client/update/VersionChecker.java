package dev.raizor.displaytracker.client.update;

import dev.raizor.displaytracker.client.config.ModConfig;
import dev.raizor.displaytracker.client.i18n.Localization;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

@Environment(EnvType.CLIENT)
public final class VersionChecker {
    public static final String MOD_ID = "displaytracker";
    public static final String REPO = "raizor000/DisplayTracker";

    private static final URI LATEST_RELEASE_URI =
            URI.create("https://github.com/" + REPO + "/releases/latest");
    private static final Logger LOGGER = LoggerFactory.getLogger("displaytracker");
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    private static final AtomicBoolean CHECK_STARTED = new AtomicBoolean(false);

    private static volatile UpdateNotice pendingNotice;
    private static volatile boolean notified;
    private static volatile boolean initialized;

    private VersionChecker() {
    }

    public static void initialize() {
        if (initialized) return;
        initialized = true;
        ClientTickEvents.END_CLIENT_TICK.register(VersionChecker::onClientTick);
        checkAsyncIfEnabled();
    }

    public static void checkAsyncIfEnabled() {
        if (!ModConfig.get().checkForUpdates) return;
        if (!CHECK_STARTED.compareAndSet(false, true)) return;

        Thread thread = new Thread(() -> {
            UpdateNotice notice = checkForUpdate();
            if (notice != null) {
                pendingNotice = notice;
                LOGGER.info("[DisplayTracker] Update available: {} (current {}): {}",
                        notice.latestVersion(), notice.currentVersion(), notice.releaseUrl());
            }
        }, "DisplayTracker-UpdateChecker");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Checks the latest GitHub release and returns it only when it is newer than this mod.
     * Safe to call from any thread. Network failures are treated as "no update".
     */
    public static UpdateNotice checkForUpdate() {
        String current = currentVersion();
        try {
            HttpRequest request = HttpRequest.newBuilder(LATEST_RELEASE_URI)
                    .timeout(Duration.ofSeconds(6))
                    .header("User-Agent", "DisplayTracker/" + current)
                    .header("Accept", "text/html")
                    .GET()
                    .build();
            HttpResponse<Void> response = HTTP.send(request, HttpResponse.BodyHandlers.discarding());
            int status = response.statusCode();
            if (status < 300 || status >= 400) {
                LOGGER.debug("[DisplayTracker] Update check returned HTTP {}", status);
                return null;
            }
            Optional<String> location = response.headers().firstValue("Location");
            if (location.isEmpty()) return null;

            String releaseUrl = LATEST_RELEASE_URI.resolve(location.get()).toString();
            String tagMarker = "/releases/tag/";
            int tagStart = releaseUrl.indexOf(tagMarker);
            if (tagStart < 0) {
                LOGGER.debug("[DisplayTracker] No published GitHub release found for update check.");
                return null;
            }

            String tagPart = releaseUrl.substring(tagStart + tagMarker.length());
            int queryIndex = tagPart.indexOf('?');
            if (queryIndex >= 0) tagPart = tagPart.substring(0, queryIndex);
            String latest = stripPrefix(URLDecoder.decode(tagPart, StandardCharsets.UTF_8));
            String normalizedCurrent = stripPrefix(current);

            Version latestVersion = Version.parse(latest);
            Version currentVersion = Version.parse(normalizedCurrent);
            if (latestVersion.compareTo(currentVersion) <= 0) {
                LOGGER.debug("[DisplayTracker] Up to date (current {}, latest {}).",
                        normalizedCurrent, latest);
                return null;
            }
            return new UpdateNotice(normalizedCurrent, latest, releaseUrl);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (VersionParsingException e) {
            LOGGER.debug("[DisplayTracker] Could not parse version for update check: {}", e.getMessage());
            return null;
        } catch (Exception e) {
            LOGGER.debug("[DisplayTracker] Update check failed: {}", e.toString());
            return null;
        }
    }

    public static String currentVersion() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    private static String stripPrefix(String value) {
        if (value == null) return "";
        String trimmed = value.trim();
        if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
            return trimmed.substring(1);
        }
        return trimmed;
    }

    private static void onClientTick(Minecraft client) {
        UpdateNotice notice = pendingNotice;
        if (notice == null || notified) return;
        if (!ModConfig.get().checkForUpdates) {
            pendingNotice = null;
            return;
        }
        if (client.player == null) return;

        notified = true;
        pendingNotice = null;
        client.player.sendSystemMessage(Component.literal(Localization.tr("update_chat",
                notice.latestVersion(), notice.currentVersion(), notice.releaseUrl())));
    }

    public record UpdateNotice(String currentVersion, String latestVersion, String releaseUrl) {
    }
}
