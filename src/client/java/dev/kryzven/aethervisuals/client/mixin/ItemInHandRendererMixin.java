package dev.kryzven.aethervisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kryzven.aethervisuals.client.Config;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"))
    private void aether$sway(float partialTick, PoseStack stack, SubmitNodeCollector out, LocalPlayer player, int light, CallbackInfo ci) {
        stack.pushPose();
        Config.Anim a = Config.get().anim;
        if (a.itemSway && !a.reducedMotion) {
            float t = player.tickCount + partialTick;
            stack.translate(Mth.sin(t * 0.05f) * 0.006f, Mth.sin(t * 0.08f) * 0.008f, 0);
        }
    }

    @Inject(method = "renderHandsWithItems", at = @At("RETURN"))
    private void aether$restore(float partialTick, PoseStack stack, SubmitNodeCollector out, LocalPlayer player, int light, CallbackInfo ci) {
        stack.popPose();
    }
}
