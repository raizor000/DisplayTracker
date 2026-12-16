package dev.raizor.cherryanimrecorder.client;

import dev.raizor.cherryanimrecorder.client.command.DisplayRecCommands;
import dev.raizor.cherryanimrecorder.client.recording.RecordingManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class CherryanimrecorderClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        DisplayRecCommands.register();
        ClientTickEvents.END_CLIENT_TICK.register(RecordingManager::onEndClientTick);
        RecordingManager.LOGGER.info("[DisplayRec] CherryAnimRecorder client initialized. Use /displayrec start [name] [radius]");
    }
}
