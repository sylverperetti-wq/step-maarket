package com.example.stepmarket;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = StepMarketMod.MODID)
public class ServerEvents {
    /** The block each player last stood on, so we only pay once per new block. */
    private static final Map<UUID, BlockPos> LAST_POS = new HashMap<>();

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        MarketData data = MarketData.get(server);
        if (!data.tickDown()) {
            return;
        }
        MarketData.Change change = data.update(server.overworld().getRandom());
        data.setDirty();
        PacketDistributor.sendToAllPlayers(data.syncPayload());
        server.getPlayerList().broadcastSystemMessage(change.toMessage(), false);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.onGround() || player.isSpectator() || player.isPassenger() || player.getAbilities().flying) {
            return;
        }

        BlockPos pos = player.getOnPos();
        BlockPos last = LAST_POS.get(player.getUUID());
        if (pos.equals(last)) {
            return;
        }
        LAST_POS.put(player.getUUID(), pos.immutable());

        BlockState state = player.level().getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return;
        }

        MarketColor color = ColorMapper.colorOf(state.getBlock());
        int percent = MarketData.get(player.server).percent(color);
        long amount = StepValues.valuePerStep(state.getBlock(), percent);
        if (amount != 0L) {
            Money.add(player, amount, color.ordinal());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Money.sync(player);
            PacketDistributor.sendToPlayer(player, MarketData.get(player.server).syncPayload());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_POS.remove(event.getEntity().getUUID());
    }
}
