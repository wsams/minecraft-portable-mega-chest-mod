package com.wjsams.portablemegachest.client;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.item.MegaEnderChestItem;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jspecify.annotations.Nullable;

/** Item tint for Mega Ender Chest: dye if present, else the metal trim for its tier (legacy: diamond). */
@OnlyIn(Dist.CLIENT)
public record MegaEnderChestItemTint() implements ItemTintSource {
    public static final MegaEnderChestItemTint INSTANCE = new MegaEnderChestItemTint();
    public static final MapCodec<MegaEnderChestItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        if (dyed != null) {
            return ARGB.opaque(dyed.rgb());
        }
        return MegaEnderChestItem.tierFromStack(stack).defaultColor();
    }

    @Override
    public MapCodec<MegaEnderChestItemTint> type() {
        return MAP_CODEC;
    }
}
