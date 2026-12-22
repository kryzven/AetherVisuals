package dev.kryzven.aethervisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kryzven.aethervisuals.client.SkyColors;
import dev.kryzven.aethervisuals.client.render.SkyEffects;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void aether$colors(ClientLevel level, float partialTick, Camera camera, SkyRenderState state, CallbackInfo ci) {
        SkyColors.apply(level, camera, state);
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("TAIL"))
    private void aether$effects(PoseStack stack, float sunAngle, float moonAngle, float starAngle, MoonPhase phase,
                                float rainBrightness, float starBrightness, CallbackInfo ci) {
        SkyEffects.render(stack, rainBrightness, starBrightness);
    }
}
