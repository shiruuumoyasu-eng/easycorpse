package shiruu.easycorpse.mixin;

import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.gui.Guis;

import shiruu.easycorpse.corpse.CorpseData;
import shiruu.easycorpse.corpse.CorpseService;
import shiruu.easycorpse.data.CorpseIndex;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CorpseEntity.class)
public abstract class CorpseEntityMixin {
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true, remap = false)
    private void easycorpse$interact(
            Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        CorpseEntity corpse = (CorpseEntity) (Object) this;
        if (!CorpseData.hasAccessRules(corpse) && !CorpseService.isBeingEdited(corpse)) return;
        if (player instanceof ServerPlayer serverPlayer
                && !CorpseData.isLocked(corpse)
                && !CorpseService.isBeingEdited(corpse)) {
            Guis.openCorpseGUI(serverPlayer, corpse);
        }
        cir.setReturnValue(InteractionResult.SUCCESS);
    }

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private void easycorpse$updateDirectory(CallbackInfo ci) {
        CorpseEntity corpse = (CorpseEntity) (Object) this;
        if (!corpse.level().isClientSide && corpse.isAlive() && corpse.tickCount % 20 == 0) {
            CorpseIndex.get(corpse.getServer()).update(corpse);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private void easycorpse$countLifetime(CallbackInfo ci) {
        CorpseEntity corpse = (CorpseEntity) (Object) this;
        if (corpse.level().isClientSide
                || !CorpseData.isManaged(corpse)
                || !corpse.getPersistentData().contains(CorpseData.REMAINING_TICKS)) return;
        long remaining = corpse.getPersistentData().getLong(CorpseData.REMAINING_TICKS);
        if (remaining < 0) return;
        if (remaining <= 1) {
            CorpseService.deleteCorpse(corpse);
            ci.cancel();
        } else {
            corpse.getPersistentData().putLong(CorpseData.REMAINING_TICKS, remaining - 1);
        }
    }

    @Redirect(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lde/maxhenkel/corpse/entities/CorpseEntity;discard()V"),
            remap = false)
    private void easycorpse$customDespawn(CorpseEntity corpse) {
        if (!CorpseService.isBeingEdited(corpse)
                && (!CorpseData.isManaged(corpse)
                        || !corpse.getPersistentData().contains(CorpseData.REMAINING_TICKS)))
            corpse.discard();
    }

    @Inject(method = "remove", at = @At("HEAD"), remap = false)
    private void easycorpse$preventLockedDrops(Entity.RemovalReason reason, CallbackInfo ci) {
        CorpseEntity corpse = (CorpseEntity) (Object) this;
        if (reason.shouldDestroy() && CorpseData.isLocked(corpse)) {
            CorpseService.clearInventory(corpse);
        }
    }
}
