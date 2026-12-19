package shiruu.easycorpse.mixin;

import de.maxhenkel.corpse.entities.CorpseEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CorpseEntity.class)
public interface CorpseAgeAccess {
    @Accessor(value = "age", remap = false)
    int easycorpse$getAge();

    @Accessor(value = "emptyAge", remap = false)
    int easycorpse$getEmptyAge();
}
