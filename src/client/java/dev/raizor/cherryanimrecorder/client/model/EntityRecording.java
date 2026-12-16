package dev.raizor.cherryanimrecorder.client.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EntityRecording {
    public String uuid;
    public String type;
    public String custom_name;
    public Map<String, Object> metadata = new LinkedHashMap<>();
    public TransformSample initial;
    public List<TransformSample> samples = new ArrayList<>();
}
