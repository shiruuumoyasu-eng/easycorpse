package shiruu.easycorpse.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;

import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.entities.CorpseRenderer;

import shiruu.easycorpse.client.SkinClient;

import net.minecraft.client.renderer.MultiBufferSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CorpseRenderer.class)
public abstract class CorpseRendererMixin {
    @Inject(
            method =
                    "render(Lde/maxhenkel/corpse/entities/CorpseEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            remap = false)
    private void easycorpse$beginSkin(
            CorpseEntity corpse,
            float yaw,
            float partial,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            CallbackInfo ci) {
        SkinClient.beginRender(corpse.getUUID());
    }

    @Inject(
            method =
                    "render(Lde/maxhenkel/corpse/entities/CorpseEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("RETURN"),
            remap = false)
    private void easycorpse$endSkin(
            CorpseEntity corpse,
            float yaw,
            float partial,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            CallbackInfo ci) {
        SkinClient.endRender();
    }
}
