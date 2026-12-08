package dev.fungus.hearts.ui;

import dev.fungus.hearts.HeartConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

abstract class SettingsScreen extends Screen {
    private final Screen parent;
    protected final HeartConfig draft;
    private final SettingsAutosave autosave;

    SettingsScreen(Minecraft minecraft, Screen parent, HeartConfig draft, SettingsAutosave autosave, String title) {
        super(minecraft, minecraft.font, text(title));
        this.parent = parent;
        this.draft = draft;
        this.autosave = autosave;
    }

    protected static Component text(String key, Object... args) {
        return Component.translatable("fungus_hearts." + key, args);
    }

    protected final SettingsAutosave autosave() { return autosave; }
    protected final boolean saveFailed() { return autosave.failed(); }
    protected final void changed() { autosave.changed(now()); }
    @Override public void tick() { autosave.tick(now()); }

    @Override public void onClose() {
        if (autosave.flush()) {
            minecraft.setScreenAndShow(parent);
            return;
        }
        minecraft.setScreenAndShow(new ConfirmScreen(retry -> {
            if (retry) {
                if (!autosave.flush()) return;
            } else {
                autosave.discard();
            }
            minecraft.setScreenAndShow(parent);
        }, text("save_problem"), text("save_recovery"), text("retry"), text("discard_exit")) {
            @Override protected void repositionElements() {
                for (var child : children()) {
                    if (child instanceof Button button) button.setWidth(Math.clamp((width - 20) / 2, 20, 150));
                    if (child instanceof MultiLineTextWidget message) message.setMaxWidth(Math.max(20, width - 16));
                }
                super.repositionElements();
            }

            @Override public boolean keyPressed(KeyEvent event) {
                if (!event.isEscape()) return super.keyPressed(event);
                SettingsScreen.this.minecraft.setScreenAndShow(SettingsScreen.this);
                return true;
            }
        });
    }

    @Override public void removed() {
        if (!autosave.failed()) autosave.flush();
        super.removed();
    }

    private static long now() { return System.nanoTime() / 1_000_000; }
}
