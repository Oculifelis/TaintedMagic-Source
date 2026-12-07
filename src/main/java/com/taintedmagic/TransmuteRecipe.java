package com.taintedmagic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * One input item plus one material in a crafting grid gives the result item, keeping the input's components and
 * adding the result's. Same fields as the vanilla transmute recipe of later versions: input, material, result.
 */
public record TransmuteRecipe(String group, CraftingBookCategory category, Ingredient input, Ingredient material, ItemStack result)
        implements CraftingRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, TaintedMagic.MODID);

    public static final MapCodec<TransmuteRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(TransmuteRecipe::group),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(TransmuteRecipe::category),
            Ingredient.CODEC_NONEMPTY.fieldOf("input").forGetter(TransmuteRecipe::input),
            Ingredient.CODEC_NONEMPTY.fieldOf("material").forGetter(TransmuteRecipe::material),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(TransmuteRecipe::result)
    ).apply(i, TransmuteRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TransmuteRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, TransmuteRecipe::group,
            CraftingBookCategory.STREAM_CODEC, TransmuteRecipe::category,
            Ingredient.CONTENTS_STREAM_CODEC, TransmuteRecipe::input,
            Ingredient.CONTENTS_STREAM_CODEC, TransmuteRecipe::material,
            ItemStack.STREAM_CODEC, TransmuteRecipe::result,
            TransmuteRecipe::new);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TransmuteRecipe>> SERIALIZER = SERIALIZERS.register("crafting_transmute",
            () -> new RecipeSerializer<>() {
                @Override
                public MapCodec<TransmuteRecipe> codec() {
                    return CODEC;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, TransmuteRecipe> streamCodec() {
                    return STREAM_CODEC;
                }
            });

    static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }

    private ItemStack inputStack(CraftingInput grid) {
        if (grid.ingredientCount() != 2) return ItemStack.EMPTY;
        ItemStack found = ItemStack.EMPTY;
        boolean hasMaterial = false;
        for (int slot = 0; slot < grid.size(); slot++) {
            ItemStack stack = grid.getItem(slot);
            if (stack.isEmpty()) continue;
            if (found.isEmpty() && input.test(stack)) found = stack;
            else if (!hasMaterial && material.test(stack)) hasMaterial = true;
            else return ItemStack.EMPTY;
        }
        return hasMaterial ? found : ItemStack.EMPTY;
    }

    private ItemStack transmute(ItemStack from) {
        ItemStack out = from.transmuteCopy(result.getItem(), result.getCount());
        out.applyComponents(result.getComponentsPatch());
        return out;
    }

    @Override
    public boolean matches(CraftingInput grid, Level level) {
        ItemStack from = inputStack(grid);
        // An input that already carries the result's components would be unchanged, so the recipe does not match.
        return !from.isEmpty() && !ItemStack.isSameItemSameComponents(from, transmute(from));
    }

    @Override
    public ItemStack assemble(CraftingInput grid, HolderLookup.Provider registries) {
        ItemStack from = inputStack(grid);
        return from.isEmpty() ? ItemStack.EMPTY : transmute(from);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, input, material);
    }

    @Override
    public String getGroup() {
        return group;
    }

    @Override
    public CraftingBookCategory category() {
        return category;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }
}
