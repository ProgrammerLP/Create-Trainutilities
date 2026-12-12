package net.adeptstack.client;

import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.adeptstack.network.ModNetwork;
import net.adeptstack.network.packets.ConfigureDoorPacket;
import net.adeptstack.ui.screens.DoorSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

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
}
