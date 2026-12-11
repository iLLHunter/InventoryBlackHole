package inventoryblackhole;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

// jei only lists smithing recipes that extend a vanilla smithing class
public class BlackHoleSmithingRecipe extends SmithingTransformRecipe {
    final Ingredient base;
    final Ingredient addition;
    final ItemStack result;

    public BlackHoleSmithingRecipe(Ingredient base, Ingredient addition, ItemStack result) {
        super(Ingredient.EMPTY, base, addition, result);
        this.base = base;
        this.addition = addition;
        this.result = result;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return input.template().isEmpty() && base.test(input.base()) && addition.test(input.addition());
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isIncomplete() {
        return base.hasNoItems() || addition.hasNoItems();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return InventoryBlackHole.SMITHING_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<BlackHoleSmithingRecipe> {
        public static final MapCodec<BlackHoleSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(r -> r.base),
                Ingredient.CODEC_NONEMPTY.fieldOf("addition").forGetter(r -> r.addition),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result)
        ).apply(i, BlackHoleSmithingRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, BlackHoleSmithingRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.base,
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.addition,
                ItemStack.STREAM_CODEC, r -> r.result,
                BlackHoleSmithingRecipe::new);

        @Override
        public MapCodec<BlackHoleSmithingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BlackHoleSmithingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
