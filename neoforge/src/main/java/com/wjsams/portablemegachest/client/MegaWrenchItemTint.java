package com.wjsams.portablemegachest.client;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.item.PortableMegaWrenchItem;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jspecify.annotations.Nullable;

/** Tints the wrench head with its metal tier color. */
@OnlyIn(Dist.CLIENT)
public record MegaWrenchItemTint() implements ItemTintSource {
    public static final MegaWrenchItemTint INSTANCE = new MegaWrenchItemTint();
    public static final MapCodec<MegaWrenchItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        return ARGB.opaque(PortableMegaWrenchItem.tierFromStack(stack).defaultColor());
    }

    @Override
    public MapCodec<MegaWrenchItemTint> type() {
        return MAP_CODEC;
    }
}
