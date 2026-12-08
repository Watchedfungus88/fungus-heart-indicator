package dev.fungus.hearts.ui;

import dev.fungus.hearts.HeartConfig;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HeartSettingsScreenTest {
    @Test void actualScreenHasThreeTogglesFourSlidersAndAnEntitiesButton() {
        Minecraft minecraft = mock(Minecraft.class);
        HeartSettingsScreen screen = new HeartSettingsScreen(minecraft, null, new HeartConfig(), config -> true);
        screen.width = 320;
        screen.height = 240;
        screen.init();
        assertEquals(8, screen.children().size());
        assertEquals(4, screen.children().stream().filter(Button.class::isInstance).count());
        assertEquals(4, screen.children().stream().filter(SettingSlider.class::isInstance).count());
        assertEquals(0, screen.children().stream().filter(Button.class::isInstance)
                .map(Button.class::cast).filter(button -> {
                    String label = button.getMessage().getString();
                    return label.equals("Done") || label.equals("Cancel") || label.equals("Reset");
                }).count());
    }

    @Test void actualEscapeSavesTheLatestSliderValueAndReturnsToParentWithoutABackup() {
        Minecraft minecraft = mock(Minecraft.class);
        Screen parent = mock(Screen.class);
        HeartConfig draft = new HeartConfig();
        AtomicInteger writes = new AtomicInteger();
        HeartSettingsScreen screen = new HeartSettingsScreen(minecraft, parent, draft, config -> {
            assertEquals(0, config.distance);
            writes.incrementAndGet();
            return true;
        });
        screen.width = 320;
        screen.height = 240;
        screen.init();
        SettingSlider distance = (SettingSlider) screen.children().get(3);
        distance.onClick(new MouseButtonEvent(distance.getX() + 256, distance.getY() + 5,
                new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
        assertEquals(0, draft.distance);
        assertEquals(HeartConfig.UNLIMITED_HEARTS, draft.normalHeartLimit);
        assertEquals(HeartConfig.UNLIMITED_HEARTS, draft.absorptionHeartLimit);
        assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0)));
        screen.removed();
        assertEquals(1, writes.get());
        verify(minecraft).setScreenAndShow(parent);
    }

    @Test void normalAndAbsorptionHeartSlidersDefaultToUnlimitedAndCanBeLimited() {
        Minecraft minecraft = mock(Minecraft.class);
        HeartConfig draft = new HeartConfig();
        AtomicInteger writes = new AtomicInteger();
        HeartSettingsScreen screen = new HeartSettingsScreen(minecraft, null, draft, config -> {
            assertEquals(37, config.normalHeartLimit);
            assertEquals(8, config.absorptionHeartLimit);
            writes.incrementAndGet();
            return true;
        });
        screen.width = 320;
        screen.height = 240;
        screen.init();
        SettingSlider normal = (SettingSlider) screen.children().get(4);
        SettingSlider absorption = (SettingSlider) screen.children().get(5);
        assertEquals(net.minecraft.network.chat.Component.translatable("fungus_hearts.normal_hearts_unlimited"),
                normal.getMessage());
        assertEquals(net.minecraft.network.chat.Component.translatable("fungus_hearts.absorption_hearts_unlimited"),
                absorption.getMessage());
        assertEquals(HeartConfig.UNLIMITED_HEARTS, draft.normalHeartLimit);
        assertEquals(HeartConfig.UNLIMITED_HEARTS, draft.absorptionHeartLimit);
        click(normal, 0);
        assertEquals(HeartConfig.MIN_HEART_LIMIT, draft.normalHeartLimit);
        assertEquals(HeartConfig.UNLIMITED_HEARTS, draft.absorptionHeartLimit);
        click(normal, 99);
        assertEquals(100, draft.normalHeartLimit);
        click(absorption, 99);
        assertEquals(100, draft.absorptionHeartLimit);
        click(normal, 100);
        click(absorption, 100);
        assertEquals(HeartConfig.UNLIMITED_HEARTS, draft.normalHeartLimit);
        assertEquals(HeartConfig.UNLIMITED_HEARTS, draft.absorptionHeartLimit);
        click(normal, 36);
        click(absorption, 7);
        screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0));
        screen.removed();
        assertEquals(1, writes.get());
    }

    private void click(SettingSlider slider, int step) {
        slider.onClick(new MouseButtonEvent(slider.getX() + 4 + (slider.getWidth() - 8) * step / 100.0,
                slider.getY() + 5, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
    }

    @Test void addedSlidersFitWithoutOverlapAtMinimumGuiSizeAndAfterResize() {
        Minecraft minecraft = mock(Minecraft.class);
        when(minecraft.getLastInputType()).thenReturn(net.minecraft.client.InputType.MOUSE);
        HeartSettingsScreen screen = new HeartSettingsScreen(minecraft, null, new HeartConfig(), config -> true);
        for (int width : new int[] {320, 321, 854}) {
            for (int height : new int[] {240, 241, 256, 300, 480}) {
                screen.resize(width, height);
                int previousBottom = 0;
                for (var child : screen.children()) {
                    var widget = (net.minecraft.client.gui.components.AbstractWidget) child;
                    assertTrue(widget.getY() >= previousBottom + 2);
                    assertTrue(widget.getY() + widget.getHeight() <= height - 12);
                    assertTrue(widget.getX() >= 0 && widget.getX() + widget.getWidth() <= width);
                    previousBottom = widget.getY() + widget.getHeight();
                }
            }
        }
    }

    @Test void togglesAlsoSaveWithoutAnyDoneButton() {
        Minecraft minecraft = mock(Minecraft.class);
        HeartConfig draft = new HeartConfig();
        AtomicInteger writes = new AtomicInteger();
        HeartSettingsScreen screen = new HeartSettingsScreen(minecraft, null, draft, config -> {
            assertFalse(config.enabled);
            writes.incrementAndGet();
            return true;
        });
        screen.width = 320;
        screen.height = 240;
        screen.init();
        ((Button) screen.children().getFirst()).onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
        screen.onClose();
        assertEquals(1, writes.get());
        verify(minecraft).setScreenAndShow(null);
    }

    @Test void shortSettingsPageScrollsToTheSameControlsWithMouseAndKeyboard() {
        Minecraft minecraft = mock(Minecraft.class);
        when(minecraft.getLastInputType()).thenReturn(InputType.KEYBOARD_TAB);
        HeartSettingsScreen screen = new HeartSettingsScreen(minecraft, null, new HeartConfig(), config -> true);
        screen.resize(250, 150);
        assertEquals(1, screen.children().size());
        AbstractContainerWidget panel = (AbstractContainerWidget) screen.children().getFirst();
        Button entities = (Button) panel.children().getLast();
        assertEquals(8, panel.children().size());
        assertTrue(entities.getBottom() > panel.getBottom());
        assertTrue(screen.mouseScrolled(125, 80, 0, -100));
        assertTrue(entities.getBottom() <= panel.getBottom());
        assertTrue(entities.getRight() <= screen.width);
        assertTrue(screen.mouseScrolled(125, 80, 0, 100));
        panel.setFocused(entities);
        assertTrue(entities.getBottom() <= panel.getBottom());
    }

    @Test void saveFailureOffersExplicitRetryAndEscapeDoesNotDiscard() throws Exception {
        Minecraft minecraft = mock(Minecraft.class);
        when(minecraft.getLastInputType()).thenReturn(InputType.MOUSE);
        when(minecraft.getNarrator()).thenReturn(mock(net.minecraft.client.GameNarrator.class));
        var font = Minecraft.class.getField("font");
        font.setAccessible(true);
        font.set(minecraft, mock(Font.class));
        Screen parent = mock(Screen.class);
        AtomicInteger attempts = new AtomicInteger();
        HeartConfig draft = new HeartConfig();
        HeartSettingsScreen screen = new HeartSettingsScreen(minecraft, parent, draft,
                config -> attempts.incrementAndGet() > 2);
        screen.width = 320;
        screen.height = 240;
        screen.init();
        ((Button) screen.children().getFirst()).onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
        KeyEvent escape = new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0);
        try (var instance = mockStatic(Minecraft.class)) {
            instance.when(Minecraft::getInstance).thenReturn(minecraft);
            assertTrue(screen.keyPressed(escape));
            ArgumentCaptor<Screen> opened = ArgumentCaptor.forClass(Screen.class);
            verify(minecraft).setScreenAndShow(opened.capture());
            ConfirmScreen recovery = assertInstanceOf(ConfirmScreen.class, opened.getValue());
            assertTrue(recovery.keyPressed(escape));
            verify(minecraft).setScreenAndShow(screen);
            assertFalse(draft.enabled);
            assertEquals(1, attempts.get());

            screen.onClose();
            verify(minecraft, times(3)).setScreenAndShow(opened.capture());
            recovery = assertInstanceOf(ConfirmScreen.class, opened.getValue());
            recovery.init(250, 150);
            Button retry = recovery.children().stream().filter(Button.class::isInstance)
                    .map(Button.class::cast).findFirst().orElseThrow();
            assertEquals(net.minecraft.network.chat.Component.translatable("fungus_hearts.retry"), retry.getMessage());
            assertTrue(retry.getX() >= 0 && retry.getBottom() <= recovery.height);
            retry.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
            verify(minecraft).setScreenAndShow(parent);
            assertEquals(3, attempts.get());
        }
    }
}
