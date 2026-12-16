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
}
