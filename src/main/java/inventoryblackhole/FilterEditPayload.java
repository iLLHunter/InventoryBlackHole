package inventoryblackhole;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FilterEditPayload(int containerId, int index, int action, String text) implements CustomPacketPayload {
    public static final Type<FilterEditPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InventoryBlackHole.MODID, "filter_edit"));

    public static final StreamCodec<ByteBuf, FilterEditPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FilterEditPayload::containerId,
            ByteBufCodecs.VAR_INT, FilterEditPayload::index,
            ByteBufCodecs.VAR_INT, FilterEditPayload::action,
            ByteBufCodecs.stringUtf8(256), FilterEditPayload::text,
            FilterEditPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FilterEditPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof BlackHoleMenu menu && menu.containerId == payload.containerId()) {
            menu.edit(payload.index(), payload.action(), payload.text());
            menu.broadcastChanges();
        }
    }
}
