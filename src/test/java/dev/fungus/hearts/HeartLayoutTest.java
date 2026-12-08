package dev.fungus.hearts;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HeartLayoutTest {
    @Test void normalHalfHeartsMatchVanillaRounding() {
        assertEquals(10, HeartLayout.normalCount(20, 20));
        assertEquals(2, HeartLayout.fillPoints(20, 9));
        assertEquals(1, HeartLayout.fillPoints(19, 9));
        assertEquals(0, HeartLayout.fillPoints(18, 9));
        assertEquals(1, HeartLayout.fillPoints(1, 0));
        assertEquals(2, HeartLayout.fillPoints(2, 0));
        assertEquals(0, HeartLayout.fillPoints(0, 0));
    }

    @Test void onlyFiniteLimitsBoundHugeHealthAndAbsorption() {
        for (float max : new float[] {1, 19, 20, 21, 40, 41, 100, 10000, Float.MAX_VALUE}) {
            assertTrue(HeartLayout.normalCount(max, 20) <= 20);
            assertTrue(HeartLayout.normalCount(max, 10) <= 10);
            assertTrue(HeartLayout.fill(max, max, 10) <= 20);
        }
        assertEquals(20, HeartLayout.normalCount(1_000_000, 20));
        assertEquals(10, HeartLayout.normalCount(1_000_000, 10));
        for (float bad : new float[] {Float.NaN, Float.POSITIVE_INFINITY, -10}) {
            assertEquals(0, HeartLayout.finiteHealth(bad));
        }
    }

    @Test void unlimitedLimitsRenderEveryHalfHeart() {
        assertEquals(50, HeartLayout.normalCount(100, HeartConfig.UNLIMITED_HEARTS));
        assertEquals(10, HeartLayout.normalCount(20, HeartConfig.UNLIMITED_HEARTS));
        assertEquals(500_001, HeartLayout.count(1_000_002));
        assertEquals(1_000_002, HeartLayout.fill(1_000_002, 1_000_002, HeartConfig.UNLIMITED_HEARTS));
    }

    @Test void eachRowIsCenteredIndependently() {
        assertEquals(-40.5f, HeartLayout.x(0, 12));
        assertEquals(31.5f, HeartLayout.x(9, 12));
        assertEquals(-8.5f, HeartLayout.x(10, 12));
        assertEquals(-0.5f, HeartLayout.x(11, 12));
    }
}
