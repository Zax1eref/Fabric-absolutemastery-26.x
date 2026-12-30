package net.anas.absolutemastery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.absolutemastery.Skill;
import net.anas.absolutemastery.client.Arsenal.Motion;
import net.anas.absolutemastery.client.Arsenal.Piece;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The new shape of something in the hand that has become one with the gear of its skill.
 *
 * @param drawn how far the string is pulled back, from 0 to 1
 * @param arrow whether an arrow lies on it
 */
record Relic(Shape shape, Material material, float drawn, boolean arrow) {
    /**
     * Where the hand holds the picture of the item, in its pixels, and how that is turned and scaled so that the tip is at -y and the edge at +x.
     * shortcut: made for the hand poses of the game's own models, look at the model itself if an item of another mod is held at the wrong place.
     */
    enum Shape {
        SWORD(3, 3, 135, 1), GREATAXE(3, 3, 135, 1), SAW(3, 3, 135, 1), HAMMER(3, 3, 135, 1), SPEAR(9.3F, 6.7F, 225, 0.6F), TRIDENT, BOW(6, 9.8F, 135, 1), CROSSBOW(8, 8, 135, 1), SHIELD,
        PICKAXE(3, 3, 135, 1), SHOVEL(3, 3, 135, 1), SCYTHE(3, 3, 135, 1), ROD(3, 3, 135, 1);

        final float x, y, z, turn, size;

        Shape(float x, float y, float turn, float size) {
            this.x = x;
            this.y = y;
            this.z = 8;
            this.turn = turn;
            this.size = size;
        }

        /** Drawn by the game as a model that already stands like that. */
        Shape() {
            this.x = this.y = this.z = this.turn = 0;
            this.size = 1;
        }
    }

    /** Only touched while it is drawn, so one of each is enough for everybody. */
    record Model(ModelPart root, List<Piece> pieces, Shard.Flow flow) {
    }

    private record Models(Model solid, Model light) {
    }

    private record Kind(Shape shape, Material material) {
    }

    private static final Map<Kind, Models> MODELS = new HashMap<>();

    static @Nullable Relic of(Skill skill, Player player, ItemStack item, float partialTicks) {
        Shape shape = switch (skill) {
            case BLADES -> Shape.SWORD;
            case HEAVY -> item.is(Items.MACE) ? Shape.HAMMER : Shape.GREATAXE;
            case WOODCUTTING -> Shape.SAW;
            case POLEARMS -> item.is(Items.TRIDENT) ? Shape.TRIDENT : Shape.SPEAR;
            case ARCHERY -> item.getItem() instanceof BowItem ? Shape.BOW : item.getItem() instanceof CrossbowItem ? Shape.CROSSBOW : null;
            case BLOCKING -> Shape.SHIELD;
            case MINING -> Shape.PICKAXE;
            case DIGGING -> Shape.SHOVEL;
            case FARMING -> Shape.SCYTHE;
            case FISHING -> Shape.ROD;
            default -> null;
        };
        if (shape == null) {
            return null;
        }
        float ticks = player.getUseItem() == item ? player.getTicksUsingItem(partialTicks) : 0;
        boolean loaded = shape == Shape.CROSSBOW && CrossbowItem.isCharged(item);
        float drawn = loaded ? 1 : shape == Shape.BOW ? ticks / BowItem.MAX_DRAW_DURATION : shape == Shape.CROSSBOW ? ticks / CrossbowItem.getChargeDuration(item, player) : 0;
        return new Relic(shape, Material.of(item), Mth.clamp(drawn, 0, 1), loaded || shape == Shape.BOW && ticks > 0);
    }

    void submit(PoseStack pose, SubmitNodeCollector collector, int light, int inward, Skill skill, float time) {
        Models models = MODELS.computeIfAbsent(new Kind(this.shape, this.material), kind -> new Models(Arsenal.relic(skill, kind.shape, kind.material, false), Arsenal.relic(skill, kind.shape, kind.material, true)));
        pose.pushPose();
        if (inward != 0 && this.shape != Shape.BOW && this.shape != Shape.CROSSBOW) { // wider than the item, so half of it would be off the screen
            pose.last().pose().translateLocal(inward * 0.12F, 0, -0.2F);
        }
        pose.translate(this.shape.x / 16, this.shape.y / 16, this.shape.z / 16);
        pose.rotateDegrees(Axis.ZP, this.shape.turn);
        // the game draws spears twice as long and half as thick as their picture
        pose.scale(this.shape.size, this.shape.size, this.shape == Shape.SPEAR ? this.shape.size * 2 : this.shape.size);
        this.submit(pose, collector.order(1), this.material.solid, models.solid, light, time);
        this.submit(pose, collector.order(2), this.material.light, models.light, light, time);
        pose.popPose();
    }

    private void submit(PoseStack pose, OrderedSubmitNodeCollector collector, RenderType type, Model model, int light, float time) {
        collector.submitCustomGeometry(pose, type, (at, buffer) -> {
            this.move(model, time);
            PoseStack stack = new PoseStack();
            stack.last().set(at);
            model.root.render(stack, buffer, light, OverlayTexture.NO_OVERLAY);
        });
    }

    private void move(Model model, float time) {
        model.flow.time = time;
        model.root.getAllParts().forEach(ModelPart::resetPose);
        float nock = this.shape == Shape.BOW ? Mth.lerp(this.drawn, -4, -10) : Mth.lerp(this.drawn, 0.6F, -6.6F);
        for (Piece piece : model.pieces) {
            ModelPart part = piece.links().getFirst();
            GearModel.move(piece, part, time);
            if (piece.motion() == Motion.STRING) { // from the end of a limb to the middle
                part.zRot = (float) Mth.atan2(nock - part.x, part.y);
                part.yScale = Mth.length(nock - part.x, part.y);
            } else if (piece.motion() == Motion.ARROW) {
                part.visible = this.arrow;
                part.x += nock;
            }
        }
    }
}
