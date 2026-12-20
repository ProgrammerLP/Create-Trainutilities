package net.adeptstack.mixin;

import net.adeptstack.client.ContraptionDoorClipboard;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Left clicks with the clipboard on doors of contraptions, see {@link ContraptionDoorClipboard}. */
@Mixin(Minecraft.class)
public abstract class MinecraftAttackMixin {

    @Shadow
    protected int missTime;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void trainutilities$pasteDoorSettings(CallbackInfoReturnable<Boolean> cir) {
        if (!ContraptionDoorClipboard.paste())
            return;
        // holding the button a moment longer must not break the block behind the door
        missTime = 10;
        cir.setReturnValue(true);
    }
}
