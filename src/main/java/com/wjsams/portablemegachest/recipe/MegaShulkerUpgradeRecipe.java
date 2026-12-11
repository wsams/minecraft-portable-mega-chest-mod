package com.wjsams.portablemegachest.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Shapeless upgrade: 1 mega shulker + 4 materials (popped chorus = vacuum, ender pearl = nesting).
 * Preserves contents/dye/lock/tier and merges the other upgrade flag.
 */
public class MegaShulkerUpgradeRecipe extends CustomRecipe {
    public enum Kind implements StringRepresentable {
        VACUUM("vacuum"),
        NESTING("nesting");

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        public static final StreamCodec<RegistryFriendlyByteBuf, Kind> STREAM_CODEC = StreamCodec.of(
                (buf, kind) -> buf.writeUtf(kind.getSerializedName()),
                buf -> {
                    String name = buf.readUtf();
                    for (Kind value : values()) {
                        if (value.name.equals(name)) {
                            return value;
                        }
                    }
                    return VACUUM;
                });

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final MapCodec<MegaShulkerUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Kind.CODEC.fieldOf("upgrade").forGetter(r -> r.kind)
    ).apply(instance, MegaShulkerUpgradeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MegaShulkerUpgradeRecipe> STREAM_CODEC = StreamCodec.composite(
            Kind.STREAM_CODEC, r -> r.kind,
            MegaShulkerUpgradeRecipe::new
    );

    public static final RecipeSerializer<MegaShulkerUpgradeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final Kind kind;

    public MegaShulkerUpgradeRecipe(Kind kind) {
        this.kind = kind;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findInput(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack source = findInput(input);
        if (source == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = source.copyWithCount(1);
        MegaShulkerMods mods = MegaShulkerBoxItem.modsFrom(result);
        mods = kind == Kind.VACUUM ? mods.withVacuum(true) : mods.withNesting(true);
        result.set(ModRegistries.MEGA_SHULKER_MODS.get(), mods);
        return result;
    }

    private @Nullable ItemStack findInput(CraftingInput input) {
        if (input.ingredientCount() != 5) {
            return null;
        }
        ItemStack shulker = null;
        int materials = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())) {
                if (shulker != null) {
                    return null;
                }
                shulker = stack;
            } else if (isMaterial(stack)) {
                materials++;
            } else {
                return null;
            }
        }
        return shulker != null && materials == 4 ? shulker : null;
    }

    private boolean isMaterial(ItemStack stack) {
        return kind == Kind.VACUUM
                ? stack.is(Items.POPPED_CHORUS_FRUIT)
                : stack.is(Items.ENDER_PEARL);
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return SERIALIZER;
    }
}
