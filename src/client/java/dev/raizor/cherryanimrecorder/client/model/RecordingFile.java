package dev.raizor.cherryanimrecorder.client.model;

import java.util.ArrayList;
import java.util.List;

public class RecordingFile {
    public String format = "cm2-display-rec-v1";
    public String mc_version;
    public String loader;
    public String recording_name;
    public String created_at_iso;
    public int tps_assumed = 20;
    public boolean deduplicate_transforms;
    public List<EntityRecording> entities = new ArrayList<>();
}
