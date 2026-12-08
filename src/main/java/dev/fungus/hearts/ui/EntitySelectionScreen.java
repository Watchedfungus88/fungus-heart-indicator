package dev.fungus.hearts.ui;

import dev.fungus.hearts.HeartConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public abstract class EntitySelectionScreen extends SettingsScreen {
    private static final int SHORT_HEIGHT = 90;
    private final EntitySelection selection;
    private final List<Button> rows = new ArrayList<>();
    private EditBox search;
    private Button previous, next;
    private String query = "";
    private int listTop, listBottom, left, listWidth;

    protected EntitySelectionScreen(Minecraft minecraft, Screen parent, HeartConfig draft,
                                    SettingsAutosave autosave, EntitySelection selection) {
        super(minecraft, parent, draft, autosave, "entities");
        this.selection = selection;
    }

    @Override
    protected void init() {
        rows.clear();
        boolean compact = height < 160;
        boolean sharedFooter = height < 120;
        boolean shortScreen = height < SHORT_HEIGHT;
        listWidth = Math.min(360, Math.max(20, width - (sharedFooter ? 16 : 40)));
        left = (width - listWidth) / 2;
        int searchY = shortScreen ? 11 : sharedFooter ? 14 : compact ? 17 : 38;
        int footer = height - (shortScreen ? 22 : sharedFooter ? 32 : compact ? 58 : 70);
        // On short screens the search and one row share the space above the footer.
        int controlHeight = shortScreen ? Math.clamp((footer - searchY - 3) / 2, 12, 20) : 20;
        listTop = shortScreen ? searchY + controlHeight + 2 : searchY + (sharedFooter ? 22 : compact ? 23 : 28);
        int rowCount = Math.clamp((footer - listTop - 4) / 24, 1, 12);
        listBottom = Math.min(footer, listTop + rowCount * 24);
        selection.pageSize(rowCount);
        search = addRenderableWidget(new EditBox(font, left, searchY, listWidth, controlHeight, text("entity_search")));
        search.setMaxLength(128);
        search.setHint(text("entity_search"));
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            selection.search(value);
            refreshRows();
        });
        for (int i = 0; i < rowCount; i++) {
            int row = i;
            rows.add(addRenderableWidget(Button.builder(CommonComponents.EMPTY, button -> toggle(row))
                    .bounds(left, listTop + i * 24, listWidth, controlHeight).build()));
        }
        int arrowWidth = sharedFooter ? 20 : 30;
        int pagerWidth = sharedFooter ? listWidth * 2 / 3 : listWidth;
        int pagerCenter = sharedFooter ? left + pagerWidth / 2 : width / 2;
        int pageButtonOffset = Math.min(60, Math.max(arrowWidth / 2, (pagerWidth - arrowWidth - 4) / 2));
        previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1))
                .bounds(pagerCenter - pageButtonOffset - arrowWidth / 2, footer, arrowWidth, 20).build());
        previous.setTooltip(Tooltip.create(text("previous_page")));
        next = addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1))
                .bounds(pagerCenter + pageButtonOffset - arrowWidth / 2, footer, arrowWidth, 20).build());
        next.setTooltip(Tooltip.create(text("next_page")));
        int backWidth = sharedFooter ? listWidth - pagerWidth - 4 : Math.min(200, listWidth);
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(sharedFooter ? left + listWidth - backWidth : width / 2 - backWidth / 2,
                        sharedFooter ? footer : height - (compact ? 34 : 40), backWidth, 20).build());
        refreshRows();
        setInitialFocus(search);
    }

    private void toggle(int row) {
        List<EntitySelection.Choice> choices = selection.rows();
        if (row >= choices.size()) return;
        String id = choices.get(row).id();
        draft.setEntityEnabled(id, !draft.entityEnabled(id));
        changed();
        refreshRows();
    }

    private void refreshRows() {
        List<EntitySelection.Choice> choices = selection.rows();
        for (int i = 0; i < rows.size(); i++) {
            Button button = rows.get(i);
            button.visible = button.active = i < choices.size();
            if (button.visible) {
                EntitySelection.Choice choice = choices.get(i);
                button.setMessage(choice.name().copy().append(": ").append(draft.entityEnabled(choice.id())
                        ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF));
                button.setTooltip(Tooltip.create(Component.literal(choice.id())));
            }
        }
        if (previous != null) previous.active = selection.page() > 0;
        if (next != null) next.active = selection.page() + 1 < selection.pages();
    }

    private void changePage(int delta) {
        selection.move(delta);
        refreshRows();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x >= left && x < left + listWidth && y >= listTop && y < listBottom && vertical != 0) {
            changePage(vertical > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    protected Component pageLabel() { return Component.literal((selection.page() + 1) + " / " + selection.pages()); }
    protected int pageLabelX() { return (previous.getRight() + next.getX()) / 2; }
    protected int pageLabelY() { return previous.getY() + 6; }
    protected int titleY() { return height < SHORT_HEIGHT ? 1 : height < 160 ? 4 : 16; }
    protected int noMatchesY() { return listTop + 4; }
    protected boolean noMatches() { return selection.matches() == 0; }
}
