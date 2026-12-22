package dev.kryzven.aethervisuals.client.render;

import dev.kryzven.aethervisuals.client.Config;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;

/** Per-player smoothed movement values that all cosmetics react to. */
public final class Animations {
    public static final class State {
        public float walk, air, fall, glide, swim, forward, strafe, turn, flapPhase;
        private float lastAge = Float.NaN, lastBodyRot;
    }

    private static final Map<Integer, State> STATES = new HashMap<>();

    public static void clear() {
        STATES.clear();
    }

    public static State update(Avatar p, float age, float bodyRot, float flapSpeed) {
        State s = STATES.computeIfAbsent(p.getId(), k -> new State());
        boolean first = Float.isNaN(s.lastAge);
        float dt = first ? 1 : Math.clamp(age - s.lastAge, 0, 5);
        s.lastAge = age;
        Config.Anim a = Config.get().anim;

        float dx = (float) (p.getX() - p.xo), dy = (float) (p.getY() - p.yo), dz = (float) (p.getZ() - p.zo);
        float sin = Mth.sin(bodyRot * Mth.DEG_TO_RAD), cos = Mth.cos(bodyRot * Mth.DEG_TO_RAD);
        float forward = a.movementReaction ? -dx * sin + dz * cos : 0;
        float strafe = a.movementReaction ? dx * cos + dz * sin : 0;
        boolean airborne = !p.onGround() && !p.isInWater() && !p.isPassenger();
        float turn = first ? 0 : Mth.wrapDegrees(bodyRot - s.lastBodyRot);
        s.lastBodyRot = bodyRot;

        float k = a.smooth ? 1 - (float) Math.exp(-dt * 0.25f) : 1;
        s.walk += (Math.min(1, (float) Math.sqrt(dx * dx + dz * dz) * 4) - s.walk) * k;
        s.air += ((airborne ? 1 : 0) - s.air) * k;
        s.fall += (Math.clamp(-dy * 1.5f, 0, 1) - s.fall) * k;
        s.glide += ((p.isFallFlying() ? 1 : 0) - s.glide) * k;
        s.swim += ((p.isSwimming() ? 1 : 0) - s.swim) * k;
        s.forward += (Math.clamp(forward * 4, -1, 1) - s.forward) * k;
        s.strafe += (Math.clamp(strafe * 4, -1, 1) - s.strafe) * k;
        s.turn += (Math.clamp(turn / 10, -1, 1) - s.turn) * k;
        // accumulated, so a change of speed never makes the wings jump
        float speed = 0.09f + s.walk * 0.08f + s.air * 0.22f - s.glide * 0.15f;
        s.flapPhase = (s.flapPhase + dt * speed * flapSpeed * (a.reducedMotion ? 0.4f : 1)) % Mth.TWO_PI;
        return s;
    }
}
