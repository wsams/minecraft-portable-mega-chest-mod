package com.wjsams.portablemegachest.block;

/**
 * Client-side lid state for placed Mega storage blocks, mirroring vanilla
 * {@code ChestLidController} (chests) and {@code ShulkerBoxBlockEntity} progress (shulkers).
 */
public final class MegaLidAnimation {
    /** Lid/base seam height in block pixels; must match LID_SPLIT_Y in tools/generate_chest_textures.py. */
    public static final int LID_SPLIT_Y = 11;
    /** Vanilla shulker lid lift at full progress, in block pixels. */
    public static final float SHULKER_LIFT_PIXELS = 8.0F;
    /** Vanilla shulker lid twist at full progress, in degrees. */
    public static final float SHULKER_TWIST_DEGREES = 270.0F;
    public static final float HINGE_DEGREES = 90.0F;
    static final float STEP = 0.1F;

    public enum Style {
        HINGE,
        SHULKER
    }

    private final Style style;
    private boolean shouldBeOpen;
    private float openness;
    private float previousOpenness;

    public MegaLidAnimation(Style style) {
        this.style = style;
    }

    public Style style() {
        return style;
    }

    public void setOpen(boolean open) {
        shouldBeOpen = open;
    }

    public boolean isOpenTarget() {
        return shouldBeOpen;
    }

    public void tick() {
        previousOpenness = openness;
        if (shouldBeOpen) {
            openness = Math.min(openness + STEP, 1.0F);
        } else {
            openness = Math.max(openness - STEP, 0.0F);
        }
    }

    /** Linear openness in [0, 1], interpolated between ticks. */
    public float progress(float partialTicks) {
        return previousOpenness + (openness - previousOpenness) * partialTicks;
    }

    /** Openness with the style's easing applied (vanilla chest cubic ease-out; shulker stays linear). */
    public float eased(float partialTicks) {
        return ease(style, progress(partialTicks));
    }

    public static float ease(Style style, float t) {
        if (style == Style.SHULKER) {
            return t;
        }
        float inverse = 1.0F - t;
        return 1.0F - inverse * inverse * inverse;
    }

    public boolean isClosed() {
        return openness == 0.0F && previousOpenness == 0.0F;
    }
}
