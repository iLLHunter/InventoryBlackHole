package inventoryblackhole;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

@Mod(InventoryBlackHole.MODID)
public class InventoryBlackHole {
    public static final String MODID = "inventory_black_hole";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);

    public static final Supplier<DataComponentType<BlackHoleData>> BLACK_HOLE_DATA = COMPONENTS.registerComponentType(
            "black_hole", b -> b.persistent(BlackHoleData.CODEC).networkSynchronized(BlackHoleData.STREAM_CODEC));

    public static final Map<BlackHoleTier, DeferredItem<BlackHoleItem>> BLACK_HOLES = new EnumMap<>(BlackHoleTier.class);

    static {
        for (BlackHoleTier tier : BlackHoleTier.values()) {
            BLACK_HOLES.put(tier, ITEMS.registerItem(tier.itemId(), p -> new BlackHoleItem(tier, p), properties(tier)));
        }
    }

    public static final DeferredHolder<MenuType<?>, MenuType<BlackHoleMenu>> BLACK_HOLE_MENU =
            MENUS.register("black_hole", () -> IMenuTypeExtension.create(BlackHoleMenu::new));

    public static final DeferredHolder<RecipeSerializer<?>, BlackHoleUpgradeRecipe.Serializer> UPGRADE_SERIALIZER =
            RECIPE_SERIALIZERS.register("upgrade", BlackHoleUpgradeRecipe.Serializer::new);
    public static final DeferredHolder<RecipeSerializer<?>, BlackHoleSmithingRecipe.Serializer> SMITHING_SERIALIZER =
            RECIPE_SERIALIZERS.register("smithing_upgrade", BlackHoleSmithingRecipe.Serializer::new);

    public InventoryBlackHole(IEventBus modBus) {
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener(this::addCreative);
        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::playerTick);
    }

    public static BlackHoleItem item(BlackHoleTier tier) {
        return BLACK_HOLES.get(tier).get();
    }

    private static Item.Properties properties(BlackHoleTier tier) {
        Item.Properties p = new Item.Properties().stacksTo(1);
        return switch (tier) {
            case STONE, IRON -> p;
            case DIAMOND -> p.rarity(Rarity.UNCOMMON);
            case NETHERITE -> p.rarity(Rarity.RARE).fireResistant();
            case CREATIVE -> p.rarity(Rarity.EPIC).fireResistant();
        };
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (BlackHoleTier tier : BlackHoleTier.values()) event.accept(BLACK_HOLES.get(tier));
        }
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(FilterEditPayload.TYPE, FilterEditPayload.STREAM_CODEC, FilterEditPayload::handle);
    }

    private void playerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) {
            BlackHoleLogic.tick(event.getEntity(), event.getEntity().tickCount);
        }
    }
}
