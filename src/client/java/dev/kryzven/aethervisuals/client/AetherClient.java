package dev.kryzven.aethervisuals.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.kryzven.aethervisuals.Look;
import dev.kryzven.aethervisuals.LookPayload;
import dev.kryzven.aethervisuals.client.gui.ConfigScreen;
import dev.kryzven.aethervisuals.client.gui.Hud;
import dev.kryzven.aethervisuals.client.render.Animations;
import dev.kryzven.aethervisuals.client.render.CosmeticsLayer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;

public class AetherClient implements ClientModInitializer {
    /** Looks of other players, as validated by the server. */
    public static final Map<UUID, Look> REMOTE = new HashMap<>();
    public static long joinedAt = System.currentTimeMillis();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("aethervisuals", path);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        Config.get();
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.aethervisuals.menu",
            InputConstants.KEY_V, KeyMapping.Category.register(id("main"))));

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new CosmeticsLayer(avatar));
        });
        HudElementRegistry.addLast(id("hud"), Hud::render);

        ClientPlayNetworking.registerGlobalReceiver(LookPayload.TYPE, (payload, context) -> {
            Look look = Look.fromJson(payload.json());
            if (look != null) REMOTE.put(payload.player(), look);
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            joinedAt = System.currentTimeMillis();
            client.execute(AetherClient::sendLook);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            REMOTE.clear();
            Animations.clear();
            StatusEffects.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                if (client.screen == null) client.setScreen(new ConfigScreen());
            }
            StatusEffects.tick(client);
        });
    }

    public static void sendLook() {
        if (net.minecraft.client.Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(LookPayload.TYPE)) {
            ClientPlayNetworking.send(new LookPayload(new UUID(0, 0), Config.get().look.toJson()));
        }
    }
}
