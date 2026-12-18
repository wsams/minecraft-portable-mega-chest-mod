package com.wjsams.portablemegachest.client;

import java.util.List;
import java.util.function.Function;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wjsams.portablemegachest.block.MegaLidAnimation;
import com.wjsams.portablemegachest.block.MegaLidHost;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the animated lid of a placed Mega storage block from its standalone lid block model
 * (same textures and tint layers as the static base in the chunk mesh).
 */
public class MegaLidRenderer<T extends BlockEntity & MegaLidHost>
        implements BlockEntityRenderer<T, MegaLidRenderer.State> {
    private static final float SEAM = MegaLidAnimation.LID_SPLIT_Y / 16.0F;

    private final Function<T, BlockStateModelPart> lidModel;
    private final Function<T, int[]> tintLayers;

    public MegaLidRenderer(Function<T, BlockStateModelPart> lidModel, Function<T, int[]> tintLayers) {
        this.lidModel = lidModel;
        this.tintLayers = tintLayers;
    }

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        MegaLidAnimation.Style style = MegaLidAnimation.Style.HINGE;
        float openness;
        @Nullable BlockStateModelPart lid;
        int[] tints = new int[0];
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            T blockEntity, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.facing = blockEntity.getBlockState().getValueOrElse(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        MegaLidAnimation lid = blockEntity.lid();
        state.style = lid.style();
        state.openness = lid.eased(partialTicks);
        state.lid = lidModel.apply(blockEntity);
        state.tints = tintLayers.apply(blockEntity);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.lid == null) {
            return;
        }
        poseStack.pushPose();
        // Lid models face north like the blockstate's unrotated variant.
        poseStack.rotateAround(Axis.YP.rotationDegrees(180.0F - state.facing.toYRot()), 0.5F, 0.0F, 0.5F);
        if (state.style == MegaLidAnimation.Style.SHULKER) {
            poseStack.translate(0.0F, state.openness * MegaLidAnimation.SHULKER_LIFT_PIXELS / 16.0F, 0.0F);
            poseStack.rotateAround(
                    Axis.YP.rotationDegrees(state.openness * MegaLidAnimation.SHULKER_TWIST_DEGREES), 0.5F, 0.0F, 0.5F);
        } else {
            poseStack.rotateAround(
                    Axis.XP.rotationDegrees(state.openness * MegaLidAnimation.HINGE_DEGREES), 0.5F, SEAM, 1.0F);
        }
        List<BlockStateModelPart> parts = List.of(state.lid);
        collector.submitBlockModel(
                poseStack, Sheets.cutoutBlockItemSheet(), parts, state.tints, state.lightCoords,
                OverlayTexture.NO_OVERLAY, 0);
        if (state.breakProgress != null) {
            collector.submitBreakingBlockModel(poseStack, parts, state.breakProgress.progress(), false);
        }
        poseStack.popPose();
    }

    @Override
    public int getViewDistance() {
        // The lid is not in the chunk mesh, so keep it visible as far as the base.
        return 256;
    }

    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(1.0);
    }
}
