package com.Gitex.Katapult.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ResourcePackPayload(String rawPacksData) implements CustomPacketPayload {

    public static final Type<ResourcePackPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("katapult", "resource_pack_channel"));

    public static final StreamCodec<FriendlyByteBuf, ResourcePackPayload> STREAM_CODEC = CustomPacketPayload.codec(
            (payload, buf) -> buf.writeUtf(payload.rawPacksData),
            buf -> new ResourcePackPayload(buf.readUtf())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}