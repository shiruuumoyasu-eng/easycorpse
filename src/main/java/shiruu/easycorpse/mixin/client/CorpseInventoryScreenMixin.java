package shiruu.easycorpse.mixin.client;

import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.gui.CorpseInventoryScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import shiruu.easycorpse.inventory.CorpseEditorMenu;

@Mixin(CorpseInventoryScreen.class)
public abstract class CorpseInventoryScreenMixin {
    @Redirect(
            method = "updateButtons",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lde/maxhenkel/corpse/entities/CorpseEntity;isAdditionalInventoryEmpty()Z"),
            remap = false)
    private boolean easycorpse$hideAdditionalItems(CorpseEntity corpse) {
        CorpseInventoryScreen screen = (CorpseInventoryScreen) (Object) this;
        return screen.getMenu() instanceof CorpseEditorMenu || corpse.isAdditionalInventoryEmpty();
    }
}
