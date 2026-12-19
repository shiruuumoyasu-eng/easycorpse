package shiruu.easycorpse.network;

import shiruu.easycorpse.EasyCorpse;
import shiruu.easycorpse.client.SkinClient;
import shiruu.easycorpse.skin.SkinImages;
import shiruu.easycorpse.skin.SkinService;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.UUID;

public final class SkinPackets {

    private SkinPackets() {}

    public record OpenEditor(UUID corpse) implements CustomPacketPayload {
        public static final Type<OpenEditor> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(EasyCorpse.MOD_ID, "skin_editor"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenEditor> CODEC =
                StreamCodec.of(
                        (buf, value) -> buf.writeUUID(value.corpse),
                        buf -> new OpenEditor(buf.readUUID()));

        @Override
        public Type<OpenEditor> type() {
            return TYPE;
        }
    }

    public record Upload(UUID corpse, boolean slim, byte[] png) implements CustomPacketPayload {
        public static final Type<Upload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(EasyCorpse.MOD_ID, "skin_upload"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Upload> CODEC =
                StreamCodec.of(
                        (buf, value) -> {
                            buf.writeUUID(value.corpse);
                            buf.writeBoolean(value.slim);
                            buf.writeByteArray(value.png);
                        },
                        buf ->
                                new Upload(
                                        buf.readUUID(),
                                        buf.readBoolean(),
                                        buf.readByteArray(SkinImages.MAX_BYTES)));

        @Override
        public Type<Upload> type() {
            return TYPE;
        }
    }

    public record SkinData(UUID corpse, boolean slim, byte[] png) implements CustomPacketPayload {
        public static final Type<SkinData> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(EasyCorpse.MOD_ID, "skin_data"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SkinData> CODEC =
                StreamCodec.of(
                        (buf, value) -> {
                            buf.writeUUID(value.corpse);
                            buf.writeBoolean(value.slim);
                            buf.writeByteArray(value.png);
                        },
                        buf ->
                                new SkinData(
                                        buf.readUUID(),
                                        buf.readBoolean(),
                                        buf.readByteArray(SkinImages.MAX_BYTES)));

        @Override
        public Type<SkinData> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(
                OpenEditor.TYPE,
                OpenEditor.CODEC,
                (data, context) -> context.enqueueWork(() -> SkinClient.open(data.corpse())));
        registrar.playToClient(
                SkinData.TYPE,
                SkinData.CODEC,
                (data, context) -> context.enqueueWork(() -> SkinClient.receive(data)));
        registrar.playToServer(
                Upload.TYPE,
                Upload.CODEC,
                (data, context) -> context.enqueueWork(() -> SkinService.upload(data, context)));
    }
}
