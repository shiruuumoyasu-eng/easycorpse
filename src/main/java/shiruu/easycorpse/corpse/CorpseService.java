package shiruu.easycorpse.corpse;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import de.maxhenkel.corpse.corelib.death.Death;
import de.maxhenkel.corpse.corelib.player.PlayerUtils;
import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.gui.CorpseContainerBase;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import shiruu.easycorpse.EasyCorpse;
import shiruu.easycorpse.data.CorpseIndex;
import shiruu.easycorpse.inventory.CorpseEditorMenu;
import shiruu.easycorpse.network.SkinPackets;
import shiruu.easycorpse.text.Messages;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class CorpseService {
    private CorpseService() {}

    public static boolean isBeingEdited(CorpseEntity corpse) {
        if (corpse.level().isClientSide) return false;
        return corpse.getServer().getPlayerList().getPlayers().stream()
                .anyMatch(
                        player ->
                                player.containerMenu instanceof CorpseEditorMenu menu
                                        && menu.getCorpse() == corpse);
    }

    public static void closeViewers(CorpseEntity corpse) {
        corpse.getServer()
                .getPlayerList()
                .getPlayers()
                .forEach(
                        player -> {
                            if (player.containerMenu instanceof CorpseContainerBase menu
                                    && menu.getCorpse() == corpse) player.closeContainer();
                        });
    }

    public static void deleteCorpse(CorpseEntity corpse) {
        closeViewers(corpse);
        clearInventory(corpse);
        corpse.discard();
    }

    public static void clearInventory(CorpseEntity corpse) {
        Death death = corpse.getDeath();
        death.getMainInventory().clear();
        death.getArmorInventory().clear();
        death.getOffHandInventory().clear();
        death.getAdditionalItems().clear();
    }

    public static int edit(CommandSourceStack source, CorpseEntity corpse)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        requireSameDimension(player, corpse);
        closeViewers(corpse);
        player.openMenu(
                new SimpleMenuProvider(
                        (id, inventory, viewer) -> new CorpseEditorMenu(id, inventory, corpse),
                        corpse.getDisplayName()),
                buffer -> buffer.writeVarInt(corpse.getId()));
        return 1;
    }

    public static int skin(CommandSourceStack source, CorpseEntity corpse)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        requireSameDimension(player, corpse);
        PacketDistributor.sendToPlayer(player, new SkinPackets.OpenEditor(corpse.getUUID()));
        return 1;
    }

    private static void requireSameDimension(ServerPlayer player, CorpseEntity corpse)
            throws CommandSyntaxException {
        if (player.level() != corpse.level()) {
            throw Messages.error("easycorpse.error.same_dimension");
        }
    }

    public static int lootable(CommandSourceStack source, CorpseEntity corpse, boolean value) {
        closeViewers(corpse);
        corpse.getPersistentData().putBoolean(CorpseData.LOOTABLE, value);
        CorpseIndex.get(source.getServer()).update(corpse);
        source.sendSuccess(
                () -> Component.translatable("easycorpse.command.loot.updated", value), true);
        return 1;
    }

    public static UUID lastDeath(CommandSourceStack source, ServerPlayer owner)
            throws CommandSyntaxException {
        CorpseIndex index = CorpseIndex.get(source.getServer());
        index.refresh(source.getServer());
        return index.all().stream()
                .filter(
                        entry ->
                                entry.kind().equals(CorpseData.KIND_DEATH)
                                        && entry.owner().equals(owner.getUUID()))
                .max(
                        Comparator.comparingLong(CorpseIndex.Entry::createdAt)
                                .thenComparing(CorpseIndex.Entry::uuid))
                .orElseThrow(
                        () ->
                                Messages.error(
                                        "easycorpse.error.last_death",
                                        owner.getGameProfile().getName()))
                .uuid();
    }

    public static int spawn(
            CommandSourceStack source,
            ServerPlayer player,
            boolean lootable,
            Vec3 pos,
            int seconds) {
        return createBody(
                source, player, player.getGameProfile().getName(), lootable, pos, seconds, true);
    }

    private static NonNullList<ItemStack> copyItems(List<ItemStack> inventory) {
        NonNullList<ItemStack> copy = NonNullList.create();
        inventory.forEach(stack -> copy.add(stack.copy()));
        return copy;
    }

    public static int createBody(
            CommandSourceStack source,
            ServerPlayer player,
            String name,
            boolean lootable,
            Vec3 pos,
            int seconds,
            boolean snapshot) {
        if (name.isBlank() || name.length() > 64) {
            source.sendFailure(Component.translatable("easycorpse.error.name"));
            return 0;
        }
        if (player.level() != source.getLevel()) {
            source.sendFailure(Component.translatable("easycorpse.error.player_dimension"));
            return 0;
        }
        NonNullList<ItemStack> equipment =
                NonNullList.withSize(EquipmentSlot.values().length, ItemStack.EMPTY);
        if (snapshot)
            for (EquipmentSlot slot : EquipmentSlot.values())
                equipment.set(slot.ordinal(), player.getItemBySlot(slot).copy());
        Death death =
                new Death.Builder(
                                snapshot ? player.getUUID() : UUID.randomUUID(), UUID.randomUUID())
                        .playerName(name)
                        .model(snapshot ? PlayerUtils.getModel(player) : (byte) 127)
                        .mainInventory(
                                snapshot
                                        ? copyItems(player.getInventory().items)
                                        : NonNullList.withSize(36, ItemStack.EMPTY))
                        .armorInventory(
                                snapshot
                                        ? copyItems(player.getInventory().armor)
                                        : NonNullList.withSize(4, ItemStack.EMPTY))
                        .offHandInventory(
                                snapshot
                                        ? copyItems(player.getInventory().offhand)
                                        : NonNullList.withSize(1, ItemStack.EMPTY))
                        .additionalItems(NonNullList.create())
                        .equipment(equipment)
                        .posX(pos.x)
                        .posY(pos.y)
                        .posZ(pos.z)
                        .dimension(source.getLevel().dimension().location().toString())
                        .timestamp(System.currentTimeMillis())
                        .build();
        CorpseEntity corpse = CorpseEntity.createFromDeath(player, death);
        corpse.setPos(pos);
        corpse.addTag(EasyCorpse.MOD_ID);
        corpse.addTag(CorpseData.LEGACY_ENTITY_TAG);
        corpse.getPersistentData().putBoolean(CorpseData.MANAGED, true);
        corpse.getPersistentData()
                .putString(CorpseData.KIND, snapshot ? "spawn" : CorpseData.KIND_CUSTOM);
        corpse.getPersistentData().putBoolean(CorpseData.LOOTABLE, lootable);
        corpse.getPersistentData().putBoolean(CorpseData.STOCKED, !corpse.isMainInventoryEmpty());
        corpse.getPersistentData()
                .putLong(CorpseData.REMAINING_TICKS, seconds == 0 ? -1L : seconds * 20L);
        if (!source.getLevel().addFreshEntity(corpse)) {
            source.sendFailure(Component.translatable("easycorpse.error.create"));
            return 0;
        }
        CorpseIndex.get(source.getServer()).update(corpse);
        source.sendSuccess(
                () ->
                        Component.translatable(
                                "easycorpse.command.created",
                                Messages.uuid(corpse.getUUID()),
                                lootable,
                                seconds == 0
                                        ? Component.translatable("easycorpse.expiration.permanent")
                                        : Component.translatable(
                                                "easycorpse.duration.seconds", seconds)),
                true);
        return 1;
    }
}
