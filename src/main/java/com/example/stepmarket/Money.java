package com.example.stepmarket;

import java.util.Locale;

import com.example.stepmarket.network.MoneyUpdatePayload;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Money {
    private Money() {}

    public static long get(Player player) {
        return player.getData(ModAttachments.MONEY);
    }

    /**
     * Adds (or subtracts) money. The balance never drops below $0.
     * Returns the amount that actually changed.
     */
    public static long add(ServerPlayer player, long delta, int colorOrdinal) {
        long old = get(player);
        long next = Math.max(0L, old + delta);
        long actual = next - old;
        if (actual == 0L) {
            return 0L;
        }
        player.setData(ModAttachments.MONEY, next);
        PacketDistributor.sendToPlayer(player, new MoneyUpdatePayload(next, actual, colorOrdinal));
        return actual;
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new MoneyUpdatePayload(get(player), 0L, -1));
    }

    public static String format(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }
}
