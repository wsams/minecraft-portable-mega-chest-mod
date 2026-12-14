package com.wjsams.portablemegachest.fabric.client;

import com.mojang.serialization.MapCodec;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.jspecify.annotations.Nullable;

public record MegaShulkerShellItemTint() implements ItemTintSource {
    public static final MegaShulkerShellItemTint INSTANCE = new MegaShulkerShellItemTint();
    public static final MapCodec<MegaShulkerShellItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        if (dyed != null) return ARGB.opaque(dyed.rgb());
        return ARGB.opaque(CommonColors.TEXTURE_TINT_COLORS.pick(DyeColor.PURPLE));
    }

    @Override
    public MapCodec<MegaShulkerShellItemTint> type() { return MAP_CODEC; }
}
