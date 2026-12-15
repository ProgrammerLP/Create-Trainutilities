package net.adeptstack.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.model.baked.BakedModelBuilder;
import dev.engine_room.flywheel.lib.model.baked.SinglePosVirtualBlockGetter;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.createmod.catnip.render.SuperBufferFactory;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Doors with tinted glass, split into their glass and the rest, so Flywheel can draw the rest.
 * <p>
 * Flywheel draws everything before the translucent blocks of the world. Glass drawn there hides water, ice and other
 * translucent things behind it. So Flywheel only draws the opaque parts (frame, handles, ...), and the renderer draws
 * the glass after the translucent blocks, see {@link TintedDoorBuffer}.
 * <p>
 * A face counts as glass if its texture has semi-transparent pixels. Flywheel clears these caches when resources
 * are reloaded.
 */
public final class TintedDoorModels {

    private static final RendererReloadCache<TextureAtlasSprite, Boolean> GLASS_SPRITES =
            new RendererReloadCache<>(TintedDoorModels::hasSemiTransparentPixels);

    /** Everything except the glass, for Flywheel. Drawn like cutout blocks, the rest has no partial alpha. */
    private static final RendererReloadCache<BlockState, Model> FRAMES = new RendererReloadCache<>(state ->
            new BakedModelBuilder(filtered(state, false))
                    .level(SinglePosVirtualBlockGetter.createFullDark().blockState(state))
                    .pos(BlockPos.ZERO)
                    .materialFunc((renderType, shaded) -> ModelUtil.getMaterial(RenderType.cutoutMipped(), shaded))
                    .build());

    /** Only the glass, for the renderer. */
    private static final RendererReloadCache<BlockState, SuperByteBuffer> GLASS = new RendererReloadCache<>(state ->
            SuperBufferFactory.getInstance().createForBlock(filtered(state, true), state));

    private TintedDoorModels() {}

    public static Model frame(BlockState state) {
        return FRAMES.get(state);
    }

    public static SuperByteBuffer glass(BlockState state) {
        return GLASS.get(state);
    }

    private static BakedModel filtered(BlockState state, boolean glass) {
        return new GlassFilter(Minecraft.getInstance().getBlockRenderer().getBlockModel(state), glass);
    }

    private static boolean isGlass(BakedQuad quad) {
        return GLASS_SPRITES.get(quad.getSprite());
    }

    private static boolean hasSemiTransparentPixels(TextureAtlasSprite sprite) {
        NativeImage image = sprite.contents().getOriginalImage();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int alpha = image.getPixelRGBA(x, y) >>> 24;
                if (alpha > 0 && alpha < 255)
                    return true;
            }
        }
        return false;
    }

    /** The door model with only its glass faces, or only the others. */
    private static final class GlassFilter extends BakedModelWrapper<BakedModel> {

        private final boolean glass;

        GlassFilter(BakedModel model, boolean glass) {
            super(model);
            this.glass = glass;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
            return filter(super.getQuads(state, side, rand));
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                        ModelData data, @Nullable RenderType renderType) {
            return filter(super.getQuads(state, side, rand, data, renderType));
        }

        private List<BakedQuad> filter(List<BakedQuad> quads) {
            return quads.stream().filter(quad -> isGlass(quad) == glass).toList();
        }
    }
}
