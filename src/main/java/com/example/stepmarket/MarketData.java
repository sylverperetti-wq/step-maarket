package com.example.stepmarket;

import java.util.ArrayList;
import java.util.List;

import com.example.stepmarket.network.MarketSyncPayload;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The market: one percentage per color, plus a history for the graph. Saved with the world.
 *
 * A step is paid as  base * (1 + percent / 100).
 *   +100%  -> double pay
 *   +1000% -> 11x pay
 *   -100%  -> nothing
 *   -1000% -> -9x, which takes money away
 *
 * Every 30 seconds:
 *   1. all colors drift 8% back toward 0%, so nothing stays extreme forever
 *   2. one color rises and a different color falls. The colors are picked at random, but
 *      colors made of common blocks (green: grass) are picked far more often than colors
 *      made of rare blocks (magenta). See ColorWeights.
 *   3. moves are usually 100..400%, sometimes a big 400..1000% spike
 * Everything is clamped to [-1000%, +1000%].
 */
public class MarketData extends SavedData {
    public static final int HISTORY_MAX = 60; // 60 updates = 30 minutes of graph

    private static final String NAME = "stepmarket_market";
    private static final int N = MarketColor.VALUES.length;

    private final int[] percent = new int[N];
    private final List<int[]> history = new ArrayList<>();
    private int ticksLeft = StepMarketMod.UPDATE_TICKS;

    public MarketData() {
        history.add(percent.clone());
    }

    public static MarketData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(MarketData::new, MarketData::load, null), NAME);
    }

    public static MarketData load(CompoundTag tag, HolderLookup.Provider registries) {
        MarketData data = new MarketData();
        int[] saved = tag.getIntArray("percent");
        System.arraycopy(saved, 0, data.percent, 0, Math.min(saved.length, N));

        int[] flat = tag.getIntArray("history");
        int rows = flat.length / N;
        if (rows > 0) {
            data.history.clear();
            for (int r = Math.max(0, rows - HISTORY_MAX); r < rows; r++) {
                int[] row = new int[N];
                System.arraycopy(flat, r * N, row, 0, N);
                data.history.add(row);
            }
        } else {
            data.history.clear();
            data.history.add(data.percent.clone());
        }

        int left = tag.getInt("ticksLeft");
        if (left > 0) {
            data.ticksLeft = left;
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putIntArray("percent", percent);
        int[] flat = new int[history.size() * N];
        for (int r = 0; r < history.size(); r++) {
            System.arraycopy(history.get(r), 0, flat, r * N, N);
        }
        tag.putIntArray("history", flat);
        tag.putInt("ticksLeft", ticksLeft);
        return tag;
    }

    public int percent(MarketColor color) {
        return percent[color.ordinal()];
    }

    public int getTicksLeft() {
        return ticksLeft;
    }

    public List<Integer> snapshot() {
        List<Integer> list = new ArrayList<>(N);
        for (int p : percent) {
            list.add(p);
        }
        return list;
    }

    public List<Integer> historyFlat() {
        List<Integer> out = new ArrayList<>(history.size() * N);
        for (int[] row : history) {
            for (int value : row) {
                out.add(value);
            }
        }
        return out;
    }

    public MarketSyncPayload syncPayload() {
        return new MarketSyncPayload(snapshot(), ticksLeft, historyFlat());
    }

    /** Counts down one tick. Returns true when it is time for a market update. */
    public boolean tickDown() {
        ticksLeft--;
        return ticksLeft <= 0;
    }

    public Change update(RandomSource random) {
        for (int i = 0; i < N; i++) {
            percent[i] = Math.round(percent[i] * 0.92f);
        }

        double[] weights = ColorWeights.shares();
        int up = pickWeighted(random, weights, -1);
        int down = pickWeighted(random, weights, up);

        percent[up] = clamp(percent[up] + jump(random));
        percent[down] = clamp(percent[down] - jump(random));

        history.add(percent.clone());
        while (history.size() > HISTORY_MAX) {
            history.remove(0);
        }

        ticksLeft = StepMarketMod.UPDATE_TICKS;
        return new Change(MarketColor.VALUES[up], percent[up], MarketColor.VALUES[down], percent[down]);
    }

    /** Picks an index with probability proportional to its weight, never returning {@code exclude}. */
    private static int pickWeighted(RandomSource random, double[] weights, int exclude) {
        double total = 0;
        for (int i = 0; i < weights.length; i++) {
            if (i != exclude) {
                total += weights[i];
            }
        }
        double roll = random.nextDouble() * total;
        int last = 0;
        for (int i = 0; i < weights.length; i++) {
            if (i == exclude) {
                continue;
            }
            last = i;
            roll -= weights[i];
            if (roll <= 0) {
                return i;
            }
        }
        return last;
    }

    private static int jump(RandomSource random) {
        if (random.nextFloat() < 0.2f) {
            return 400 + random.nextInt(601); // big spike: 400..1000
        }
        return 100 + random.nextInt(301);     // normal move: 100..400
    }

    private static int clamp(int value) {
        return Mth.clamp(value, -StepMarketMod.MAX_PERCENT, StepMarketMod.MAX_PERCENT);
    }

    public static String formatPercent(int percent) {
        return (percent > 0 ? "+" : "") + percent + "%";
    }

    /** What changed in one update, used for the chat announcement. */
    public record Change(MarketColor up, int upPercent, MarketColor down, int downPercent) {
        public Component toMessage() {
            MutableComponent message = Component.literal("[Market] ").withStyle(ChatFormatting.GOLD);
            message.append(coloredName(up));
            message.append(Component.literal(" rises to " + formatPercent(upPercent)).withStyle(ChatFormatting.GREEN));
            message.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            message.append(coloredName(down));
            message.append(Component.literal(" falls to " + formatPercent(downPercent)).withStyle(ChatFormatting.RED));
            return message;
        }

        private static Component coloredName(MarketColor color) {
            return Component.literal(color.displayName).withStyle(style -> style.withColor(color.rgb));
        }
    }
}
