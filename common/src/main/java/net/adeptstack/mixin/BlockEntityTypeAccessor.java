package net.adeptstack.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

/** Lets {@link net.adeptstack.registry.DoorBlockEntityTypes} add door blocks after the type was created. */
@Mixin(BlockEntityType.class)
public interface BlockEntityTypeAccessor {

    @Accessor("validBlocks")
    Set<Block> trainutilities$getValidBlocks();

    @Mutable
    @Accessor("validBlocks")
    void trainutilities$setValidBlocks(Set<Block> validBlocks);
}
