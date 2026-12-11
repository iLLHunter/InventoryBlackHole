package inventoryblackhole;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

import java.util.Locale;
import java.util.Optional;

public record FilterEntry(Kind kind, String value) {
    public enum Kind { EMPTY, ITEM, TAG, MOD }

    public static final FilterEntry EMPTY = new FilterEntry(Kind.EMPTY, "");

    public static final Codec<FilterEntry> CODEC = Codec.STRING.comapFlatMap(FilterEntry::decode, FilterEntry::encode);
    public static final StreamCodec<ByteBuf, FilterEntry> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(s -> decode(s).result().orElse(EMPTY), FilterEntry::encode);

    public FilterEntry {
        if (kind == Kind.EMPTY) value = "";
    }

    public static FilterEntry item(Item item) {
        if (item == Items.AIR) return EMPTY;
        return new FilterEntry(Kind.ITEM, BuiltInRegistries.ITEM.getKey(item).toString());
    }

    public boolean isEmpty() {
        return kind == Kind.EMPTY;
    }

    public boolean isText() {
        return kind == Kind.TAG || kind == Kind.MOD;
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return switch (kind) {
            case EMPTY -> false;
            case ITEM -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(value);
            case TAG -> {
                ResourceLocation id = ResourceLocation.tryParse(value);
                yield id != null && stack.is(TagKey.create(Registries.ITEM, id));
            }
            case MOD -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(value);
        };
    }

    public Item asItem() {
        if (kind != Kind.ITEM) return Items.AIR;
        ResourceLocation id = ResourceLocation.tryParse(value);
        return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
    }

    public static Optional<FilterEntry> parseTyped(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("#")) text = text.substring(1).trim();
        if (text.startsWith("@")) text = text.substring(1).trim();
        if (text.isEmpty()) return Optional.empty();
        if (text.indexOf(':') >= 0) {
            ResourceLocation id = ResourceLocation.tryParse(text);
            if (id == null) return Optional.empty();
            // tag wins when an id names both
            if (BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, id)).isPresent()) {
                return Optional.of(new FilterEntry(Kind.TAG, id.toString()));
            }
            if (BuiltInRegistries.ITEM.containsKey(id) && BuiltInRegistries.ITEM.get(id) != Items.AIR) {
                return Optional.of(new FilterEntry(Kind.ITEM, id.toString()));
            }
            return Optional.empty();
        }
        if (!ResourceLocation.isValidNamespace(text) || !ModList.get().isLoaded(text)) return Optional.empty();
        return Optional.of(new FilterEntry(Kind.MOD, text));
    }

    public String displayText() {
        return kind == Kind.EMPTY ? "" : value;
    }

    private String encode() {
        return switch (kind) {
            case EMPTY -> "";
            case ITEM -> "item:" + value;
            case TAG -> "tag:" + value;
            case MOD -> "mod:" + value;
        };
    }

    private static DataResult<FilterEntry> decode(String s) {
        if (s.isEmpty()) return DataResult.success(EMPTY);
        int colon = s.indexOf(':');
        if (colon < 0) return DataResult.error(() -> "Bad black hole filter entry: " + s);
        String rest = s.substring(colon + 1);
        return switch (s.substring(0, colon)) {
            case "item" -> DataResult.success(new FilterEntry(Kind.ITEM, rest));
            case "tag" -> DataResult.success(new FilterEntry(Kind.TAG, rest));
            case "mod" -> DataResult.success(new FilterEntry(Kind.MOD, rest));
            default -> DataResult.error(() -> "Bad black hole filter entry: " + s);
        };
    }
}
