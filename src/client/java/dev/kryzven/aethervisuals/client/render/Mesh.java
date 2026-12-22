package dev.kryzven.aethervisuals.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.kryzven.aethervisuals.client.AetherClient;
import java.util.function.Consumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Textured quads in player model space. Units are blocks, y points down, +z is behind the player. */
public final class Mesh {
    private final PoseStack.Pose pose;
    private final VertexConsumer out;
    private final int light;

    private Mesh(PoseStack.Pose pose, VertexConsumer out, int light) {
        this.pose = pose;
        this.out = out;
        this.light = light;
    }

    public static void submit(SubmitNodeCollector collector, PoseStack stack, String texture, boolean glow, int light, Consumer<Mesh> draw) {
        Identifier id = AetherClient.id("textures/" + texture + ".png");
        RenderType type = glow ? RenderTypes.entityTranslucentEmissive(id) : RenderTypes.entityTranslucent(id);
        int l = glow ? LightTexture.FULL_BRIGHT : light;
        collector.submitCustomGeometry(stack, type, (pose, buffer) -> draw.accept(new Mesh(pose, buffer, l)));
    }

    public void vertex(float x, float y, float z, float u, float v, int argb) {
        out.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light).setNormal(pose, 0, -1, 0);
    }

    /** Corners in order: top left, top right, bottom right, bottom left; the whole texture. */
    public void quad(float[] a, float[] b, float[] c, float[] d, int argb) {
        vertex(a[0], a[1], a[2], 0, 0, argb);
        vertex(b[0], b[1], b[2], 1, 0, argb);
        vertex(c[0], c[1], c[2], 1, 1, argb);
        vertex(d[0], d[1], d[2], 0, 1, argb);
    }

    public static float[] p(float x, float y, float z) {
        return new float[] {x, y, z};
    }

    /** Two crossed upright quads, so a sprite is visible from every side. */
    public void sprite(float x, float y, float z, float size, int argb) {
        float h = size / 2;
        quad(p(x - h, y - h, z), p(x + h, y - h, z), p(x + h, y + h, z), p(x - h, y + h, z), argb);
        quad(p(x, y - h, z - h), p(x, y - h, z + h), p(x, y + h, z + h), p(x, y + h, z - h), argb);
    }

    public void box(float x, float y, float z, float sx, float sy, float sz, int argb) {
        float x0 = x - sx / 2, x1 = x + sx / 2, y0 = y - sy / 2, y1 = y + sy / 2, z0 = z - sz / 2, z1 = z + sz / 2;
        int side = shade(argb, 0.8f), bottom = shade(argb, 0.65f);
        quad(p(x0, y0, z0), p(x1, y0, z0), p(x1, y1, z0), p(x0, y1, z0), argb);
        quad(p(x1, y0, z1), p(x0, y0, z1), p(x0, y1, z1), p(x1, y1, z1), argb);
        quad(p(x0, y0, z1), p(x0, y0, z0), p(x0, y1, z0), p(x0, y1, z1), side);
        quad(p(x1, y0, z0), p(x1, y0, z1), p(x1, y1, z1), p(x1, y1, z0), side);
        quad(p(x0, y0, z1), p(x1, y0, z1), p(x1, y0, z0), p(x0, y0, z0), argb);
        quad(p(x0, y1, z0), p(x1, y1, z0), p(x1, y1, z1), p(x0, y1, z1), bottom);
    }

    public static int argb(int rgb, float alpha) {
        return (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | (rgb & 0xFFFFFF);
    }

    public static int shade(int argb, float f) {
        return argb & 0xFF000000 | (int) ((argb >> 16 & 255) * f) << 16 | (int) ((argb >> 8 & 255) * f) << 8 | (int) ((argb & 255) * f);
    }

    public static int mix(int a, int b, float t) {
        int r = 0;
        for (int shift = 0; shift < 24; shift += 8) {
            int x = a >> shift & 255, y = b >> shift & 255;
            r |= (int) (x + (y - x) * Math.clamp(t, 0, 1)) << shift;
        }
        return r;
    }
}
