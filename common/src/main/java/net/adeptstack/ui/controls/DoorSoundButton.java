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
 * Icon button for one door sound in the door settings screen, outlined while it is the selected one.
 */
public class DoorSoundButton extends Button {

    /** Shown for sound definitions without an icon, or with an icon texture that does not exist. */
    public static final ResourceLocation FALLBACK_ICON = new ResourceLocation("minecraft", "textures/item/bell.png");
    private static final int SELECTED_COLOR = 0xFFFFFF55;

    /** Null for a sound this client does not know, a question mark is shown instead. */
    @Nullable
    private final ResourceLocation icon;
    private final BooleanSupplier selected;

    public DoorSoundButton(int x, int y, @Nullable ResourceLocation icon, Component tooltip, BooleanSupplier selected, OnPress onPress) {
        super(x, y, 20, 20, Component.empty(), onPress, DEFAULT_NARRATION);
        this.icon = icon;
        this.selected = selected;
        setTooltip(Tooltip.create(tooltip));
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, this.alpha);
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        guiGraphics.blitNineSliced(WIDGETS_LOCATION, getX(), getY(), getWidth(), getHeight(), 20, 4, 200, 20, 0, getButtonTextureY());
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);

        if (icon != null)
            guiGraphics.blit(icon, getX() + 2, getY() + 2, 16, 16, 0, 0, 16, 16, 16, 16);
        else
            guiGraphics.drawCenteredString(Minecraft.getInstance().font, "?", getX() + getWidth() / 2, getY() + 6, 0xFFFFFF);

        if (selected.getAsBoolean())
            guiGraphics.renderOutline(getX(), getY(), getWidth(), getHeight(), SELECTED_COLOR);
    }

    private int getButtonTextureY() {
        int i = 1;
        if (!this.active)
            i = 0;
        else if (this.isHoveredOrFocused())
            i = 2;
        return 46 + i * 20;
    }
}
