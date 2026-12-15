package net.adeptstack.ui.controls;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * One door sound in the door settings screen, drawn like an inventory slot. Outlined while it is the selected one.
 */
public class DoorSoundButton extends Button {

    public static final int SIZE = 18;
    /** Shown for sound definitions without an icon, or with an icon texture that does not exist. */
    public static final ResourceLocation FALLBACK_ICON = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/bell.png");

    private static final int SLOT_COLOR = 0xFF8B8B8B;
    private static final int SLOT_SHADOW = 0xFF373737;
    private static final int SLOT_LIGHT = 0xFFFFFFFF;
    private static final int HOVER_COLOR = 0x80FFFFFF;
    private static final int SELECTED_COLOR = 0xFFFFDD55;

    /** Null for a sound this client does not know, a question mark is shown instead. */
    @Nullable
    private final ResourceLocation icon;
    private final BooleanSupplier selected;

    public DoorSoundButton(int x, int y, @Nullable ResourceLocation icon, Component tooltip, BooleanSupplier selected, OnPress onPress) {
        super(x, y, SIZE, SIZE, Component.empty(), onPress, DEFAULT_NARRATION);
        this.icon = icon;
        this.selected = selected;
        setTooltip(Tooltip.create(tooltip));
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        // inventory slot: dark edge top and left, light edge bottom and right
        guiGraphics.fill(x, y, x + SIZE, y + SIZE, SLOT_COLOR);
        guiGraphics.fill(x, y, x + SIZE - 1, y + 1, SLOT_SHADOW);
        guiGraphics.fill(x, y, x + 1, y + SIZE - 1, SLOT_SHADOW);
        guiGraphics.fill(x + 1, y + SIZE - 1, x + SIZE, y + SIZE, SLOT_LIGHT);
        guiGraphics.fill(x + SIZE - 1, y + 1, x + SIZE, y + SIZE, SLOT_LIGHT);

        if (icon != null) {
            // without blending every pixel with any alpha is drawn fully opaque: semi transparent glass turns
            // into a solid color and nearly invisible stray pixels at the edges become visible
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            guiGraphics.blit(icon, x + 1, y + 1, 16, 16, 0, 0, 16, 16, 16, 16);
            RenderSystem.disableBlend();
        } else
            guiGraphics.drawCenteredString(Minecraft.getInstance().font, "?", x + SIZE / 2, y + 5, 0xFFFFFF);

        if (isHoveredOrFocused())
            guiGraphics.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, HOVER_COLOR);
        if (selected.getAsBoolean()) {
            guiGraphics.renderOutline(x, y, SIZE, SIZE, SELECTED_COLOR);
            guiGraphics.renderOutline(x + 1, y + 1, SIZE - 2, SIZE - 2, SELECTED_COLOR);
        }
    }
}
