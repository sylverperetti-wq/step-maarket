package com.example.stepmarket.network;

import com.example.stepmarket.StepMarketMod;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: new balance, how much it just changed by, and the color stepped on (-1 for none). */
public record MoneyUpdatePayload(long balance, long delta, int colorOrdinal) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<MoneyUpdatePayload> TYPE =
            new CustomPacketPayload.Type<>(StepMarketMod.id("money_update"));

    public static final StreamCodec<ByteBuf, MoneyUpdatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, MoneyUpdatePayload::balance,
            ByteBufCodecs.VAR_LONG, MoneyUpdatePayload::delta,
            ByteBufCodecs.VAR_INT, MoneyUpdatePayload::colorOrdinal,
            MoneyUpdatePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
