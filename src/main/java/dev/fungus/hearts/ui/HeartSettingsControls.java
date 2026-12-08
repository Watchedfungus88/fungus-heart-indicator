package dev.fungus.hearts.ui;

import dev.fungus.hearts.HeartConfig;
import dev.fungus.hearts.HeartFrame;
import dev.fungus.hearts.HeartSprites;
import dev.fungus.hearts.HeartStyle;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

abstract class HeartSettingsControls extends SettingsScreen {
    protected int top;

    HeartSettingsControls(Minecraft minecraft, Screen parent, HeartConfig draft, Predicate<HeartConfig> save) {
        super(minecraft, parent, draft, new SettingsAutosave(draft, save), "title");
    }

    @Override
    protected void init() {
        top = Math.min(Math.max(52, (height - 180) / 2), Math.max(0, height - 36));
        int contentWidth = Math.min(260, Math.max(20, width - 32));
        LinearLayout column = LinearLayout.vertical().spacing(2);
        column.addChild(toggle(contentWidth, "enabled", draft.enabled, button -> {
            draft.enabled = !draft.enabled;
            button.setMessage(label("enabled", draft.enabled));
            changed();
        }));
        column.addChild(toggle(contentWidth, "animations", draft.animations, button -> {
            draft.animations = !draft.animations;
            button.setMessage(label("animations", draft.animations));
            changed();
        })).setTooltip(Tooltip.create(text("animations_tip")));
        column.addChild(toggle(contentWidth, "self", draft.showSelf, button -> {
            draft.showSelf = !draft.showSelf;
            button.setMessage(label("self", draft.showSelf));
            changed();
        })).setTooltip(Tooltip.create(text("self_tip")));
        column.addChild(new SettingSlider(0, 0, contentWidth,
                SliderValues.DISTANCE_STEPS, SliderValues.distanceStep(draft.distance),
                step -> SliderValues.distance(step) == HeartConfig.UNLIMITED_DISTANCE
                        ? text("distance_unlimited") : text("distance", SliderValues.distance(step)),
                step -> { draft.distance = SliderValues.distance(step); changed(); }))
                .setTooltip(Tooltip.create(text("distance_tip")));
        column.addChild(new SettingSlider(0, 0, contentWidth,
                SliderValues.HEART_LIMIT_STEPS, SliderValues.heartLimitStep(draft.normalHeartLimit),
                step -> SliderValues.heartLimit(step) == HeartConfig.UNLIMITED_HEARTS
                        ? text("normal_hearts_unlimited") : text("normal_hearts", SliderValues.heartLimit(step)),
                step -> { draft.normalHeartLimit = SliderValues.heartLimit(step); changed(); }))
                .setTooltip(Tooltip.create(text("heart_limit_tip")));
        column.addChild(new SettingSlider(0, 0, contentWidth,
                SliderValues.HEART_LIMIT_STEPS, SliderValues.heartLimitStep(draft.absorptionHeartLimit),
                step -> SliderValues.heartLimit(step) == HeartConfig.UNLIMITED_HEARTS
                        ? text("absorption_hearts_unlimited") : text("absorption_hearts", SliderValues.heartLimit(step)),
                step -> { draft.absorptionHeartLimit = SliderValues.heartLimit(step); changed(); }))
                .setTooltip(Tooltip.create(text("heart_limit_tip")));
        column.addChild(new SettingSlider(0, 0, contentWidth,
                SliderValues.SIZE_STEPS, SliderValues.sizeStep(draft.scale),
                step -> text("size", Math.round(SliderValues.size(step) * 100)),
                step -> { draft.scale = SliderValues.size(step); changed(); }))
                .setTooltip(Tooltip.create(text("size_tip")));
        column.addChild(Button.builder(text("entities"), button ->
                minecraft.setScreenAndShow(new EntitySettingsScreen(minecraft, this, draft, autosave())))
                .size(contentWidth, 20).build());

        column.arrangeElements();
        int available = Math.max(20, height - top - 14);
        if (column.getHeight() > available) {
            ScrollableLayout scroll = new ScrollableLayout(minecraft, column, available);
            scroll.setMaxHeight(available);
            scroll.arrangeElements();
            scroll.setX((width - scroll.getWidth()) / 2);
            scroll.setY(top);
            scroll.visitWidgets(this::addRenderableWidget);
        } else {
            column.setX((width - contentWidth) / 2);
            column.setY(top);
            column.visitWidgets(this::addRenderableWidget);
        }
    }

    protected final HeartFrame preview() {
        long time = System.nanoTime() / 50_000_000L % 160;
        boolean damaged = time < 80;
        return new HeartFrame(damaged ? 13 : 17, 20, 4, damaged ? 20 : 13,
                time, damaged && time % 80 < 20 && (20 - time % 80) / 3 % 2 == 1,
                HeartStyle.NORMAL, !damaged, false, draft.animations, draft.scale,
                HeartSprites.get(), draft.normalHeartLimit, draft.absorptionHeartLimit, -1);
    }

    protected final int titleY() { return Math.max(0, top - 44); }
    protected final int warningY() { return Math.min(top + 178, height - 12); }

    private static Component label(String key, boolean enabled) {
        return text(key).copy().append(": ").append(enabled ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private static Button toggle(int width, String key, boolean value, Button.OnPress onPress) {
        return Button.builder(label(key, value), onPress).size(width, 20).build();
    }
}
