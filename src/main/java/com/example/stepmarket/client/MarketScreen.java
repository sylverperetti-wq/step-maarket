package com.example.stepmarket.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.example.stepmarket.Money;
import com.example.stepmarket.Prices;
import com.example.stepmarket.network.BuyPayload;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The marketplace. Lists every item in the game, cheapest first, with a search box.
 * Click to buy one, Shift-click to buy a full stack. The server checks and charges the price.
 */
public class MarketScreen extends Screen {
    private static final int COLS = 9;
    private static final int ROWS = 5;
    private static final int CELL = 22;
    private static final int PER_PAGE = COLS * ROWS;

    private static List<Item> allItems;

    private final int panelWidth = COLS * CELL + 16;
    private final int panelHeight = ROWS * CELL + 84;

    private int left;
    private int top;
    private int page;
    private EditBox search;
    private List<Item> filtered = List.of();

    public MarketScreen() {
        super(Component.translatable("gui.stepmarket.title"));
    }

    private static List<Item> allItems() {
        if (allItems == null) {
            List<Item> list = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item != Items.AIR && Prices.isBuyable(item)) {
                    list.add(item);
                }
            }
            list.sort(Comparator.comparingLong(Prices::price)
                    .thenComparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
            allItems = list;
        }
        return allItems;
    }

    @Override
    protected void init() {
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        search = new EditBox(font, left + 8, top + 20, panelWidth - 16, 16,
                Component.translatable("gui.stepmarket.search"));
        search.setHint(Component.translatable("gui.stepmarket.search"));
        search.setResponder(text -> refilter());
        addRenderableWidget(search);

        addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1))
                .bounds(left + 8, top + panelHeight - 24, 20, 18).build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1))
                .bounds(left + panelWidth - 28, top + panelHeight - 24, 20, 18).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.stepmarket.open_graph"),
                button -> minecraft.setScreen(new GraphScreen()))
                .bounds(left + panelWidth / 2 - 30, top + panelHeight - 24, 60, 18).build());

        refilter();
    }

    private void refilter() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            filtered = allItems();
        } else {
            List<Item> result = new ArrayList<>();
            for (Item item : allItems()) {
                String id = BuiltInRegistries.ITEM.getKey(item).getPath();
                String name = item.getDefaultInstance().getHoverName().getString().toLowerCase(Locale.ROOT);
                if (id.contains(query) || name.contains(query)) {
                    result.add(item);
                }
            }
            filtered = result;
        }
        page = 0;
    }

    private int pageCount() {
        return Math.max(1, (filtered.size() + PER_PAGE - 1) / PER_PAGE);
    }

    private void changePage(int direction) {
        page = Math.floorMod(page + direction, pageCount());
    }

    private int gridLeft() {
        return left + 8;
    }

    private int gridTop() {
        return top + 44;
    }

    private Item itemAt(double mouseX, double mouseY) {
        int col = (int) Math.floor((mouseX - gridLeft()) / CELL);
        int row = (int) Math.floor((mouseY - gridTop()) / CELL);
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) {
            return null;
        }
        int index = page * PER_PAGE + row * COLS + col;
        return index < filtered.size() ? filtered.get(index) : null;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, 0xFF000000);
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xFF2B2B2B);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick); // background and widgets

        g.drawString(font, title, left + 8, top + 6, 0xFFFFFF, false);
        String balanceText = "$" + Money.format(ClientState.balance);
        g.drawString(font, balanceText, left + panelWidth - 8 - font.width(balanceText), top + 6, 0xFFE066, false);

        Item hovered = null;
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < filtered.size(); i++) {
            Item item = filtered.get(start + i);
            int x = gridLeft() + (i % COLS) * CELL;
            int y = gridTop() + (i / COLS) * CELL;

            g.fill(x, y, x + 20, y + 20, 0xFF555555);
            g.fill(x + 1, y + 1, x + 19, y + 19, 0xFF8B8B8B);
            if (Prices.price(item) > ClientState.balance) {
                g.fill(x + 1, y + 1, x + 19, y + 19, 0x55FF0000); // can't afford
            }
            if (mouseX >= x && mouseX < x + 20 && mouseY >= y && mouseY < y + 20) {
                hovered = item;
                g.fill(x + 1, y + 1, x + 19, y + 19, 0x80FFFFFF);
            }
            g.renderItem(item.getDefaultInstance(), x + 2, y + 2);
        }

        String pageText = (page + 1) + " / " + pageCount() + "   (" + filtered.size() + " items)";
        g.drawCenteredString(font, pageText, left + panelWidth / 2, top + panelHeight - 50, 0xCCCCCC);
        g.drawCenteredString(font, Component.translatable("gui.stepmarket.hint"),
                left + panelWidth / 2, top + panelHeight - 38, 0x888888);

        if (hovered != null) {
            ItemStack stack = hovered.getDefaultInstance();
            long price = Prices.price(hovered);
            boolean canAfford = price <= ClientState.balance;
            long stackPrice = price * hovered.getDefaultMaxStackSize();

            List<Component> lines = new ArrayList<>();
            lines.add(stack.getHoverName());
            lines.add(Component.literal("Price: $" + Money.format(price))
                    .withStyle(canAfford ? ChatFormatting.GREEN : ChatFormatting.RED));
            if (hovered.getDefaultMaxStackSize() > 1) {
                lines.add(Component.literal("Stack of " + hovered.getDefaultMaxStackSize() + ": $"
                        + Money.format(stackPrice)).withStyle(ChatFormatting.GRAY));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        Item item = itemAt(mouseX, mouseY);
        if (item != null && button == 0) {
            int count = hasShiftDown() ? item.getDefaultMaxStackSize() : 1;
            PacketDistributor.sendToServer(new BuyPayload(BuiltInRegistries.ITEM.getKey(item), count));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            changePage(scrollY > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Pressing the market key again closes the screen, unless you're typing in the search box.
        if (ModKeys.OPEN_MARKET.matches(keyCode, scanCode) && !search.isFocused()) {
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
