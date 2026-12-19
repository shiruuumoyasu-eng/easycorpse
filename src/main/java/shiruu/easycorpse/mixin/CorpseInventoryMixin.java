package shiruu.easycorpse.mixin;

import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.gui.CorpseInventoryContainer;

import shiruu.easycorpse.inventory.CorpseEditorMenu;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CorpseInventoryContainer.class)
public abstract class CorpseInventoryMixin {
    @Redirect(
            method = "broadcastChanges",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lde/maxhenkel/corpse/entities/CorpseEntity;isMainInventoryEmpty()Z"),
            remap = false)
    private boolean easycorpse$keepEditorOnMainPage(CorpseEntity corpse) {
        return !((Object) this instanceof CorpseEditorMenu) && corpse.isMainInventoryEmpty();
    }
}
