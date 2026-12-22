package dev.kryzven.aethervisuals.client.render;

import dev.kryzven.aethervisuals.Look;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** Attached to the render state of a player that has something of ours to draw. */
public record LookData(Look look, Animations.State anim) {
    public static final RenderStateDataKey<LookData> KEY = RenderStateDataKey.create(() -> "aethervisuals:look");
}
