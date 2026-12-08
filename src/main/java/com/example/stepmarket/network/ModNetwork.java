package com.example.stepmarket.network;

import com.example.stepmarket.StepMarketMod;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = StepMarketMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(MoneyUpdatePayload.TYPE, MoneyUpdatePayload.STREAM_CODEC,
                ClientPayloadHandler::handleMoney);
        registrar.playToClient(MarketSyncPayload.TYPE, MarketSyncPayload.STREAM_CODEC,
                ClientPayloadHandler::handleMarket);
        registrar.playToServer(BuyPayload.TYPE, BuyPayload.STREAM_CODEC,
                ServerPayloadHandler::handleBuy);
    }
}
