package com.example.stepmarket.client;

import java.util.ArrayList;
import java.util.List;

import com.example.stepmarket.MarketColor;
import com.example.stepmarket.MarketData;
import com.example.stepmarket.Money;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** The money counter and market ticker in the top-left corner. */
public final class MoneyHud {
    private static final int MAX_LINES_PER_SIDE = 4;

    private MoneyHud() {}

    public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) {
            return;
        }
        Font font = mc.font;

        // Work out which colors to list: the biggest gainers, then the biggest losers.
        List<Integer> gainers = new ArrayList<>();
        List<Integer> losers = new ArrayList<>();
        for (int i = 0; i < MarketColor.VALUES.length; i++) {
            if (ClientState.PERCENTS[i] > 0) {
                gainers.add(i);
            } else if (ClientState.PERCENTS[i] < 0) {
                losers.add(i);
            }
        }
        gainers.sort((a, b) -> Integer.compare(ClientState.PERCENTS[b], ClientState.PERCENTS[a]));
        losers.sort((a, b) -> Integer.compare(ClientState.PERCENTS[a], ClientState.PERCENTS[b]));
        int gainerLines = Math.min(MAX_LINES_PER_SIDE, gainers.size());
        int loserLines = Math.min(MAX_LINES_PER_SIDE, losers.size());
        int lineCount = Math.max(1, gainerLines + loserLines);

        String balanceText = "$" + Money.format(ClientState.balance);
        int balanceWidth = (int) (font.width(balanceText) * 1.5f);
        int panelWidth = Math.max(130, balanceWidth + 70);
        int panelHeight = 14 + 14 + lineCount * 10 + 2;

        int x = 8;
        int y = 8;
        g.fill(x - 4, y - 4, x + panelWidth, y + panelHeight, 0x99000000);

        // Balance, drawn at 1.5x size.
        g.pose().pushPose();
        g.pose().scale(1.5f, 1.5f, 1.0f);
        g.drawString(font, balanceText, (int) (x / 1.5f), (int) (y / 1.5f), 0xFFE066, true);
        g.pose().popPose();

        // The last change, fading out after about 4 seconds.
        int age = ClientState.lastDeltaAge;
        if (age < 80 && ClientState.lastDelta != 0L) {
            int alpha = age < 50 ? 255 : 255 * (80 - age) / 30;
            if (alpha > 10) {
                boolean gain = ClientState.lastDelta > 0;
                String deltaText = (gain ? "+$" : "-$") + Money.format(Math.abs(ClientState.lastDelta));
                int rgb = gain ? 0x55FF55 : 0xFF5555;
                int dx = x + balanceWidth + 8;
                if (ClientState.lastColor >= 0 && ClientState.lastColor < MarketColor.VALUES.length) {
                    drawSwatch(g, dx, y + 2, MarketColor.VALUES[ClientState.lastColor].rgb, alpha);
                    dx += 11;
                }
                g.drawString(font, deltaText, dx, y + 2, (alpha << 24) | rgb, true);
            }
        }

        // Countdown to the next market change.
        int seconds = (ClientState.ticksLeft + 19) / 20;
        g.drawString(font, "Market changes in " + seconds + "s", x, y + 15, 0xAAAAAA, false);

        // Market list.
        int ly = y + 28;
        if (gainerLines + loserLines == 0) {
            g.drawString(font, "Market is calm", x, ly, 0x888888, false);
            return;
        }
        for (int n = 0; n < gainerLines; n++) {
            drawMarketLine(g, font, x, ly, gainers.get(n), 0x55FF55);
            ly += 10;
        }
        for (int n = 0; n < loserLines; n++) {
            drawMarketLine(g, font, x, ly, losers.get(n), 0xFF5555);
            ly += 10;
        }
    }

    private static void drawMarketLine(GuiGraphics g, Font font, int x, int y, int colorIndex, int textRgb) {
        MarketColor color = MarketColor.VALUES[colorIndex];
        drawSwatch(g, x, y, color.rgb, 255);
        String text = color.displayName + " " + MarketData.formatPercent(ClientState.PERCENTS[colorIndex]);
        g.drawString(font, text, x + 11, y, 0xFF000000 | textRgb, false);
    }

    private static void drawSwatch(GuiGraphics g, int x, int y, int rgb, int alpha) {
        g.fill(x - 1, y - 1, x + 8, y + 8, (alpha << 24));
        g.fill(x, y, x + 7, y + 7, (alpha << 24) | rgb);
    }
}
