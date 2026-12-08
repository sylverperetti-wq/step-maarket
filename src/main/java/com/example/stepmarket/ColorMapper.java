package com.example.stepmarket;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Decides which market color a block belongs to.
 *
 * 1. Blocks named after a dye color (green_wool, light_blue_concrete, red_sand...) use that color.
 * 2. Everything else uses the block's map color (the color it has on a map) and picks the
 *    nearest of the reference colors below. So grass and leaves are Green, dirt and wood are
 *    Brown, stone is Gray, netherrack is Red, and so on.
 *
 * Tweak the palette below if you want a block family to land in a different color.
 */
public final class ColorMapper {
    private record Entry(MarketColor color, int rgb) {}

    private static final List<Entry> PALETTE = new ArrayList<>();
    private static final Map<Block, MarketColor> CACHE = new ConcurrentHashMap<>();
    private static final MarketColor[] LONGEST_KEY_FIRST = MarketColor.VALUES.clone();

    private static void add(MarketColor color, int rgb) {
        PALETTE.add(new Entry(color, rgb));
    }

    static {
        Arrays.sort(LONGEST_KEY_FIRST, Comparator.comparingInt((MarketColor c) -> c.key.length()).reversed());

        for (MarketColor c : MarketColor.VALUES) {
            add(c, c.rgb);
        }

        // Extra reference colors taken from vanilla map colors.
        add(MarketColor.GREEN, 0x7FB238);      // grass
        add(MarketColor.GREEN, 0x007C00);      // leaves, plants
        add(MarketColor.GREEN, 0x667F33);
        add(MarketColor.LIME, 0x7FCC19);
        add(MarketColor.BROWN, 0x976D4D);      // dirt
        add(MarketColor.BROWN, 0x8F7748);      // oak wood
        add(MarketColor.BROWN, 0x815631);      // spruce / podzol
        add(MarketColor.BROWN, 0x664C33);
        add(MarketColor.GRAY, 0x707070);       // stone
        add(MarketColor.GRAY, 0x4C4C4C);
        add(MarketColor.GRAY, 0x646464);       // deepslate
        add(MarketColor.LIGHT_GRAY, 0xA7A7A7); // metal
        add(MarketColor.LIGHT_GRAY, 0x999999);
        add(MarketColor.RED, 0xFF0000);
        add(MarketColor.RED, 0x993333);
        add(MarketColor.RED, 0x700200);        // netherrack
        add(MarketColor.ORANGE, 0xD87F33);
        add(MarketColor.YELLOW, 0xE5E533);
        add(MarketColor.YELLOW, 0xF7E9A3);     // sand
        add(MarketColor.WHITE, 0xFFFFFF);
        add(MarketColor.WHITE, 0xFFFCF5);      // snow
        add(MarketColor.BLACK, 0x191919);
        add(MarketColor.BLACK, 0x000000);
        add(MarketColor.BLUE, 0x4040FF);
        add(MarketColor.BLUE, 0x334CB2);
        add(MarketColor.CYAN, 0x4C7F99);
        add(MarketColor.LIGHT_BLUE, 0x6699D8);
        add(MarketColor.LIGHT_BLUE, 0xA0A0FF); // ice
        add(MarketColor.LIGHT_BLUE, 0x4AEDD9); // diamond
        add(MarketColor.PURPLE, 0x7F3FB2);
        add(MarketColor.MAGENTA, 0xB24CD8);
        add(MarketColor.PINK, 0xF27FA5);
    }

    private ColorMapper() {}

    public static MarketColor colorOf(Block block) {
        return CACHE.computeIfAbsent(block, ColorMapper::compute);
    }

    private static MarketColor compute(Block block) {
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        for (MarketColor c : LONGEST_KEY_FIRST) {
            if (path.startsWith(c.key + "_")) {
                return c;
            }
        }

        int rgb = block.defaultMapColor().col;
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;

        MarketColor best = MarketColor.GRAY;
        long bestDist = Long.MAX_VALUE;
        for (Entry e : PALETTE) {
            int dr = r - ((e.rgb >> 16) & 0xFF);
            int dg = g - ((e.rgb >> 8) & 0xFF);
            int db = b - (e.rgb & 0xFF);
            long dist = (long) dr * dr + (long) dg * dg + (long) db * db;
            if (dist < bestDist) {
                bestDist = dist;
                best = e.color;
            }
        }
        return best;
    }
}
