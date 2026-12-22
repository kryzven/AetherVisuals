package dev.kryzven.aethervisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kryzven.aethervisuals.client.render.LookData;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeLayer.class)
public class CapeLayerMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void aether$replaceVanillaCape(PoseStack stack, SubmitNodeCollector out, int light, AvatarRenderState state, float a, float b, CallbackInfo ci) {
        LookData data = state.getData(LookData.KEY);
        if (data != null && (data.look().cape || data.look().wings)) ci.cancel();
    }
}
