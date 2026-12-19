package shiruu.easycorpse.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import shiruu.easycorpse.corpse.CorpseData;
import shiruu.easycorpse.data.CorpseIndex;
import shiruu.easycorpse.text.Messages;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class CorpseList {
    private static final int PAGE_SIZE = 10;
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                    .withZone(ZoneId.of("America/Sao_Paulo"));

    private CorpseList() {}

    public static Component expiration(CorpseIndex.Entry entry, boolean loaded) {
        if (entry.waitingForEmpty())
            return Component.translatable("easycorpse.expiration.wait_empty");
        if (entry.remaining() < 0) return Component.translatable("easycorpse.expiration.permanent");
        String date = DATE.format(Instant.now().plusMillis(entry.remaining() * 50L));
        return Component.translatable(
                loaded ? "easycorpse.expiration.estimated" : "easycorpse.expiration.paused",
                date,
                (entry.remaining() + 19) / 20);
    }

    public static MutableComponent listLine(CorpseIndex.Entry entry, boolean loaded) {
        return Component.translatable(
                "easycorpse.command.list.row",
                entry.name(),
                Component.translatable("easycorpse.origin." + entry.kind()),
                Messages.uuid(entry.uuid()),
                entry.dimension(),
                String.format(Locale.ROOT, "%.1f %.1f %.1f", entry.x(), entry.y(), entry.z()),
                expiration(entry, loaded));
    }

    public static List<String> listSuggestions(CommandSourceStack source) {
        Set<String> names = new LinkedHashSet<>();
        names.add("created");
        source.getServer()
                .getPlayerList()
                .getPlayers()
                .forEach(player -> names.add(player.getGameProfile().getName()));
        CorpseIndex.get(source.getServer()).all().stream()
                .filter(entry -> !entry.kind().equals(CorpseData.KIND_CUSTOM))
                .map(CorpseIndex.Entry::name)
                .filter(name -> name.matches("[A-Za-z0-9_]{1,16}"))
                .forEach(names::add);
        return List.copyOf(names);
    }

    public static List<CorpseIndex.Entry> filteredEntries(CommandSourceStack source, String filter)
            throws CommandSyntaxException {
        if (!filter.equals("created") && !filter.matches("[A-Za-z0-9_]{1,16}")) {
            throw Messages.error("easycorpse.error.list_filter");
        }
        CorpseIndex index = CorpseIndex.get(source.getServer());
        index.refresh(source.getServer());
        ServerPlayer player = source.getServer().getPlayerList().getPlayerByName(filter);
        return index.all().stream()
                .filter(
                        entry ->
                                filter.equals("created")
                                        ? !entry.kind().equals(CorpseData.KIND_DEATH)
                                        : ((player != null
                                                        && entry.owner().equals(player.getUUID()))
                                                || (!entry.kind().equals(CorpseData.KIND_CUSTOM)
                                                        && entry.name().equalsIgnoreCase(filter))))
                .sorted(
                        Comparator.comparing(CorpseIndex.Entry::dimension)
                                .thenComparing(CorpseIndex.Entry::name)
                                .thenComparing(CorpseIndex.Entry::uuid))
                .toList();
    }

    public static int list(CommandSourceStack source, String filter, int page)
            throws CommandSyntaxException {
        List<CorpseIndex.Entry> entries = filteredEntries(source, filter);
        int pages = Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (page > pages) throw Messages.error("easycorpse.error.list_page", pages);
        source.sendSuccess(
                () ->
                        Component.translatable(
                                "easycorpse.command.list.header",
                                filter,
                                entries.size(),
                                page,
                                pages),
                false);
        for (int i = (page - 1) * PAGE_SIZE; i < Math.min(entries.size(), page * PAGE_SIZE); i++) {
            var entry = entries.get(i);
            source.sendSuccess(
                    () ->
                            listLine(
                                    entry,
                                    CorpseIndex.loaded(source.getServer(), entry.uuid()) != null),
                    false);
        }
        if (page < pages)
            source.sendSuccess(
                    () ->
                            Component.translatable("easycorpse.command.list.next")
                                    .withStyle(
                                            style ->
                                                    style.withColor(ChatFormatting.YELLOW)
                                                            .withClickEvent(
                                                                    new ClickEvent(
                                                                            ClickEvent.Action
                                                                                    .RUN_COMMAND,
                                                                            "/corpse list "
                                                                                    + filter
                                                                                    + " "
                                                                                    + (page + 1)))),
                    false);
        return entries.size();
    }
}
