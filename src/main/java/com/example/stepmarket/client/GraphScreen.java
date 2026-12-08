package com.example.stepmarket.client;

import java.util.ArrayList;
import java.util.List;

import com.example.stepmarket.MarketColor;
import com.example.stepmarket.MarketData;
import com.example.stepmarket.StepMarketMod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Line graph of every color's market percent over the last 30 minutes (one point per 30-second update).
 * Click a color in the list on the right to show or hide its line. The list also shows each color's
 * current percent and how often that color moves.
 */
public class GraphScreen extends Screen {
    private static final int W = 360;
    private static final int H = 220;
    private static final int PLOT_W = 230;
    private static final int PLOT_H = 150;

    /** Which colors are drawn. Kept between openings so your choice sticks. */
    private static final boolean[] VISIBLE = new boolean[MarketColor.VALUES.length];
    private static boolean initialized;

    private int left;
    private int top;

    public GraphScreen() {
        super(Component.translatable("gui.stepmarket.graph_title"));
        if (!initialized) {
            java.util.Arrays.fill(VISIBLE, true);
            initialized = true;
        }
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;

        addRenderableWidget(Button.builder(Component.translatable("gui.stepmarket.show_all"), b ->
                java.util.Arrays.fill(VISIBLE, true)).bounds(left + 8, top + H - 24, 60, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.stepmarket.hide_all"), b ->
                java.util.Arrays.fill(VISIBLE, false)).bounds(left + 72, top + H - 24, 60, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.stepmarket.open_market"), b ->
                minecraft.setScreen(new MarketScreen())).bounds(left + W - 108, top + H - 24, 100, 16).build());
    }

    private int plotLeft() {
        return left + 36;
    }

    private int plotTop() {
        return top + 24;
    }

    private int listLeft() {
        return left + 36 + PLOT_W + 10;
    }

    private int rowAt(double mouseX, double mouseY) {
        int lx = listLeft();
        int ly = plotTop();
        if (mouseX < lx || mouseX >= lx + 84 || mouseY < ly) {
            return -1;
        }
        int row = (int) ((mouseY - ly) / 9);
        return row >= 0 && row < MarketColor.VALUES.length ? row : -1;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF000000);
        g.fill(left, top, left + W, top + H, 0xFF2B2B2B);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        g.drawString(font, title, left + 8, top + 7, 0xFFFFFF, false);
        String countdown = "Next change in " + ((ClientState.ticksLeft + 19) / 20) + "s";
        g.drawString(font, countdown, left + W - 8 - font.width(countdown), top + 7, 0xAAAAAA, false);

        int px = plotLeft();
        int py = plotTop();
        g.fill(px, py, px + PLOT_W, py + PLOT_H, 0xFF151515);

        int max = StepMarketMod.MAX_PERCENT;
        // Gridlines and labels every 500%, with 0% drawn brighter.
        for (int v = -max; v <= max; v += 500) {
            int y = valueToY(v, py, max);
            g.fill(px, y, px + PLOT_W, y + 1, v == 0 ? 0xFF888888 : 0xFF3A3A3A);
            String label = (v > 0 ? "+" : "") + v;
            g.drawString(font, label, px - 4 - font.width(label), y - 4, 0xFF999999, false);
        }

        List<int[]> history = ClientState.HISTORY;
        int points = history.size();
        if (points < 2) {
            g.drawCenteredString(font, Component.translatable("gui.stepmarket.no_data"),
                    px + PLOT_W / 2, py + PLOT_H / 2 - 4, 0x888888);
        } else {
            int hoverRow = rowAt(mouseX, mouseY);
            // Draw the hovered color last so it sits on top.
            for (int pass = 0; pass < 2; pass++) {
                for (int c = 0; c < MarketColor.VALUES.length; c++) {
                    boolean isHover = c == hoverRow;
                    if (!VISIBLE[c] || (pass == 0) == isHover) {
                        continue;
                    }
                    drawLine(g, history, c, px, py, max, points, isHover);
                }
            }
        }

