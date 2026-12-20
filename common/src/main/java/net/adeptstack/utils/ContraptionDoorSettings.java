package net.adeptstack.utils;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.equipment.clipboard.ClipboardContent;
import com.simibubi.create.content.equipment.clipboard.ClipboardOverrides;
import com.simibubi.create.foundation.utility.CreateLang;
import net.adeptstack.behaviour.slidingDoor.TrainSlidingDoorMovementBehaviour;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.adeptstack.mixin.ContraptionAccessorMixin;
import net.adeptstack.network.ModNetwork;
import net.adeptstack.network.packets.ContraptionDoorSettingsPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.apache.commons.lang3.tuple.MutablePair;
import org.jetbrains.annotations.Nullable;

/**
 * Changes the settings of doors that are part of a contraption. Such a door has no block entity on the server, its
 * settings are in the block entity data the contraption captured when it was assembled. The door gets that data
 * back when the contraption is disassembled.
 */
public final class ContraptionDoorSettings {

    private ContraptionDoorSettings() {}

    /** Server: for the door at the given position, and for the other door of a double door. */
    public static void configure(AbstractContraptionEntity entity, BlockPos localPos, DoorSettings settings) {
        Contraption contraption = entity.getContraption();
        StructureTemplate.StructureBlockInfo info = contraption.getBlocks()
                .get(localPos);
        if (info == null || !(info.state().getBlock() instanceof TrainSlidingDoorBlock))
            return;
        BlockPos lowerPos = info.state().getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? localPos.below() : localPos;
        StructureTemplate.StructureBlockInfo lowerInfo = contraption.getBlocks()
                .get(lowerPos);
        if (lowerInfo == null || !(lowerInfo.state().getBlock() instanceof TrainSlidingDoorBlock))
            return;

        apply(entity, lowerPos, settings);
        MovementContext partner = TrainSlidingDoorMovementBehaviour.getDoubleDoorPartner(contraption, lowerPos, lowerInfo.state());
        if (partner != null)
            apply(entity, partner.localPos, settings);
    }

    /**
     * Server: copies the settings of a door to Create's clipboard, in the format placed doors use, so they can be
     * pasted to both.
     *
     * @param doorData block entity data of the door, may be null
     */
    public static void copy(Player player, ItemStack clipboard, BlockState door, @Nullable CompoundTag doorData) {
        CompoundTag copied = new CompoundTag();
        copied.put(DoorSettings.NBT_KEY, DoorSettings.readOrDefault(doorData, TrainSlidingDoorBlock.getDefaultSettings(door)).write());
        CompoundTag values = new CompoundTag();
        values.put(TrainSlidingDoorBlockEntity.CLIPBOARD_KEY, copied);
        clipboard.set(AllDataComponents.CLIPBOARD_CONTENT, clipboard.getOrDefault(AllDataComponents.CLIPBOARD_CONTENT, ClipboardContent.EMPTY)
                .setType(ClipboardOverrides.ClipboardType.WRITTEN)
                .setCopiedValues(values));
        showMessage(player, "clipboard.copied_from", door);
    }

    /** @return the settings on the clipboard, copied from a placed door or one on a contraption, or null */
    @Nullable
    public static DoorSettings readClipboard(ItemStack clipboard, BlockState door) {
        CompoundTag values = clipboard.getOrDefault(AllDataComponents.CLIPBOARD_CONTENT, ClipboardContent.EMPTY)
                .copiedValues()
                .orElse(null);
        return values == null ? null
                : DoorSettings.read(values.getCompound(TrainSlidingDoorBlockEntity.CLIPBOARD_KEY), TrainSlidingDoorBlock.getDefaultSettings(door));
    }

    /** The messages Create shows for placed blocks. */
    public static void showMessage(Player player, String key, BlockState door) {
        player.displayClientMessage(CreateLang.translate(key, door.getBlock()
                        .getName()
                        .withStyle(ChatFormatting.WHITE))
                .style(ChatFormatting.GREEN)
                .component(), true);
    }

    private static void apply(AbstractContraptionEntity entity, BlockPos lowerPos, DoorSettings settings) {
        Contraption contraption = entity.getContraption();
        store(contraption, lowerPos, settings);
        // what the door behaves by, usually the same tag as the one of the block
        MutablePair<StructureTemplate.StructureBlockInfo, MovementContext> actor = contraption.getActorAt(lowerPos);
        if (actor != null && actor.right != null && actor.right.blockEntityData != null)
            actor.right.blockEntityData.put(DoorSettings.NBT_KEY, settings.write());
        // what clients get that see the contraption later
        CompoundTag updateTag = ((ContraptionAccessorMixin) contraption).trainutilities$updateTags()
                .get(lowerPos);
        if (updateTag != null)
            updateTag.put(DoorSettings.NBT_KEY, settings.write());

        // clients that do not know the contraption ignore it
        if (entity.level() instanceof ServerLevel level)
            ModNetwork.sendToPlayers(level.players(), new ContraptionDoorSettingsPacket(entity.getId(), lowerPos, settings));
    }

    /** Both sides: in the data of the block. Clients rebuild their block entities from it, e.g. when a door moves. */
    public static void store(Contraption contraption, BlockPos lowerPos, DoorSettings settings) {
        StructureTemplate.StructureBlockInfo info = contraption.getBlocks()
                .get(lowerPos);
        if (info != null && info.nbt() != null)
            info.nbt().put(DoorSettings.NBT_KEY, settings.write());
    }
}
