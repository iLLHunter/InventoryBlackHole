package inventoryblackhole;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public class BlackHoleMenu extends AbstractContainerMenu {
    public static final int OFFHAND_SLOT = Inventory.SLOT_OFFHAND;
    public static final int BUTTON_TOGGLE = 0;

    public static final int ACTION_TEACH = 0;
    public static final int ACTION_CLEAR = 1;
    public static final int ACTION_TEXT = 2;

    private final Inventory inventory;
    private final int holeSlot;

    public BlackHoleMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readVarInt());
    }

    public BlackHoleMenu(int id, Inventory inventory, int holeSlot) {
        super(InventoryBlackHole.BLACK_HOLE_MENU.get(), id);
        this.inventory = inventory;
        this.holeSlot = holeSlot;
        BlackHoleLayout layout = BlackHoleLayout.of(tier());
        int x = 8;
        int y = layout.inventoryY() + 1;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new LockableSlot(inventory, 9 + row * 9 + col, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new LockableSlot(inventory, col, x + col * 18, y + 58));
    }

    public int holeSlot() {
        return holeSlot;
    }

    public ItemStack hole() {
        return inventory.getItem(holeSlot);
    }

    public BlackHoleTier tier() {
        return hole().getItem() instanceof BlackHoleItem item ? item.tier() : BlackHoleTier.STONE;
    }

    public BlackHoleData data() {
        return BlackHoleData.of(hole());
    }

    private void setData(BlackHoleData data) {
        hole().set(InventoryBlackHole.BLACK_HOLE_DATA.get(), data);
        inventory.setChanged();
    }

    public boolean edit(int index, int action, String text) {
        if (!(hole().getItem() instanceof BlackHoleItem)) return false;
        if (index < 0 || index >= tier().filterSlots()) return false;
        switch (action) {
            case ACTION_TEACH -> {
                ItemStack carried = getCarried();
                if (carried.isEmpty() || carried.getItem() instanceof BlackHoleItem) return false;
                setData(data().with(index, FilterEntry.item(carried.getItem())));
                return true;
            }
            case ACTION_CLEAR -> {
                setData(data().with(index, FilterEntry.EMPTY));
                return true;
            }
            case ACTION_TEXT -> {
                if (text.length() > 256) return false;
                Optional<FilterEntry> entry = FilterEntry.parseTyped(text);
                if (entry.isEmpty()) return false;
                setData(data().with(index, entry.get()));
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_TOGGLE && hole().getItem() instanceof BlackHoleItem) {
            setData(data().withEnabled(!data().enabled()));
            return true;
        }
        return false;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        // number key swaps use the hotbar index as button
        if (clickType == ClickType.SWAP && button == holeSlot) return;
        if (slotId >= 0 && slotId < slots.size() && slots.get(slotId).getContainerSlot() == holeSlot
                && slots.get(slotId).container == inventory) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    // shift-click teaches the filter
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        ItemStack stack = slots.get(index).getItem();
        if (stack.isEmpty() || stack.getItem() instanceof BlackHoleItem) return ItemStack.EMPTY;
        FilterEntry entry = FilterEntry.item(stack.getItem());
        int slotCount = tier().filterSlots();
        BlackHoleData data = data();
        if (data.contains(entry, slotCount)) return ItemStack.EMPTY;
        int free = data.firstEmpty(slotCount);
        if (free >= 0) setData(data.with(free, entry));
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && hole().getItem() instanceof BlackHoleItem;
    }

    private class LockableSlot extends Slot {
        LockableSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return getContainerSlot() != holeSlot && super.mayPickup(player);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() != holeSlot && super.mayPlace(stack);
        }
    }
}
