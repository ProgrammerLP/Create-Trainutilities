package net.adeptstack.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * Tinted glass of moving train doors, drawn after the translucent blocks of the world (Fast and Fancy graphics).
 * <p>
 * Drawn together with the other block entities, the glass came before water, ice and other translucent things,
 * wrote its depth, and everything translucent behind it was dropped. The renderer writes the glass in here instead,
 * and the platform code draws it once the translucent blocks are done (NeoForge: AFTER_TRANSLUCENT_BLOCKS).
 * The vertices are already in camera space, like those of the other block entities.
 */
public final class TintedDoorBuffer {

    private static final MultiBufferSource.BufferSource BUFFER = MultiBufferSource.immediate(new ByteBufferBuilder(1 << 16));

    private TintedDoorBuffer() {}

    public static VertexConsumer getBuffer() {
        return BUFFER.getBuffer(RenderType.translucent());
    }

    /** Draws what was collected this frame. */
    public static void draw() {
        BUFFER.endBatch();
    }
}
