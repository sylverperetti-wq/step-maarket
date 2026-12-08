package com.example.stepmarket.network;

import com.example.stepmarket.StepMarketMod;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: buy this many of an item. The server works out the price itself. */
public record BuyPayload(ResourceLocation item, int count) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BuyPayload> TYPE =
            new CustomPacketPayload.Type<>(StepMarketMod.id("buy"));

    public static final StreamCodec<ByteBuf, BuyPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, BuyPayload::item,
            ByteBufCodecs.VAR_INT, BuyPayload::count,
            BuyPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
