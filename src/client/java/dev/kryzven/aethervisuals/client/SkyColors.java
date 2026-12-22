package dev.kryzven.aethervisuals.client;

import dev.kryzven.aethervisuals.client.render.Mesh;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.util.Mth;

/** Tints the vanilla sky by time of day, weather and biome. */
public final class SkyColors {
    public static void apply(ClientLevel level, Camera camera, SkyRenderState state) {
        Config.Sky sky = Config.get().sky;
        int[] p = switch (sky.profile) {
            case AETHER -> new int[] {0x6F9BFF, 0x17123F, 0xFF6FB0};
            case SUNSET -> new int[] {0x7FB4FF, 0x241238, 0xFF7A2E};
            case ARCTIC -> new int[] {0x9FD8FF, 0x0B2238, 0xB98CFF};
            case NEBULA -> new int[] {0x8E7CFF, 0x22083A, 0xFF4FD8};
            case CUSTOM -> new int[] {sky.dayColor, sky.nightColor, sky.duskColor};
        };
        float rain = level.getRainLevel(1);
        // 1 at noon, 0 at midnight
        float day = Math.clamp(Mth.cos((level.getDayTime() % 24000 - 6000) / 24000f * Mth.TWO_PI) * 2 + 0.5f, 0, 1);
        if (sky.colors) {
            int tint = Mesh.mix(p[1], p[0], day);
            float temperature = level.getBiome(camera.blockPosition()).value().getBaseTemperature();
            tint = temperature < 0.2f ? Mesh.mix(tint, 0xCFE8FF, 0.25f * day) : temperature > 1.4f ? Mesh.mix(tint, 0xFFD9A0, 0.25f * day) : tint;
            float amount = sky.strength * (1 - rain * 0.85f) * (0.35f + 0.4f * day);
            state.skyColor = 0xFF000000 | Mesh.mix(state.skyColor, tint, amount);
        }
        if (sky.sunsets) {
            int alpha = state.sunriseAndSunsetColor >>> 24;
            if (alpha > 0) {
                int boosted = (int) Math.min(255, alpha * (1 + sky.strength * (1 - rain)));
                state.sunriseAndSunsetColor = boosted << 24 | Mesh.mix(state.sunriseAndSunsetColor, p[2], sky.strength);
            }
        }
    }
}
