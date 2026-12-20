package net.adeptstack.client;

import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.TrainUtilitiesPlatformSpecific;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.adeptstack.client.doorSound.DoorSoundPlayer;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.adeptstack.network.ModNetwork;
import net.adeptstack.network.packets.ConfigureContraptionDoorPacket;
import net.adeptstack.network.packets.ConfigureDoorPacket;
import net.adeptstack.ui.screens.DoorSettingsScreen;
import net.adeptstack.utils.ContraptionDoorSettings;
import net.adeptstack.utils.DoorSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

public class ClientWrapper {

    //Door Settings Screen
    public static void openDoorSettingsScreen(BlockPos pos, BlockState blockState) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return;
        // the settings live on the block entity of the lower half
        BlockPos lowerPos = blockState.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        if (!(minecraft.level.getBlockEntity(lowerPos) instanceof TrainSlidingDoorBlockEntity door))
            return;
        minecraft.setScreen(new DoorSettingsScreen(door.getSettings(), TrainSlidingDoorBlock.getDefaultSettings(blockState),
                settings -> ModNetwork.CHANNEL.sendToServer(new ConfigureDoorPacket(lowerPos, settings))));
    }

    /** The same for a door on a train, elevator or other contraption. */
    public static void openContraptionDoorSettingsScreen(AbstractContraptionEntity entity, BlockPos localPos, BlockState blockState) {
        BlockPos lowerPos = blockState.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? localPos.below() : localPos;
        if (!(TrainUtilitiesPlatformSpecific.getClientContraptionBlockEntity(entity.getContraption(), lowerPos) instanceof TrainSlidingDoorBlockEntity door))
            return;
        Minecraft.getInstance().setScreen(new DoorSettingsScreen(door.getSettings(), TrainSlidingDoorBlock.getDefaultSettings(blockState),
                settings -> ModNetwork.CHANNEL.sendToServer(new ConfigureContraptionDoorPacket(entity.getId(), lowerPos, settings))));
    }

    /** See {@link net.adeptstack.network.packets.ContraptionDoorSettingsPacket}. */
    public static void handleContraptionDoorSettings(int entityId, BlockPos localPos, DoorSettings settings) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getEntity(entityId) instanceof AbstractContraptionEntity entity)
                || entity.getContraption() == null)
            return;
        ContraptionDoorSettings.store(entity.getContraption(), localPos, settings);
        if (TrainUtilitiesPlatformSpecific.getClientContraptionBlockEntity(entity.getContraption(), localPos) instanceof TrainSlidingDoorBlockEntity door)
            door.setContraptionSettings(settings);
    }

    /** See {@link net.adeptstack.network.packets.DoorWarningPacket}. */
    public static void handleDoorWarning(int entityId, BlockPos localPos, boolean start) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getEntity(entityId) instanceof AbstractContraptionEntity entity))
            return;
        if (!(TrainUtilitiesPlatformSpecific.getClientContraptionBlockEntity(entity.getContraption(), localPos) instanceof TrainSlidingDoorBlockEntity door))
            return;
        if (!start) {
            DoorSoundPlayer.stopWarning(door);
            return;
        }
        // the middle of the door, both halves
        Vec3 position = entity.toGlobalVector(Vec3.atBottomCenterOf(localPos).add(0, 1, 0), 1);
        DoorSoundPlayer.startWarning(door, position, door.getSettings(),
                TrainSlidingDoorBlock.getDefaultSettings(door.getBlockState()));
    }
}
