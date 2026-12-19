package shiruu.easycorpse.skin;

import de.maxhenkel.corpse.entities.CorpseEntity;

import shiruu.easycorpse.corpse.CorpseData;
import shiruu.easycorpse.corpse.CorpseService;
import shiruu.easycorpse.network.SkinPackets;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.io.IOException;

public final class SkinService {
    private SkinService() {}

    public static SkinPackets.SkinData data(CorpseEntity corpse) {
        return new SkinPackets.SkinData(
                corpse.getUUID(),
                corpse.getPersistentData().getBoolean(CorpseData.SKIN_SLIM),
                corpse.getPersistentData().getByteArray(CorpseData.SKIN_PNG));
    }

    public static void tracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getTarget() instanceof CorpseEntity corpse
                && corpse.getPersistentData().contains(CorpseData.SKIN_PNG)) {
            PacketDistributor.sendToPlayer(player, data(corpse));
        }
    }

    public static boolean apply(ServerPlayer player, CorpseEntity corpse, byte[] png, boolean slim)
            throws IOException {
        if (!player.hasPermissions(2) || !corpse.isAlive() || player.level() != corpse.level())
            return false;
        byte[] clean = SkinImages.validate(png);
        CorpseService.closeViewers(corpse);
        corpse.getPersistentData().putByteArray(CorpseData.SKIN_PNG, clean);
        corpse.getPersistentData().putBoolean(CorpseData.SKIN_SLIM, slim);
        corpse.setCorpseModel((byte) 127);
        // Keep second layers enabled after reloading the death record as well.
        var saved = corpse.getDeath().toNBT(corpse.registryAccess());
        saved.putByte("Model", (byte) 127);
        var entityTag = corpse.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        entityTag.put("Death", saved);
        corpse.load(entityTag);
        PacketDistributor.sendToPlayersTrackingEntity(corpse, data(corpse));
        PacketDistributor.sendToPlayer(player, data(corpse));
        return true;
    }

    public static void upload(SkinPackets.Upload data, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        var entity = player.serverLevel().getEntity(data.corpse());
        if (!(entity instanceof CorpseEntity corpse)) {
            player.sendSystemMessage(Component.translatable("easycorpse.skin.error.not_found"));
            return;
        }
        try {
            if (!apply(player, corpse, data.png(), data.slim())) {
                player.sendSystemMessage(
                        Component.translatable("easycorpse.skin.error.permission"));
                return;
            }
            player.sendSystemMessage(Component.translatable("easycorpse.skin.applied"));
        } catch (IOException ex) {
            player.sendSystemMessage(
                    Component.translatable("easycorpse.skin.failed", SkinImages.errorMessage(ex)));
        }
    }
}
