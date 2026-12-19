package shiruu.easycorpse.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import de.maxhenkel.corpse.entities.CorpseEntity;

import shiruu.easycorpse.corpse.CorpseData;
import shiruu.easycorpse.data.CorpseIndex;
import shiruu.easycorpse.text.Messages;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class CorpseTargets {
    private CorpseTargets() {}

    public static CorpseEntity target(CommandSourceStack source, UUID uuid)
            throws CommandSyntaxException {
        CorpseEntity corpse = CorpseIndex.loaded(source.getServer(), uuid);
        if (corpse != null) return corpse;
        if (CorpseIndex.get(source.getServer()).find(uuid) != null)
            throw Messages.error("easycorpse.error.unloaded");
        throw Messages.error("easycorpse.error.not_found");
    }

    public static CorpseEntity nearest(CommandSourceStack source) throws CommandSyntaxException {
        Vec3 pos = source.getPosition();
        return source
                .getLevel()
                .getEntitiesOfClass(
                        CorpseEntity.class,
                        new AABB(pos, pos).inflate(8),
                        corpse -> corpse.isAlive() && corpse.distanceToSqr(pos) <= 64)
                .stream()
                .min(Comparator.comparingDouble(corpse -> corpse.distanceToSqr(pos)))
                .orElseThrow(() -> Messages.error("easycorpse.error.nearest"));
    }

    public static int removeAll(CommandSourceStack source, boolean createdOnly) {
        CorpseIndex index = refreshedIndex(source);
        return delete(
                source,
                index,
                index.all().stream()
                        .filter(
                                entry ->
                                        !createdOnly || !entry.kind().equals(CorpseData.KIND_DEATH))
                        .map(CorpseIndex.Entry::uuid)
                        .toList());
    }

    public static int removeUuid(CommandSourceStack source, UUID uuid) {
        return delete(source, refreshedIndex(source), List.of(uuid));
    }

    public static int removePlayer(CommandSourceStack source, String name, boolean last)
            throws CommandSyntaxException {
        if (!name.matches("[A-Za-z0-9_]{1,16}"))
            throw Messages.error("easycorpse.error.player_name");
        CorpseIndex index = refreshedIndex(source);
        ServerPlayer player = source.getServer().getPlayerList().getPlayerByName(name);
        var matches =
                index.all().stream()
                        .filter(entry -> !entry.kind().equals("custom"))
                        .filter(
                                entry ->
                                        player != null
                                                ? entry.owner().equals(player.getUUID())
                                                : entry.name().equalsIgnoreCase(name))
                        .sorted(
                                Comparator.comparingLong(CorpseIndex.Entry::createdAt)
                                        .reversed()
                                        .thenComparing(CorpseIndex.Entry::uuid));
        return delete(
                source,
                index,
                (last ? matches.limit(1) : matches).map(CorpseIndex.Entry::uuid).toList());
    }

    private static CorpseIndex refreshedIndex(CommandSourceStack source) {
        CorpseIndex index = CorpseIndex.get(source.getServer());
        index.refresh(source.getServer());
        return index;
    }

    private static int delete(CommandSourceStack source, CorpseIndex index, List<UUID> ids) {
        int removed = index.delete(source.getServer(), ids);
        source.sendSuccess(
                () -> Component.translatable("easycorpse.command.removed", removed), true);
        return removed;
    }

    public static List<String> removalSuggestions(CommandSourceStack source) {
        return CorpseIndex.get(source.getServer()).all().stream()
                .map(entry -> entry.uuid().toString())
                .toList();
    }

    public static List<String> playerSuggestions(CommandSourceStack source) {
        Set<String> names = new LinkedHashSet<>();
        source.getServer()
                .getPlayerList()
                .getPlayers()
                .forEach(player -> names.add(player.getGameProfile().getName()));
        CorpseIndex.get(source.getServer()).all().stream()
                .filter(entry -> !entry.kind().equals("custom"))
                .map(CorpseIndex.Entry::name)
                .filter(name -> name.matches("[A-Za-z0-9_]{1,16}"))
                .forEach(names::add);
        return List.copyOf(names);
    }
}
