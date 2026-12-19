package shiruu.easycorpse.mixin.client;

import de.maxhenkel.corpse.entities.DummyPlayer;

import shiruu.easycorpse.client.SkinClient;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class PlayerSkinMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true, remap = false)
    private void easycorpse$customPng(CallbackInfoReturnable<PlayerSkin> cir) {
        if ((Object) this instanceof DummyPlayer) {
            PlayerSkin skin = SkinClient.renderedSkin();
            if (skin != null) cir.setReturnValue(skin);
        }
    }
}
