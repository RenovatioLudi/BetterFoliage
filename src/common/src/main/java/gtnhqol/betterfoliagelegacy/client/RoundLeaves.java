package gtnhqol.betterfoliagelegacy.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.client.particle.Particles;
import gtnhqol.betterfoliagelegacy.core.Textures;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
//#else
import net.minecraft.resources.Identifier;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import java.util.List;
//#endif

/**
 * The textures made while the block atlas is stitched: the big leaf picture used by the extra leaf layer, one for
 * each leaf texture, the two short grass pictures cut from the game's grass plant, and the padded reeds.
 */
public final class RoundLeaves {

    /** One leaf texture: the generated sprite, what falls from it, and its average colour. */
    public record Leaf(String sprite, String particle, int color) {
    }

    private static final String PREFIX = "round_leaves/";
    private static final float GRASS_TOP = 10f / 16f;

    private static volatile Map<String, Leaf> leaves = Map.of();
    private static final Map<BlockState, Optional<Leaf>> BY_STATE = new ConcurrentHashMap<>();

    private static volatile Object cachedModels;

    static void forget() {
        BY_STATE.clear();
    }

    /** The leaf texture of a block, by the texture on its underside as in the original. */
    public static Leaf of(BlockState state) {
        // asked while resources reload, the old models may still answer; their answers go when they do
        Object models = Sprites.models();
        if (models != cachedModels) {
            BY_STATE.clear();
            cachedModels = models;
        }
        return BY_STATE.computeIfAbsent(state, key -> {
            TextureAtlasSprite face = Sprites.face(key, Direction.DOWN);
            return face == null ? Optional.empty()
                    : Optional.ofNullable(leaves.get(face.contents().name().toString()));
        }).orElse(null);
    }

    public static String sprite(BlockState state) {
        Leaf leaf = of(state);
        return leaf == null ? null : leaf.sprite();
    }

    /** Receives every picture to add to the block atlas. */
    public interface Output {
        void add(String id, Maker maker);
    }

    public interface Maker {
        SpriteContents make();
    }

    public static void generate(ResourceManager manager, Output output) {
        BetterFoliageLegacy.reloadConfig();
        BetterFoliageLegacy.loadLists(manager);
        Textures.found(manager.listResources("textures/block",
                        id -> id.getNamespace().equals(BetterFoliageLegacy.MODID) && id.getPath().endsWith(".png"))
                .keySet().stream()
                .map(id -> id.getPath().substring("textures/block/".length(), id.getPath().length() - 4))
                .toList());
        SpriteColors.forget();
        Particles.forget();
        Map<String, String> maskTypes = ResourceLists.mapping(manager, "leafMasks");
        Map<String, String> particleTypes = ResourceLists.mapping(manager, "leafParticles");

        Set<String> textures = new LinkedHashSet<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (BlockKinds.isLeaf(block)) {
                var id = BuiltInRegistries.BLOCK.getKey(block);
                try {
                    textures.addAll(textures(manager, id.getNamespace(), id.getPath()));
                } catch (RuntimeException e) {
                    BetterFoliageLegacy.LOGGER.warn("Can't read the models of {}", id, e);
                }
            }
        }

        Map<String, Leaf> found = new HashMap<>();
        for (String texture : textures) {
            var id = Ids.parse(texture);
            Optional<Resource> base = manager.getResource(Ids.of(id.getNamespace(), "textures/" + id.getPath() + ".png"));
            if (base.isEmpty()) {
                continue;
            }
            String generated = BetterFoliageLegacy.MODID + ":" + PREFIX + id.getNamespace() + "/" + id.getPath();
            String maskType = type(maskTypes, id.getNamespace(), id.getPath());
            int color;
            try (InputStream in = base.get().open(); NativeImage image = NativeImage.read(in)) {
                color = SpriteColors.average(image, 0xFFFFFF);
            } catch (IOException | RuntimeException e) {
                BetterFoliageLegacy.LOGGER.warn("Could not read the leaf texture {}", texture, e);
                continue;
            }
            found.put(texture, new Leaf(generated, type(particleTypes, id.getNamespace(), id.getPath()), color));
            output.add(generated, () -> roundLeaf(manager, generated, base.get(), maskType));
        }
        leaves = Map.copyOf(found);
        BY_STATE.clear();

        for (String reed : Textures.REEDS.all()) {
            var id = Ids.parse(reed);
            manager.getResource(Ids.of(id.getNamespace(), "textures/" + id.getPath() + ".png")).ifPresent(
                    resource -> output.add(Textures.padded(reed), () -> paddedReed(Textures.padded(reed), resource)));
        }

