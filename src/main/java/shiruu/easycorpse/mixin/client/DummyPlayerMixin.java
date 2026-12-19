package shiruu.easycorpse.mixin.client;

import de.maxhenkel.corpse.entities.DummyPlayer;

import shiruu.easycorpse.client.SkinClient;

import net.minecraft.world.entity.player.PlayerModelPart;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DummyPlayer.class)
public abstract class DummyPlayerMixin {
    @Inject(method = "isModelPartShown", at = @At("HEAD"), cancellable = true, remap = false)
    private void easycorpse$pngLayers(PlayerModelPart part, CallbackInfoReturnable<Boolean> cir) {
        if (SkinClient.renderedSkin() != null) cir.setReturnValue(true);
    }
}
