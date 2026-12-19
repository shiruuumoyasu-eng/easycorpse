package shiruu.easycorpse.mixin;

import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.gui.Guis;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import shiruu.easycorpse.inventory.CorpseEditorMenu;

@Mixin(Guis.class)
public abstract class CorpseGuiMixin {
    @Inject(
            method =
                    "openAdditionalItems(Lnet/minecraft/server/level/ServerPlayer;Lde/maxhenkel/corpse/entities/CorpseEntity;ZZ)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private static void easycorpse$keepMainEditorOpen(
            ServerPlayer player,
            CorpseEntity corpse,
            boolean editable,
            boolean history,
            CallbackInfo ci) {
        if (player.containerMenu instanceof CorpseEditorMenu) {
            ci.cancel();
        }
    }
}
