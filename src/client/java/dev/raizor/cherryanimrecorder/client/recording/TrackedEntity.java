package dev.raizor.cherryanimrecorder.client.recording;

import dev.raizor.cherryanimrecorder.client.model.EntityRecording;
import dev.raizor.cherryanimrecorder.client.model.TransformSample;

import java.util.UUID;

public class TrackedEntity {
    public final UUID uuid;
    public final EntityRecording recording;
    public TransformSample lastSample;
    public boolean missing;
    public boolean missingLogged;
    public int lastSeenTick = -1;

    public TrackedEntity(UUID uuid, EntityRecording recording) {
        this.uuid = uuid;
        this.recording = recording;
    }
}
