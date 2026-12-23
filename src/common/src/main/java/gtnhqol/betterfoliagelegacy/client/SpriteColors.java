package gtnhqol.betterfoliagelegacy.client;

import com.mojang.blaze3d.platform.NativeImage;
import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** The average colour of a texture, as the original takes it: root mean square of the fully opaque pixels. */
public final class SpriteColors {

    private static final Map<String, Integer> CACHE = new ConcurrentHashMap<>();

    static void forget() {
        CACHE.clear();
    }

    public static int average(TextureAtlasSprite sprite, int fallback) {
        if (sprite == null) {
            return fallback;
        }
        var name = sprite.contents().name();
        return CACHE.computeIfAbsent(name.toString(), key -> read(name.getNamespace(), name.getPath(), fallback));
    }

    private static int read(String namespace, String path, int fallback) {
        var resource = Minecraft.getInstance().getResourceManager()
                .getResource(Ids.of(namespace, "textures/" + path + ".png"));
        if (resource.isEmpty()) {
            return fallback;
        }
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            return average(image, fallback);
        } catch (IOException e) {
            BetterFoliageLegacy.LOGGER.warn("Could not read {}:{} for its colour", namespace, path, e);
            return fallback;
        }
    }

    static int average(NativeImage image, int fallback) {
        double red = 0, green = 0, blue = 0;
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = Pixels.get(image, x, y);
                if (argb >>> 24 != 0xFF) {
                    continue;
                }
                count++;
                double r = (argb >> 16 & 0xFF) / 255.0, g = (argb >> 8 & 0xFF) / 255.0, b = (argb & 0xFF) / 255.0;
                red += r * r;
                green += g * g;
                blue += b * b;
            }
        }
        if (count == 0) {
            return fallback;
        }
        return (int) (Math.sqrt(red / count) * 255) << 16 | (int) (Math.sqrt(green / count) * 255) << 8
                | (int) (Math.sqrt(blue / count) * 255);
    }

    private SpriteColors() {
    }
}
