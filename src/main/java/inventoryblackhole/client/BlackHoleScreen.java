package inventoryblackhole.client;

import inventoryblackhole.BlackHoleData;
import inventoryblackhole.BlackHoleLayout;
import inventoryblackhole.BlackHoleMenu;
import inventoryblackhole.BlackHoleTier;
import inventoryblackhole.FilterEditPayload;
import inventoryblackhole.FilterEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlackHoleScreen extends AbstractContainerScreen<BlackHoleMenu> {
    private static final int VALID = 0xFF55FF55;
    private static final int INVALID = 0xFFFF5555;
    private static final Map<String, List<Item>> MOD_ITEMS = new HashMap<>();

    private enum Status { NONE, VALID, INVALID }

    private final BlackHoleLayout layout;
    private final BlackHoleTier tier;
    private EditBox textBox;
    private Button checkButton;
    private Button toggleButton;
    private int selected;
    private int scroll;
    private boolean draggingScrollbar;
    private Status status = Status.NONE;

    public BlackHoleScreen(BlackHoleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.tier = menu.tier();
        this.layout = BlackHoleLayout.of(tier);
        this.imageWidth = layout.width();
        this.imageHeight = layout.height();
        this.inventoryLabelY = layout.inventoryLabelY();
    }

    @Override
    protected void init() {
        super.init();
        int boxWidth = imageWidth - 16 - 22 - 12;
        textBox = new EditBox(font, leftPos + 8, topPos + layout.textY(), boxWidth, 16,
                Component.translatable("gui.inventory_black_hole.text"));
        textBox.setMaxLength(256);
        textBox.setResponder(text -> setStatus(Status.NONE));
        addRenderableWidget(textBox);
        checkButton = addRenderableWidget(Button.builder(Component.literal("✔"), b -> check())
                .bounds(leftPos + 8 + boxWidth + 2, topPos + layout.textY(), 20, 16)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                        Component.translatable("gui.inventory_black_hole.check")))
                .build());
        toggleButton = addRenderableWidget(Button.builder(toggleLabel(), b -> toggle())
                .bounds(leftPos + imageWidth - 8 - 36, topPos + 3, 36, 12)
                .build());
        select(selected);
    }

    private BlackHoleData data() {
        return menu.data();
    }

    private Component toggleLabel() {
        return data().enabled()
                ? Component.translatable("gui.inventory_black_hole.on").withStyle(ChatFormatting.GREEN)
                : Component.translatable("gui.inventory_black_hole.off").withStyle(ChatFormatting.RED);
    }

    private void toggle() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BlackHoleMenu.BUTTON_TOGGLE);
        }
    }

    private void send(int index, int action, String text) {
        PacketDistributor.sendToServer(new FilterEditPayload(menu.containerId, index, action, text));
    }

    private void setStatus(Status s) {
        status = s;
        textBox.setTextColor(s == Status.INVALID ? INVALID : 0xFFE0E0E0);
    }

    private void select(int index) {
        selected = Math.max(0, Math.min(index, tier.filterSlots() - 1));
        FilterEntry entry = data().get(selected);
        textBox.setValue(entry.isText() ? entry.displayText() : "");
        Component hint = Component.translatable("gui.inventory_black_hole.hint", selected + 1);
        int room = textBox.getInnerWidth();
        if (font.width(hint) > room) hint = Component.translatable("gui.inventory_black_hole.text");
        if (font.width(hint) > room) hint = Component.literal(font.plainSubstrByWidth(hint.getString(), room - font.width("…")) + "…");
        textBox.setHint(hint.copy().withStyle(ChatFormatting.DARK_GRAY));
        setStatus(entry.isText() ? Status.VALID : Status.NONE);
        ensureVisible(selected);
    }

    private void ensureVisible(int index) {
        int row = index / layout.columns();
        if (row < scroll) scroll = row;
        if (row >= scroll + layout.visibleRows()) scroll = row - layout.visibleRows() + 1;
    }

    private void check() {
        var parsed = FilterEntry.parseTyped(textBox.getValue());
        if (parsed.isPresent()) {
            send(selected, BlackHoleMenu.ACTION_TEXT, textBox.getValue());
            textBox.setValue(parsed.get().displayText());
            setStatus(Status.VALID);
            textBox.setFocused(false);
            setFocused(null);
        } else {
            setFocused(textBox);
            textBox.setFocused(true);
            textBox.moveCursorToEnd(false);
            setStatus(Status.INVALID);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        toggleButton.setMessage(toggleLabel());
    }

    private int cellAt(double mx, double my) {
        int gx = leftPos + layout.gridX();
        int gy = topPos + layout.gridY();
        if (mx < gx || my < gy) return -1;
        int col = (int) ((mx - gx) / 18);
        int row = (int) ((my - gy) / 18);
        if (col >= layout.columns() || row >= layout.visibleRows()) return -1;
        int index = (row + scroll) * layout.columns() + col;
        return index < tier.filterSlots() ? index : -1;
    }

    private boolean overScrollbar(double mx, double my) {
        if (!layout.scrolls()) return false;
        int x = leftPos + layout.scrollbarX();
        int y = topPos + layout.gridY();
        return mx >= x && mx < x + BlackHoleLayout.SCROLLBAR_WIDTH && my >= y && my < y + layout.visibleRows() * 18;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cell = cellAt(mx, my);
        if (cell >= 0) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                send(cell, BlackHoleMenu.ACTION_CLEAR, "");
                if (cell == selected) {
                    textBox.setValue("");
                    setStatus(Status.NONE);
                }
            } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                ItemStack carried = menu.getCarried();
                if (!carried.isEmpty()) {
                    send(cell, BlackHoleMenu.ACTION_TEACH, "");
                    selected = cell;
                    textBox.setValue("");
                    setStatus(Status.NONE);
                } else {
                    select(cell);
                    setFocused(textBox);
                    textBox.setFocused(true);
                }
            }
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && overScrollbar(mx, my)) {
            draggingScrollbar = true;
            scrollTo(my);
            return true;
        }
        if (textBox.isFocused() && !textBox.isMouseOver(mx, my)) textBox.setFocused(false);
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingScrollbar) {
            scrollTo(my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mx, my, button);
    }

    private int maxScroll() {
        return Math.max(0, layout.rows() - layout.visibleRows());
    }

    private void scrollTo(double my) {
        double top = topPos + layout.gridY() + 7.5;
        double span = layout.visibleRows() * 18 - 15;
        double f = Math.max(0, Math.min(1, (my - top) / span));
        scroll = (int) Math.round(f * maxScroll());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (layout.scrolls() && sy != 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(sy)));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (textBox.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                check();
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(key, scan, mods);
            // swallow typed keys so e and hotbar keys stay in the box
            return textBox.keyPressed(key, scan, mods) || textBox.canConsumeInput() || super.keyPressed(key, scan, mods);
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        panel(g, leftPos, topPos, imageWidth, imageHeight);
        int gx = leftPos + layout.gridX();
        int gy = topPos + layout.gridY();
        for (int row = 0; row < layout.visibleRows(); row++) {
            for (int col = 0; col < layout.columns(); col++) {
                int index = (row + scroll) * layout.columns() + col;
                if (index >= tier.filterSlots()) continue;
                slot(g, gx + col * 18, gy + row * 18);
            }
        }
        if (layout.scrolls()) {
            int sx = leftPos + layout.scrollbarX();
            int h = layout.visibleRows() * 18;
            inset(g, sx, gy, BlackHoleLayout.SCROLLBAR_WIDTH, h);
            int knobH = 15;
            int knobY = gy + 1 + (maxScroll() == 0 ? 0 : (h - 2 - knobH) * scroll / maxScroll());
            raised(g, sx + 1, knobY, BlackHoleLayout.SCROLLBAR_WIDTH - 2, knobH);
        }
        for (Slotish s : inventorySlots()) slot(g, leftPos + s.x - 1, topPos + s.y - 1);
    }

    private record Slotish(int x, int y) { }

    private List<Slotish> inventorySlots() {
        List<Slotish> list = new ArrayList<>();
        for (var s : menu.slots) list.add(new Slotish(s.x, s.y));
        return list;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        renderGrid(g, mx, my);
        if (status != Status.NONE) {
            int x = checkButton.getX() + checkButton.getWidth() + 3;
            int y = checkButton.getY() + 4;
            g.drawString(font, status == Status.VALID ? "✔" : "✘", x, y, status == Status.VALID ? VALID : INVALID);
        }
        renderTooltip(g, mx, my);
        renderGridTooltip(g, mx, my);
    }

    private void renderGrid(GuiGraphics g, int mx, int my) {
        int gx = leftPos + layout.gridX();
        int gy = topPos + layout.gridY();
        BlackHoleData data = data();
        int hovered = cellAt(mx, my);
        for (int row = 0; row < layout.visibleRows(); row++) {
            for (int col = 0; col < layout.columns(); col++) {
                int index = (row + scroll) * layout.columns() + col;
                if (index >= tier.filterSlots()) continue;
                int x = gx + col * 18;
                int y = gy + row * 18;
                FilterEntry entry = data.get(index);
                ItemStack icon = iconFor(entry);
                if (!icon.isEmpty()) g.renderItem(icon, x + 1, y + 1);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200); // above item models
                if (entry.kind() == FilterEntry.Kind.TAG) g.drawString(font, "#", x + 1, y + 1, 0xFFFFFF55);
                if (entry.kind() == FilterEntry.Kind.MOD) g.drawString(font, "@", x + 1, y + 1, 0xFF55FFFF);
                if (entry.isText()) g.drawString(font, "✔", x + 11, y + 10, VALID);
                if (index == selected) outline(g, x, y, 18, 18, 0xFFFFD040);
                if (index == hovered) g.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
                g.pose().popPose();
            }
        }
    }

    private void renderGridTooltip(GuiGraphics g, int mx, int my) {
        int cell = cellAt(mx, my);
        if (cell < 0 || !menu.getCarried().isEmpty()) return;
        FilterEntry entry = data().get(cell);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.inventory_black_hole.slot", cell + 1));
        switch (entry.kind()) {
            case EMPTY -> {
                lines.add(Component.translatable("gui.inventory_black_hole.empty_teach").withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("gui.inventory_black_hole.empty_type").withStyle(ChatFormatting.GRAY));
            }
            case ITEM -> lines.add(Component.translatable("gui.inventory_black_hole.item",
                    entry.asItem().getDescription()).withStyle(ChatFormatting.WHITE));
            case TAG -> lines.add(Component.translatable("gui.inventory_black_hole.tag", entry.value())
                    .withStyle(ChatFormatting.YELLOW));
            case MOD -> lines.add(Component.translatable("gui.inventory_black_hole.mod", modName(entry.value()))
                    .withStyle(ChatFormatting.AQUA));
        }
        if (!entry.isEmpty()) {
            lines.add(Component.translatable("gui.inventory_black_hole.clear").withStyle(ChatFormatting.DARK_GRAY));
        }
        g.renderComponentTooltip(font, lines, mx, my);
    }

    private static Component modName(String modId) {
        return ModList.get().getModContainerById(modId)
                .map(c -> Component.literal(c.getModInfo().getDisplayName() + " (" + modId + ")"))
                .orElse(Component.literal(modId));
    }

    private static ItemStack iconFor(FilterEntry entry) {
        List<Item> items = switch (entry.kind()) {
            case EMPTY -> List.of();
            case ITEM -> List.of(entry.asItem());
            case TAG -> {
                ResourceLocation id = ResourceLocation.tryParse(entry.value());
                if (id == null) yield List.of();
                yield BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, id))
                        .map(set -> set.stream().map(Holder::value).toList())
                        .orElse(List.of());
            }
            case MOD -> MOD_ITEMS.computeIfAbsent(entry.value(), mod -> BuiltInRegistries.ITEM.entrySet().stream()
                    .filter(e -> e.getKey().location().getNamespace().equals(mod))
                    .map(Map.Entry::getValue)
                    .filter(i -> i != Items.AIR)
                    .toList());
        };
        if (items.isEmpty()) return entry.isText() ? new ItemStack(Items.NAME_TAG) : ItemStack.EMPTY;
        int i = (int) ((Util.getMillis() / 1000) % items.size());
        return new ItemStack(items.get(i));
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 2, y, x + w - 2, y + 1, 0xFF000000);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, 0xFF000000);
        g.fill(x, y + 2, x + 1, y + h - 2, 0xFF000000);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, 0xFF000000);
        g.fill(x + 1, y + 1, x + 2, y + 2, 0xFF000000);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, 0xFF000000);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, 0xFF000000);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, 0xFF000000);
        g.fill(x + 1, y + 2, x + w - 1, y + h - 2, 0xFFC6C6C6);
        g.fill(x + 2, y + 1, x + w - 2, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 2, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 2, x + 3, y + h - 3, 0xFFFFFFFF);
        g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, 0xFF555555);
    }

    private static void slot(GuiGraphics g, int x, int y) {
        inset(g, x, y, 18, 18);
    }

    private static void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF8B8B8B);
        g.fill(x, y, x + w - 1, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + h - 1, 0xFF373737);
        g.fill(x + 1, y + h - 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + w - 1, y + 1, x + w, y + h, 0xFFFFFFFF);
    }

    private static void raised(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFFC6C6C6);
        g.fill(x, y, x + w - 1, y + 1, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + h - 1, 0xFFFFFFFF);
        g.fill(x + 1, y + h - 1, x + w, y + h, 0xFF555555);
        g.fill(x + w - 1, y + 1, x + w, y + h, 0xFF555555);
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
