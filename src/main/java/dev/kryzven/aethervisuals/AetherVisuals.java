package dev.kryzven.aethervisuals;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AetherVisuals implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("AetherVisuals");

    private final Map<UUID, String> looks = new HashMap<>();
    private final Map<UUID, Long> lastUpdate = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(LookPayload.TYPE, LookPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(LookPayload.TYPE, LookPayload.CODEC);
        ServerRules rules = ServerRules.load(FabricLoader.getInstance().getConfigDir().resolve("aethervisuals-server.json"));

        ServerPlayNetworking.registerGlobalReceiver(LookPayload.TYPE, (payload, context) -> {
            ServerPlayer sender = context.player();
            UUID id = sender.getUUID();
            long now = System.currentTimeMillis();
            if (now - lastUpdate.getOrDefault(id, 0L) < 250) return;
            lastUpdate.put(id, now);
            Look look = Look.fromJson(payload.json());
            if (look == null) return;
            rules.apply(look);
            String json = look.toJson();
            looks.put(id, json);
            broadcast(context.server(), new LookPayload(id, json), id);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> looks.forEach((id, json) -> {
            if (ServerPlayNetworking.canSend(handler, LookPayload.TYPE)) sender.sendPacket(new LookPayload(id, json));
        }));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            looks.remove(handler.getPlayer().getUUID());
            lastUpdate.remove(handler.getPlayer().getUUID());
        });
    }

    private static void broadcast(MinecraftServer server, LookPayload payload, UUID except) {
        for (ServerPlayer p : PlayerLookup.all(server)) {
            if (!p.getUUID().equals(except) && ServerPlayNetworking.canSend(p, LookPayload.TYPE)) ServerPlayNetworking.send(p, payload);
        }
    }
}
