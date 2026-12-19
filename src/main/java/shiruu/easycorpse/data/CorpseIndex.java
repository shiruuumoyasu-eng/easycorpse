package shiruu.easycorpse.data;

import de.maxhenkel.corpse.Main;
import de.maxhenkel.corpse.entities.CorpseEntity;

import shiruu.easycorpse.corpse.CorpseData;
import shiruu.easycorpse.corpse.CorpseService;
import shiruu.easycorpse.mixin.CorpseAgeAccess;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CorpseIndex extends SavedData {
    private static final String BODIES = "Bodies";
    private static final String BODY_UUID = "UUID";
    private static final String OWNER = "Owner";
    private static final String NAME = "Name";
    private static final String KIND = "Kind";
    private static final String DIMENSION = "Dimension";
    private static final String X = "X";
    private static final String Y = "Y";
    private static final String Z = "Z";
    private static final String REMAINING = "Remaining";
    private static final String WAITING = "Waiting";
    private static final String DELETED = "Deleted";
    private static final String CREATED_AT = "CreatedAt";

    public record Entry(
            UUID uuid,
            UUID owner,
            String name,
            String kind,
            String dimension,
            double x,
            double y,
            double z,
            long remaining,
            boolean waitingForEmpty,
            boolean deleted,
            long createdAt) {
        Entry deletedEntry() {
            return new Entry(
                    uuid,
                    owner,
                    name,
                    kind,
                    dimension,
                    x,
                    y,
                    z,
                    remaining,
                    waitingForEmpty,
                    true,
                    createdAt);
        }
    }

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();

    public static CorpseIndex get(MinecraftServer server) {
        return server.overworld()
                .getDataStorage()
                .computeIfAbsent(
                        new Factory<>(CorpseIndex::new, CorpseIndex::load), CorpseData.INDEX_FILE);
    }

    public static CorpseIndex load(CompoundTag tag, HolderLookup.Provider registries) {
        CorpseIndex index = new CorpseIndex();
        for (var item : tag.getList(BODIES, 10)) {
            CompoundTag body = (CompoundTag) item;
            if (!body.hasUUID(BODY_UUID) || !body.hasUUID(OWNER)) continue;
            Entry entry =
                    new Entry(
                            body.getUUID(BODY_UUID),
                            body.getUUID(OWNER),
                            body.getString(NAME),
                            body.getString(KIND),
                            body.getString(DIMENSION),
                            body.getDouble(X),
                            body.getDouble(Y),
                            body.getDouble(Z),
                            body.getLong(REMAINING),
                            body.getBoolean(WAITING),
                            body.getBoolean(DELETED),
                            body.getLong(CREATED_AT));
            index.entries.put(entry.uuid(), entry);
        }
        return index;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry entry : entries.values()) {
            CompoundTag body = new CompoundTag();
            body.putUUID(BODY_UUID, entry.uuid());
            body.putUUID(OWNER, entry.owner());
            body.putString(NAME, entry.name());
            body.putString(KIND, entry.kind());
            body.putString(DIMENSION, entry.dimension());
            body.putDouble(X, entry.x());
            body.putDouble(Y, entry.y());
            body.putDouble(Z, entry.z());
            body.putLong(REMAINING, entry.remaining());
            body.putBoolean(WAITING, entry.waitingForEmpty());
            body.putBoolean(DELETED, entry.deleted());
            body.putLong(CREATED_AT, entry.createdAt());
            list.add(body);
        }
        tag.put(BODIES, list);
        return tag;
    }

    public static void joined(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof CorpseEntity corpse)) return;
        CorpseIndex index = get(level.getServer());
        Entry old = index.entries.get(corpse.getUUID());
        if (old != null && old.deleted()) {
            event.setCanceled(true);
            CorpseService.deleteCorpse(corpse);
            index.forget(corpse.getUUID());
        } else index.update(corpse);
    }

    public static void left(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof CorpseEntity corpse)) return;
        CorpseIndex index = get(level.getServer());
        if (corpse.getRemovalReason() != null && corpse.getRemovalReason().shouldDestroy())
            index.forget(corpse.getUUID());
        else index.update(corpse);
    }

    public void update(CorpseEntity corpse) {
        Entry previous = entries.get(corpse.getUUID());
        if (previous != null && previous.deleted()) return;
        long remaining = -1;
        boolean waiting = false;
        if (CorpseData.isManaged(corpse)
                && corpse.getPersistentData().contains(CorpseData.REMAINING_TICKS)) {
            remaining = corpse.getPersistentData().getLong(CorpseData.REMAINING_TICKS);
        } else {
            CorpseAgeAccess age = (CorpseAgeAccess) corpse;
            int forced = Main.SERVER_CONFIG.corpseForceDespawnTime.get();
            if (forced > 0) remaining = Math.max(0L, (long) forced - age.easycorpse$getAge() + 1);
            if (corpse.isEmpty()) {
                long empty =
                        age.easycorpse$getEmptyAge() < 0
                                ? Main.SERVER_CONFIG.corpseDespawnTime.get()
                                : Math.max(
                                        0L,
                                        (long) Main.SERVER_CONFIG.corpseDespawnTime.get()
                                                - ((long) age.easycorpse$getAge()
                                                        - age.easycorpse$getEmptyAge()));
                remaining = remaining < 0 ? empty : Math.min(remaining, empty);
            } else waiting = remaining < 0;
        }
        String kind =
                !CorpseData.isManaged(corpse)
                        ? CorpseData.KIND_DEATH
                        : corpse.getPersistentData().getString(CorpseData.KIND);
        if (kind.isEmpty()) kind = CorpseData.KIND_CUSTOM;
        long createdAt = corpse.getDeath().getTimestamp();
        if (createdAt <= 0) {
            createdAt = corpse.getPersistentData().getLong(CorpseData.CREATED_AT);
            if (createdAt <= 0) {
                createdAt = System.currentTimeMillis();
                corpse.getPersistentData().putLong(CorpseData.CREATED_AT, createdAt);
            }
        }
        Entry entry =
                new Entry(
                        corpse.getUUID(),
                        corpse.getCorpseUUID().orElse(new UUID(0, 0)),
                        corpse.getCorpseName(),
                        kind,
                        corpse.level().dimension().location().toString(),
                        corpse.getX(),
                        corpse.getY(),
                        corpse.getZ(),
                        remaining,
                        waiting,
                        false,
                        createdAt);
        entries.put(entry.uuid(), entry);
        setDirty();
    }

    public void refresh(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (var entity : level.getAllEntities()) {
                if (entity instanceof CorpseEntity corpse && corpse.isAlive()) update(corpse);
            }
        }
    }

    public List<Entry> all() {
        return entries.values().stream().filter(entry -> !entry.deleted()).toList();
    }

    public Entry find(UUID uuid) {
        Entry entry = entries.get(uuid);
        return entry != null && !entry.deleted() ? entry : null;
    }

    public static CorpseEntity loaded(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(uuid) instanceof CorpseEntity corpse && corpse.isAlive())
                return corpse;
        }
        return null;
    }

    public int delete(MinecraftServer server, List<UUID> ids) {
        int count = 0;
        for (UUID uuid : new ArrayList<>(ids)) {
            Entry entry = find(uuid);
            if (entry == null) continue;
            CorpseEntity corpse = loaded(server, uuid);
            if (corpse != null) {
                CorpseService.deleteCorpse(corpse);
                forget(uuid);
            } else {
                entries.put(uuid, entry.deletedEntry());
                setDirty();
            }
            count++;
        }
        return count;
    }

    private void forget(UUID uuid) {
        if (entries.remove(uuid) != null) setDirty();
    }
}
