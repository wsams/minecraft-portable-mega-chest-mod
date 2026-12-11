package com.wjsams.portablemegachest.recipe;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.component.MegaTrimColor;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Shaped dye cross for trim color:
 * {@code . D . / D X D / . D .} — preserves shell dye and all other components.
 */
public class MegaShulkerTrimDyeRecipe extends CustomRecipe {
    public static final MegaShulkerTrimDyeRecipe INSTANCE = new MegaShulkerTrimDyeRecipe();
    public static final MapCodec<MegaShulkerTrimDyeRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, MegaShulkerTrimDyeRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<MegaShulkerTrimDyeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private MegaShulkerTrimDyeRecipe() {}

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        Match match = find(input);
        if (match == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = match.shulker().copyWithCount(1);
        DyedItemColor current = null;
        MegaTrimColor existing = result.get(ModRegistries.MEGA_TRIM_COLOR.get());
        if (existing != null) {
            current = new DyedItemColor(existing.rgb());
        }
        DyedItemColor blended = DyedItemColor.applyDyes(current, match.dyes());
        result.set(ModRegistries.MEGA_TRIM_COLOR.get(), new MegaTrimColor(blended.rgb()));
        return result;
    }

    private static @Nullable Match find(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3) {
            return null;
        }
        // Cross slots: 1,3,5,7 must be dyes; center 4 must be mega shulker; corners empty.
        int[] corners = {0, 2, 6, 8};
        int[] cross = {1, 3, 5, 7};
        for (int slot : corners) {
            if (!input.getItem(slot).isEmpty()) {
                return null;
            }
        }
        ItemStack center = input.getItem(4);
        if (!center.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())) {
            return null;
        }
        List<DyeColor> dyes = new ArrayList<>(4);
        for (int slot : cross) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty() || !stack.has(DataComponents.DYE)) {
                return null;
            }
            dyes.add(stack.getOrDefault(DataComponents.DYE, DyeColor.WHITE));
        }
        if (input.ingredientCount() != 5) {
            return null;
        }
        return new Match(center, dyes);
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return SERIALIZER;
    }

    private record Match(ItemStack shulker, List<DyeColor> dyes) {}
}
