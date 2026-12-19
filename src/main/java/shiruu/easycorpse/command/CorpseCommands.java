package shiruu.easycorpse.command;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import de.maxhenkel.corpse.entities.CorpseEntity;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import shiruu.easycorpse.corpse.CorpseService;
import shiruu.easycorpse.corpse.CorpseTeleports;

import java.util.UUID;

public final class CorpseCommands {
    private CorpseCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher()
                .register(
                        literal("corpse")
                                .requires(source -> source.hasPermission(2))
                                .then(createCommands())
                                .then(spawnCommands())
                                .then(editCommands())
                                .then(skinCommands())
                                .then(lootCommands())
                                .then(teleportCommands())
                                .then(removeCommands())
                                .then(listCommands()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> createCommands() {
        var lifetime =
                argument("seconds", IntegerArgumentType.integer(0))
                        .executes(
                                ctx -> create(ctx, IntegerArgumentType.getInteger(ctx, "seconds")));
        var lootable =
                argument("lootable", BoolArgumentType.bool())
                        .executes(ctx -> create(ctx, 0))
                        .then(lifetime);
        return literal("create").then(argument("name", StringArgumentType.string()).then(lootable));
    }

    private static int create(CommandContext<CommandSourceStack> ctx, int seconds)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        return CorpseService.createBody(
                source,
                source.getPlayerOrException(),
                StringArgumentType.getString(ctx, "name"),
                BoolArgumentType.getBool(ctx, "lootable"),
                source.getPosition(),
                seconds,
                false);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> spawnCommands() {
        var lifetime =
                argument("seconds", IntegerArgumentType.integer(0))
                        .executes(
                                ctx ->
                                        spawn(
                                                ctx,
                                                BoolArgumentType.getBool(ctx, "lootable"),
                                                ctx.getSource().getPosition(),
                                                IntegerArgumentType.getInteger(ctx, "seconds")))
                        .then(
                                argument("pos", Vec3Argument.vec3())
                                        .executes(
                                                ctx ->
                                                        spawn(
                                                                ctx,
                                                                BoolArgumentType.getBool(
                                                                        ctx, "lootable"),
                                                                Vec3Argument.getVec3(ctx, "pos"),
                                                                IntegerArgumentType.getInteger(
                                                                        ctx, "seconds"))));
        var lootable =
                argument("lootable", BoolArgumentType.bool())
                        .executes(
                                ctx ->
                                        spawn(
                                                ctx,
                                                BoolArgumentType.getBool(ctx, "lootable"),
                                                ctx.getSource().getPosition(),
                                                0))
                        .then(lifetime)
                        .then(
                                argument("pos", Vec3Argument.vec3())
                                        .executes(
                                                ctx ->
                                                        spawn(
                                                                ctx,
                                                                BoolArgumentType.getBool(
                                                                        ctx, "lootable"),
                                                                Vec3Argument.getVec3(ctx, "pos"),
                                                                0)));
        var player =
                argument("player", EntityArgument.player())
                        .executes(ctx -> spawn(ctx, true, ctx.getSource().getPosition(), 0))
                        .then(lootable);
        return literal("spawn").then(player);
    }

    private static int spawn(
            CommandContext<CommandSourceStack> ctx, boolean lootable, Vec3 pos, int seconds)
            throws CommandSyntaxException {
        return CorpseService.spawn(
                ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), lootable, pos, seconds);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> editCommands() {
        return literal("edit")
                .executes(
                        ctx ->
                                CorpseService.edit(
                                        ctx.getSource(), CorpseTargets.nearest(ctx.getSource())))
                .then(
                        argument("uuid", UuidArgument.uuid())
                                .executes(ctx -> CorpseService.edit(ctx.getSource(), target(ctx))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> skinCommands() {
        return literal("skin")
                .executes(
                        ctx ->
                                CorpseService.skin(
                                        ctx.getSource(), CorpseTargets.nearest(ctx.getSource())))
                .then(
                        argument("uuid", UuidArgument.uuid())
                                .executes(ctx -> CorpseService.skin(ctx.getSource(), target(ctx))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> lootCommands() {
        var valueFirst =
                argument("value", BoolArgumentType.bool())
                        .executes(
                                ctx ->
                                        CorpseService.lootable(
                                                ctx.getSource(),
                                                CorpseTargets.nearest(ctx.getSource()),
                                                BoolArgumentType.getBool(ctx, "value")))
                        .then(
                                argument("uuid", UuidArgument.uuid())
                                        .executes(CorpseCommands::setLootable));
        var uuidFirst =
                argument("uuid", UuidArgument.uuid())
                        .then(
                                argument("value", BoolArgumentType.bool())
                                        .executes(CorpseCommands::setLootable));
        return literal("loot").then(valueFirst).then(uuidFirst);
    }

    private static CorpseEntity target(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        return CorpseTargets.target(ctx.getSource(), UuidArgument.getUuid(ctx, "uuid"));
    }

    private static int setLootable(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        return CorpseService.lootable(
                ctx.getSource(), target(ctx), BoolArgumentType.getBool(ctx, "value"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> teleportCommands() {
        var owner =
                argument("owner", EntityArgument.player())
                        .executes(
                                ctx -> {
                                    ServerPlayer player = EntityArgument.getPlayer(ctx, "owner");
                                    var uuid = CorpseService.lastDeath(ctx.getSource(), player);
                                    return CorpseTeleports.request(
                                            ctx.getSource(),
                                            uuid,
                                            player.serverLevel(),
                                            player.position());
                                })
                        .then(
                                argument("destination", EntityArgument.player())
                                        .executes(ctx -> moveLastDeathToPlayer(ctx)))
                        .then(
                                argument("pos", Vec3Argument.vec3())
                                        .executes(
                                                ctx ->
                                                        CorpseTeleports.request(
                                                                ctx.getSource(),
                                                                lastDeath(ctx),
                                                                ctx.getSource().getLevel(),
                                                                Vec3Argument.getVec3(ctx, "pos"))));
        var uuid =
                argument("uuid", UuidArgument.uuid())
                        .then(
                                argument("destination", EntityArgument.player())
                                        .executes(
                                                ctx -> {
                                                    ServerPlayer destination =
                                                            EntityArgument.getPlayer(
                                                                    ctx, "destination");
                                                    return CorpseTeleports.request(
                                                            ctx.getSource(),
                                                            UuidArgument.getUuid(ctx, "uuid"),
                                                            destination.serverLevel(),
                                                            destination.position());
                                                }))
                        .then(
                                argument("pos", Vec3Argument.vec3())
                                        .executes(
                                                ctx ->
                                                        CorpseTeleports.request(
                                                                ctx.getSource(),
                                                                UuidArgument.getUuid(ctx, "uuid"),
                                                                ctx.getSource().getLevel(),
                                                                Vec3Argument.getVec3(ctx, "pos"))));
        return literal("tp").then(literal("lastdeath").then(owner)).then(uuid);
    }

    private static UUID lastDeath(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        return CorpseService.lastDeath(ctx.getSource(), EntityArgument.getPlayer(ctx, "owner"));
    }

    private static int moveLastDeathToPlayer(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        ServerPlayer destination = EntityArgument.getPlayer(ctx, "destination");
        return CorpseTeleports.request(
                ctx.getSource(), lastDeath(ctx), destination.serverLevel(), destination.position());
    }

    private static LiteralArgumentBuilder<CommandSourceStack> removeCommands() {
        var all =
                literal("all")
                        .executes(ctx -> CorpseTargets.removeAll(ctx.getSource(), false))
                        .then(
                                literal("created")
                                        .executes(
                                                ctx ->
                                                        CorpseTargets.removeAll(
                                                                ctx.getSource(), true)));
        var uuid =
                argument("uuid", UuidArgument.uuid())
                        .suggests(
                                (ctx, builder) ->
                                        SharedSuggestionProvider.suggest(
                                                CorpseTargets.removalSuggestions(ctx.getSource()),
                                                builder))
                        .executes(
                                ctx ->
                                        CorpseTargets.removeUuid(
                                                ctx.getSource(),
                                                UuidArgument.getUuid(ctx, "uuid")));
        var player =
                argument("player", StringArgumentType.word())
                        .suggests(
                                (ctx, builder) ->
                                        SharedSuggestionProvider.suggest(
                                                CorpseTargets.playerSuggestions(ctx.getSource()),
                                                builder))
                        .then(
                                literal("last")
                                        .executes(
                                                ctx ->
                                                        CorpseTargets.removePlayer(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(
                                                                        ctx, "player"),
                                                                true)))
                        .then(
                                literal("all")
                                        .executes(
                                                ctx ->
                                                        CorpseTargets.removePlayer(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(
                                                                        ctx, "player"),
                                                                false)));
        return literal("remove").then(all).then(uuid).then(literal("player").then(player));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> listCommands() {
        var filter =
                argument("filter", StringArgumentType.word())
                        .suggests(
                                (ctx, builder) ->
                                        SharedSuggestionProvider.suggest(
                                                CorpseList.listSuggestions(ctx.getSource()),
                                                builder))
                        .executes(
                                ctx ->
                                        CorpseList.list(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "filter"),
                                                1))
                        .then(
                                argument("page", IntegerArgumentType.integer(1))
                                        .executes(
                                                ctx ->
                                                        CorpseList.list(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(
                                                                        ctx, "filter"),
                                                                IntegerArgumentType.getInteger(
                                                                        ctx, "page"))));
        return literal("list").then(filter);
    }
}
