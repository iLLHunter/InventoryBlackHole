package inventoryblackhole;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record BlackHoleData(List<FilterEntry> entries, boolean enabled) {
    public static final BlackHoleData DEFAULT = new BlackHoleData(List.of(), true);

    public static final Codec<BlackHoleData> CODEC = RecordCodecBuilder.create(i -> i.group(
            FilterEntry.CODEC.listOf().optionalFieldOf("filter", List.of()).forGetter(BlackHoleData::entries),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(BlackHoleData::enabled)
    ).apply(i, BlackHoleData::new));

    public static final StreamCodec<ByteBuf, BlackHoleData> STREAM_CODEC = StreamCodec.composite(
            FilterEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), BlackHoleData::entries,
            ByteBufCodecs.BOOL, BlackHoleData::enabled,
            BlackHoleData::new);

    public BlackHoleData {
        entries = trim(entries);
    }

    public static BlackHoleData of(ItemStack stack) {
        return stack.getOrDefault(InventoryBlackHole.BLACK_HOLE_DATA.get(), DEFAULT);
    }

    public FilterEntry get(int index) {
        return index >= 0 && index < entries.size() ? entries.get(index) : FilterEntry.EMPTY;
    }

    public BlackHoleData with(int index, FilterEntry entry) {
        List<FilterEntry> list = new ArrayList<>(entries);
        while (list.size() <= index) list.add(FilterEntry.EMPTY);
        list.set(index, entry);
        return new BlackHoleData(list, enabled);
    }

    public BlackHoleData withEnabled(boolean on) {
        return new BlackHoleData(entries, on);
    }

    public int activeCount(int slots) {
        int n = 0;
        for (int i = 0; i < Math.min(slots, entries.size()); i++) if (!entries.get(i).isEmpty()) n++;
        return n;
    }

    public boolean matches(ItemStack stack, int slots) {
        for (int i = 0; i < Math.min(slots, entries.size()); i++) {
            if (entries.get(i).matches(stack)) return true;
        }
        return false;
    }

    public int firstEmpty(int slots) {
        for (int i = 0; i < slots; i++) if (get(i).isEmpty()) return i;
        return -1;
    }

    public boolean contains(FilterEntry entry, int slots) {
        for (int i = 0; i < Math.min(slots, entries.size()); i++) if (entries.get(i).equals(entry)) return true;
        return false;
    }

    private static List<FilterEntry> trim(List<FilterEntry> in) {
        int end = in.size();
        while (end > 0 && in.get(end - 1).isEmpty()) end--;
        return List.copyOf(in.subList(0, end));
    }
}
