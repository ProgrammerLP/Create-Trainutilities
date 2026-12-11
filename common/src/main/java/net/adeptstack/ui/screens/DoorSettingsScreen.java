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
 * Lets players pick the opening sound, the closing sound and the animation duration of a door.
 */
public class DoorSettingsScreen extends Screen {

    private static final String LANG = "gui." + MOD_ID + ".door_settings.";

    private static final ResourceLocation TEXTURE = new ResourceLocation(MOD_ID, "textures/gui/selection_screen.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int WINDOW_WIDTH = 218;
    // slices of the window texture
    private static final int TOP_HEIGHT = 21;
    private static final int ROW_V = 21;
    private static final int ROW_HEIGHT = 20;
    private static final int PLAIN_V = 46;
    private static final int BOTTOM_V = 41;
    private static final int BOTTOM_HEIGHT = 45;

    private static final int MARGIN = 8;
    private static final int HEADER_HEIGHT = 20;
    private static final int SLIDER_ROW_HEIGHT = 24;
    private static final int BUTTONS_PER_ROW = 10;
    private static final int MAX_VISIBLE_ROWS = 3;
    private static final int TEXT_COLOR = 0x404040;

    private final DoorSettings defaults;
    private final Consumer<DoorSettings> onDone;
    private DoorSettings settings;
    private boolean linked;

    private final Section openSection = new Section(true);
    private final Section closeSection = new Section(false);
    private int guiLeft;
    private int guiTop;
    private int linkedLabelX;

    public DoorSettingsScreen(DoorSettings settings, DoorSettings defaults, Consumer<DoorSettings> onDone) {
        super(Component.translatable(LANG + "title"));
        this.settings = settings;
        this.defaults = defaults;
        this.onDone = onDone;
        this.linked = settings.openSound().equals(settings.closeSound());
    }

    @Override
    protected void init() {
        openSection.setOptions(options(true));
        closeSection.setOptions(options(false));

        int windowHeight = TOP_HEIGHT
                + HEADER_HEIGHT + openSection.visibleRows() * ROW_HEIGHT
                + HEADER_HEIGHT + closeSection.visibleRows() * ROW_HEIGHT
                + SLIDER_ROW_HEIGHT + BOTTOM_HEIGHT;
        guiLeft = (width - WINDOW_WIDTH) / 2;
        guiTop = (height - windowHeight) / 2;

        int y = guiTop + TOP_HEIGHT;
        y = layoutSection(openSection, y);
        y = layoutSection(closeSection, y);

        // the label is drawn in render(), the vanilla one is white and hard to read on this background
        Component linkedLabel = Component.translatable(LANG + "linked");
        int linkedWidth = 24 + font.width(linkedLabel);
        int linkedX = guiLeft + WINDOW_WIDTH - MARGIN - linkedWidth;
        linkedLabelX = linkedX + 24;
        Checkbox linkedBox = new Checkbox(linkedX, closeSection.headerY, linkedWidth, 20, linkedLabel, linked, false) {
            @Override
            public void onPress() {
                super.onPress();
                setLinked(selected());
            }
        };
        linkedBox.setTooltip(Tooltip.create(Component.translatable(LANG + "linked.tooltip")));
        addRenderableWidget(linkedBox);

        y += SLIDER_ROW_HEIGHT;

        int buttonY = y + BOTTOM_HEIGHT - 28;
        addRenderableWidget(Button.builder(Component.translatable(LANG + "reset"), button -> {
                    settings = defaults;
                    linked = defaults.openSound().equals(defaults.closeSound());
                    rebuildWidgets();
                })
                .bounds(guiLeft + MARGIN, buttonY, 50, 20)
                .tooltip(Tooltip.create(Component.translatable(LANG + "reset.tooltip")))
                .build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
                    onDone.accept(settings);
                    onClose();
                })
                .bounds(guiLeft + WINDOW_WIDTH - MARGIN - 70 * 2 - 4, buttonY, 70, 20)
                .build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(guiLeft + WINDOW_WIDTH - MARGIN - 70, buttonY, 70, 20)
                .build());
    }

    private int layoutSection(Section section, int y) {
        section.headerY = y;
        section.gridY = y + HEADER_HEIGHT;

        int first = section.scroll * BUTTONS_PER_ROW;
        int last = Math.min(section.options.size(), first + MAX_VISIBLE_ROWS * BUTTONS_PER_ROW);
        for (int i = first; i < last; i++) {
            DoorSoundDefinition option = section.options.get(i);
            int slot = i - first;
            boolean known = DoorSoundRegistry.INSTANCE.get(option.id()) != null;
            addRenderableWidget(new DoorSoundButton(
                    guiLeft + MARGIN + 1 + (slot % BUTTONS_PER_ROW) * 20,
                    section.gridY + (slot / BUTTONS_PER_ROW) * ROW_HEIGHT,
                    known ? iconOf(option) : null,
                    option.name(),
                    () -> settings.sound(section.open).equals(option.id()),
                    button -> select(section.open, option)));
        }
        return section.gridY + section.visibleRows() * ROW_HEIGHT;
    }

    /** @return everything that can be picked for the given direction, in screen order */
    private List<DoorSoundDefinition> options(boolean open) {
        List<DoorSoundDefinition> options = new ArrayList<>();
        ResourceLocation selected = settings.sound(open);
        // a sound this client does not know, e.g. from a resource pack it does not have, stays visible and selected
        if (DoorSoundRegistry.INSTANCE.get(selected) == null)
            options.add(new DoorSoundDefinition(selected,
                    Component.translatable(LANG + "unknown_sound", selected.toString()), null, null, null, null, null,
                    Integer.MIN_VALUE));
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
                    settings = settings.with(direction, option.id(), durationFor(option, direction));
        } else {
            settings = settings.with(open, option.id(), durationFor(option, open));
        }
        DoorSoundPlayer.playPreview(DoorSoundRegistry.INSTANCE.get(option.id()), open);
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
            settings = settings.with(false, open.id(), durationFor(open, false));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        for (Section section : List.of(openSection, closeSection)) {
            if (isOverGrid(section, mouseX, mouseY) && section.scroll(delta)) {
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private boolean isOverGrid(Section section, double mouseX, double mouseY) {
        return mouseX >= guiLeft + MARGIN && mouseX < guiLeft + WINDOW_WIDTH - MARGIN
                && mouseY >= section.gridY && mouseY < section.gridY + section.visibleRows() * ROW_HEIGHT;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);

        blitSlice(guiGraphics, guiTop, 0, TOP_HEIGHT);
        renderSectionBackground(guiGraphics, openSection);
        renderSectionBackground(guiGraphics, closeSection);
        int sliderY = closeSection.gridY + closeSection.visibleRows() * ROW_HEIGHT;
        blitSlice(guiGraphics, sliderY, PLAIN_V, SLIDER_ROW_HEIGHT);
        blitSlice(guiGraphics, sliderY + SLIDER_ROW_HEIGHT, BOTTOM_V, BOTTOM_HEIGHT);

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.drawString(font, title, width / 2 - font.width(title) / 2, guiTop + 6, TEXT_COLOR, false);
        guiGraphics.drawString(font, Component.translatable(LANG + "open"), guiLeft + MARGIN + 1, openSection.headerY + 6, TEXT_COLOR, false);
        guiGraphics.drawString(font, Component.translatable(LANG + "close"), guiLeft + MARGIN + 1, closeSection.headerY + 6, TEXT_COLOR, false);
        guiGraphics.drawString(font, Component.translatable(LANG + "linked"), linkedLabelX, closeSection.headerY + 6, TEXT_COLOR, false);
        Component durations = Component.translatable(LANG + "durations", seconds(settings.openDuration()), seconds(settings.closeDuration()));
        guiGraphics.drawString(font, durations, width / 2 - font.width(durations) / 2, sliderY + 8, TEXT_COLOR, false);
    }

    private void renderSectionBackground(GuiGraphics guiGraphics, Section section) {
        blitSlice(guiGraphics, section.headerY, PLAIN_V, HEADER_HEIGHT);
        for (int row = 0; row < section.visibleRows(); row++)
            blitSlice(guiGraphics, section.gridY + row * ROW_HEIGHT, ROW_V, ROW_HEIGHT);

        if (section.maxScroll() == 0)
            return;
        // scroll bar next to the buttons
        int x = guiLeft + WINDOW_WIDTH - MARGIN + 1;
        int height = section.visibleRows() * ROW_HEIGHT;
        int thumbHeight = Math.max(4, height * MAX_VISIBLE_ROWS / section.rows());
        int thumbY = section.gridY + (height - thumbHeight) * section.scroll / section.maxScroll();
        guiGraphics.fill(x, section.gridY, x + 2, section.gridY + height, 0xFF8B8B8B);
        guiGraphics.fill(x, thumbY, x + 2, thumbY + thumbHeight, 0xFF373737);
    }

    private void blitSlice(GuiGraphics guiGraphics, int y, int v, int height) {
        guiGraphics.blit(TEXTURE, guiLeft, y, 0, v, WINDOW_WIDTH, height, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    @Override
    public void onClose() {
        super.onClose();
        Minecraft.getInstance().getSoundManager().stop();
    }

    private static String seconds(int ticks) {
        return String.format("%.2f", ticks / 20f);
    }

    /** One of the two button grids, for the opening or the closing sound. */
    private static final class Section {
        private final boolean open;
        private List<DoorSoundDefinition> options = List.of();
        private int scroll;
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
            return Math.max(1, (options.size() + BUTTONS_PER_ROW - 1) / BUTTONS_PER_ROW);
        }

        private int visibleRows() {
            return Math.min(rows(), MAX_VISIBLE_ROWS);
        }

        private int maxScroll() {
            return Math.max(0, rows() - MAX_VISIBLE_ROWS);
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
