package net.adeptstack.ui.screens;

import net.adeptstack.client.doorSound.DoorSoundDefinition;
import net.adeptstack.client.doorSound.DoorSoundPlayer;
import net.adeptstack.client.doorSound.DoorSoundRegistry;
import net.adeptstack.client.doorSound.SoundLengths;
import net.adeptstack.ui.controls.DoorSoundButton;
import net.adeptstack.utils.DoorSettings;
import net.createmod.catnip.data.Iterate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static net.adeptstack.Main.MOD_ID;

/**
 * Lets players pick the opening and the closing sound of a door. The animation durations follow the sounds.
 * Below the closing sound, players can turn off the warning trains play before their doors close, and whether a door
 * opened by hand closes on its own.
 */
public class DoorSettingsScreen extends Screen {

    /** Where the label of a checkbox starts, right of the 17 pixel box. */
    private static final int CHECKBOX_LABEL_X = 21;
    private static final String LANG = "gui." + MOD_ID + ".door_settings.";

    private static final int SLOT = DoorSoundButton.SIZE;
    private static final int SLOTS_PER_ROW = 10;
    private static final int MAX_VISIBLE_ROWS = 3;
    private static final int MARGIN = 8;
    private static final int GRID_WIDTH = SLOT * SLOTS_PER_ROW;
    private static final int WINDOW_WIDTH = GRID_WIDTH + 2 * MARGIN;

    private static final int TITLE_HEIGHT = 20;
    private static final int HEADER_HEIGHT = 12;
    private static final int LINKED_ROW_HEIGHT = 20;
    private static final int BUTTON_HEIGHT = 20;

    private static final int PANEL_COLOR = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFFFFFFF;
    private static final int PANEL_SHADOW = 0xFF555555;
    private static final int PANEL_OUTLINE = 0xFF000000;
    private static final int TEXT_COLOR = 0x404040;
    private static final int INFO_COLOR = 0x707070;
    private static final int DISABLED_COLOR = 0x8B8B8B;

    /** Used when a warning sound cannot be measured and its definition fixes no duration. */
    private static final int DEFAULT_WARNING_TICKS = 40;

    private final DoorSettings defaults;
    private final Consumer<DoorSettings> onDone;
    private DoorSettings settings;
    private boolean linked;

    private final Section openSection = new Section(true);
    private final Section closeSection = new Section(false);
    private int guiLeft;
    private int guiTop;
    private int windowHeight;
    private int linkedY;
    private int warningY;
    private int autoCloseY;
    private Checkbox warningBox;

    public DoorSettingsScreen(DoorSettings settings, DoorSettings defaults, Consumer<DoorSettings> onDone) {
        super(Component.translatable(LANG + "title"));
        this.settings = settings;
        this.defaults = defaults;
        this.onDone = onDone;
        this.linked = settings.openSound().equals(settings.closeSound());
    }

