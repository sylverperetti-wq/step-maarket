package com.example.stepmarket;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;

/**
 * Base money per step for each block, before the market is applied.
 *
 * Rarer / harder blocks pay more. The formula uses block hardness, which lines up with the
 * numbers you asked for (dirt 5, stone 20) and puts wool well above grass:
 *
 *   hardness 0.5 (dirt)  -> $5
 *   hardness 1.5 (stone) -> $20
 *   hardness 0.8 (wool)  -> $9
 *   hardness 50 (obsidian) -> about $1,660
 *
 * Grass is pinned to $1. Precious materials get a multiplier on top.
 */
public final class StepValues {
    private static final Map<String, Long> OVERRIDES = Map.of(
            "grass_block", 1L,
            "dirt", 5L,
            "stone", 20L);

    private static final String[] KEYWORDS = {
            "netherite", "diamond", "emerald", "ancient_debris", "beacon", "gold", "lapis", "amethyst", "redstone" };
    private static final double[] MULTIPLIERS = {
            2.0, 4.0, 4.0, 3.0, 6.0, 3.0, 3.0, 2.0, 2.0 };

    private static final Map<Block, Long> CACHE = new ConcurrentHashMap<>();

    private StepValues() {}

    public static long baseValue(Block block) {
        return CACHE.computeIfAbsent(block, StepValues::compute);
    }

    /** Money earned for one step on this block while its color is at the given market percent. */
    public static long valuePerStep(Block block, int marketPercent) {
        double multiplier = 1.0 + marketPercent / 100.0;
        return Math.round(baseValue(block) * multiplier);
    }

    private static long compute(Block block) {
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        Long fixed = OVERRIDES.get(path);
        if (fixed != null) {
            return fixed;
        }

        float hardness = block.defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        double value;
        if (hardness < 0) {
            value = 2500; // unbreakable blocks
        } else {
            value = Math.max(1.0, 5.0 * Math.pow(Math.max(hardness, 0.05f) / 0.5, 1.26));
        }

        for (int i = 0; i < KEYWORDS.length; i++) {
            if (path.contains(KEYWORDS[i])) {
                value *= MULTIPLIERS[i];
                break;
            }
        }
        return Math.max(1L, Math.round(value));
    }
}
