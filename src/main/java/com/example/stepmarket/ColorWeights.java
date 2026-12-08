package com.example.stepmarket;

import java.util.Map;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * How often each color moves in the market.
 *
 * A color's weight is the sum of how common its blocks are. A block counts for more the cheaper
 * it is (cheap per-step value means a common block), plus a bonus for blocks that are everywhere
 * in the world such as grass and stone. So Green (grass, leaves, plants) gets picked for market
 * moves far more often than Magenta (a few dyed blocks).
 *
 * The weights are used when the market picks which color rises and which one falls each update.
 * Every color keeps a small floor so even the rarest color can still move occasionally.
 */
public final class ColorWeights {
    private static final Map<String, Double> EVERYWHERE = Map.ofEntries(
            Map.entry("grass_block", 60.0),
            Map.entry("stone", 60.0),
            Map.entry("dirt", 40.0),
            Map.entry("deepslate", 40.0),
            Map.entry("netherrack", 40.0),
            Map.entry("sand", 25.0),
            Map.entry("gravel", 15.0),
            Map.entry("oak_leaves", 10.0),
            Map.entry("snow_block", 10.0),
            Map.entry("water_bucket", 0.0));

    private static final double FLOOR_FRACTION = 0.02; // of the biggest weight

    private static double[] shares;

    private ColorWeights() {}

    /** Probability-style weights that sum to 1, indexed by MarketColor ordinal. */
    public static synchronized double[] shares() {
        if (shares == null) {
            shares = compute();
        }
        return shares;
    }

    public static double share(MarketColor color) {
        return shares()[color.ordinal()];
    }

    private static double[] compute() {
        double[] weights = new double[MarketColor.VALUES.length];

        for (Block block : BuiltInRegistries.BLOCK) {
            Item item = block.asItem();
            if (item == Items.AIR || !Prices.isBuyable(item)) {
                continue; // technical blocks and creative-only blocks don't count
            }
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
            double weight = 1.0 / StepValues.baseValue(block);
            weight += EVERYWHERE.getOrDefault(path, 0.0);
            weights[ColorMapper.colorOf(block).ordinal()] += weight;
        }

        double max = 0;
        for (double w : weights) {
            max = Math.max(max, w);
        }
        double floor = Math.max(max * FLOOR_FRACTION, 0.01);
        double sum = 0;
        for (int i = 0; i < weights.length; i++) {
            weights[i] = Math.max(weights[i], floor);
            sum += weights[i];
        }
        for (int i = 0; i < weights.length; i++) {
            weights[i] /= sum;
        }
        return weights;
    }
}
