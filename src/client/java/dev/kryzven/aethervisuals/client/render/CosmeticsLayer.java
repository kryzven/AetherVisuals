package dev.kryzven.aethervisuals.client.render;

import static dev.kryzven.aethervisuals.client.render.Mesh.argb;
import static dev.kryzven.aethervisuals.client.render.Mesh.mix;
import static dev.kryzven.aethervisuals.client.render.Mesh.p;
import static net.minecraft.util.Mth.cos;
import static net.minecraft.util.Mth.sin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kryzven.aethervisuals.Look;
import dev.kryzven.aethervisuals.client.Config;
import java.util.Locale;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;

public class CosmeticsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final float PX = 1 / 16f;

    public CosmeticsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack stack, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        LookData data = state.getData(LookData.KEY);
        // invisibility must hide everything, otherwise cosmetics would give the position away
        if (data == null || state.isInvisible || state.isSpectator) return;
        Look look = data.look();
        Animations.State anim = data.anim();
        Config c = Config.get();
        float motion = c.anim.reducedMotion ? 0.3f : 1;
        float time = state.ageInTicks * (c.anim.reducedMotion ? 0.3f : 1);
        boolean chestArmor = !state.chestEquipment.isEmpty();
        boolean elytra = state.chestEquipment.is(Items.ELYTRA);
        boolean helmet = !state.headEquipment.isEmpty();

        stack.pushPose();
        getParentModel().body.translateAndRotate(stack);
        // wings and cape would cut through an elytra, so the elytra wins
        if (!elytra) {
            if (look.cape) cape(stack, out, light, look, anim, time, motion, chestArmor, c.perf.quality);
            if (look.wings) wings(stack, out, light, look, anim, motion, chestArmor, c.perf.quality);
        }
        if (look.backDeco) backDeco(stack, out, light, look, time, look.wings && !elytra);
        stack.popPose();

        if (look.halo || look.crown || look.horns) {
            stack.pushPose();
            getParentModel().head.translateAndRotate(stack);
            if (look.halo) halo(stack, out, light, look, time, motion, helmet);
            if (look.crown) crown(stack, out, light, look, time, motion, helmet);
            if (look.horns) horns(stack, out, light, look, helmet);
            stack.popPose();
        }
        if (look.aura) aura(stack, out, light, look, time, c);
    }

    private static String name(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }

    private static void wings(PoseStack stack, SubmitNodeCollector out, int light, Look look, Animations.State a,
                              float motion, boolean armor, int quality) {
        int segments = 2 + quality * 2;
        float span = 1.25f * look.wingSize, height = 1.25f * look.wingSize;
        float wave = sin(a.flapPhase);
        float amplitude = (0.22f + a.walk * 0.1f + a.air * 0.35f) * (1 - a.glide * 0.8f) * motion;
        // walking bob
        float bob = sin(a.flapPhase * 3) * 0.015f * a.walk * motion;
        float sweep = 0.55f - a.glide * 0.4f - a.air * 0.15f + a.swim * 0.5f + Math.max(0, a.forward) * 0.2f;
        float lift = 0.15f + a.air * 0.2f + a.fall * 0.45f - a.swim * 0.2f;
        float z = (armor ? 4.2f : 3.2f) * PX + (look.cape ? 2 * PX : 0);

        Mesh.submit(out, stack, "wing/" + name(look.wingStyle), look.wingGlow, light, m -> {
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 1.5f * PX, y = 3 * PX + bob, depth = z;
                for (int i = 0; i < segments; i++) {
                    float u0 = i / (float) segments, u1 = (i + 1) / (float) segments;
                    // outer segments lag behind, which gives a soft bend
                    float flap = sin(a.flapPhase - u1 * 0.9f) * amplitude * (0.5f + u1);
                    float yaw = sweep + flap * 0.8f + side * a.turn * 0.1f;
                    float pitch = lift + wave * amplitude * 0.35f - side * a.strafe * 0.12f;
                    float len = span / segments;
                    float nx = x + side * cos(yaw) * cos(pitch) * len;
                    float ny = y - sin(pitch) * len;
                    float nz = Math.max(z - PX, depth + sin(yaw) * len);
                    int c0 = argb(mix(look.wingColor, look.wingColor2, u0), 0.95f);
                    int c1 = argb(mix(look.wingColor, look.wingColor2, u1), 0.95f);
                    float top = -height * 0.45f, bottom = height * 0.55f;
                    m.vertex(x, y + top, depth, u0, 0, c0);
                    m.vertex(nx, ny + top, nz, u1, 0, c1);
                    m.vertex(nx, ny + bottom, nz, u1, 1, c1);
                    m.vertex(x, y + bottom, depth, u0, 1, c0);
                    x = nx;
                    y = ny;
                    depth = nz;
                }
            }
        });
    }

    private static void cape(PoseStack stack, SubmitNodeCollector out, int light, Look look, Animations.State a,
                             float time, float motion, boolean armor, int quality) {
        int rows = 4 + quality * 3;
        float width = 10 * PX * look.capeWidth, length = 17 * PX * look.capeLength;
        float react = look.capeMotion * motion;
        float lift = 0.08f + (a.walk * 0.55f + Math.max(0, a.forward) * 0.25f + a.fall * 1.1f + a.air * 0.2f
            + a.swim * 0.35f + a.glide * 0.5f) * react;
        // stay below the wing roots when both are worn
        lift = Math.min(lift, look.wings ? 0.45f : 1.35f);
        float[][] line = new float[rows + 1][];
        float y = 0, z = (armor ? 3.3f : 2.25f) * PX;
        for (int r = 0; r <= rows; r++) {
            float t = r / (float) rows;
            line[r] = new float[] {a.strafe * t * t * 0.12f * react, y, z};
            float ripple = sin(time * (0.12f + a.walk * 0.25f) - t * 5) * (0.04f + a.walk * 0.12f + a.fall * 0.2f) * react * t;
            float angle = Math.max(0.03f, lift * (0.6f + 0.4f * t) + ripple);
            y += cos(angle) * length / rows;
            z += sin(angle) * length / rows;
        }
        cloth(stack, out, light, "cape/" + name(look.capeStyle), look.capeGlow, line, width, argb(look.capeColor, 1), 0);
        if (look.capePattern != Look.CapePattern.NONE) {
            cloth(stack, out, light, "pattern/" + name(look.capePattern), look.capeGlow, line, width,
                argb(look.capePatternColor, 0.9f), 0.004f);
        }
    }

    private static void cloth(PoseStack stack, SubmitNodeCollector out, int light, String texture, boolean glow,
                              float[][] line, float width, int color, float offset) {
        Mesh.submit(out, stack, texture, glow, light, m -> {
            int rows = line.length - 1;
            for (int r = 0; r < rows; r++) {
                float[] a = line[r], b = line[r + 1];
                float v0 = r / (float) rows, v1 = (r + 1) / (float) rows;
                float w0 = width * (0.85f + 0.15f * v0) / 2, w1 = width * (0.85f + 0.15f * v1) / 2;
                m.vertex(a[0] - w0, a[1], a[2] + offset, 0, v0, color);
                m.vertex(a[0] + w0, a[1], a[2] + offset, 1, v0, color);
                m.vertex(b[0] + w1, b[1], b[2] + offset, 1, v1, color);
                m.vertex(b[0] - w1, b[1], b[2] + offset, 0, v1, color);
            }
        });
    }

    private static void backDeco(PoseStack stack, SubmitNodeCollector out, int light, Look look, float time, boolean wings) {
        float z = (wings ? 11 : 7) * PX, cy = 5 * PX;
        int color = argb(look.backColor, 0.95f);
        switch (look.backStyle) {
            case ORBS -> Mesh.submit(out, stack, "fx/glow", look.cosmeticGlow, light, m -> {
                for (int i = 0; i < 5; i++) {
                    float a = time * 0.05f + i * Mth.TWO_PI / 5;
                    m.sprite(cos(a) * 0.45f, cy + sin(a) * 0.45f, z, 0.16f + 0.03f * sin(time * 0.15f + i), color);
                }
            });
            case RUNES -> {
                stack.pushPose();
                stack.translate(0, cy, z);
                stack.mulPose(Axis.ZP.rotation(time * 0.03f));
                float h = 0.5f + 0.03f * sin(time * 0.1f);
                Mesh.submit(out, stack, "fx/rune", look.cosmeticGlow, light,
                    m -> m.quad(p(-h, -h, 0), p(h, -h, 0), p(h, h, 0), p(-h, h, 0), color));
                stack.popPose();
            }
            case BLADES -> Mesh.submit(out, stack, "fx/blade", look.cosmeticGlow, light, m -> {
                for (int i = -2; i <= 2; i++) {
                    float a = i * 0.55f, bob = sin(time * 0.08f + i) * 0.03f;
                    float dx = sin(a), dy = -cos(a);
                    float x = dx * 0.55f, y = cy + dy * 0.55f + bob, w = 0.07f, l = 0.28f;
                    m.quad(p(x + dx * l + dy * w, y + dy * l - dx * w, z), p(x + dx * l - dy * w, y + dy * l + dx * w, z),
                        p(x - dx * l - dy * w, y - dy * l + dx * w, z), p(x - dx * l + dy * w, y - dy * l - dx * w, z), color);
                }
            });
        }
    }

    private static void halo(PoseStack stack, SubmitNodeCollector out, int light, Look look, float time, float motion, boolean helmet) {
        stack.pushPose();
        stack.translate(0, -(helmet ? 13 : 12) * PX - (look.crown ? 3 * PX : 0) + sin(time * 0.08f) * 0.02f * motion, 0);
        stack.mulPose(Axis.YP.rotation(time * 0.04f));
        int color = argb(look.haloColor, 0.95f);
        Mesh.submit(out, stack, "fx/white", look.cosmeticGlow, light, m -> {
            ring(m, 4.2f * PX, 0, 24, 1.1f * PX, PX * 0.8f, color);
            if (look.haloStyle == Look.HaloStyle.DOUBLE) ring(m, 2.6f * PX, -1.5f * PX, 16, 1.1f * PX, PX * 0.6f, color);
            if (look.haloStyle == Look.HaloStyle.SUNBURST) {
                for (int i = 0; i < 8; i++) {
                    float a = i * Mth.TWO_PI / 8;
                    m.box(cos(a) * 6 * PX, 0, sin(a) * 6 * PX, PX, PX * 0.6f, PX, color);
                }
            }
        });
        stack.popPose();
    }

    private static void ring(Mesh m, float radius, float y, int parts, float size, float height, int color) {
        for (int i = 0; i < parts; i++) {
            float a = i * Mth.TWO_PI / parts;
            m.box(cos(a) * radius, y, sin(a) * radius, size, height, size, color);
        }
    }

    private static void crown(PoseStack stack, SubmitNodeCollector out, int light, Look look, float time, float motion, boolean helmet) {
        int color = argb(look.crownColor, 1);
        float base = -(helmet ? 10 : 8.6f) * PX;
        Mesh.submit(out, stack, "fx/white", look.cosmeticGlow, light, m -> {
            float r = (helmet ? 5.4f : 4.4f) * PX;
            switch (look.crownStyle) {
                case ROYAL -> {
                    for (int i = -4; i <= 4; i++) {
                        float o = i * r / 4;
                        float h = (i % 2 == 0 ? 3 : 1.5f) * PX;
                        m.box(o, base - h / 2, -r, r / 4, h, PX * 0.7f, color);
                        m.box(o, base - h / 2, r, r / 4, h, PX * 0.7f, color);
                        m.box(-r, base - h / 2, o, PX * 0.7f, h, r / 4, color);
                        m.box(r, base - h / 2, o, PX * 0.7f, h, r / 4, color);
                    }
                }
                case TIARA -> {
                    for (int i = -4; i <= 4; i++) {
                        float h = (3.5f - Math.abs(i) * 0.7f) * PX;
                        m.box(i * PX, base + PX - h / 2, -r, PX, h, PX * 0.6f, color);
                    }
                }
                case SHARDS -> {
                    for (int i = 0; i < 6; i++) {
                        float a = i * Mth.TWO_PI / 6 + time * 0.03f;
                        float y = base - 2 * PX + sin(time * 0.1f + i) * PX * motion;
                        m.box(cos(a) * r, y, sin(a) * r, PX, 3 * PX, PX, color);
                    }
                }
            }
        });
    }

    private static void horns(PoseStack stack, SubmitNodeCollector out, int light, Look look, boolean helmet) {
        int color = argb(look.hornColor, 1);
        float grow = helmet ? 1.2f : 0;
        Mesh.submit(out, stack, "fx/white", false, light, m -> {
            if (look.hornStyle == Look.HornStyle.UNICORN) {
                for (int i = 0; i < 7; i++) {
                    float s = (2 - i * 0.22f) * PX;
                    m.box(0, -(7.5f + grow + i) * PX, -(4.2f + grow + i * 0.45f) * PX, s, PX, s, Mesh.shade(color, i % 2 == 0 ? 1 : 0.8f));
                }
                return;
            }
            boolean ram = look.hornStyle == Look.HornStyle.RAM;
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < (ram ? 14 : 7); i++) {
                    float x, y, z, s;
                    if (ram) {
                        float a = i * 0.42f, r = (3.2f - i * 0.13f) * PX;
                        x = side * (4.6f + grow + i * 0.08f) * PX;
                        y = -5 * PX - cos(a) * r;
                        z = sin(a) * r;
                        s = (2.2f - i * 0.11f) * PX;
                    } else {
                        x = side * (3 + grow + i * 0.55f) * PX;
                        y = -(7.5f + grow + i * 0.85f - i * i * 0.03f) * PX;
                        z = -(2 - i * i * 0.06f) * PX;
                        s = (2 - i * 0.22f) * PX;
                    }
                    m.box(x, y, z, s, s, s, Mesh.shade(color, 0.75f + i % 2 * 0.25f));
                }
            }
        });
    }

    private static void aura(PoseStack stack, SubmitNodeCollector out, int light, Look look, float time, Config c) {
        float t = time * look.auraSpeed;
        float pulse = c.anim.reducedMotion ? 1 : 1 + 0.08f * sin(t * 0.12f);
        float radius = 0.65f * look.auraSize * pulse;
        int count = Math.round(6 * c.perf.quality * look.auraIntensity);
        int color = argb(look.auraColor, 0.55f * Math.min(1.4f, look.auraIntensity) * pulse);

        stack.pushPose();
        stack.translate(0, 23.8f * PX, 0);
        stack.mulPose(Axis.YP.rotation(t * 0.03f));
        float r = radius * 1.25f;
        Mesh.submit(out, stack, "fx/rune", true, light, m -> m.quad(p(-r, 0, -r), p(r, 0, -r), p(r, 0, r), p(-r, 0, r), color));
        stack.popPose();

        Mesh.submit(out, stack, "aura/" + name(look.auraStyle), true, light, m -> {
            for (int i = 0; i < count; i++) {
                float seed = (i * 0.618f) % 1;
                float a = i * 2.4f + t * 0.04f;
                float rise = (seed + t * 0.008f) % 1;
                float y = 23 * PX - rise * 2;
                float rad = radius;
                float size = 0.22f * look.auraSize;
                switch (look.auraStyle) {
                    case FIRE -> {
                        rise = (seed + t * 0.025f) % 1;
                        y = 24 * PX - rise * 1.6f;
                        rad = radius * (1 - rise * 0.4f);
                        size *= 1.3f - rise;
                    }
                    case ICE -> y = 4 * PX + (seed - 0.5f) * 1.8f + sin(t * 0.05f + i) * 0.05f;
                    case ELECTRIC -> {
                        float jump = (float) Math.floor(t / 3) + i * 13.7f;
                        a = jump * 2.1f;
                        y = 8 * PX + sin(jump * 7.3f) * 1.0f;
                        size *= 1.5f;
                    }
                    case VOID -> {
                        rise = (seed + t * 0.01f) % 1;
                        a += rise * 5;
                        rad = radius * (1.4f - rise);
                        y = 8 * PX + (seed - 0.5f) * 2 * (1 - rise);
                    }
                    case STARLIGHT -> size *= 0.6f + 0.4f * Math.abs(sin(t * 0.08f + i));
                }
                m.sprite(cos(a) * rad, y, sin(a) * rad, size, color);
            }
        });
    }
}
