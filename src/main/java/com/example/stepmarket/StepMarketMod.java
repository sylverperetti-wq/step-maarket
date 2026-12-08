package com.example.stepmarket;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(StepMarketMod.MODID)
public class StepMarketMod {
    public static final String MODID = "stepmarket";

    /** The market changes every 30 seconds (20 ticks per second). */
    public static final int UPDATE_TICKS = 30 * 20;

    /** Market percentages are clamped to [-MAX_PERCENT, +MAX_PERCENT]. */
    public static final int MAX_PERCENT = 1000;

    public StepMarketMod(IEventBus modEventBus) {
        ModAttachments.ATTACHMENTS.register(modEventBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
