package inventoryblackhole.client;

import inventoryblackhole.InventoryBlackHole;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = InventoryBlackHole.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() { }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(InventoryBlackHole.BLACK_HOLE_MENU.get(), BlackHoleScreen::new);
    }
}
