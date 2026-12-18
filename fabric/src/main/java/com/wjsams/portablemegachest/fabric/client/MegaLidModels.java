package com.wjsams.portablemegachest.fabric.client;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.wjsams.portablemegachest.Constants;
import com.wjsams.portablemegachest.block.MegaChestWood;

import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.resources.Identifier;

/** Extra lid models drawn by {@link MegaLidRenderer}; the blockstates only show the base. */
public final class MegaLidModels {
    private static final Map<MegaChestWood, ExtraModelKey<BlockStateModelPart>> CHEST_LIDS =
            new EnumMap<>(MegaChestWood.class);
    private static final Map<ExtraModelKey<BlockStateModelPart>, Identifier> IDS = new LinkedHashMap<>();
    public static final ExtraModelKey<BlockStateModelPart> ENDER_LID = key("mega_ender_chest_lid");
    public static final ExtraModelKey<BlockStateModelPart> SHULKER_LID = key("mega_shulker_box_lid");

    static {
        for (MegaChestWood wood : MegaChestWood.values()) {
            CHEST_LIDS.put(wood, key("mega_chest_" + wood.getSerializedName() + "_lid"));
        }
    }

    private MegaLidModels() {}

    private static ExtraModelKey<BlockStateModelPart> key(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "block/" + path);
        ExtraModelKey<BlockStateModelPart> key = ExtraModelKey.create(id::toString);
        IDS.put(key, id);
        return key;
    }

    public static ExtraModelKey<BlockStateModelPart> chestLid(MegaChestWood wood) {
        return CHEST_LIDS.get(wood);
    }

    public static BlockStateModelPart get(ExtraModelKey<BlockStateModelPart> key) {
        return Minecraft.getInstance().getModelManager().getModel(key);
    }

    public static void register() {
        ModelLoadingPlugin.register(context -> IDS.forEach((key, id) -> context.addModel(
                key,
                new SimpleUnbakedExtraModel<>(
                        id, (resolved, baker) -> SimpleModelWrapper.bake(baker, id, BlockModelRotation.IDENTITY)))));
    }
}
