package shiruu.easycorpse.corpse;

import de.maxhenkel.corpse.entities.CorpseEntity;

public final class CorpseData {
    // Serialized keys deliberately retain the pre-EasyCorpse namespace for existing worlds.
    public static final String LEGACY_ENTITY_TAG = "corpsecommands";
    public static final String INDEX_FILE = "corpsecommands_index";
    public static final String MANAGED = "corpsecommands:managed";
    public static final String KIND = "corpsecommands:kind";
    public static final String KIND_DEATH = "morte";
    public static final String KIND_CUSTOM = "custom";
    public static final String LOOTABLE = "corpsecommands:lootable";
    public static final String STOCKED = "corpsecommands:stocked";
    public static final String REMAINING_TICKS = "corpsecommands:remaining_ticks";
    public static final String CREATED_AT = "corpsecommands:created_at";
    public static final String SKIN_PNG = "corpsecommands:skin_png";
    public static final String SKIN_SLIM = "corpsecommands:skin_slim";

    private CorpseData() {}

    public static boolean isManaged(CorpseEntity corpse) {
        return corpse.getPersistentData().getBoolean(MANAGED);
    }

    public static boolean hasAccessRules(CorpseEntity corpse) {
        return isManaged(corpse) || corpse.getPersistentData().contains(LOOTABLE);
    }

    public static boolean isLocked(CorpseEntity corpse) {
        return hasAccessRules(corpse) && !corpse.getPersistentData().getBoolean(LOOTABLE);
    }
}
