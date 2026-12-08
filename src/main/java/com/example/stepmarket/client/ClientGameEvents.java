package com.example.stepmarket.client;

import com.example.stepmarket.StepMarketMod;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = StepMarketMod.MODID, value = Dist.CLIENT)
public class ClientGameEvents {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isPaused()) {
            ClientState.tick();
        }

        while (ModKeys.OPEN_MARKET.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new MarketScreen());
            }
        }
        while (ModKeys.OPEN_GRAPH.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new GraphScreen());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientState.reset();
    }
}
