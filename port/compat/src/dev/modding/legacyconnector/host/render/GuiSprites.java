package dev.modding.legacyconnector.host.render;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;
import javax.imageio.ImageIO;

/** GUI sprites of 1.21.1 cut from the sheets 1.20.1 still has, for the places that put a sheet of an older version together from them. */
public final class GuiSprites {
    private record Part(String sheet, int x, int y, int width, int height) {
    }

    private static final Map<String, Part> PARTS = Map.of(
            "advancements/task_frame_obtained", new Part("advancements/widgets", 0, 128, 26, 26),
            "advancements/challenge_frame_obtained", new Part("advancements/widgets", 26, 128, 26, 26),
            "toast/advancement", new Part("toasts", 0, 0, 160, 32));

    private GuiSprites() {
    }

    /** The texture at {@code path}, or null when the game has none. */
    public static byte[] read(String path, java.util.function.Function<String, byte[]> textures) throws IOException {
        String prefix = "textures/gui/sprites/";
        if (!path.startsWith(prefix)) return textures.apply(path);
        Part part = PARTS.get(path.substring(prefix.length(), path.length() - ".png".length()));
        byte[] sheet = part == null ? null : textures.apply("textures/gui/" + part.sheet + ".png");
        if (sheet == null) return null;
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(sheet));
        // a resource pack may bring the sheet in a higher resolution
        int scale = Math.max(1, image.getWidth() / 256);
        BufferedImage out = image.getSubimage(part.x * scale, part.y * scale, part.width * scale, part.height * scale);
        if (scale > 1) {
            BufferedImage small = new BufferedImage(part.width, part.height, BufferedImage.TYPE_INT_ARGB);
            var g = small.createGraphics();
            g.drawImage(out, 0, 0, part.width, part.height, null);
            g.dispose();
            out = small;
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(out, "png", bytes);
        return bytes.toByteArray();
    }
}
