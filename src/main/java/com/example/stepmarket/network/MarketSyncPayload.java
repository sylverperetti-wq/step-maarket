package com.example.stepmarket.network;

import java.util.List;

import com.example.stepmarket.StepMarketMod;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: every color's current market percent (in MarketColor order), ticks until the
 * next update, and the price history for the graph (rows of 16 percents, oldest row first).
 */
public record MarketSyncPayload(List<Integer> percents, int ticksLeft, List<Integer> history)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<MarketSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(StepMarketMod.id("market_sync"));

    public static final StreamCodec<ByteBuf, MarketSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), MarketSyncPayload::percents,
            ByteBufCodecs.VAR_INT, MarketSyncPayload::ticksLeft,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), MarketSyncPayload::history,
            MarketSyncPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
