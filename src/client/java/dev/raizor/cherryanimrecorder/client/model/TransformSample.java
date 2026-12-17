package dev.raizor.cherryanimrecorder.client.model;

/**
 * One sampled frame of a Display entity transform.
 * Arrays use Minecraft coordinate/component order.
 */
public class TransformSample {
    public int tick;
    public long time_ms;
    public double[] translation;      // [x, y, z]
    public float[] left_rotation;     // [x, y, z, w] quaternion
    public double[] scale;            // [x, y, z]
    public float[] right_rotation;    // [x, y, z, w] quaternion

    // Extra fields (useful for GLB conversion / debugging).
    public double[] entity_pos;       // [x, y, z] world position
    public float entity_yaw;
    public float entity_pitch;

    // Player camera (useful for camera-relative animation work).
    public double[] camera_pos;       // [x, y, z] world position
    public double[] camera_rel;       // [x, y, z] camera position relative to entity_pos (camera - entity)
    public float camera_yaw;
    public float camera_pitch;
}
