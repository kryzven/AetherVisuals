package dev.kryzven.aethervisuals;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client to server: own look (the server ignores the id). Server to client: somebody's validated look. */
public record LookPayload(UUID player, String json) implements CustomPacketPayload {
    public static final int MAX_JSON = 2048;
    public static final Type<LookPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("aethervisuals", "look"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LookPayload> CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, LookPayload::player,
        ByteBufCodecs.stringUtf8(MAX_JSON), LookPayload::json,
        LookPayload::new);

    @Override
    public Type<LookPayload> type() {
        return TYPE;
    }
}