        //#if 1.20.1
        var grass = Ids.of("minecraft", "textures/block/grass.png");
        //#else
        var grass = Ids.of("minecraft", "textures/block/short_grass.png");
        //#endif
        manager.getResource(grass).ifPresent(resource -> {
            output.add(Textures.GENERATED_GRASS, () -> shortGrass(Textures.GENERATED_GRASS, resource, false));
            output.add(Textures.GENERATED_GRASS_SNOW, () -> shortGrass(Textures.GENERATED_GRASS_SNOW, resource, true));
        });
    }

    /** The first mapping whose namespace fits and whose key is part of the texture's path, ignoring case. */
    private static String type(Map<String, String> mappings, String namespace, String path) {
        String name = path.startsWith("block/") ? path.substring(6) : path;
        for (Map.Entry<String, String> entry : mappings.entrySet()) {
            String key = entry.getKey();
            int colon = key.indexOf(':');
            if (colon >= 0 && !key.substring(0, colon).equals(namespace)) {
                continue;
            }
            if (name.toLowerCase(java.util.Locale.ROOT)
                    .contains(key.substring(colon + 1).toLowerCase(java.util.Locale.ROOT))) {
                return entry.getValue();
            }
        }
        return "default";
    }

    /** Every texture named by the models of a block's states. */
    private static Set<String> textures(ResourceManager manager, String namespace, String path) {
        Set<String> textures = new LinkedHashSet<>();
        JsonObject states = json(manager, namespace, "blockstates/" + path + ".json");
        if (states == null) {
            return textures;
        }
        Set<String> models = new LinkedHashSet<>();
        if (states.has("variants")) {
            for (Map.Entry<String, JsonElement> variant : states.getAsJsonObject("variants").entrySet()) {
                models(variant.getValue(), models);
            }
        }
        if (states.has("multipart")) {
            for (JsonElement part : states.getAsJsonArray("multipart")) {
                models(part.getAsJsonObject().get("apply"), models);
            }
        }
        for (String model : models) {
            Map<String, String> named = new HashMap<>();
            String next = model;
            for (int depth = 0; next != null && depth < 16; depth++) {
                var id = Ids.parse(next);
                JsonObject json = json(manager, id.getNamespace(), "models/" + id.getPath() + ".json");
                if (json == null) {
                    break;
                }
                if (json.has("textures")) {
                    for (Map.Entry<String, JsonElement> texture : json.getAsJsonObject("textures").entrySet()) {
                        JsonElement value = texture.getValue();
                        if (value.isJsonObject()) {
                            value = value.getAsJsonObject().get("sprite");
                        }
                        if (value != null && value.isJsonPrimitive()) {
                            named.putIfAbsent(texture.getKey(), value.getAsString());
                        }
                    }
                }
                next = json.has("parent") ? json.get("parent").getAsString() : null;
            }
            for (String texture : named.values()) {
                if (!texture.startsWith("#")) {
                    textures.add(Ids.parse(texture).toString());
                }
            }
        }
        return textures;
    }

    private static void models(JsonElement variant, Set<String> models) {
        if (variant.isJsonArray()) {
            variant.getAsJsonArray().forEach(entry -> models(entry, models));
        } else if (variant.isJsonObject() && variant.getAsJsonObject().has("model")) {
            models.add(variant.getAsJsonObject().get("model").getAsString());
        }
    }

    private static JsonObject json(ResourceManager manager, String namespace, String path) {
        Optional<Resource> resource = manager.getResource(Ids.of(namespace, path));
        if (resource.isEmpty()) {
            return null;
        }
        try (Reader reader = resource.get().openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            BetterFoliageLegacy.LOGGER.warn("Could not read {}:{}", namespace, path, e);
            return null;
        }
    }

    /** The leaf picture tiled two by two, then cut out by the alpha of the leaf mask. */
    private static SpriteContents roundLeaf(ResourceManager manager, String name, Resource base, String maskType) {
        try (InputStream in = base.open(); NativeImage image = NativeImage.read(in)) {
            int width = image.getWidth();
            int frames = image.getHeight() / width;
            int size = width * 2;
            try (NativeImage mask = mask(manager, maskType, size)) {
                if (mask == null || frames < 1) {
                    return null;
                }
                NativeImage out = new NativeImage(size, size * frames, true);
                for (int frame = 0; frame < frames; frame++) {
                    for (int y = 0; y < size; y++) {
                        int maskY = (int) ((y + 0.5) * mask.getHeight() / size);
                        for (int x = 0; x < size; x++) {
                            int color = Pixels.get(image, x % width, frame * width + y % width);
                            int maskColor = Pixels.get(mask, (int) ((x + 0.5) * mask.getWidth() / size), maskY);
                            int alpha = (int) ((color >>> 24) / 255f * ((maskColor >>> 24) / 255f) * 255);
                            Pixels.set(out, x, frame * size + y, alpha << 24 | color & 0xFFFFFF);
                        }
                    }
                }
                return contents(name, size, out, base);
            }
        } catch (IOException | RuntimeException e) {
            BetterFoliageLegacy.LOGGER.warn("Could not make {}", name, e);
            return null;
        }
    }

    /** The biggest mask of a type that is no wider than the next power of two, or null. */
    private static NativeImage mask(ResourceManager manager, String type, int size) throws IOException {
        for (int mask = Integer.highestOneBit(Math.max(1, size - 1)) << 1; mask > 0; mask /= 2) {
            Optional<Resource> resource = manager.getResource(Ids.of(BetterFoliageLegacy.MODID,
                    "textures/leafmask/leafmask_" + mask + "_" + type + ".png"));
            if (resource.isPresent()) {
                try (InputStream in = resource.get().open()) {
                    return NativeImage.read(in);
                }
            }
        }
        return null;
    }

    /** Each frame of a reed picture, twice as tall as wide, in the middle of a square. */
    private static SpriteContents paddedReed(String name, Resource base) {
        try (InputStream in = base.open(); NativeImage image = NativeImage.read(in)) {
            int width = image.getWidth();
            int size = width * 2;
            int frames = image.getHeight() / size;
            if (frames < 1) {
                BetterFoliageLegacy.LOGGER.warn("{} needs a picture at least twice as tall as it is wide", name);
                return null;
            }
            NativeImage out = new NativeImage(size, size * frames, true);
            for (int y = 0; y < size * frames; y++) {
                for (int x = 0; x < width; x++) {
                    Pixels.set(out, width / 2 + x, y, Pixels.get(image, x, y));
                }
            }
            return contents(name, size, out, base);
        } catch (IOException | RuntimeException e) {
            BetterFoliageLegacy.LOGGER.warn("Could not make {}", name, e);
            return null;
        }
    }

    /** The top ten sixteenths of the grass plant moved to the bottom; the snowed one is lightened. */
    private static SpriteContents shortGrass(String name, Resource base, boolean snow) {
        try (InputStream in = base.open(); NativeImage image = NativeImage.read(in)) {
            int width = image.getWidth();
            int frames = image.getHeight() / width;
            int top = (int) (width * GRASS_TOP);
            NativeImage out = new NativeImage(width, image.getHeight(), true);
            for (int frame = 0; frame < frames; frame++) {
                for (int y = 0; y < width; y++) {
                    int from = y - (width - top);
                    for (int x = 0; x < width; x++) {
                        int color = from < 0 ? 0 : Pixels.get(image, x, frame * width + from);
                        if (snow) {
                            color = color >>> 24 == 0 ? 0 : whiten(color);
                        }
                        Pixels.set(out, x, frame * width + y, color);
                    }
                }
            }
            return contents(name, width, out, base);
        } catch (IOException | RuntimeException e) {
            BetterFoliageLegacy.LOGGER.warn("Could not make {}", name, e);
            return null;
        }
    }

    /**
     * The original's snow blend, overflow included: two thirds of the colour plus one and a half times white runs
     * past 255 and spills into the neighbouring channel, and that spill is the colour players saw.
     */
    private static int whiten(int color) {
        float ratio = 2f / 3f;
        float inverse = 1f / ratio;
        int r = (int) (ratio * (color >> 16 & 0xFF) + inverse * 255);
        int g = (int) (ratio * (color >> 8 & 0xFF) + inverse * 255);
        int b = (int) (ratio * (color & 0xFF) + inverse * 255);
        return color & 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** A sprite with the source texture's animation, if it has one. */
    private static SpriteContents contents(String name, int size, NativeImage image, Resource source)
            throws IOException {
        //#if 1.20.1
        return new SpriteContents(Ids.parse(name), new FrameSize(size, size), image,
                source.metadata().getSection(AnimationMetadataSection.SERIALIZER)
                        .orElse(AnimationMetadataSection.EMPTY));
        //#elif 1.21.1
        return new SpriteContents(Ids.parse(name), new FrameSize(size, size), image, source.metadata());
        //#else
        return new SpriteContents(Ids.parse(name), new FrameSize(size, size), image,
                source.metadata().getSection(AnimationMetadataSection.TYPE), List.of(),
                source.metadata().getSection(TextureMetadataSection.TYPE));
        //#endif
    }
}
