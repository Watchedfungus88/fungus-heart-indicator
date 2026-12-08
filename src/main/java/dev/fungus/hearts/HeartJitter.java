package dev.fungus.hearts;

final class HeartJitter {
    private static final long MULTIPLIER = 0x5DEECE66DL;
    private static final long MASK = (1L << 48) - 1;
    private static final long INCREMENT = 11;

    private HeartJitter() {}

    // Minecraft's seeded legacy random takes one LCG step per nextInt(2).
    // Compose powers of that step to skip a clipped prefix without walking it.
    static long after(int seed, long skipped) {
        long state = seed ^ MULTIPLIER;
        long multiplier = MULTIPLIER;
        long increment = INCREMENT;
        for (long steps = skipped & MASK; steps != 0; steps >>>= 1) {
            if ((steps & 1) != 0) state = state * multiplier + increment;
            increment *= multiplier + 1;
            multiplier *= multiplier;
        }
        return state & MASK;
    }

    static long next(long state) { return (state * MULTIPLIER + INCREMENT) & MASK; }
    static int bit(long state) { return (int) (state >>> 47); }
}
