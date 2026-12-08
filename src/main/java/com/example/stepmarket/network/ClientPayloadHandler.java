package com.example.stepmarket.network;

import com.example.stepmarket.client.ClientState;

import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Receives server packets on the client. ClientState holds plain data only, so this is safe to load anywhere. */
public class ClientPayloadHandler {
    public static void handleMoney(MoneyUpdatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientState.applyMoney(payload.balance(), payload.delta(), payload.colorOrdinal()));
    }

    public static void handleMarket(MarketSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() ->
                ClientState.applyMarket(payload.percents(), payload.ticksLeft(), payload.history()));
    }
}
