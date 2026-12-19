package shiruu.easycorpse.client;

import com.mojang.blaze3d.platform.NativeImage;

import shiruu.easycorpse.EasyCorpse;
import shiruu.easycorpse.client.gui.SkinUploadScreen;
import shiruu.easycorpse.network.SkinPackets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = EasyCorpse.MOD_ID, value = Dist.CLIENT)
public final class SkinClient {
    private static final Map<UUID, PlayerSkin> SKINS = new HashMap<>();
    private static UUID renderingCorpse;

    private SkinClient() {}

    public static void open(UUID corpse) {
        Minecraft.getInstance().setScreen(new SkinUploadScreen(corpse));
    }

    public static void receive(SkinPackets.SkinData data) {
        forget(data.corpse());
        if (data.png().length == 0) return;
        try {
            NativeImage image = NativeImage.read(new ByteArrayInputStream(data.png()));
            if (image.getWidth() != 64 || image.getHeight() != 64) {
                image.close();
                return;
            }
            ResourceLocation texture =
                    ResourceLocation.fromNamespaceAndPath(
                            EasyCorpse.MOD_ID, "skin/" + data.corpse());
            Minecraft.getInstance()
                    .getTextureManager()
                    .register(texture, new DynamicTexture(image));
            SKINS.put(
                    data.corpse(),
                    new PlayerSkin(
                            texture,
                            null,
                            null,
                            null,
                            data.slim() ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE,
                            false));
        } catch (IOException ignored) {
            // Use the normal skin when the PNG cannot be decoded.
        }
    }

    public static void beginRender(UUID corpse) {
        renderingCorpse = corpse;
    }

    public static void endRender() {
        renderingCorpse = null;
    }

    public static PlayerSkin renderedSkin() {
        return renderingCorpse == null ? null : SKINS.get(renderingCorpse);
    }

    private static void forget(UUID corpse) {
        PlayerSkin skin = SKINS.remove(corpse);
        if (skin != null) Minecraft.getInstance().getTextureManager().release(skin.texture());
    }

    @SubscribeEvent
    public static void leaving(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide) forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        for (UUID corpse : java.util.List.copyOf(SKINS.keySet())) forget(corpse);
        renderingCorpse = null;
    }
}
