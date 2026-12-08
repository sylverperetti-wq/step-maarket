package com.example.stepmarket;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

/**
 * Marketplace prices and the list of items that can't be bought.
 * These prices are a heuristic, so tweak the tables to taste.
 * The client and server both call this, so they always agree.
 *
 * Order of rules: exact prices, spawn eggs / discs / templates, block items
 * (20x the block's step value), tool and armor tiers, then item rarity.
 */
public final class Prices {
    /** Command-only and creative-only items. They are hidden from the marketplace and refused by the server. */
    private static final Set<String> NOT_FOR_SALE = Set.of(
            "command_block", "chain_command_block", "repeating_command_block", "command_block_minecart",
            "structure_block", "structure_void", "jigsaw", "barrier", "light", "debug_stick",
            "knowledge_book", "bedrock", "end_portal_frame", "reinforced_deepslate", "spawner",
            "trial_spawner", "vault", "budding_amethyst", "petrified_oak_slab", "farmland",
            "frogspawn", "chorus_plant", "suspicious_sand", "suspicious_gravel");

    private static final Map<String, Long> FIXED = Map.ofEntries(
            Map.entry("netherite_ingot", 3000L), Map.entry("netherite_scrap", 1100L),
            Map.entry("diamond", 800L), Map.entry("emerald", 400L),
            Map.entry("gold_ingot", 120L), Map.entry("iron_ingot", 60L), Map.entry("copper_ingot", 25L),
            Map.entry("lapis_lazuli", 30L), Map.entry("redstone", 20L), Map.entry("coal", 15L),
            Map.entry("charcoal", 12L), Map.entry("quartz", 25L), Map.entry("amethyst_shard", 40L),
            Map.entry("echo_shard", 900L), Map.entry("nautilus_shell", 600L),
            Map.entry("heart_of_the_sea", 5000L), Map.entry("nether_star", 20000L),
            Map.entry("elytra", 15000L), Map.entry("totem_of_undying", 8000L),
            Map.entry("trident", 6000L), Map.entry("mace", 12000L),
            Map.entry("enchanted_golden_apple", 10000L), Map.entry("golden_apple", 400L),
            Map.entry("dragon_breath", 3000L), Map.entry("ender_pearl", 90L), Map.entry("ender_eye", 150L),
            Map.entry("blaze_rod", 70L), Map.entry("ghast_tear", 300L), Map.entry("shulker_shell", 1200L),
            Map.entry("wither_skeleton_skull", 8000L), Map.entry("dragon_head", 12000L),
            Map.entry("beacon", 30000L), Map.entry("conduit", 15000L), Map.entry("end_crystal", 3000L),
            Map.entry("experience_bottle", 500L), Map.entry("enchanted_book", 700L),
            Map.entry("wind_charge", 100L), Map.entry("breeze_rod", 400L),
            Map.entry("trial_key", 600L), Map.entry("ominous_trial_key", 900L), Map.entry("ominous_bottle", 700L),
            Map.entry("goat_horn", 500L), Map.entry("heavy_core", 8000L));

    private static final String[] TIER_PREFIXES = {
            "netherite_", "diamond_", "golden_", "iron_", "chainmail_", "stone_", "leather_", "wooden_", "turtle_" };
    private static final long[] TIER_PRICES = {
            4000L, 900L, 160L, 130L, 110L, 45L, 30L, 20L, 250L };

    private static final Map<Item, Long> CACHE = new ConcurrentHashMap<>();

    private Prices() {}

    /**
     * True if the item can be bought. Command blocks, structure blocks, spawners, spawn eggs,
     * infested blocks and other items you can't get in survival are not for sale.
     */
    public static boolean isBuyable(Item item) {
        if (item == Items.AIR) {
            return false;
        }
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (NOT_FOR_SALE.contains(path)) {
            return false;
        }
        return !(path.endsWith("_spawn_egg") || path.startsWith("infested_") || path.startsWith("test_"));
    }

    public static long price(Item item) {
        return CACHE.computeIfAbsent(item, Prices::compute);
    }

    private static long compute(Item item) {
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();

        Long fixed = FIXED.get(path);
        if (fixed != null) {
            return fixed;
        }
        if (path.startsWith("music_disc_")) {
            return 1500L;
        }
        if (path.endsWith("smithing_template")) {
            return path.contains("netherite") ? 5000L : 900L;
        }
        if (path.endsWith("pottery_sherd")) {
            return 150L;
        }
        if (path.endsWith("banner_pattern")) {
            return 200L;
        }

        if (item instanceof BlockItem blockItem) {
            return Math.max(10L, StepValues.baseValue(blockItem.getBlock()) * 20L);
        }

        for (int i = 0; i < TIER_PREFIXES.length; i++) {
            if (path.startsWith(TIER_PREFIXES[i])) {
                return TIER_PRICES[i];
            }
        }

        Rarity rarity = item.getDefaultInstance().getRarity();
        return switch (rarity) {
            case COMMON -> 40L;
            case UNCOMMON -> 300L;
            case RARE -> 1500L;
            case EPIC -> 7000L;
        };
    }
}