    @Override
    protected void init() {
        // fewer rows of sounds at once if the window would not fit, Minecraft only guarantees a height of 240
        for (int rows = MAX_VISIBLE_ROWS; rows > 0; rows--) {
            openSection.maxRows = rows;
            closeSection.maxRows = rows;
            openSection.setOptions(options(true));
            closeSection.setOptions(options(false));
            windowHeight = TITLE_HEIGHT + openSection.height() + 6 + LINKED_ROW_HEIGHT + 4 + closeSection.height()
                    + 4 + 2 * LINKED_ROW_HEIGHT + 6 + BUTTON_HEIGHT + MARGIN;
            if (windowHeight <= height)
                break;
        }
        guiLeft = (width - WINDOW_WIDTH) / 2;
        guiTop = (height - windowHeight) / 2;

        int y = layoutSection(openSection, guiTop + TITLE_HEIGHT) + 6;

        linkedY = y;
        // the label is drawn in render(), the vanilla one is white and hard to read on this background
        Component linkedLabel = Component.translatable(LANG + "linked");
        Checkbox linkedBox = labelledCheckbox(guiLeft + MARGIN, y, linkedLabel, linked, value -> setLinked(value));
        linkedBox.setTooltip(Tooltip.create(Component.translatable(LANG + "linked.tooltip")));
        addRenderableWidget(linkedBox);
        y += LINKED_ROW_HEIGHT + 4;

        y = layoutSection(closeSection, y) + 4;

        warningY = y;
        Component warningLabel = Component.translatable(LANG + "warning");
        warningBox = labelledCheckbox(guiLeft + MARGIN, y, warningLabel, settings.warning(),
                value -> settings = settings.withWarning(value));
        addRenderableWidget(warningBox);
        updateWarningBox();
        y += LINKED_ROW_HEIGHT;

        autoCloseY = y;
        Checkbox autoCloseBox = labelledCheckbox(guiLeft + MARGIN, y, Component.translatable(LANG + "auto_close"),
                settings.autoClose(), value -> settings = settings.withAutoClose(value));
        autoCloseBox.setTooltip(Tooltip.create(Component.translatable(LANG + "auto_close.tooltip")));
        addRenderableWidget(autoCloseBox);
        y += LINKED_ROW_HEIGHT + 6;

        addRenderableWidget(Button.builder(Component.translatable(LANG + "reset"), button -> {
                    settings = defaults;
                    linked = defaults.openSound().equals(defaults.closeSound());
                    rebuildWidgets();
                })
                .bounds(guiLeft + MARGIN, y, 50, BUTTON_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable(LANG + "reset.tooltip")))
                .build());
        int right = guiLeft + WINDOW_WIDTH - MARGIN;
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(right - 60 - 4 - 60, y, 60, BUTTON_HEIGHT)
                .build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
                    onDone.accept(settings);
                    onClose();
                })
                .bounds(right - 60, y, 60, BUTTON_HEIGHT)
                .build());
    }

    /** @return the y below the section */
    private int layoutSection(Section section, int y) {
        section.headerY = y;
        section.gridY = y + HEADER_HEIGHT + 2;

        int first = section.scroll * SLOTS_PER_ROW;
        int last = Math.min(section.options.size(), first + section.maxRows * SLOTS_PER_ROW);
        for (int i = first; i < last; i++) {
            DoorSoundDefinition option = section.options.get(i);
            int slot = i - first;
            boolean known = DoorSoundRegistry.INSTANCE.get(option.id()) != null;
            addRenderableWidget(new DoorSoundButton(
                    guiLeft + MARGIN + (slot % SLOTS_PER_ROW) * SLOT,
                    section.gridY + (slot / SLOTS_PER_ROW) * SLOT,
                    known ? iconOf(option) : null,
                    option.name(),
                    () -> settings.sound(section.open).equals(option.id()),
                    button -> select(section.open, option)));
        }
        return section.gridY + section.visibleRows() * SLOT;
    }

    /** @return everything that can be picked for the given direction, in screen order */
    private List<DoorSoundDefinition> options(boolean open) {
        List<DoorSoundDefinition> options = new ArrayList<>();
        ResourceLocation selected = settings.sound(open);
        // a sound this client does not know, e.g. from a resource pack it does not have, stays visible and selected
        if (DoorSoundRegistry.INSTANCE.get(selected) == null)
            options.add(new DoorSoundDefinition(selected,
                    Component.translatable(LANG + "unknown_sound", selected.toString()), null, null, null, null, null,
                    null, null, Integer.MIN_VALUE));
        for (DoorSoundDefinition definition : DoorSoundRegistry.INSTANCE.all())
            if (definition.supports(open))
                options.add(definition);
        return options;
    }

    private ResourceLocation iconOf(DoorSoundDefinition definition) {
        ResourceLocation icon = definition.icon();
        if (icon == null || Minecraft.getInstance().getResourceManager().getResource(icon).isEmpty())
            return DoorSoundButton.FALLBACK_ICON;
        return icon;
    }

    private void select(boolean open, DoorSoundDefinition option) {
        if (linked) {
            for (boolean direction : Iterate.trueAndFalse)
                if (option.supports(direction))
                    settings = withSound(direction, option);
        } else {
            settings = withSound(open, option);
        }
        updateWarningBox();
        DoorSoundPlayer.playPreview(DoorSoundRegistry.INSTANCE.get(option.id()), open);
    }

    /** @return the settings with the sound of one direction replaced, along with its duration and warning */
    private DoorSettings withSound(boolean open, DoorSoundDefinition option) {
        DoorSettings changed = settings.with(open, option.id(), durationFor(option, open));
        return open ? changed : changed.withWarningDuration(warningDurationFor(option));
    }

    /** The warning before closing belongs to the closing sound, and lasts as long as its warning sound plays. */
    private int warningDurationFor(DoorSoundDefinition option) {
        // a sound this client does not know keeps whatever warning it had
        if (DoorSoundRegistry.INSTANCE.get(option.id()) == null)
            return settings.warningDuration();
        ResourceLocation sound = option.warningSound();
        if (sound == null)
            return 0;
        if (option.warningDuration() != null)
            return option.warningDuration();
        int measured = SoundLengths.ticks(sound);
        return measured > 0 ? measured : DEFAULT_WARNING_TICKS;
    }

    /** The checkbox can only be used if the closing sound comes with a warning. */
    private void updateWarningBox() {
        if (warningBox == null)
            return;
        warningBox.active = settings.warningDuration() > 0;
        warningBox.setTooltip(Tooltip.create(Component.translatable(LANG + (warningBox.active ? "warning.tooltip" : "warning.none"))));
    }

    /** The animation takes as long as the sound plays, unless the definition fixes a duration. */
    private int durationFor(DoorSoundDefinition option, boolean open) {
        // a sound this client does not know keeps whatever duration it had
        if (DoorSoundRegistry.INSTANCE.get(option.id()) == null)
            return settings.duration(open);
        Integer fixed = option.duration(open);
        if (fixed != null)
            return fixed;
        ResourceLocation sound = option.sound(open);
        int measured = sound == null ? -1 : SoundLengths.ticks(sound);
        return measured > 0 ? measured : defaults.duration(open);
    }

    private void setLinked(boolean linked) {
        this.linked = linked;
        if (!linked)
            return;
        DoorSoundDefinition open = DoorSoundRegistry.INSTANCE.get(settings.openSound());
        if (open == null)
            settings = settings.with(false, settings.openSound(), settings.closeDuration());
        else if (open.supports(false))
            settings = withSound(false, open);
        updateWarningBox();
    }

    /**
     * A checkbox without its own label: the vanilla label is white and hard to read on this background, render()
     * draws it instead. The checkbox still reaches over the label, so clicking the text toggles it too.
     */
    private Checkbox labelledCheckbox(int x, int y, Component label, boolean selected, java.util.function.Consumer<Boolean> onChange) {
        Checkbox box = Checkbox.builder(Component.empty(), font)
                .pos(x, y)
                .selected(selected)
                .onValueChange((checkbox, value) -> onChange.accept(value))
                .build();
        box.setWidth(CHECKBOX_LABEL_X + font.width(label));
        return box;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        for (Section section : List.of(openSection, closeSection)) {
            if (isOverGrid(section, mouseX, mouseY) && section.scroll(delta)) {
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, delta);
    }

    private boolean isOverGrid(Section section, double mouseX, double mouseY) {
        return mouseX >= guiLeft + MARGIN && mouseX < guiLeft + MARGIN + GRID_WIDTH
                && mouseY >= section.gridY && mouseY < section.gridY + section.visibleRows() * SLOT;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        renderPanel(guiGraphics, guiLeft, guiTop, WINDOW_WIDTH, windowHeight);
        renderScrollbar(guiGraphics, openSection);
        renderScrollbar(guiGraphics, closeSection);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // draws the background first, see renderBackground
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.drawString(font, title, width / 2 - font.width(title) / 2, guiTop + 7, TEXT_COLOR, false);
        renderHeader(guiGraphics, openSection);
        renderHeader(guiGraphics, closeSection);
        guiGraphics.drawString(font, Component.translatable(LANG + "linked"), guiLeft + MARGIN + CHECKBOX_LABEL_X, linkedY + 4, TEXT_COLOR, false);
        guiGraphics.drawString(font, Component.translatable(LANG + "warning"), guiLeft + MARGIN + CHECKBOX_LABEL_X, warningY + 4,
                warningBox != null && warningBox.active ? TEXT_COLOR : DISABLED_COLOR, false);
        guiGraphics.drawString(font, Component.translatable(LANG + "auto_close"), guiLeft + MARGIN + CHECKBOX_LABEL_X, autoCloseY + 4, TEXT_COLOR, false);
    }

    /** Section name on the left, the selected sound and its duration on the right. */
    private void renderHeader(GuiGraphics guiGraphics, Section section) {
        Component label = Component.translatable(LANG + (section.open ? "open" : "close"));
        int left = guiLeft + MARGIN;
        int right = guiLeft + MARGIN + GRID_WIDTH;
        guiGraphics.drawString(font, label, left, section.headerY + 2, TEXT_COLOR, false);

        ResourceLocation selected = settings.sound(section.open);
        DoorSoundDefinition definition = DoorSoundRegistry.INSTANCE.get(selected);
        String name = definition != null ? definition.name().getString()
                : Component.translatable(LANG + "unknown_sound", selected.toString()).getString();
        String duration = " · " + String.format("%.2f", settings.duration(section.open) / 20f) + " s";

        int available = GRID_WIDTH - font.width(label) - 8 - font.width(duration);
        if (font.width(name) > available)
            name = font.plainSubstrByWidth(name, Math.max(0, available - font.width("…"))) + "…";
        String info = name + duration;
        guiGraphics.drawString(font, info, right - font.width(info), section.headerY + 2, INFO_COLOR, false);
    }

    private void renderScrollbar(GuiGraphics guiGraphics, Section section) {
        if (section.maxScroll() == 0)
            return;
        int x = guiLeft + MARGIN + GRID_WIDTH + 2;
        int height = section.visibleRows() * SLOT;
        int thumbHeight = Math.max(4, height * section.maxRows / section.rows());
        int thumbY = section.gridY + (height - thumbHeight) * section.scroll / section.maxScroll();
        guiGraphics.fill(x, section.gridY, x + 3, section.gridY + height, 0xFF8B8B8B);
        guiGraphics.fill(x, thumbY, x + 3, thumbY + thumbHeight, 0xFF373737);
    }

    /** A plain window in the style of Minecraft's own: black outline, light top left edge, dark bottom right edge. */
    private static void renderPanel(GuiGraphics guiGraphics, int x, int y, int width, int height) {
        int right = x + width;
        int bottom = y + height;
        guiGraphics.fill(x + 1, y, right - 1, bottom, PANEL_OUTLINE);
        guiGraphics.fill(x, y + 1, right, bottom - 1, PANEL_OUTLINE);
        guiGraphics.fill(x + 1, y + 1, right - 1, bottom - 1, PANEL_COLOR);
        guiGraphics.fill(x + 1, y + 1, right - 3, y + 3, PANEL_LIGHT);
        guiGraphics.fill(x + 1, y + 1, x + 3, bottom - 3, PANEL_LIGHT);
        guiGraphics.fill(x + 3, bottom - 3, right - 1, bottom - 1, PANEL_SHADOW);
        guiGraphics.fill(right - 3, y + 3, right - 1, bottom - 1, PANEL_SHADOW);
    }

    @Override
    public void onClose() {
        super.onClose();
        Minecraft.getInstance().getSoundManager().stop();
    }

    /** One of the two slot grids, for the opening or the closing sound. */
    private static final class Section {
        private final boolean open;
        private List<DoorSoundDefinition> options = List.of();
        private int scroll;
        private int maxRows = MAX_VISIBLE_ROWS;
        private int headerY;
        private int gridY;

        private Section(boolean open) {
            this.open = open;
        }

        private void setOptions(List<DoorSoundDefinition> options) {
            this.options = options;
            scroll = Mth.clamp(scroll, 0, maxScroll());
        }

        private int rows() {
            return Math.max(1, (options.size() + SLOTS_PER_ROW - 1) / SLOTS_PER_ROW);
        }

        private int visibleRows() {
            return Math.min(rows(), maxRows);
        }

        private int maxScroll() {
            return Math.max(0, rows() - maxRows);
        }

        private int height() {
            return HEADER_HEIGHT + 2 + visibleRows() * SLOT;
        }

        /** @return whether the visible rows changed */
        private boolean scroll(double delta) {
            int next = Mth.clamp(scroll - (int) Math.signum(delta), 0, maxScroll());
            boolean changed = next != scroll;
            scroll = next;
            return changed;
        }
    }
}
