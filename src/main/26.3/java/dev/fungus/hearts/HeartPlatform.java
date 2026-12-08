package dev.fungus.hearts;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;

public final class HeartPlatform {
    private static final SpriteId[] SPRITES = new SpriteId[48];

    static {
        for (int i = 0; i < SPRITES.length; i++) SPRITES[i] = new SpriteId(HeartSprites.ATLAS, HeartSprites.id(i));
    }

    private HeartPlatform() {}

    public static void rotate(PoseStack poses, Quaternionf orientation) { poses.rotate(orientation); }

    public static int sneakingColor(Minecraft client) {
        float background = client.gameRenderer.gameRenderState().optionsRenderState.getBackgroundOpacity(0.25f);
        float alpha = Math.max((background + 0.75f) * 0.5f, 0.5f);
        return net.minecraft.util.ARGB.color(alpha, -1);
    }

    public static boolean hidden(Minecraft client) { return client.gui.hud.isHidden(); }
    public static boolean hasScreen(Minecraft client) { return client.gui.screen() != null; }
    public static boolean invulnerable(LivingEntity entity) { return entity.damageCooldownTime > 0; }
    public static boolean zeroToOneDepth() { return RenderSystem.getDevice().getDeviceInfo().isZZeroToOne(); }
    public static double nameRange(AbstractClientPlayer player) {
        return player.getAttributeValue(Attributes.NAME_TAG_DISTANCE);
    }
    public static boolean hasScore(EntityRenderState state) { return state.scoreText != null; }
    public static TextureAtlasSprite sprite(Minecraft client, int slot) {
        return client.getAtlasManager().get(SPRITES[slot]);
    }
}
