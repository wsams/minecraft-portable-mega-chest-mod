package com.wjsams.portablemegachest.client;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.component.MegaTrimColor;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jspecify.annotations.Nullable;

/** Trim (metal/lock) tint: MegaTrimColor or tier default. */
@OnlyIn(Dist.CLIENT)
public record MegaShulkerTrimItemTint() implements ItemTintSource {
    public static final MegaShulkerTrimItemTint INSTANCE = new MegaShulkerTrimItemTint();
    public static final MapCodec<MegaShulkerTrimItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        MegaTrimColor trim = stack.get(ModRegistries.MEGA_TRIM_COLOR.get());
        if (trim != null) {
            return ARGB.opaque(trim.rgb());
        }
        MegaChestTier tier = MegaShulkerBoxItem.tierFromStack(stack);
        return tier.defaultColor();
    }

    @Override
    public MapCodec<MegaShulkerTrimItemTint> type() {
        return MAP_CODEC;
    }
}
