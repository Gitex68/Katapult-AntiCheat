package com.Gitex.Katapult.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ModCheckPayload(String rawModsData) implements CustomPacketPayload {

    public static final Type<ModCheckPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("katapult", "check_channel"));

    public static final StreamCodec<FriendlyByteBuf, ModCheckPayload> STREAM_CODEC = CustomPacketPayload.codec(
            (payload, buf) -> buf.writeUtf(payload.rawModsData),
            buf -> new ModCheckPayload(buf.readUtf())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}