package dev.kryzven.aethervisuals.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.kryzven.aethervisuals.client.Config;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/** Extra stars, shooting stars and aurora, drawn additively into the vanilla sky pass. */
public final class SkyEffects {
    private static final float R = 50;
    private static float[][] stars = new float[0][];

    public static void render(PoseStack stack, float rainBrightness, float starBrightness) {
        Config c = Config.get();
        float night = Math.clamp(starBrightness * 2, 0, 1) * rainBrightness;
        Minecraft mc = Minecraft.getInstance();
        if (night <= 0.01f || mc.level == null || !(c.sky.starfield || c.sky.shootingStars || c.sky.aurora)) return;
        float time = (mc.level.getGameTime() % 240000) + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (c.anim.reducedMotion) time *= 0.3f;

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderTypes.dragonRays());
        PoseStack.Pose pose = stack.last();
        if (c.sky.starfield) starfield(out, pose, c.perf.stars, time, night);
        if (c.sky.shootingStars && !c.anim.reducedMotion) shootingStars(out, pose, time, night);
        if (c.sky.aurora) aurora(out, pose, time, night, c.sky.auroraColor, 16 + c.perf.quality * 16);
        buffers.endBatch(RenderTypes.dragonRays());
    }

    private static void starfield(VertexConsumer out, PoseStack.Pose pose, int count, float time, float night) {
        if (stars.length != count) {
            Random random = new Random(42);
            stars = new float[count][];
            for (int i = 0; i < count; i++) {
                float y = 0.08f + random.nextFloat() * 0.92f, a = random.nextFloat() * Mth.TWO_PI;
                float h = (float) Math.sqrt(1 - y * y);
                stars[i] = new float[] {Mth.cos(a) * h, y, Mth.sin(a) * h, 0.04f + random.nextFloat() * 0.07f, random.nextFloat() * 6};
            }
        }
        // the whole field turns very slowly
        float cos = Mth.cos(time * 0.0004f), sin = Mth.sin(time * 0.0004f);
        for (float[] s : stars) {
            float x = (s[0] * cos - s[2] * sin) * R, y = s[1] * R, z = (s[0] * sin + s[2] * cos) * R;
            float twinkle = 0.55f + 0.45f * Mth.sin(time * 0.05f + s[4] * 3);
            int color = Mesh.argb(s[4] < 3 ? 0xCFD8FF : 0xFFF1D0, night * twinkle);
            float d = s[3];
            quad(out, pose, x - d, y, z, x, y + d, z, x + d, y, z, x, y - d, z, color, color);
            quad(out, pose, x, y, z - d, x, y + d, z, x, y, z + d, x, y - d, z, color, color);
        }
    }

    private static void shootingStars(VertexConsumer out, PoseStack.Pose pose, float time, float night) {
        for (int slot = 0; slot < 2; slot++) {
            float t = time + slot * 97;
            long cycle = (long) (t / 180);
            float age = (t % 180) / 24;
            if (age > 1) continue;
            Random random = new Random(cycle * 31 + slot);
            float a = random.nextFloat() * Mth.TWO_PI, dir = a + 1.2f + random.nextFloat();
            float x = Mth.cos(a) * R * 0.7f, z = Mth.sin(a) * R * 0.7f, y = R * (0.55f + random.nextFloat() * 0.3f);
            float dx = Mth.cos(dir) * 18, dz = Mth.sin(dir) * 18, dy = -9;
            float hx = x + dx * age, hy = y + dy * age, hz = z + dz * age;
            float tx = hx - dx * 0.25f, ty = hy - dy * 0.25f, tz = hz - dz * 0.25f;
            int head = Mesh.argb(0xEAF2FF, night * Mth.sin(age * Mth.PI)), tail = Mesh.argb(0x7A8CFF, 0);
            quad(out, pose, tx, ty, tz, hx, hy + 0.16f, hz, hx + 0.1f, hy, hz + 0.1f, hx, hy - 0.16f, hz, tail, head);
        }
    }

    private static void aurora(VertexConsumer out, PoseStack.Pose pose, float time, float night, int rgb, int steps) {
        for (int band = 0; band < 2; band++) {
            float[] last = null;
            for (int i = 0; i <= steps; i++) {
                float f = i / (float) steps;
                float a = -2.4f + f * 1.8f + band * 0.3f;
                float wave = Mth.sin(f * 14 + time * 0.012f + band * 2) + Mth.sin(f * 31 - time * 0.019f) * 0.5f;
                float radius = R * (0.8f + band * 0.1f) + wave * 1.8f;
                float alpha = night * 0.33f * Mth.sin(f * Mth.PI) * (0.7f + 0.3f * Mth.sin(f * 23 + time * 0.03f));
                float[] now = {Mth.cos(a) * radius, 11 + band * 4 + wave, Mth.sin(a) * radius, alpha};
                if (last != null) {
                    int low0 = Mesh.argb(rgb, last[3]), low1 = Mesh.argb(rgb, now[3]);
                    int high = Mesh.argb(Mesh.mix(rgb, 0x8B5CFF, 0.8f), 0);
                    VertexColors.triangle(out, pose, last[0], last[1], last[2], low0, now[0], now[1], now[2], low1, now[0], now[1] + 15, now[2], high);
                    VertexColors.triangle(out, pose, last[0], last[1], last[2], low0, now[0], now[1] + 15, now[2], high, last[0], last[1] + 15, last[2], high);
                }
                last = now;
            }
        }
    }

    /** Two triangles; the first corner gets c1, the other three c2. */
    private static void quad(VertexConsumer out, PoseStack.Pose pose, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, int c1, int c2) {
        VertexColors.triangle(out, pose, ax, ay, az, c1, bx, by, bz, c2, cx, cy, cz, c2);
        VertexColors.triangle(out, pose, ax, ay, az, c1, cx, cy, cz, c2, dx, dy, dz, c2);
    }
}
