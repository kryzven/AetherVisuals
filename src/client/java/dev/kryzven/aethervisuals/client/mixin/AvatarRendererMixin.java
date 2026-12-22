package dev.kryzven.aethervisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kryzven.aethervisuals.Look;
import dev.kryzven.aethervisuals.client.AetherClient;
import dev.kryzven.aethervisuals.client.Config;
import dev.kryzven.aethervisuals.client.render.Animations;
import dev.kryzven.aethervisuals.client.render.LookData;
import dev.kryzven.aethervisuals.client.render.Titles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void aether$extract(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        Config c = Config.get();
        Minecraft mc = Minecraft.getInstance();
        boolean self = entity == mc.player;
        Look look = self ? c.look : AetherClient.REMOTE.get(entity.getUUID());
        float limit = c.perf.renderDistance * c.perf.renderDistance;
        if (look == null || entity.isInvisible() || entity.isSpectator() || (!self && state.distanceToCameraSq > limit)) {
            state.setData(LookData.KEY, null);
            return;
        }
        state.setData(LookData.KEY, new LookData(look, Animations.update(entity, state.ageInTicks, state.bodyRot, look.wingSpeed)));
        // vanilla hides the own name, so ask for it when the own title should be visible in third person
        if (self && look.title && c.hud.showOwnTitle && state.nameTag == null && mc.screen == null
                && !mc.options.getCameraType().isFirstPerson() && !mc.options.hideGui) {
            state.nameTag = entity.getDisplayName();
            state.nameTagAttachment = new Vec3(0, entity.getBbHeight() + 0.1, 0);
        }
    }

    @Inject(method = "submitNameTag(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("TAIL"))
    private void aether$title(AvatarRenderState state, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera, CallbackInfo ci) {
        LookData data = state.getData(LookData.KEY);
        float range = Config.get().perf.titleDistance;
        // same rules as the name: none when invisible, sneaking or too far away
        if (data == null || state.nameTag == null || state.isInvisible || state.isDiscrete || state.distanceToCameraSq > range * range) return;
        Component title = Titles.of(data.look(), state.ageInTicks);
        if (title == null) return;
        stack.pushPose();
        stack.translate(0, state.scoreText != null ? 0.52f : 0.27f, 0);
        out.submitNameTag(stack, state.nameTagAttachment, 0, title, true, state.lightCoords, state.distanceToCameraSq, camera);
        stack.popPose();
    }
}
