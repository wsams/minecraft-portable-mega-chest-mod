package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wjsams.portablemegachest.block.MegaLidAnimation;
import com.wjsams.portablemegachest.block.MegaLidAnimation.Style;
import org.junit.jupiter.api.Test;

class MegaLidAnimationTest {
    private static final float EPS = 1e-5F;

    @Test
    void startsClosed() {
        MegaLidAnimation lid = new MegaLidAnimation(Style.HINGE);
        assertTrue(lid.isClosed());
        assertEquals(0.0F, lid.eased(1.0F), EPS);
    }

    @Test
    void opensInTenTicksAndClamps() {
        MegaLidAnimation lid = new MegaLidAnimation(Style.SHULKER);
        lid.setOpen(true);
        for (int i = 0; i < 10; i++) {
            lid.tick();
        }
        assertEquals(1.0F, lid.progress(1.0F), EPS);
        lid.tick();
        assertEquals(1.0F, lid.progress(0.0F), EPS);
        assertEquals(1.0F, lid.progress(1.0F), EPS);
    }

    @Test
    void closesBackToZero() {
        MegaLidAnimation lid = new MegaLidAnimation(Style.HINGE);
        lid.setOpen(true);
        for (int i = 0; i < 5; i++) {
            lid.tick();
        }
        lid.setOpen(false);
        for (int i = 0; i < 20; i++) {
            lid.tick();
        }
        assertTrue(lid.isClosed());
    }

    @Test
    void interpolatesBetweenTicks() {
        MegaLidAnimation lid = new MegaLidAnimation(Style.SHULKER);
        lid.setOpen(true);
        lid.tick();
        lid.tick();
        assertEquals(0.15F, lid.progress(0.5F), EPS);
    }

    @Test
    void hingeUsesVanillaCubicEaseOut() {
        assertEquals(0.0F, MegaLidAnimation.ease(Style.HINGE, 0.0F), EPS);
        assertEquals(1.0F, MegaLidAnimation.ease(Style.HINGE, 1.0F), EPS);
        assertEquals(0.875F, MegaLidAnimation.ease(Style.HINGE, 0.5F), EPS);
        assertEquals(0.5F, MegaLidAnimation.ease(Style.SHULKER, 0.5F), EPS);
    }
}
