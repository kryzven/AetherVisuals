package dev.kryzven.aethervisuals.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Particle feedback for the own potion effects. Other players' effects are not known to a client. */
public final class StatusEffects {
    private static final Map<Holder<MobEffect>, Integer> durations = new HashMap<>();
    private static int ringAge = -1;
    private static int ringColor;

    public static void clear() {
        durations.clear();
        ringAge = -1;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        Config c = Config.get();
        Map<Holder<MobEffect>, Integer> now = new HashMap<>();
        for (MobEffectInstance e : p.getActiveEffects()) {
            Integer before = durations.get(e.getEffect());
            // beacon-style ambient effects refresh constantly and would spam rings
            if (!e.isAmbient() && e.getEffect().value().isBeneficial() && (before == null || e.getDuration() > before + 20)) {
                ringAge = 0;
                ringColor = e.getEffect().value().getColor();
            }
            now.put(e.getEffect(), e.getDuration());
        }
        durations.clear();
        durations.putAll(now);

        // the effect can arrive a tick before the invisible flag, so check both
        if (p.isInvisible() || p.hasEffect(MobEffects.INVISIBILITY) || p.isSpectator()) {
            ringAge = -1;
            return;
        }
        var r = p.getRandom();
        if (ringAge >= 0) {
            if (c.effects.potionRing) {
                double radius = 0.6 + ringAge * 0.04;
                int n = Math.round(24 * c.perf.particles);
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n;
                    add(mc, new DustParticleOptions(ringColor, 0.8f), p.getX() + Math.cos(a) * radius,
                        p.getY() + 0.1 + ringAge * 0.12, p.getZ() + Math.sin(a) * radius);
                }
            }
            if (++ringAge > 12) ringAge = -1;
        }
        boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.01;
        if (c.effects.speedTrail && moving && p.hasEffect(MobEffects.SPEED) && r.nextFloat() < 0.6f * c.perf.particles) {
            add(mc, ParticleTypes.END_ROD, p.getRandomX(0.6), p.getY() + 0.15, p.getRandomZ(0.6));
        }
        if (c.effects.fireResistance && p.hasEffect(MobEffects.FIRE_RESISTANCE) && r.nextFloat() < 0.25f * c.perf.particles) {
            add(mc, new DustParticleOptions(0xFF8C32, 0.7f), p.getRandomX(0.9), p.getRandomY(), p.getRandomZ(0.9));
        }
    }

    private static void add(Minecraft mc, ParticleOptions type, double x, double y, double z) {
        mc.level.addParticle(type, x, y, z, 0, 0.01, 0);
    }
}
