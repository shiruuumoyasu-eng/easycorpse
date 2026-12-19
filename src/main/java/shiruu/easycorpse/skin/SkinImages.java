package shiruu.easycorpse.skin;

import net.minecraft.network.chat.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

import javax.imageio.ImageIO;

public final class SkinImages {
    // Leave room for packet headers below Minecraft's 32 KiB serverbound payload limit.
    public static final int MAX_BYTES = 24 * 1024;
    private static final byte[] SIGNATURE = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};

    private SkinImages() {}

    public static final class InvalidSkinException extends IOException {
        private final String translationKey;

        private InvalidSkinException(String key) {
            super(key);
            translationKey = key;
        }

        private InvalidSkinException(String key, Throwable cause) {
            super(key, cause);
            translationKey = key;
        }
    }

    public static Component errorMessage(Exception exception) {
        return Component.translatable(
                exception instanceof InvalidSkinException invalid
                        ? invalid.translationKey
                        : "easycorpse.skin.error.read");
    }

    public static byte[] validate(byte[] png) throws IOException {
        if (png.length > MAX_BYTES
                || png.length < 24
                || !Arrays.equals(SIGNATURE, Arrays.copyOf(png, 8))) {
            throw new InvalidSkinException("easycorpse.skin.error.size");
        }
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(png))) {
            var readers = ImageIO.getImageReadersByFormatName("png");
            if (!readers.hasNext()) throw new InvalidSkinException("easycorpse.skin.error.reader");
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (reader.getWidth(0) != 64 || reader.getHeight(0) != 64) {
                    throw new InvalidSkinException("easycorpse.skin.error.dimensions");
                }
                var image = reader.read(0);
                var output = new ByteArrayOutputStream();
                if (!ImageIO.write(image, "png", output))
                    throw new InvalidSkinException("easycorpse.skin.error.encode");
                byte[] clean = output.toByteArray();
                if (clean.length > MAX_BYTES)
                    throw new InvalidSkinException("easycorpse.skin.error.size");
                return clean;
            } finally {
                reader.dispose();
            }
        } catch (InvalidSkinException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw new InvalidSkinException("easycorpse.skin.error.invalid", exception);
        }
    }
}
