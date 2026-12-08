package dev.fungus.hearts;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.math.BigDecimal;
import java.math.BigInteger;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.joml.Matrix4f;

public final class HeartFrame implements SubmitNodeCollector.CustomGeometryRenderer {
    // Below this representation threshold, two pools and doubled sprite indices fit in a long.
    private static final double NARROW = 0x1p62;
    private static final BigInteger COLUMNS = BigInteger.valueOf(HeartLayout.PER_ROW);
    private final long health, previous, absorption, normalCount, count;
    private final Wide wide;
    private final int normalBase, absorptionBase, container, jitterSeed;
    private final long regenerationIndex;
    private final boolean flashing, jitter;
    private final float scale;
    private final int color;
    private final HeartSprites.Palette sprites;

    private record Wide(BigInteger health, BigInteger previous, BigInteger absorption,
                        BigInteger normalCount, BigInteger count) {
        private static Wide from(double health, double previous, double absorption, double normal, double extras) {
            BigInteger normalCount = exact(normal);
            return new Wide(exact(health), exact(previous), exact(absorption), normalCount,
                    normalCount.add(exact(extras)));
        }
    }

    public HeartFrame(float health, float maximum, float absorption, float previous, long tick,
                      boolean flashing, HeartStyle style, boolean regeneration, boolean hardcore,
                      boolean animations, float scale, HeartSprites.Palette sprites) {
        this(health, maximum, absorption, previous, tick, flashing, style, regeneration, hardcore,
                animations, scale, sprites, HeartConfig.UNLIMITED_HEARTS, HeartConfig.UNLIMITED_HEARTS, -1);
    }

    public HeartFrame(float health, float maximum, float absorption, float previous, long tick,
                      boolean flashing, HeartStyle style, boolean regeneration, boolean hardcore,
                      boolean animations, float scale, HeartSprites.Palette sprites, int color) {
        this(health, maximum, absorption, previous, tick, flashing, style, regeneration, hardcore,
                animations, scale, sprites, HeartConfig.UNLIMITED_HEARTS, HeartConfig.UNLIMITED_HEARTS, color);
    }

    public HeartFrame(float health, float maximum, float absorption, float previous, long tick,
                      boolean flashing, HeartStyle style, boolean regeneration, boolean hardcore,
                      boolean animations, float scale, HeartSprites.Palette sprites,
                      int normalLimit, int absorptionLimit, int color) {
        this(health, maximum, absorption, 0, previous, tick, flashing, style, regeneration, hardcore,
                animations, scale, sprites, normalLimit, absorptionLimit, color);
    }

    public HeartFrame(float health, float maximum, float absorption, float absorptionCapacity, float previous,
                      long tick, boolean flashing, HeartStyle style, boolean regeneration, boolean hardcore,
                      boolean animations, float scale, HeartSprites.Palette sprites,
                      int normalLimit, int absorptionLimit, int color) {
        this.color = color;
        float maxHealth = Math.max(1, HeartLayout.finiteHealth(maximum));
        double max = Math.ceil(maxHealth);
        double healthPoints = HeartLayout.normalFill(health, maxHealth, normalLimit);
        double previousPoints = HeartLayout.normalFill(previous, maxHealth, normalLimit);
        double absorptionPoints = HeartLayout.fill(rounded(absorption), rounded(absorptionCapacity), absorptionLimit);
        double normals = HeartLayout.normalCount(max, normalLimit);
        double extras = HeartLayout.count(absorptionPoints);
        wide = Math.max(healthPoints, Math.max(previousPoints, absorptionPoints)) >= NARROW
                || normals >= NARROW / 2 ? Wide.from(healthPoints, previousPoints, absorptionPoints, normals, extras) : null;
        this.health = (long) healthPoints;
        this.previous = (long) previousPoints;
        this.absorption = (long) absorptionPoints;
        normalCount = (long) normals;
        count = wide == null ? normalCount + (long) extras : 0;
        normalBase = style.slot(hardcore, false, false);
        absorptionBase = (style == HeartStyle.WITHERED ? style : HeartStyle.ABSORBING)
                .slot(hardcore, false, false);
        this.flashing = animations && flashing;
        container = HeartStyle.CONTAINER.slot(hardcore, false, this.flashing);
        regenerationIndex = animations && regeneration
                ? max + 5 >= 0x1p63 ? tick : tick % (long) (max + 5) : -1;
        jitterSeed = (int) tick * 312871;
        jitter = animations && health + absorption <= 4;
        this.scale = scale;
        this.sprites = sprites;
    }

