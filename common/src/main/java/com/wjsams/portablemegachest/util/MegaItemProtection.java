package com.wjsams.portablemegachest.util;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DamageResistant;

/**
 * Dropped Mega items (chests, shulker boxes, wrenches) shrug off fire, lava, explosions,
 * cactus and lightning. Uses vanilla's {@code DAMAGE_RESISTANT} component so both loaders
 * get the same immunity without a mixin.
 */
public final class MegaItemProtection {
    public static final TagKey<DamageType> IMMUNE_TO =
            TagKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_item_immune"));

    private MegaItemProtection() {}

    /** Replacement for {@code Item.Properties.fireResistant()} on Mega items. */
    public static Item.Properties protect(Item.Properties properties) {
        return properties.delayedComponent(
                DataComponents.DAMAGE_RESISTANT, lookup -> new DamageResistant(lookup.getOrThrow(IMMUNE_TO)));
    }
}
