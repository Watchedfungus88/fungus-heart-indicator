package dev.fungus.hearts;

import com.mojang.blaze3d.vertex.PoseStack;
import java.math.BigInteger;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HeartFrameTest {
    static final HeartSprites.Palette PALETTE = palette();

    private static HeartSprites.Palette palette() {
        float[] uv = new float[48 * 4];
        for (int i = 0; i < 48; i++) {
            uv[i * 4] = i / 64f;
            uv[i * 4 + 1] = 0.25f;
            uv[i * 4 + 2] = (i + 0.5f) / 64f;
            uv[i * 4 + 3] = 0.5f;
        }
        return new HeartSprites.Palette(new Object(), uv);
    }

    static HeartFrame frame(float health, float max, float absorption, float previous,
                            long tick, boolean blink, HeartStyle style, boolean regeneration,
                            boolean hardcore, boolean animations) {
        return new HeartFrame(health, max, absorption, previous, tick, blink, style,
                regeneration, hardcore, animations, 1, PALETTE);
    }

    @Test void defaultFramesShowEveryHeartBeyondBothOldAndSliderCaps() {
        HeartFrame frame = frame(1001, 1001, 301, 1001, 0, true, HeartStyle.NORMAL, false, false, true);
        assertEquals(501, frame.normalCount().intValueExact());
        assertEquals(151, frame.absorptionCount().intValueExact());
        assertEquals(HeartStyle.NORMAL.slot(false, true, false), frame.layer(500, 2));
        assertEquals(HeartStyle.ABSORBING.slot(false, true, false), frame.layer(651, 2));
        CountingVertices output = new CountingVertices();
        frame.render(new PoseStack().last(), output);
        assertEquals(501 * 12 + 151 * 8, output.vertices);
        assertTrue(output.validUvs && output.finitePositions);
    }

    @Test void damageUsesActualBlinkingSpritesUnderTheCurrentHalfHeart() {
        HeartFrame frame = frame(13, 20, 0, 20, 100, true, HeartStyle.NORMAL, false, false, true);
        assertEquals("hud/heart/container_blinking", HeartSprites.id(frame.layer(6, 0)).getPath());
        assertEquals("hud/heart/full_blinking", HeartSprites.id(frame.layer(6, 1)).getPath());
        assertEquals("hud/heart/half", HeartSprites.id(frame.layer(6, 2)).getPath());
        assertEquals(-1, frame.layer(7, 2));
        assertTrue(frame.flashing());
    }

    @Test void disablingAnimationsDisablesBlinkingJitterAndRegenerationBounce() {
        HeartFrame frame = frame(2, 20, 0, 20, 0, true, HeartStyle.NORMAL, true, false, false);
        assertFalse(frame.flashing());
        for (int i = 0; i < frame.count().intValueExact(); i++) {
            assertEquals(0, frame.offset(i));
            assertEquals(-1, frame.layer(i, 1));
        }
    }

    @Test void regenerationMovesOnlyTheSelectedRegularHeartAndHasTheVanillaRestPeriod() {
        HeartFrame frame = frame(20, 20, 4, 20, 3, false, HeartStyle.NORMAL, true, false, true);
        for (int i = 0; i < frame.count().intValueExact(); i++) assertEquals(i == 3 ? -2 : 0, frame.offset(i));
        frame = frame(20, 20, 4, 20, 12, false, HeartStyle.NORMAL, true, false, true);
        for (int i = 0; i < frame.count().intValueExact(); i++) assertEquals(0, frame.offset(i));
    }

    @Test void absorptionPreventsLowHealthJitterLikeTheVanillaHud() {
        HeartFrame protectedPlayer = frame(2, 20, 4, 2, 100, false, HeartStyle.NORMAL, false, false, true);
        for (int i = 0; i < protectedPlayer.count().intValueExact(); i++) assertEquals(0, protectedPlayer.offset(i));
        HeartFrame low = frame(2, 20, 0, 2, 100, false, HeartStyle.NORMAL, false, false, true);
        boolean moved = false;
        for (int i = 0; i < low.count().intValueExact(); i++) {
            assertTrue(low.offset(i) == 0 || low.offset(i) == 1);
            moved |= low.offset(i) == 1;
        }
        assertTrue(moved);
    }

    @Test void hardcoreAndWitheredAbsorptionUseTheVanillaFamilies() {
        HeartFrame withered = frame(19, 20, 3, 20, 100, false, HeartStyle.WITHERED, false, true, true);
        assertEquals("hud/heart/container_hardcore", HeartSprites.id(withered.layer(9, 0)).getPath());
        assertEquals("hud/heart/withered_hardcore_half", HeartSprites.id(withered.layer(9, 2)).getPath());
        assertEquals("hud/heart/withered_hardcore_full", HeartSprites.id(withered.layer(10, 2)).getPath());
        assertEquals("hud/heart/withered_hardcore_half", HeartSprites.id(withered.layer(11, 2)).getPath());
        HeartFrame poisoned = frame(19, 20, 3, 20, 100, false, HeartStyle.POISONED, false, true, true);
        assertEquals("hud/heart/absorbing_hardcore_half", HeartSprites.id(poisoned.layer(11, 2)).getPath());
    }

    @Test void finiteLimitsPreserveCompressedHeartsAndBoundDrawing() {
        for (HeartStyle style : new HeartStyle[] {HeartStyle.NORMAL, HeartStyle.POISONED,
                HeartStyle.WITHERED, HeartStyle.FROZEN}) {
            for (boolean hardcore : new boolean[] {false, true}) {
                for (boolean blink : new boolean[] {false, true}) {
                    for (float health : new float[] {0.1f, 1, 13, 19, 20, 40, 41, 1024, 1_000_000}) {
                        float maximum = Math.max(20, health);
                        HeartFrame frame = new HeartFrame(health, maximum, 1_000_000, maximum, 3,
                                blink, style, true, hardcore, true, 1, PALETTE, 20, 10, -1);
                        CountingVertices output = new CountingVertices();
                        frame.render(new PoseStack().last(), output);
                        int expected = 0;
                        for (int i = 0; i < frame.count().intValueExact(); i++) {
                            for (int layer = 0; layer < 3; layer++) if (frame.layer(i, layer) >= 0) expected += 4;
                        }
                        assertEquals(expected, output.vertices);
                        assertTrue(output.vertices <= 320);
                        assertTrue(output.validUvs && output.finitePositions);
                        assertEquals(output.vertices, output.colors);
                        assertEquals(output.vertices, output.lights);
                        assertEquals(0, output.normals + output.overlays);
                    }
                }
            }
        }
        HeartFrame worst = new HeartFrame(1_000_000, 1_000_000, 1_000_000, 1_000_000,
                3, true, HeartStyle.FROZEN, true, true, true, 1, PALETTE, 20, 10, -1);
        CountingVertices output = new CountingVertices();
        worst.render(new PoseStack().last(), output);
        assertEquals(320, output.vertices);
    }

    @Test void finiteNormalPoolFillsCompletelyAndFiniteAbsorptionUsesItsCapacity() {
        int redFull = HeartStyle.NORMAL.slot(false, false, false);
        int redHalf = HeartStyle.NORMAL.slot(false, true, false);
        HeartFrame full = limited(20, 8, 8);
        HeartFrame damaged = limited(19, 4, 8);
        assertEquals(3, full.normalCount().intValueExact());
        assertEquals(redFull, full.layer(2, 2));
        assertEquals(redHalf, damaged.layer(2, 2));
        assertEquals(2, full.absorptionCount().intValueExact());
        assertEquals(1, damaged.absorptionCount().intValueExact());
        HeartFrame noCapacity = limited(20, 3, 0);
        assertEquals(2, noCapacity.absorptionCount().intValueExact());
        assertEquals(HeartStyle.ABSORBING.slot(false, true, false), noCapacity.layer(4, 2));
        assertEquals(full.absorptionCount(), limited(20, 80, 0).absorptionCount());
    }

    @Test void onlyCompressedNormalHeartsShowFractionalDamageAtTheTopOfThePool() {
        int redFull = HeartStyle.NORMAL.slot(false, false, false);
        int redHalf = HeartStyle.NORMAL.slot(false, true, false);
        int redHalfBlink = HeartStyle.NORMAL.slot(false, true, true);
        HeartFrame compressed = new HeartFrame(19.5f, 20, 0, 19.5f, 0, true,
                HeartStyle.NORMAL, false, false, true, 1, PALETTE, 3, 0, -1);
        assertEquals(redHalf, compressed.layer(2, 2));
        assertEquals(redHalfBlink, compressed.layer(2, 1));
        assertEquals(redFull, limited(20, 0, 0).layer(2, 2));
        HeartFrame exactLimit = new HeartFrame(19.5f, 20, 0, 19.5f, 0, false,
                HeartStyle.NORMAL, false, false, true, 1, PALETTE, 10, 0, -1);
        assertEquals(redFull, exactLimit.layer(9, 2));
        HeartFrame unlimited = frame(19.5f, 20, 0, 19.5f, 0, false, HeartStyle.NORMAL, false, false, true);
        assertEquals(redFull, unlimited.layer(9, 2));
    }

    private HeartFrame limited(float health, float absorption, float capacity) {
        return new HeartFrame(health, 20, absorption, capacity, 20, 0, false,
                HeartStyle.NORMAL, false, false, true, 1, PALETTE, 3, 2, -1);
    }

    @Test void unlimitedCountsTheFullFiniteFloatRangeAndKeepsTheFinalHalfHeart() {
        HeartFrame overOldCap = frame(1_000_001, 1_000_001, 1_000_003, 0, 0,
                false, HeartStyle.NORMAL, false, false, false);
        assertEquals(500_001, overOldCap.normalCount().intValueExact());
        assertEquals(500_002, overOldCap.absorptionCount().intValueExact());
        assertEquals(HeartStyle.NORMAL.slot(false, true, false), overOldCap.layer(500_000, 2));
        assertEquals(HeartStyle.ABSORBING.slot(false, true, false), overOldCap.layer(1_000_002, 2));

        BigInteger onePool = BigInteger.valueOf(0xFFFFFF).shiftLeft(103);
        HeartFrame wide = frame(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, 1, 0,
                false, HeartStyle.NORMAL, false, false, false);
        assertEquals(onePool, wide.normalCount());
        assertEquals(onePool, wide.absorptionCount());
        assertEquals(onePool.shiftLeft(1), wide.count());
        HeartFrame oddTotal = frame(1, Float.MAX_VALUE, 1, 0, 0,
                false, HeartStyle.NORMAL, false, false, false);
        assertEquals(onePool.add(BigInteger.ONE), oddTotal.count());
    }

    @Test void jitterMatchesMinecraftWhenSeekingPastHiddenRows() {
        RandomSource vanilla = RandomSource.create(1337);
        for (int i = 0; i < 500_000; i++) vanilla.nextInt(2);
        long state = HeartJitter.after(1337, 500_000);
        for (int i = 0; i < 40; i++) {
            state = HeartJitter.next(state);
            assertEquals(vanilla.nextInt(2), HeartJitter.bit(state));
        }
    }
}
