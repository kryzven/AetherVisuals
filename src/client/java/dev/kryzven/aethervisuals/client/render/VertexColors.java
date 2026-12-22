package dev.kryzven.aethervisuals.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

final class VertexColors {
    /** Emitted in both windings, so the triangle is visible no matter which side faces the camera. */
    static void triangle(VertexConsumer out, PoseStack.Pose pose, float ax, float ay, float az, int a,
                         float bx, float by, float bz, int b, float cx, float cy, float cz, int c) {
        out.addVertex(pose, ax, ay, az).setColor(a);
        out.addVertex(pose, bx, by, bz).setColor(b);
        out.addVertex(pose, cx, cy, cz).setColor(c);
        out.addVertex(pose, ax, ay, az).setColor(a);
        out.addVertex(pose, cx, cy, cz).setColor(c);
        out.addVertex(pose, bx, by, bz).setColor(b);
    }
}
