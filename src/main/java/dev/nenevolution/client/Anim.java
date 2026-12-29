package dev.nenevolution.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Keyframed attacks. Each move blends in from whatever the body is doing and blends back out,
 * so the arms come down again after the blow.
 *
 * A frame is: time, right arm x y z, left arm x y z, body twist, right leg x z, left leg x z,
 * lean forward, spin, lunge forward (blocks).
 */
final class Anim {
    static final int LENGTH = 14;

    static final float[][] JAB = {
            {0, -0.9f, -0.3f, 0.1f, -1.2f, 0.4f, -0.1f, 0.25f, 0.2f, 0.1f, -0.3f, -0.1f, 0.05f, 0, 0},
            {3, -0.8f, -0.4f, 0.2f, -1.6f, -0.1f, 0, -0.45f, 0.45f, 0.1f, -0.55f, -0.1f, 0.18f, 0, 0.28f},
            {7, -0.9f, -0.3f, 0.15f, -1.45f, 0, 0, -0.3f, 0.35f, 0.1f, -0.45f, -0.1f, 0.12f, 0, 0.2f},
            {14, -0.7f, -0.3f, 0.1f, -0.7f, 0.3f, -0.1f, 0, 0.1f, 0.05f, -0.1f, -0.05f, 0, 0, 0}};
    static final float[][] CROSS = {
            {0, -0.5f, -0.1f, 0.5f, -1.2f, 0.4f, -0.1f, -0.55f, -0.2f, 0.1f, -0.2f, -0.1f, -0.05f, 0, 0},
            {3, -1.62f, 0.12f, 0, -0.9f, 0.6f, -0.2f, 0.7f, -0.5f, 0.12f, 0.45f, -0.12f, 0.24f, 0, 0.38f},
            {7, -1.5f, 0.05f, 0, -0.9f, 0.55f, -0.2f, 0.5f, -0.4f, 0.12f, 0.35f, -0.12f, 0.16f, 0, 0.3f},
            {14, -0.6f, -0.2f, 0.1f, -0.6f, 0.3f, -0.1f, 0, -0.05f, 0.05f, 0.05f, -0.05f, 0, 0, 0}};
    static final float[][] UPPERCUT = {
            {0, 0.6f, -0.2f, 0.25f, -1.1f, 0.5f, -0.2f, -0.5f, -0.5f, 0.2f, 0.35f, -0.2f, 0.3f, 0, 0},
            {4, -2.7f, 0.15f, 0.05f, -0.3f, 0.3f, -0.4f, 0.55f, 0.2f, 0.1f, -0.25f, -0.1f, -0.2f, 0, 0.3f},
            {8, -2.55f, 0.1f, 0.1f, -0.3f, 0.2f, -0.35f, 0.4f, 0.15f, 0.1f, -0.2f, -0.1f, -0.12f, 0, 0.25f},
            {14, -0.8f, 0, 0.15f, -0.2f, 0, -0.1f, 0, 0, 0.05f, 0, -0.05f, 0, 0, 0}};
    static final float[][] KICK = {
            {0, -0.8f, -0.3f, 0.4f, -1.0f, 0.4f, -0.4f, -0.5f, 0.5f, 0.15f, 0, -0.1f, 0, 0, 0},
            {4, 0.55f, 0, 0.9f, -1.0f, 0.3f, -0.8f, 0.6f, -1.75f, 0.45f, 0.15f, -0.1f, -0.3f, 0, 0.3f},
            {8, 0.4f, 0, 0.8f, -0.9f, 0.3f, -0.7f, 0.45f, -1.55f, 0.35f, 0.12f, -0.1f, -0.22f, 0, 0.25f},
            {14, 0, 0, 0.2f, -0.2f, 0, -0.2f, 0, -0.1f, 0.05f, 0, -0.05f, 0, 0, 0}};
    static final float[][] SPIN_KICK = {
            {0, -0.6f, 0, 0.6f, -0.6f, 0, -0.6f, 0, 0.3f, 0.1f, -0.2f, -0.1f, 0.1f, 0, 0},
            {4, -0.2f, 0, 1.3f, -0.2f, 0, -1.3f, 0.3f, -0.9f, 0.7f, 0, -0.1f, -0.1f, 3.1f, 0.2f},
            {7, -0.2f, 0, 1.4f, -0.2f, 0, -1.4f, 0.2f, -1.6f, 0.9f, 0.1f, -0.15f, -0.25f, 5.3f, 0.35f},
            {10, -0.3f, 0, 0.9f, -0.3f, 0, -0.9f, 0, -0.7f, 0.4f, 0, -0.1f, -0.05f, 6.283f, 0.3f},
            {14, 0, 0, 0.1f, 0, 0, -0.1f, 0, 0, 0.02f, 0, -0.02f, 0, 6.283f, 0}};
    static final float[][] SLASH = {
            {0, -2.5f, -0.7f, 0.4f, -0.4f, 0.2f, -0.3f, -0.6f, -0.2f, 0.1f, 0.2f, -0.1f, -0.1f, 0, 0},
            {4, -0.55f, 0.85f, -0.2f, 0.3f, 0, -0.6f, 0.75f, -0.45f, 0.12f, 0.4f, -0.12f, 0.28f, 0, 0.35f},
            {8, -0.45f, 0.8f, -0.2f, 0.25f, 0, -0.5f, 0.6f, -0.35f, 0.12f, 0.3f, -0.12f, 0.2f, 0, 0.3f},
            {14, -0.5f, 0.1f, 0.1f, 0, 0, -0.1f, 0, 0, 0.05f, 0, -0.05f, 0, 0, 0}};
    static final float[][] BACKHAND = {
            {0, -1.0f, 1.0f, -0.2f, -0.5f, 0, -0.4f, 0.7f, 0.2f, 0.1f, -0.2f, -0.1f, 0.05f, 0, 0},
            {4, -1.5f, -1.1f, 0.3f, 0.2f, 0, -0.7f, -0.7f, 0.35f, 0.12f, -0.45f, -0.12f, 0.2f, 0, 0.3f},
            {8, -1.4f, -1.0f, 0.3f, 0.15f, 0, -0.6f, -0.55f, 0.3f, 0.12f, -0.35f, -0.12f, 0.14f, 0, 0.25f},
            {14, -0.5f, -0.2f, 0.1f, 0, 0, -0.1f, 0, 0, 0.05f, 0, -0.05f, 0, 0, 0}};
    static final float[][] OVERHEAD = {
            {0, -3.0f, -0.2f, 0.1f, -2.8f, 0.3f, -0.1f, 0, 0.2f, 0.15f, -0.3f, -0.15f, -0.3f, 0, 0},
            {4, -0.5f, -0.25f, 0, -0.5f, 0.35f, 0, 0, -0.6f, 0.15f, 0.5f, -0.15f, 0.45f, 0, 0.45f},
            {9, -0.4f, -0.2f, 0, -0.4f, 0.3f, 0, 0, -0.5f, 0.15f, 0.4f, -0.15f, 0.35f, 0, 0.4f},
            {14, -0.4f, 0, 0.1f, -0.2f, 0, -0.1f, 0, 0, 0.05f, 0, -0.05f, 0, 0, 0}};

