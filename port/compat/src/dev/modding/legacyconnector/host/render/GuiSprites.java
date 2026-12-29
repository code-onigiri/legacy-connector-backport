package dev.modding.legacyconnector.host.render;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The GUI sprites of 1.21.1 on the sheets 1.20.1 still has. A sprite without an entry in {@link #PARTS} is drawn from its own file, which the
 * game does not have but a mod may.
 */
public final class GuiSprites {
    /** {@code border}: what of the edges keeps its size when the sprite is drawn larger, or 0 to stretch it. */
    private record Part(String sheet, int x, int y, int width, int height, int border) {
        Part(String sheet, int x, int y, int width, int height) {
            this(sheet, x, y, width, height, 0);
        }

        ResourceLocation texture() {
            return new ResourceLocation("textures/gui/" + sheet + ".png");
        }
    }

    private static final Map<String, Part> PARTS = new HashMap<>();

    static {
        put("advancements/task_frame_obtained", "advancements/widgets", 0, 128, 26, 26);
        put("advancements/challenge_frame_obtained", "advancements/widgets", 26, 128, 26, 26);
        put("advancements/goal_frame_obtained", "advancements/widgets", 52, 128, 26, 26);
        put("advancements/task_frame_unobtained", "advancements/widgets", 0, 154, 26, 26);
        put("advancements/challenge_frame_unobtained", "advancements/widgets", 26, 154, 26, 26);
        put("advancements/goal_frame_unobtained", "advancements/widgets", 52, 154, 26, 26);
        tabs("above", "left", "middle", "right", 0, 0, 28, 32);
        tabs("below", "left", "middle", "right", 84, 0, 28, 32);
        tabs("left", "top", "middle", "bottom", 0, 64, 32, 28);
        tabs("right", "top", "middle", "bottom", 96, 64, 32, 28);
        put("toast/advancement", "toasts", 0, 0, 160, 32);
        put("container/slot", "container/inventory", 7, 7, 18, 18);
        put("container/inventory/effect_background_large", "container/inventory", 0, 166, 120, 32);
        put("container/brewing_stand/fuel_length", "container/brewing_stand", 176, 29, 18, 4);
        put("container/brewing_stand/brew_progress", "container/brewing_stand", 176, 0, 9, 28);
        put("container/brewing_stand/bubbles", "container/brewing_stand", 185, 0, 12, 29);
        put("container/anvil/text_field", "container/anvil", 0, 166, 110, 16);
        put("container/anvil/text_field_disabled", "container/anvil", 0, 182, 110, 16);
        put("container/anvil/error", "container/anvil", 176, 0, 28, 21);
        put("container/enchanting_table/enchantment_slot", "container/enchanting_table", 0, 166, 108, 19);
        put("container/enchanting_table/enchantment_slot_disabled", "container/enchanting_table", 0, 185, 108, 19);
        put("container/enchanting_table/enchantment_slot_highlighted", "container/enchanting_table", 0, 204, 108, 19);
        for (int level = 1; level <= 3; level++) {
            put("container/enchanting_table/level_" + level, "container/enchanting_table", (level - 1) * 16, 223, 16, 16);
            put("container/enchanting_table/level_" + level + "_disabled", "container/enchanting_table", (level - 1) * 16, 239, 16, 16);
        }
        for (int bars = 1; bars <= 5; bars++) {
            put("server_list/ping_" + bars, "icons", 0, 176 + (5 - bars) * 8, 10, 8);
            put("server_list/pinging_" + bars, "icons", 10, 176 + (bars - 1) * 8, 10, 8);
        }
        put("server_list/unreachable", "icons", 0, 216, 10, 8);
        put("server_list/incompatible", "icons", 0, 216, 10, 8);
        PARTS.put("widget/button_disabled", new Part("widgets", 0, 46, 200, 20, 4));
        PARTS.put("widget/button", new Part("widgets", 0, 66, 200, 20, 4));
        PARTS.put("widget/button_highlighted", new Part("widgets", 0, 86, 200, 20, 4));
    }

    private GuiSprites() {
    }

    private static void put(String name, String sheet, int x, int y, int width, int height) {
        PARTS.put(name, new Part(sheet, x, y, width, height));
    }

    /** The first, middle and last tab of a side stand next to each other, the selected ones below them. */
    private static void tabs(String side, String first, String middle, String last, int x, int y, int width, int height) {
        String[] names = {first, middle, last};
        for (int i = 0; i < 3; i++) {
            put("advancements/tab_" + side + "_" + names[i], "advancements/tabs", x + i * width, y, width, height);
            put("advancements/tab_" + side + "_" + names[i] + "_selected", "advancements/tabs", x + i * width, y + height, width, height);
        }
    }

    private static Part part(ResourceLocation sprite) {
        return sprite.getNamespace().equals("minecraft") ? PARTS.get(sprite.getPath()) : null;
    }

    private static ResourceLocation file(ResourceLocation sprite) {
        return new ResourceLocation(sprite.getNamespace(), "textures/gui/sprites/" + sprite.getPath() + ".png");
    }

    /** {@code GuiGraphics.blitSprite}. */
    public static void draw(GuiGraphics gui, ResourceLocation sprite, int x, int y, int width, int height) {
        Part part = part(sprite);
        if (part == null) gui.blit(file(sprite), x, y, 0, 0, width, height, width, height);
        else if (part.width == width && part.height == height) gui.blit(part.texture(), x, y, part.x, part.y, width, height);
        else if (part.border > 0) gui.blitNineSliced(part.texture(), x, y, width, height, 20, part.border, part.width, part.height, part.x, part.y);
        else gui.blit(part.texture(), x, y, width, height, part.x, part.y, part.width, part.height, 256, 256);
    }

    /** A piece of a sprite that is {@code textureWidth} by {@code textureHeight} as a whole. */
    public static void draw(GuiGraphics gui, ResourceLocation sprite, int textureWidth, int textureHeight, int u, int v, int x, int y, int width, int height) {
        Part part = part(sprite);
        if (part == null) gui.blit(file(sprite), x, y, u, v, width, height, textureWidth, textureHeight);
        else gui.blit(part.texture(), x, y, part.x + u, part.y + v, width, height);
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
