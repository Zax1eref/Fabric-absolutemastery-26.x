package net.anas.absolutemastery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.model.object.projectile.TridentModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * How far the gear of a skill has grown together with something that a player holds or wears. What has grown together is made of
 * a nobler kind of its own material and of light, in the shape of the thing itself.
 *
 * @param level from 0 to {@link Skill#MAX_LEVEL}, where nothing is left of the old surface
 * @param relic what the item has turned into at the highest level
 */
public record Fusion(float level, Skill skill, Material material, @Nullable Relic relic) {
    /** Of a player: what is worn. Of an item: the item. */
    public static final RenderStateDataKey<Fusion> KEY = RenderStateDataKey.create(() -> "absolute-mastery:fusion");

    /** Between nothing and all of it. */
    private static final int STEPS = 20;
    /** After the thing itself, its trims, its patterns and its glint. */
    private static final int ORDER = 20;
    /** Where the colors of a material are in its texture, in squares of 32 pixels. */
    private static final int SURFACE = 2, RIM = 3;

    /** A texture at one step. Items grow together from the hand on, everything else from its edges. */
    private record Source(Identifier texture, Material material, boolean item, int step) {
    }

    private record Look(RenderType solid, RenderType light) {
    }

    private static final Map<Source, Optional<Look>> LOOKS = new HashMap<>();

    /** With the skill that knows this item best. */
    public static @Nullable Fusion held(Player player, ItemStack item) {
        Skill best = null;
        for (Skill skill : Skill.values()) {
            float level = AbsoluteMastery.practice(player, skill);
            float most = best == null ? 0 : AbsoluteMastery.practice(player, best);
            // an axe is what it was used for last
            if (skill.tool.test(item) && (level > most || best != null && level == most && AbsoluteMastery.shown(player, skill) > AbsoluteMastery.shown(player, best))) {
                best = skill;
            }
        }
        return best == null ? null : new Fusion(AbsoluteMastery.practice(player, best), best, Material.of(item),
                AbsoluteMastery.mastered(player, best) ? Relic.of(best, player, item, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) : null);
    }

    /** With the best of the skills whose gear can be seen. */
    public static @Nullable Fusion worn(Player player, float @Nullable [] ranks) {
        Fusion best = null;
        for (Skill skill : Skill.values()) {
            float level = ranks == null ? 0 : AbsoluteMastery.practice(player, skill) * Math.min(1, ranks[skill.ordinal()]);
            if (level > (best == null ? 0 : best.level)) {
                best = new Fusion(level, skill, Material.PORCELAIN, null);
            }
        }
        return best;
    }

    public Fusion with(ItemStack item) {
        return new Fusion(this.level, this.skill, Material.of(item), this.relic);
    }

    // ---------------------------------------------------------------- drawing

    /**
     * Instead of the item.
     *
     * @param inward which way the middle of the screen is, or 0 if this is not seen through the eyes of the player
     */
    public boolean submitRelic(PoseStack pose, SubmitNodeCollector collector, int light, int inward) {
        if (this.relic == null) {
            return false;
        }
        this.relic.submit(pose, collector, light, inward, this.skill, time());
        return true;
    }

    /** The same faces again, with the new surface. */
    public void submitItem(PoseStack pose, SubmitNodeCollector collector, int light, List<BakedQuad> quads) {
        float time = time();
        quads.stream().collect(Collectors.groupingBy(quad -> quad.materialInfo().sprite())).forEach((sprite, faces) -> this.look(file(sprite), true).ifPresent(look -> {
            collector.order(ORDER).submitCustomGeometry(pose, look.solid, (at, buffer) -> faces.forEach(face -> this.put(at, buffer, face, sprite, light, 1, Float.NaN)));
            // in small squares, because a wave runs through them
            collector.order(ORDER + 1).submitCustomGeometry(pose, look.light, (at, buffer) -> faces.forEach(face -> this.put(at, buffer, face, sprite, light, 8, time)));
        }));
    }

    public <S> void submitModel(PoseStack pose, SubmitNodeCollector collector, int light, Model<? super S> model, S state, Identifier texture) {
        this.look(texture, false).ifPresent(look -> {
            collector.order(ORDER).submitModel(model, state, pose, look.solid, light, OverlayTexture.NO_OVERLAY, -1, null, 0);
            collector.order(ORDER + 1).submitModel(model, state, pose, look.light, light, OverlayTexture.NO_OVERLAY, this.shine(0, time()), null, 0);
        });
    }

    /** Shields and tridents draw themselves, so this looks at what they draw. */
    @SuppressWarnings("unchecked")
    public SubmitNodeCollector watch(SubmitNodeCollector collector) {
        return (SubmitNodeCollector) Proxy.newProxyInstance(Fusion.class.getClassLoader(), new Class<?>[]{SubmitNodeCollector.class}, (proxy, method, args) -> {
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            Object result = method.invoke(collector, args);
            if (method.getName().equals("submitModel") && args[0] instanceof Model<?> model) {
                Identifier texture = args[7] instanceof TextureAtlasSprite sprite ? file(sprite) : model instanceof TridentModel ? TridentModel.TEXTURE : null;
                if (texture != null) {
                    this.submitModel((PoseStack) args[2], collector, (int) args[4], (Model<Object>) model, args[1], texture);
                }
            }
            return result;
        });
    }

    private static Identifier file(TextureAtlasSprite sprite) {
        return sprite.contents().name().withPath(path -> "textures/" + path + ".png");
    }

    private void put(PoseStack.Pose pose, VertexConsumer buffer, BakedQuad face, TextureAtlasSprite sprite, int light, int most, float time) {
        // leans up into the light: the side of an item that a player sees is the dark one, and porcelain has to be white
        Vector3f normal = pose.transformNormal(face.direction().getUnitVec3f(), new Vector3f()).mul(0.5F).add(0, 1, 0).normalize();
        int across = Mth.clamp(Mth.ceil(face.position0().distance(face.position3()) * most), 1, most);
        int down = Mth.clamp(Mth.ceil(face.position0().distance(face.position1()) * most), 1, most);
        for (int i = 0; i < across * down * 4; i++) {
            int corner = i % 4;
            float x = (i / 4 % across + (corner > 1 ? 1 : 0)) / (float) across;
            float y = (i / 4 / across + (corner == 1 || corner == 2 ? 1 : 0)) / (float) down;
            Vector3f at = new Vector3f(face.position0()).lerp(face.position3(), x).lerp(new Vector3f(face.position1()).lerp(face.position2(), x), y);
            float u = Mth.lerp(y, Mth.lerp(x, UVPair.unpackU(face.packedUV0()), UVPair.unpackU(face.packedUV3())), Mth.lerp(x, UVPair.unpackU(face.packedUV1()), UVPair.unpackU(face.packedUV2())));
            float v = Mth.lerp(y, Mth.lerp(x, UVPair.unpackV(face.packedUV0()), UVPair.unpackV(face.packedUV3())), Mth.lerp(x, UVPair.unpackV(face.packedUV1()), UVPair.unpackV(face.packedUV2())));
            int color = Float.isNaN(time) ? -1 : this.shine(at.x + at.y, time);
            pose.pose().transformPosition(at);
            buffer.addVertex(at.x, at.y, at.z, color, (u - sprite.getU0()) / (sprite.getU1() - sprite.getU0()), (v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()), OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
        }
    }

    /** A bright wave runs from the hand to the tip. */
    private int shine(float along, float time) {
        float wave = Mth.sin(along * 3.5F - time * 0.16F);
        return ARGB.srgbLerp(0.8F * (float) Math.pow(Math.max(0, wave), 6), Holo.fade(this.skill.color, 1), -1);
    }

    private static float time() {
        return Util.getMillis() % 3_600_000 / 50F;
    }

    // ---------------------------------------------------------------- the new surface

    private Optional<Look> look(Identifier texture, boolean item) {
        return LOOKS.computeIfAbsent(new Source(texture, this.material, item, (int) (this.level * STEPS / Skill.MAX_LEVEL)), Fusion::make);
    }

    /** The textures may be other ones after a reload. */
    static void forget() {
        LOOKS.keySet().forEach(source -> {
            Minecraft.getInstance().getTextureManager().release(name(source, "solid"));
            Minecraft.getInstance().getTextureManager().release(name(source, "light"));
        });
        LOOKS.clear();
    }

    private static Identifier name(Source source, String part) {
        return AbsoluteMastery.id("fusion/" + part + "/" + source.material.ordinal() + "/" + source.item + "/" + source.step + "/" + source.texture.getNamespace() + "/" + source.texture.getPath());
    }

    private static Optional<Look> make(Source source) {
        try (NativeImage image = read(source.texture); NativeImage colors = read(source.material.texture)) {
            boolean banner = source.texture.getPath().endsWith("/shield_base.png"); // a shield with a pattern on it, which has to stay
            NativeImage[] made = paint(image, colors, source.item, banner, source.step / (float) STEPS);
            Identifier solid = name(source, "solid"), light = name(source, "light");
            Minecraft.getInstance().getTextureManager().register(solid, new DynamicTexture(solid::toString, made[0]));
            Minecraft.getInstance().getTextureManager().register(light, new DynamicTexture(light::toString, made[1]));
            // as near to the eye as armor is, or it would be hidden in it
            RenderSetup eyes = RenderSetup.builder(RenderPipelines.EYES).setOitPipelines(RenderPipelines.OIT_EYES).withTexture("Sampler0", light).sortOnUpload()
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup();
            return Optional.of(new Look(RenderTypes.armorCutoutNoCull(solid), RenderType.create("absolute-mastery:fusion", eyes)));
        } catch (IOException e) {
            return Optional.empty(); // made by the game itself: such a thing keeps its surface
        }
    }

    private static NativeImage read(Identifier texture) throws IOException {
        try (InputStream file = Minecraft.getInstance().getResourceManager().open(texture)) {
            return NativeImage.read(file);
        }
    }

    /** What is solid and what is light. A plain surface only gets its rim and its lines, and stays what it is. */
    private static NativeImage[] paint(NativeImage image, NativeImage colors, boolean item, boolean plain, float part) {
        int w = image.getWidth(), h = item ? Math.min(w, image.getHeight()) : image.getHeight(); // the pictures of an animation lie below each other
        float darkest = 1, brightest = 0, left = Float.MAX_VALUE, right = Float.MAX_VALUE;
        boolean whole = true; // a block, by which one has to see what it builds
        for (int i = 0; i < w * h; i++) {
            if (there(image, h, i % w, i / w)) {
                darkest = Math.min(darkest, brightness(image.getPixel(i % w, i / w)));
                brightest = Math.max(brightest, brightness(image.getPixel(i % w, i / w)));
                left = Math.min(left, Mth.length(i % w, h - 1 - i / w));
                right = Math.min(right, Mth.length(w - 1 - i % w, h - 1 - i / w));
            } else {
                whole = false;
            }
        }
        int fine = Math.max(1, (item ? 64 : 128) / w);
        NativeImage solid = new NativeImage(w * fine, h * fine, true), light = new NativeImage(w * fine, h * fine, true);
        for (int i = 0; i < w * h * fine * fine; i++) {
            int px = i % (w * fine), py = i / (w * fine), x = px / fine, y = py / fine;
            if (!there(image, h, x, y)) {
                continue;
            }
            float fx = (px + 0.5F) / fine, fy = (py + 0.5F) / fine, edge = 2;
            for (int k = 0; k < 25; k++) {
                int ox = x + k % 5 - 2, oy = y + k / 5 - 2;
                if (!there(image, h, ox, oy)) {
                    edge = Math.min(edge, Mth.length(Math.max(0, Math.max(ox - fx, fx - ox - 1)), Math.max(0, Math.max(oy - fy, fy - oy - 1))));
                }
            }
            boolean seam = false; // where metal meets wood
            for (int k = 0; k < 4 && !item; k++) {
                int ox = x + (k == 0 ? -1 : k == 1 ? 1 : 0), oy = y + (k == 2 ? -1 : k == 3 ? 1 : 0);
                float far = Mth.length(Math.max(0, Math.max(ox - fx, fx - ox - 1)), Math.max(0, Math.max(oy - fy, fy - oy - 1)));
                seam |= far < 0.5F && there(image, h, ox, oy) && saturation(image.getPixel(x, y)) - saturation(image.getPixel(ox, oy)) > 0.25F;
            }
            float noise = Mth.frac(Mth.sin(x * 12.9898F + y * 78.233F) * 437.5453F);
            float when = whole ? noise : item ? 0.88F * Mth.length(left <= right ? x : w - 1 - x, h - 1 - y) / Mth.length(w, h) + 0.12F * noise : 0.25F * edge + 0.5F * noise;
            if (when >= part) {
                continue;
            }
            int old = image.getPixel(x, y);
            float bright = (brightness(old) - darkest) / Math.max(0.01F, brightest - darkest);
            if (edge < 0.5F || seam) {
                solid.setPixel(px, py, colors.getPixel(32 * RIM + (int) (31 * (0.35F + 0.55F * bright)), 80));
            } else if (!whole && !plain) { // a touch of the old color, so that one can still tell iron from diamond
                float most = Math.max(1, Math.max(ARGB.red(old), Math.max(ARGB.green(old), ARGB.blue(old))));
                int touch = ARGB.color((int) (255 * ARGB.red(old) / most), (int) (255 * ARGB.green(old) / most), (int) (255 * ARGB.blue(old) / most));
                solid.setPixel(px, py, ARGB.multiply(colors.getPixel(32 * SURFACE + (int) (31 * (0.55F + 0.45F * bright)), 80), ARGB.srgbLerp(0.1F, -1, touch)));
            }
            float line = Math.max(1 - Math.abs(edge - 0.875F) / 0.35F, 0.45F * (float) Math.exp(-Mth.square((edge - 0.875F) / 0.5F)));
            if (!item && !plain) { // large, but painted with highlights
                line = Math.max(line, 0.65F * Mth.clamp((bright - 0.8F) * 6, 0, 1));
            }
            float front = part < 1 && when > part - 0.07F ? 0.8F : 0;
            light.setPixel(px, py, ARGB.white(Mth.clamp(Math.max(line, front), 0, 1)));
        }
        return new NativeImage[]{solid, light};
    }

    private static boolean there(NativeImage image, int height, int x, int y) {
        return x >= 0 && y >= 0 && x < image.getWidth() && y < height && ARGB.alpha(image.getPixel(x, y)) > 25;
    }

    private static float brightness(int color) {
        return (0.3F * ARGB.red(color) + 0.59F * ARGB.green(color) + 0.11F * ARGB.blue(color)) / 255;
    }

    private static float saturation(int color) {
        float most = Math.max(ARGB.red(color), Math.max(ARGB.green(color), ARGB.blue(color)));
        return most == 0 ? 0 : 1 - Math.min(ARGB.red(color), Math.min(ARGB.green(color), ARGB.blue(color))) / most;
    }
}
