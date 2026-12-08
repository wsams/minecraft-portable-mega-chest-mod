package com.wjsams.portablemegachest.client;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.item.MegaChestItem;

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

/**
 * Item tint: dyed color when present, otherwise the metal color for the chest's tier.
 */
@OnlyIn(Dist.CLIENT)
public record MegaChestItemTint() implements ItemTintSource {
    public static final MegaChestItemTint INSTANCE = new MegaChestItemTint();
    public static final MapCodec<MegaChestItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        if (dyed != null) {
            return ARGB.opaque(dyed.rgb());
        }
        MegaChestTier tier = MegaChestItem.tierFromStack(stack);
        return tier.defaultColor();
    }

    @Override
    public MapCodec<MegaChestItemTint> type() {
        return MAP_CODEC;
    }
}
