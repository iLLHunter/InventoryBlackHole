package inventoryblackhole;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BlackHoleLogic {
    private BlackHoleLogic() { }

    public static boolean isWorkingSlot(int slot) {
        return (slot >= 0 && slot < Inventory.INVENTORY_SIZE) || slot == Inventory.SLOT_OFFHAND;
    }

    public static int tick(Player player, long tick) {
        if (player.isSpectator()) return 0;
        Inventory inv = player.getInventory();
        int voided = 0;
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            if (!isWorkingSlot(slot)) continue;
            ItemStack hole = inv.getItem(slot);
            if (!(hole.getItem() instanceof BlackHoleItem item)) continue;
            if (tick % item.tier().ticksPerOperation() != 0) continue;
            voided += operate(inv, hole, item.tier());
        }
        return voided;
    }

    public static int operate(Inventory inv, ItemStack hole, BlackHoleTier tier) {
        BlackHoleData data = BlackHoleData.of(hole);
        if (!data.enabled() || data.activeCount(tier.filterSlots()) == 0) return 0;
        int budget = tier.itemsPerOperation();
        int voided = 0;
        for (int slot = 0; slot < inv.getContainerSize() && budget > 0; slot++) {
            if (!isWorkingSlot(slot)) continue;
            ItemStack stack = inv.getItem(slot);
            if (stack.isEmpty() || stack.getItem() instanceof BlackHoleItem) continue;
            if (!data.matches(stack, tier.filterSlots())) continue;
            int take = Math.min(budget, stack.getCount());
            stack.shrink(take);
            if (stack.isEmpty()) inv.setItem(slot, ItemStack.EMPTY);
            budget -= take;
            voided += take;
        }
        if (voided > 0) inv.setChanged();
        return voided;
    }
}
