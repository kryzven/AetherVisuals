package dev.kryzven.aethervisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kryzven.aethervisuals.client.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    /** A soft extra roll on top of the vanilla bobbing. Only runs while "View Bobbing" is enabled in vanilla. */
    @Inject(method = "bobView", at = @At("TAIL"))
    private void aether$softBob(PoseStack stack, float partialTick, CallbackInfo ci) {
        Config.Anim a = Config.get().anim;
        if (!a.cameraBob || a.reducedMotion || !(Minecraft.getInstance().getCameraEntity() instanceof AbstractClientPlayer p)) return;
        float walk = p.avatarState().getBackwardsInterpolatedWalkDistance(partialTick);
        float amount = p.avatarState().getInterpolatedBob(partialTick) * a.cameraBobStrength;
        stack.translate(0, Math.abs(Mth.sin(walk * Mth.PI)) * amount * 0.12f, 0);
        stack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(walk * Mth.PI) * amount * 6));
    }
}
