package inventoryblackhole;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class BlackHoleItem extends Item {
    private final BlackHoleTier tier;

    public BlackHoleItem(BlackHoleTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public BlackHoleTier tier() {
        return tier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            int slot = hand == InteractionHand.OFF_HAND ? BlackHoleMenu.OFFHAND_SLOT : player.getInventory().selected;
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new BlackHoleMenu(id, inventory, slot),
                    stack.getHoverName()), buf -> buf.writeVarInt(slot));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BlackHoleData data = BlackHoleData.of(stack);
        if (tier.unlimited()) {
            tooltip.add(Component.translatable("tooltip.inventory_black_hole.rate_unlimited").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.inventory_black_hole.rate", tier.itemsPerOperation())
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.inventory_black_hole.filters",
                data.activeCount(tier.filterSlots()), tier.filterSlots()).withStyle(ChatFormatting.GRAY));
        if (!data.enabled()) {
            tooltip.add(Component.translatable("tooltip.inventory_black_hole.disabled").withStyle(ChatFormatting.RED));
        }
        tooltip.add(Component.translatable("tooltip.inventory_black_hole.open").withStyle(ChatFormatting.DARK_GRAY));
    }
}
