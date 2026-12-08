package dev.fungus.hearts.ui;

import dev.fungus.hearts.HeartConfig;
import dev.fungus.hearts.HeartFrame;
import dev.fungus.hearts.HeartIndicator;
import dev.fungus.hearts.HeartLayout;
import dev.fungus.hearts.HeartSprites;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;

public final class HeartSettingsScreen extends HeartSettingsControls {
    public HeartSettingsScreen(Minecraft minecraft, Screen parent) {
        this(minecraft, parent, HeartIndicator.config().copy(), HeartIndicator::save);
    }

    HeartSettingsScreen(Minecraft minecraft, Screen parent, HeartConfig draft, Predicate<HeartConfig> save) {
        super(minecraft, parent, draft, save);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, titleY(), 0xFFFFFFFF);
        HeartFrame preview = preview();
        float scale = draft.scale;
        graphics.pose().pushMatrix();
        graphics.pose().translate(width / 2.0f, top - 18);
        graphics.pose().scale(scale, scale);
        int count = preview.count().intValueExact();
        for (int i = count - 1; i >= 0; i--) {
            int x = Math.round(HeartLayout.x(i, count));
            int y = -i / HeartLayout.PER_ROW * preview.rowHeight() + Math.round(preview.offset(i));
            for (int layer = 0; layer < 3; layer++) {
                int sprite = preview.layer(i, layer);
                if (sprite >= 0) graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HeartSprites.id(sprite), x, y, 9, 9);
            }
        }
        graphics.pose().popMatrix();
        if (saveFailed()) graphics.centeredText(font, text("save_problem"), width / 2, warningY(), 0xFFFF7777);
    }
}
