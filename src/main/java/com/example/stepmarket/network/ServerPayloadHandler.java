package com.example.stepmarket.network;

import java.util.Optional;

import com.example.stepmarket.Money;
import com.example.stepmarket.Prices;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ServerPayloadHandler {
    public static void handleBuy(BuyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            Optional<Item> found = BuiltInRegistries.ITEM.getOptional(payload.item());
            if (found.isEmpty() || found.get() == Items.AIR) {
                return;
            }
            Item item = found.get();

            // Never trust the client: refuse creative/command-only items, clamp the amount,
            // and work out the price here.
            if (!Prices.isBuyable(item)) {
                player.displayClientMessage(
                        Component.literal("That item is not for sale.").withStyle(ChatFormatting.RED), true);
                return;
            }
            int count = Mth.clamp(payload.count(), 1, item.getDefaultMaxStackSize());
            long total = Prices.price(item) * count;

            if (Money.get(player) < total) {
                player.displayClientMessage(
                        Component.literal("Not enough money! You need $" + Money.format(total))
                                .withStyle(ChatFormatting.RED), true);
                return;
            }

            ItemStack stack = new ItemStack(item, count);
            Component name = stack.getHoverName();

            Money.add(player, -total, -1);
            player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                player.drop(stack, false); // inventory full: drop the rest at the player's feet
            }

            player.displayClientMessage(
                    Component.literal("Bought " + count + "x ").append(name)
                            .append(" for $" + Money.format(total))
                            .withStyle(ChatFormatting.GREEN), true);
        });
    }
}
