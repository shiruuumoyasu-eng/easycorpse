package shiruu.easycorpse.corpse;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import de.maxhenkel.corpse.entities.CorpseEntity;

import shiruu.easycorpse.data.CorpseIndex;
import shiruu.easycorpse.text.Messages;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CorpseTeleports {
    private static final TicketType<UUID> LOAD =
            TicketType.create("easycorpse_teleport", UUID::compareTo, 200);
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private record Pending(
            CommandSourceStack source,
            ServerLevel origin,
            ChunkPos chunk,
            ServerLevel destination,
            Vec3 position,
            long startedAt) {}

    private CorpseTeleports() {}

    public static int request(
            CommandSourceStack source, UUID uuid, ServerLevel destination, Vec3 position)
            throws CommandSyntaxException {
        if (!Double.isFinite(position.x)
                || !Double.isFinite(position.y)
                || !Double.isFinite(position.z)
                || !Level.isInSpawnableBounds(BlockPos.containing(position)))
            throw Messages.error("easycorpse.error.coordinates");
        if (PENDING.containsKey(uuid)) throw Messages.error("easycorpse.error.teleport_pending");
        CorpseIndex index = CorpseIndex.get(source.getServer());
        index.refresh(source.getServer());
        CorpseEntity loaded = CorpseIndex.loaded(source.getServer(), uuid);
        if (loaded != null) return move(source, loaded, destination, position) ? 1 : 0;
        CorpseIndex.Entry entry = index.find(uuid);
        if (entry == null) throw Messages.error("easycorpse.error.not_found");
        ServerLevel origin =
                source.getServer()
                        .getLevel(
                                ResourceKey.create(
                                        Registries.DIMENSION,
                                        ResourceLocation.parse(entry.dimension())));
        if (origin == null) throw Messages.error("easycorpse.error.dimension_missing");
        ChunkPos chunk = new ChunkPos(BlockPos.containing(entry.x(), entry.y(), entry.z()));
        origin.getChunkSource().addRegionTicket(LOAD, chunk, 2, uuid);
        PENDING.put(
                uuid,
                new Pending(
                        source,
                        origin,
                        chunk,
                        destination,
                        position,
                        source.getServer().getTickCount()));
        source.sendSuccess(
                () -> Component.translatable("easycorpse.command.tp.loading", Messages.uuid(uuid)),
                false);
        return 1;
    }

    public static boolean move(
            CommandSourceStack source,
            CorpseEntity corpse,
            ServerLevel destination,
            Vec3 position) {
        UUID uuid = corpse.getUUID();
        CorpseService.closeViewers(corpse);
        ChunkPos chunk = new ChunkPos(BlockPos.containing(position));
        // Keep destination entities ticking while asynchronous chunk storage finishes loading.
        destination.getChunkSource().addRegionTicket(LOAD, chunk, 2, uuid);
        destination.getChunk(chunk.x, chunk.z);
        var entity =
                corpse.changeDimension(
                        new net.minecraft.world.level.portal.DimensionTransition(
                                destination,
                                position,
                                Vec3.ZERO,
                                corpse.getYRot(),
                                corpse.getXRot(),
                                net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
        if (!(entity instanceof CorpseEntity moved) || !moved.isAlive()) {
            source.sendFailure(Component.translatable("easycorpse.error.teleport"));
            return false;
        }
        moved.setDeltaMovement(Vec3.ZERO);
        moved.fallDistance = 0;
        CorpseIndex.get(source.getServer()).update(moved);
        source.sendSuccess(
                () ->
                        Component.translatable(
                                "easycorpse.command.tp.success",
                                Messages.uuid(uuid),
                                destination.dimension().location().toString(),
                                String.format(
                                        java.util.Locale.ROOT,
                                        "%.1f %.1f %.1f",
                                        position.x,
                                        position.y,
                                        position.z)),
                true);
        return true;
    }

    public static void tick(ServerTickEvent.Post event) {
        var iterator = PENDING.entrySet().iterator();
        while (iterator.hasNext()) {
            var task = iterator.next();
            Pending pending = task.getValue();
            CorpseEntity corpse = CorpseIndex.loaded(event.getServer(), task.getKey());
            boolean finished = false;
            if (corpse != null) {
                move(pending.source(), corpse, pending.destination(), pending.position());
                finished = true;
            } else if (CorpseIndex.get(event.getServer()).find(task.getKey()) == null
                    || event.getServer().getTickCount() - pending.startedAt() >= 200) {
                pending.source()
                        .sendFailure(Component.translatable("easycorpse.error.teleport_timeout"));
                finished = true;
            }
            if (finished) {
                pending.origin()
                        .getChunkSource()
                        .removeRegionTicket(LOAD, pending.chunk(), 2, task.getKey());
                iterator.remove();
            }
        }
    }

    public static void stopped(ServerStoppedEvent event) {
        PENDING.clear();
    }
}
