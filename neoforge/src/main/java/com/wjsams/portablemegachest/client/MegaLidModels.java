package com.wjsams.portablemegachest.client;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.block.MegaChestWood;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

/** Standalone lid models drawn by {@link MegaLidRenderer}; the blockstates only show the base. */
public final class MegaLidModels {
    private static final Map<MegaChestWood, StandaloneModelKey<BlockStateModelPart>> CHEST_LIDS =
            new EnumMap<>(MegaChestWood.class);
    private static final Map<StandaloneModelKey<BlockStateModelPart>, Identifier> IDS = new LinkedHashMap<>();
    public static final StandaloneModelKey<BlockStateModelPart> ENDER_LID = key("mega_ender_chest_lid");
    public static final StandaloneModelKey<BlockStateModelPart> SHULKER_LID = key("mega_shulker_box_lid");

    static {
        for (MegaChestWood wood : MegaChestWood.values()) {
            CHEST_LIDS.put(wood, key("mega_chest_" + wood.getSerializedName() + "_lid"));
        }
    }

    private MegaLidModels() {}

    private static StandaloneModelKey<BlockStateModelPart> key(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "block/" + path);
        StandaloneModelKey<BlockStateModelPart> key = new StandaloneModelKey<>(id::toString);
        IDS.put(key, id);
        return key;
    }

    public static StandaloneModelKey<BlockStateModelPart> chestLid(MegaChestWood wood) {
        return CHEST_LIDS.get(wood);
    }

    public static BlockStateModelPart get(StandaloneModelKey<BlockStateModelPart> key) {
        return Minecraft.getInstance().getModelManager().getStandaloneModel(key);
    }

    public static void register(ModelEvent.RegisterStandalone event) {
        IDS.forEach((key, id) -> event.register(key, SimpleUnbakedStandaloneModel.simpleModelWrapper(id)));
    }
}
