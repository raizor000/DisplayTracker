package dev.raizor.displaytracker.client;

import dev.raizor.displaytracker.client.command.DisplayRecCommands;
import dev.raizor.displaytracker.client.config.ModConfig;
import dev.raizor.displaytracker.client.recording.RecordingManager;
import dev.raizor.displaytracker.client.update.VersionChecker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class DisplayTrackerClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        RecordingManager.setDedupe(ModConfig.get().dedupeByDefault);
        VersionChecker.initialize();
        DisplayRecCommands.register();
        ClientTickEvents.END_CLIENT_TICK.register(RecordingManager::onEndClientTick);
        RecordingManager.LOGGER.info("[DisplayTracker] Initialized. Use /displayrec start [name] [radius]");
    }
}