    private static double rounded(float points) { return Math.ceil(HeartLayout.finiteHealth(points)); }
    // The double is an exact integer from a finite float; don't use its shortest decimal spelling.
    private static BigInteger exact(double points) { return new BigDecimal(points).toBigIntegerExact(); }

    public BigInteger normalCount() { return wide == null ? BigInteger.valueOf(normalCount) : wide.normalCount; }
    public BigInteger absorptionCount() { return wide == null ? BigInteger.valueOf(count - normalCount)
            : wide.count.subtract(wide.normalCount); }
    public BigInteger count() { return wide == null ? BigInteger.valueOf(count) : wide.count; }
    public int rowHeight() { return wide == null ? HeartLayout.rowHeight(count) : 3; }
    public float scale() { return scale; }
    public int color() { return color; }
    public boolean flashing() { return flashing; }
    boolean usesRows() { return wide != null || count > 20; }

    public int layer(int index, int layer) {
        if (layer == 0) return container;
        // For this int-index lookup, any saturated long still exceeds the largest possible index.
        boolean normal = index < normalCount;
        if (layer == 1) {
            return flashing && normal ? slot(normalBase, HeartLayout.fillPoints(previous, index), true) : -1;
        }
        return normal ? slot(normalBase, HeartLayout.fillPoints(health, index), false)
                : slot(absorptionBase, HeartLayout.fillPoints(absorption, index - normalCount), false);
    }

    private static int slot(int base, int fill, boolean blink) {
        return fill == 0 ? -1 : base + (fill == 1 ? 2 : 0) + (blink ? 1 : 0);
    }

    public float offset(int index) {
        long lowCount = wide == null ? count : wide.count.longValue();
        int shake = jitter ? HeartJitter.bit(HeartJitter.next(HeartJitter.after(jitterSeed, lowCount - index - 1))) : 0;
        return shake - (index == regenerationIndex && index < normalCount ? 2 : 0);
    }

    @Override
    public void render(PoseStack.Pose pose, VertexConsumer vertices) {
        render(pose, vertices, null);
    }

    void render(PoseStack.Pose pose, VertexConsumer vertices, HeartRowClip clip) {
        if (!usesRows()) {
            renderSmall(pose, vertices, (int) count, rowHeight());
            return;
        }
        HeartRowClip.Rows rows = clip == null ? HeartRowClip.Rows.ALL : clip.rows(pose.pose(), rowHeight());
        if (rows.first() > rows.last()) return;
        if (wide == null) {
            renderRows(pose.pose(), vertices, (long) rows.first(),
                    Math.min(HeartLayout.rows(count) - 1, (long) rows.last()));
        } else {
            BigInteger last = wide.count.subtract(BigInteger.ONE).divide(COLUMNS);
            renderWide(pose.pose(), vertices, exact(rows.first()),
                    Double.isFinite(rows.last()) ? last.min(exact(rows.last())) : last);
        }
    }

    private void renderSmall(PoseStack.Pose pose, VertexConsumer vertices, int count, int rowHeight) {
        long random = jitter ? HeartJitter.after(jitterSeed, 0) : 0;
        for (int index = count - 1; index >= 0; index--) {
            if (jitter) random = HeartJitter.next(random);
            float x = HeartLayout.x(index, count);
            float y = -12 - index / HeartLayout.PER_ROW * rowHeight
                    + HeartJitter.bit(random) - (index < normalCount && index == regenerationIndex ? 2 : 0);
            for (int layer = 0; layer < 3; layer++) {
                int slot = layer(index, layer);
                if (slot >= 0) quad(pose, vertices, x, y, slot);
            }
        }
    }

    private void renderRows(Matrix4f matrix, VertexConsumer vertices, long firstRow, long lastRow) {
        if (firstRow > lastRow) return;
        int rowHeight = rowHeight();
        long random = jitter ? HeartJitter.after(jitterSeed,
                Math.max(0, count - (lastRow + 1) * HeartLayout.PER_ROW)) : 0;
        for (long row = lastRow; row >= firstRow; row--) {
            long first = row * HeartLayout.PER_ROW;
            int columns = (int) Math.min(count - first, HeartLayout.PER_ROW);
            int normals = (int) Math.clamp(normalCount - first, 0, columns);
            int gold = columns == normals ? 0
                    : (int) Math.clamp(absorption - (first + normals - normalCount) * 2, 0, 2 * (columns - normals));
            random = renderRow(matrix, vertices, (float) (-12 - row * rowHeight), columns, normals,
                    (int) Math.clamp(health - first * 2, 0, 2 * normals),
                    (int) Math.clamp(previous - first * 2, 0, 2 * normals), gold,
                    regenerationIndex - first, random);
        }
    }

