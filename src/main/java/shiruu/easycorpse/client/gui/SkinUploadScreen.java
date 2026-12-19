package shiruu.easycorpse.client.gui;

import com.mojang.blaze3d.platform.NativeImage;

import shiruu.easycorpse.EasyCorpse;
import shiruu.easycorpse.network.SkinPackets;
import shiruu.easycorpse.skin.SkinImages;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public final class SkinUploadScreen extends Screen {
    private final UUID corpse;
    private final ResourceLocation preview =
            ResourceLocation.fromNamespaceAndPath(EasyCorpse.MOD_ID, "upload_preview");
    private EditBox path;
    private Button apply;
    private byte[] png;
    private boolean slim;
    private Component status = Component.translatable("easycorpse.screen.skin.hint");

    public SkinUploadScreen(UUID corpse) {
        super(Component.translatable("easycorpse.screen.skin.title"));
        this.corpse = corpse;
    }

    @Override
    protected void init() {
        int x = width / 2 - 150;
        int y = height / 2 - 90;
        String previous = path == null ? "" : path.getValue();
        path =
                addRenderableWidget(
                        new EditBox(
                                font,
                                x,
                                y + 28,
                                210,
                                20,
                                Component.translatable("easycorpse.screen.skin.file")));
        path.setMaxLength(2048);
        path.setValue(previous);
        addRenderableWidget(
                Button.builder(
                                Component.translatable("easycorpse.screen.skin.choose"),
                                button -> choose())
                        .bounds(x + 215, y + 28, 85, 20)
                        .build());
        addRenderableWidget(
                Button.builder(
                                Component.translatable("easycorpse.screen.skin.load"),
                                button -> load(path.getValue()))
                        .bounds(x, y + 54, 145, 20)
                        .build());
        addRenderableWidget(
                Button.builder(
                                Component.translatable(
                                        slim
                                                ? "easycorpse.screen.skin.slim"
                                                : "easycorpse.screen.skin.classic"),
                                button -> {
                                    slim = !slim;
                                    button.setMessage(
                                            Component.translatable(
                                                    slim
                                                            ? "easycorpse.screen.skin.slim"
                                                            : "easycorpse.screen.skin.classic"));
                                })
                        .bounds(x + 155, y + 54, 145, 20)
                        .build());
        apply =
                addRenderableWidget(
                        Button.builder(
                                        Component.translatable("easycorpse.screen.skin.apply"),
                                        button -> {
                                            if (png != null) {
                                                PacketDistributor.sendToServer(
                                                        new SkinPackets.Upload(corpse, slim, png));
                                                onClose();
                                            }
                                        })
                                .bounds(x, y + 152, 145, 20)
                                .build());
        apply.active = png != null;
        addRenderableWidget(
                Button.builder(
                                Component.translatable("easycorpse.screen.skin.cancel"),
                                button -> onClose())
                        .bounds(x + 155, y + 152, 145, 20)
                        .build());
    }

    private void choose() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var patterns = stack.mallocPointer(1);
            patterns.put(0, stack.UTF8("*.png"));
            String file =
                    TinyFileDialogs.tinyfd_openFileDialog(
                            Component.translatable("easycorpse.screen.skin.dialog").getString(),
                            "",
                            patterns,
                            Component.translatable("easycorpse.screen.skin.filter").getString(),
                            false);
            if (file != null) {
                path.setValue(file);
                load(file);
            }
        } catch (Exception | LinkageError ex) {
            status = Component.translatable("easycorpse.screen.skin.manual");
        }
    }

    private void load(String filename) {
        png = null;
        apply.active = false;
        minecraft.getTextureManager().release(preview);
        try {
            Path file = Path.of(filename.trim());
            if (Files.size(file) > SkinImages.MAX_BYTES) {
                status = Component.translatable("easycorpse.skin.error.size");
                return;
            }
            byte[] selected;
            try (var input = Files.newInputStream(file)) {
                selected = input.readNBytes(SkinImages.MAX_BYTES + 1);
            }
            byte[] clean = SkinImages.validate(selected);
            NativeImage image = NativeImage.read(new java.io.ByteArrayInputStream(clean));
            minecraft.getTextureManager().register(preview, new DynamicTexture(image));
            png = clean;
            apply.active = true;
            status = Component.translatable("easycorpse.screen.skin.ready");
        } catch (Exception ex) {
            status = SkinImages.errorMessage(ex);
        }
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        if (!files.isEmpty()) {
            path.setValue(files.getFirst().toString());
            load(path.getValue());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        int x = width / 2 - 150;
        int y = height / 2 - 90;
        graphics.drawCenteredString(font, title, width / 2, y + 6, 0xFFFFFF);
        graphics.drawWordWrap(font, status, x + 80, y + 88, 220, 0xDDDDDD);
        if (png != null) graphics.blit(preview, x + 4, y + 82, 0, 0, 64, 64, 64, 64);
    }

    @Override
    public void removed() {
        minecraft.getTextureManager().release(preview);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
