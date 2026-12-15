package net.adeptstack.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.render.ClientContraption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.atomic.AtomicReference;

@Mixin(Contraption.class)
public interface ContraptionAccessorMixin {

    @Accessor(value = "clientContraption", remap = false)
    AtomicReference<ClientContraption> crn$clientContraption();
}