        String left30 = "30 min ago";
        g.drawString(font, left30, px, py + PLOT_H + 3, 0xFF777777, false);
        g.drawString(font, "now", px + PLOT_W - font.width("now"), py + PLOT_H + 3, 0xFF777777, false);

        drawColorList(g, mouseX, mouseY);
    }

    private void drawLine(GuiGraphics g, List<int[]> history, int color, int px, int py, int max, int points,
            boolean thick) {
        int argb = 0xFF000000 | MarketColor.VALUES[color].rgb;
        int prevX = 0;
        int prevY = 0;
        for (int i = 0; i < points; i++) {
            int x = px + (int) Math.round((double) i * (PLOT_W - 1) / (MarketData.HISTORY_MAX - 1.0)
                    + (MarketData.HISTORY_MAX - points) * (PLOT_W - 1) / (MarketData.HISTORY_MAX - 1.0));
            int y = valueToY(history.get(i)[color], py, max);
            if (i > 0) {
                segment(g, prevX, prevY, x, y, argb, thick);
            }
            prevX = x;
            prevY = y;
        }
        // Mark the newest point.
        g.fill(prevX - 1, prevY - 1, prevX + 2, prevY + 2, argb);
    }

    /** Draws a line between two points using small filled squares (works the same on every GUI scale). */
    private void segment(GuiGraphics g, int x0, int y0, int x1, int y1, int argb, boolean thick) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            steps = 1;
        }
        for (int s = 0; s <= steps; s++) {
            int x = x0 + (x1 - x0) * s / steps;
            int y = y0 + (y1 - y0) * s / steps;
            g.fill(x, y, x + (thick ? 2 : 1), y + (thick ? 2 : 1), argb);
        }
    }

    private int valueToY(int value, int plotTop, int max) {
        double t = (max - value) / (2.0 * max); // +max at the top, -max at the bottom
        return plotTop + (int) Math.round(t * (PLOT_H - 1));
    }

    private void drawColorList(GuiGraphics g, int mouseX, int mouseY) {
        int lx = listLeft();
        int ly = plotTop();
        int hovered = rowAt(mouseX, mouseY);
        for (int c = 0; c < MarketColor.VALUES.length; c++) {
            MarketColor color = MarketColor.VALUES[c];
            int y = ly + c * 9;
            if (c == hovered) {
                g.fill(lx - 2, y - 1, lx + 86, y + 8, 0x40FFFFFF);
            }
            int swatch = VISIBLE[c] ? 0xFF000000 | color.rgb : 0xFF444444;
            g.fill(lx, y, lx + 7, y + 7, 0xFF000000);
            g.fill(lx + 1, y + 1, lx + 6, y + 6, swatch);

            int percent = ClientState.PERCENTS[c];
            int textColor = percent > 0 ? 0xFF55FF55 : percent < 0 ? 0xFFFF5555 : 0xFFAAAAAA;
            if (!VISIBLE[c]) {
                textColor = 0xFF666666;
            }
            String text = shortName(color) + " " + MarketData.formatPercent(percent);
            g.drawString(font, text, lx + 10, y, textColor, false);
        }
        g.drawString(font, Component.translatable("gui.stepmarket.graph_hint"), left + 8, top + H - 38, 0xFF777777, false);

        if (hovered >= 0) {
            MarketColor color = MarketColor.VALUES[hovered];
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(color.displayName).withStyle(style -> style.withColor(color.rgb)));
            tip.add(Component.literal("Now: " + MarketData.formatPercent(ClientState.PERCENTS[hovered])));
            double chance = com.example.stepmarket.ColorWeights.share(color) * 100.0;
            tip.add(Component.literal(String.format("Moves in about %.0f%% of picks", chance)));
            g.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    private static String shortName(MarketColor color) {
        return switch (color) {
            case LIGHT_BLUE -> "Lt Blue";
            case LIGHT_GRAY -> "Lt Gray";
            default -> color.displayName;
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int row = rowAt(mouseX, mouseY);
        if (row >= 0 && button == 0) {
            VISIBLE[row] = !VISIBLE[row];
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeys.OPEN_GRAPH.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
