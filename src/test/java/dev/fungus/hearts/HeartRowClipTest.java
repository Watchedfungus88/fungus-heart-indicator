package dev.fungus.hearts;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HeartRowClipTest {
    @Test void clippedEmissionPreservesTheVisibleVanillaLayersPositionsAndOrder() {
        for (boolean zeroToOne : new boolean[] {false, true}) {
            boolean clippedAny = false;
            boolean visibleAny = false;
            for (int mode = 0; mode < 3; mode++) {
                Matrix4f projection = mode == 0
                        ? new Matrix4f().setOrtho(-1.2f, 1.2f, -1, 1, 0.1f, 40, zeroToOne)
                        : new Matrix4f().setPerspective(1.2f, 1.4f, 0.05f, 40, zeroToOne).rotateZ(0.12f);
                Matrix4f view = new Matrix4f().rotateY(0.1f).rotateX(-0.05f);
                PoseStack pose = pose(0.5f, mode == 2 ? -8 : -1, -3);
                pose.last().pose().rotateX(mode == 0 ? 0f : 0.2f).rotateZ(0.4f);
                for (float health : new float[] {2, 311, 901}) {
                    HeartFrame frame = HeartFrameTest.frame(health, 901, health == 2 ? 0 : 13,
                            901, 6, true, HeartStyle.POISONED, true, true, true);
                    Mesh uncropped = draw(frame, pose, null);
                    Mesh cropped = draw(frame, pose, new HeartRowClip(projection, view, zeroToOne));
                    List<List<Vertex>> expected = visible(uncropped, projection, view, zeroToOne);
                    visibleAny |= !expected.isEmpty();
                    clippedAny |= cropped.vertices.size() < uncropped.vertices.size();
                    assertEquals(expected, visible(cropped, projection, view, zeroToOne));
                }
            }
            assertTrue(clippedAny, "comparison exercises clipped rows");
            assertTrue(visibleAny, "comparison exercises on-screen quads");
        }
    }

    @Test void wideAndOrdinaryCountsDrawTheSameVisibleAreaAndDontAllocatePoolSizedJitter() {
        Matrix4f projection = new Matrix4f().setOrtho(-2, 2, -1, 0.75f, 0.1f, 100);
        Matrix4f view = new Matrix4f();
        PoseStack pose = pose(0, -1, -3);
        HeartRowClip clip = new HeartRowClip(projection, view, false);
        HeartFrame warden = HeartFrameTest.frame(500, 500, 0, 500, 0, false,
                HeartStyle.NORMAL, false, false, false);
        HeartFrame huge = HeartFrameTest.frame(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
                Float.MAX_VALUE, 0, false, HeartStyle.NORMAL, false, false, false);
        HeartFrame nearDeath = HeartFrameTest.frame(1, Float.MAX_VALUE, 0, Float.MAX_VALUE,
                3, true, HeartStyle.NORMAL, true, false, true);
        assertTimeoutPreemptively(Duration.ofSeconds(4), () -> {
            Mesh wardenMesh = draw(warden, pose, null);
            Mesh hugeMesh = draw(huge, pose, clip);
            assertFalse(hugeMesh.vertices.isEmpty());
            assertEquals(visible(wardenMesh, projection, view, false), visible(hugeMesh, projection, view, false));
            assertTrue(hugeMesh.vertices.size() < wardenMesh.vertices.size());
            assertFalse(draw(nearDeath, pose, clip).vertices.isEmpty());
        });
    }

    @Test void liveClipUsesTheCpuMatrixUploadedToTheCurrentlyBoundBuffer() throws Exception {
        Class<?> slice = RenderSystem.class.getMethod("getProjectionMatrixBuffer").getReturnType();
        Object world = mock(slice);
        Object other = mock(slice);
        Matrix4f projection = new Matrix4f().setPerspective(1.1f, 1.4f, 0.1f, 30);
        HeartRowClip.uploaded(world, projection);
        HeartRowClip.uploaded(other, new Matrix4f().scaling(5));
        Matrix4f expected = new Matrix4f(projection);
        projection.identity();
        try (var render = mockStatic(RenderSystem.class); var platform = mockStatic(HeartPlatform.class)) {
            render.when(RenderSystem::getProjectionMatrixBuffer).thenAnswer(invocation -> world);
            Matrix4fStack view = new Matrix4fStack(2);
            render.when(RenderSystem::getModelViewStack).thenReturn(view);
            platform.when(HeartPlatform::zeroToOneDepth).thenReturn(true);
            HeartRowClip clip = HeartRowClip.current();
            assertEquals(expected, clip.projection());
            assertSame(view, clip.view());
            assertTrue(clip.zeroToOneDepth());
            render.when(RenderSystem::getProjectionMatrixBuffer).thenAnswer(invocation -> null);
            assertNull(HeartRowClip.current());
        }
    }

    private PoseStack pose(float x, float y, float z) {
        PoseStack pose = new PoseStack();
        pose.translate(x, y, z);
        pose.scale(0.025f, -0.025f, 0.025f);
        return pose;
    }

    private Mesh draw(HeartFrame frame, PoseStack pose, HeartRowClip clip) {
        Mesh mesh = new Mesh();
        frame.render(pose.last(), mesh, clip);
        return mesh;
    }

    private static List<List<Vertex>> visible(Mesh mesh, Matrix4f projection, Matrix4f view, boolean zeroToOne) {
        List<List<Vertex>> result = new ArrayList<>();
        Matrix4f shader = new Matrix4f(projection).mul(view);
        for (int i = 0; i < mesh.vertices.size(); i += 4) {
            List<Vertex> quad = mesh.vertices.subList(i, i + 4);
            List<Vector4f> polygon = quad.stream().map(v -> shader.transform(new Vector4f(v.x, v.y, v.z, 1))).toList();
            for (int plane = 0; plane < 6 && !polygon.isEmpty(); plane++) {
                List<Vector4f> next = new ArrayList<>();
                Vector4f a = polygon.getLast();
                float fa = side(a, plane, zeroToOne);
                for (Vector4f b : polygon) {
                    float fb = side(b, plane, zeroToOne);
                    if ((fa < 0) != (fb < 0)) {
                        next.add(new Vector4f(a).lerp(b, fa / (fa - fb)));
                    }
                    if (fb >= 0) next.add(b);
                    a = b;
                    fa = fb;
                }
                polygon = next;
            }
            if (polygon.size() >= 3) result.add(quad);
        }
        return result;
    }

    private static float side(Vector4f p, int plane, boolean zeroToOne) {
        return switch (plane) {
            case 0 -> p.w + p.x;
            case 1 -> p.w - p.x;
            case 2 -> p.w + p.y;
            case 3 -> p.w - p.y;
            case 4 -> zeroToOne ? p.z : p.w + p.z;
            default -> p.w - p.z;
        };
    }

    private record Vertex(float x, float y, float z, int color, float u, float v, int lightU, int lightV) {}

    private static final class Mesh implements VertexConsumer {
        private final List<Vertex> vertices = new ArrayList<>();
        private float x, y, z, u, v;
        private int color;

        @Override public VertexConsumer addVertex(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor(a << 24 | r << 16 | g << 8 | b);
        }
        @Override public VertexConsumer setColor(int color) { this.color = color; return this; }
        @Override public VertexConsumer setUv(float u, float v) { this.u = u; this.v = v; return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) {
            vertices.add(new Vertex(x, y, z, color, this.u, this.v, u, v));
            return this;
        }
        public VertexConsumer setUv3(float u, float v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float width) { return this; }
    }
}