    private void renderWide(Matrix4f matrix, VertexConsumer vertices, BigInteger firstRow, BigInteger lastRow) {
        if (firstRow.compareTo(lastRow) > 0) return;
        BigInteger spacing = BigInteger.valueOf(rowHeight());
        long random = jitter ? HeartJitter.after(jitterSeed,
                wide.count.subtract(lastRow.add(BigInteger.ONE).multiply(COLUMNS)).max(BigInteger.ZERO).longValue()) : 0;
        for (BigInteger row = lastRow; row.compareTo(firstRow) >= 0; row = row.subtract(BigInteger.ONE)) {
            BigInteger first = row.multiply(COLUMNS);
            int columns = bounded(wide.count.subtract(first), HeartLayout.PER_ROW);
            int normals = bounded(wide.normalCount.subtract(first), columns);
            int gold = columns == normals ? 0
                    : remaining(wide.absorption, first.add(BigInteger.valueOf(normals)).subtract(wide.normalCount),
                            2 * (columns - normals));
            float y = row.multiply(spacing).add(BigInteger.valueOf(12)).negate().floatValue();
            random = renderRow(matrix, vertices, y, columns, normals,
                    remaining(wide.health, first, 2 * normals), remaining(wide.previous, first, 2 * normals),
                    gold, first.bitLength() > 63 ? -1 : regenerationIndex - first.longValue(), random);
        }
    }

    private static int remaining(BigInteger points, BigInteger first, int max) {
        return max == 0 ? 0 : bounded(points.subtract(first.shiftLeft(1)), max);
    }

    private static int bounded(BigInteger points, int max) {
        return points.signum() <= 0 ? 0 : points.compareTo(BigInteger.valueOf(max)) >= 0 ? max : points.intValue();
    }

    private long renderRow(Matrix4f matrix, VertexConsumer vertices, float yBase, int columns, int normals,
                           int health, int previous, int absorption, long regeneration, long random) {
        float left = HeartLayout.left(columns);
        for (int column = columns - 1; column >= 0; column--) {
            if (jitter) random = HeartJitter.next(random);
            boolean normal = column < normals;
            float x = left + column * 8;
            float y = yBase + (HeartJitter.bit(random) - (normal && column == regeneration ? 2 : 0));
            quad(matrix, vertices, x, y, container);
            if (flashing && normal) {
                int blink = slot(normalBase, HeartLayout.fillPoints(previous, column), true);
                if (blink >= 0) quad(matrix, vertices, x, y, blink);
            }
            int fill = normal ? slot(normalBase, HeartLayout.fillPoints(health, column), false)
                    : slot(absorptionBase, HeartLayout.fillPoints(absorption, column - normals), false);
            if (fill >= 0) quad(matrix, vertices, x, y, fill);
        }
        return random;
    }

    private void quad(PoseStack.Pose pose, VertexConsumer vertices, float x, float y, int slot) {
        float u0 = sprites.u0(slot), v0 = sprites.v0(slot);
        float u1 = sprites.u1(slot), v1 = sprites.v1(slot);
        vertex(pose, vertices, x, y, u0, v0);
        vertex(pose, vertices, x, y + 9, u0, v1);
        vertex(pose, vertices, x + 9, y + 9, u1, v1);
        vertex(pose, vertices, x + 9, y, u1, v0);
    }

    private void quad(Matrix4f matrix, VertexConsumer vertices, float x, float y, int slot) {
        float u0 = sprites.u0(slot), v0 = sprites.v0(slot);
        float u1 = sprites.u1(slot), v1 = sprites.v1(slot);
        vertex(matrix, vertices, x, y, u0, v0);
        vertex(matrix, vertices, x, y + 9, u0, v1);
        vertex(matrix, vertices, x + 9, y + 9, u1, v1);
        vertex(matrix, vertices, x + 9, y, u1, v0);
    }

    private void vertex(PoseStack.Pose pose, VertexConsumer vertices,
                        float x, float y, float u, float v) {
        vertices.addVertex(pose, x, y, 0).setColor(color).setUv(u, v).setLight(0xF000F0);
    }

    private void vertex(Matrix4f matrix, VertexConsumer vertices,
                        float x, float y, float u, float v) {
        float px = matrix.m00() * x + matrix.m10() * y + matrix.m30();
        float py = matrix.m01() * x + matrix.m11() * y + matrix.m31();
        float pz = matrix.m02() * x + matrix.m12() * y + matrix.m32();
        vertices.addVertex(px, py, pz)
                .setColor(color).setUv(u, v).setLight(0xF000F0);
    }
}
