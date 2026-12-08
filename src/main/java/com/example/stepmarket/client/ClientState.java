package com.example.stepmarket.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.example.stepmarket.MarketColor;
import com.example.stepmarket.StepMarketMod;

/** What the client knows. Plain data only (no Minecraft client classes), updated by server packets. */
public final class ClientState {
    private static final int N = MarketColor.VALUES.length;

    public static long balance;

    /** The most recent change to the balance, shown briefly next to the counter. */
    public static long lastDelta;
    public static int lastColor = -1;
    public static int lastDeltaAge = Integer.MAX_VALUE / 2;

    public static final int[] PERCENTS = new int[N];
    public static int ticksLeft = StepMarketMod.UPDATE_TICKS;

    /** Price history for the graph: one row of N percents per market update, oldest first. */
    public static final List<int[]> HISTORY = new ArrayList<>();

    private ClientState() {}

    public static void applyMoney(long newBalance, long delta, int colorOrdinal) {
        balance = newBalance;
        if (delta != 0L) {
            lastDelta = delta;
            lastColor = colorOrdinal;
            lastDeltaAge = 0;
        }
    }

    public static void applyMarket(List<Integer> percents, int ticks, List<Integer> historyFlat) {
        for (int i = 0; i < N && i < percents.size(); i++) {
            PERCENTS[i] = percents.get(i);
        }
        ticksLeft = ticks;

        HISTORY.clear();
        int rows = historyFlat.size() / N;
        for (int r = 0; r < rows; r++) {
            int[] row = new int[N];
            for (int c = 0; c < N; c++) {
                row[c] = historyFlat.get(r * N + c);
            }
            HISTORY.add(row);
        }
    }

    public static void tick() {
        if (lastDeltaAge < Integer.MAX_VALUE / 2) {
            lastDeltaAge++;
        }
        if (ticksLeft > 0) {
            ticksLeft--;
        }
    }

    public static void reset() {
        balance = 0L;
        lastDelta = 0L;
        lastColor = -1;
        lastDeltaAge = Integer.MAX_VALUE / 2;
        Arrays.fill(PERCENTS, 0);
        HISTORY.clear();
        ticksLeft = StepMarketMod.UPDATE_TICKS;
    }
}
