package dev.raizor.displaytracker.client;

import dev.raizor.displaytracker.client.command.DisplayRecCommands;
import dev.raizor.displaytracker.client.recording.RecordingManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class DisplayTrackerClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        DisplayRecCommands.register();
        ClientTickEvents.END_CLIENT_TICK.register(RecordingManager::onEndClientTick);
        RecordingManager.LOGGER.info("[DisplayTracker] Initialized. Use /displayrec start [name] [radius]");
    }
}
