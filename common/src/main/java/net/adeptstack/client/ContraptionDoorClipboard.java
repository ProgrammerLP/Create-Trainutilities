package net.adeptstack.client;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.ContraptionHandler;
import com.simibubi.create.content.contraptions.ContraptionHandlerClient;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.network.ModNetwork;
import net.adeptstack.network.packets.ConfigureContraptionDoorPacket;
import net.adeptstack.utils.ContraptionDoorSettings;
import net.adeptstack.utils.DoorSettings;
import net.createmod.catnip.data.Couple;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;

/**
 * Left clicking a door on a train or elevator with Create's clipboard applies the copied settings, like for placed
 * doors. Create only passes right clicks on to contraptions, so this looks for the door itself.
 */
public final class ContraptionDoorClipboard {

    private ContraptionDoorClipboard() {}

    /** @return whether settings were applied, the click is used up then */
    public static boolean paste() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || !player.mayBuild() || !AllBlocks.CLIPBOARD.isIn(player.getMainHandItem()))
            return false;

        // the same search as ContraptionHandlerClient does for right clicks
        Couple<Vec3> ray = ContraptionHandlerClient.getRayInputs(player);
        Vec3 origin = ray.getFirst();
        Vec3 target = ray.getSecond();
        AABB area = new AABB(origin, target).inflate(16);
        double bestDistance = Double.MAX_VALUE;
        BlockPos bestPos = null;
        AbstractContraptionEntity bestEntity = null;
        for (WeakReference<AbstractContraptionEntity> reference : ContraptionHandler.loadedContraptions.get(minecraft.level).values()) {
            AbstractContraptionEntity entity = reference.get();
            if (entity == null || entity.getContraption() == null || !entity.getBoundingBox().intersects(area))
                continue;
            BlockHitResult hit = ContraptionHandlerClient.rayTraceContraption(origin, target, entity);
            if (hit == null)
                continue;
            double distance = entity.toGlobalVector(hit.getLocation(), 1).distanceTo(origin);
            if (distance > bestDistance)
                continue;
            bestDistance = distance;
            bestPos = hit.getBlockPos();
            bestEntity = entity;
        }
        if (bestEntity == null)
            return false;

        StructureTemplate.StructureBlockInfo info = bestEntity.getContraption().getBlocks()
                .get(bestPos);
        if (info == null || !(info.state().getBlock() instanceof TrainSlidingDoorBlock))
            return false;
        DoorSettings settings = ContraptionDoorSettings.readClipboard(player.getMainHandItem(), info.state());
        if (settings == null)
            return false;

        ModNetwork.CHANNEL.sendToServer(new ConfigureContraptionDoorPacket(bestEntity.getId(), bestPos, settings));
        ContraptionDoorSettings.showMessage(player, "clipboard.pasted_to", info.state());
        player.swing(InteractionHand.MAIN_HAND);
        return true;
    }
}