    static final float[][][] FISTS = {JAB, CROSS, UPPERCUT, SPIN_KICK};
    static final float[][][] WEAPON = {SLASH, BACKHAND, OVERHEAD};

    private Anim() {}

    /** The interpolated frame at this time, or null when the move is over. */
    static float[] sample(float[][] move, float time) {
        if (time < 0 || time >= LENGTH) return null;
        int i = 0;
        while (i < move.length - 2 && time > move[i + 1][0]) i++;
        float[] a = move[i], b = move[i + 1];
        float k = Math.max(0, Math.min(1, (time - a[0]) / (b[0] - a[0])));
        k = k * k * (3 - 2 * k);
        float[] out = new float[a.length];
        for (int n = 1; n < a.length; n++) out[n] = a[n] + (b[n] - a[n]) * k;
        out[0] = weight(time);
        return out;
    }

    /** How strongly the move overrides the normal pose. */
    private static float weight(float time) {
        float in = Math.min(1, time / 1.5f), out = Math.min(1, (LENGTH - time) / 5);
        return Math.max(0, Math.min(in, out));
    }

    static void apply(HumanoidModel<?> m, float[] f) {
        float w = f[0];
        blend(m.rightArm, f[1], f[2], f[3], w);
        blend(m.leftArm, f[4], f[5], f[6], w);
        m.body.yRot += (f[7] - m.body.yRot) * w;
        // The shoulders follow the twisting body.
        float sin = (float) Math.sin(m.body.yRot), cos = (float) Math.cos(m.body.yRot);
        m.rightArm.x = -5 * cos;
        m.rightArm.z = 5 * sin;
        m.leftArm.x = 5 * cos;
        m.leftArm.z = -5 * sin;
        blend(m.rightLeg, f[8], 0, f[9], w);
        blend(m.leftLeg, f[10], 0, f[11], w);
    }

    private static void blend(ModelPart part, float x, float y, float z, float w) {
        part.xRot += (x - part.xRot) * w;
        part.yRot += (y - part.yRot) * w;
        part.zRot += (z - part.zRot) * w;
    }
}
