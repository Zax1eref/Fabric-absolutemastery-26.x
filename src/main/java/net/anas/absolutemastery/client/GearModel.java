package net.anas.absolutemastery.client;

import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.anas.absolutemastery.client.Arsenal.Piece;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** A player of whom only the gear can be seen. */
public final class GearModel extends PlayerModel {
    /** How much of the gear of every skill has formed on screen, from 0 to 3, and behind that how far every skill is learned, from 0 to 1. Nothing for a player without any gear. */
    public static final RenderStateDataKey<float[]> RANKS = RenderStateDataKey.create(() -> "absolute-mastery:ranks");

    /** The same, and at the end the time at which that was true. */
    private static final Map<Player, float[]> SEEN = new WeakHashMap<>();
    /** Ranks per tick. */
    private static final float SPEED = 0.08F;

    private final @Nullable Material armor;
    private final List<Piece> pieces;
    private final Shard.Flow flow;

    /** @param armor whose pieces these are, or null for the gear of the skills */
    GearModel(ModelPart root, boolean slim, @Nullable Material armor, List<Piece> pieces, Shard.Flow flow) {
        super(root, slim);
        this.armor = armor;
        this.pieces = pieces;
        this.flow = flow;
    }

    /** Lets everything form and vanish towards what the server says. */
    public static float[] ranks(Player player, float partialTicks) {
        Skill[] skills = Skill.values();
        float[] seen = SEEN.computeIfAbsent(player, p -> new float[skills.length * 2 + 1]);
        float now = player.tickCount + partialTicks;
        float step = SPEED * Mth.clamp(now - seen[skills.length * 2], 0, 20);
        seen[skills.length * 2] = now;
        boolean any = false;
        for (int i = 0; i < skills.length; i++) {
            seen[i] = Mth.approach(seen[i], AbsoluteMastery.shown(player, skills[i]), step);
            seen[skills.length + i] = AbsoluteMastery.practice(player, skills[i]) / Skill.MAX_LEVEL;
            any |= seen[i] > 0;
        }
        return any && !ArmorSwitch.hidden() ? seen.clone() : null;
    }

    @Override
    public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        if (this.armor == null) {
            this.show(state.getData(RANKS), state.ageInTicks);
        } else {
            this.grow(state);
        }
    }

    /** How far the pieces have come out of armor that is one with the gear, from 0 to 1. */
    static float fused(float[] ranks) {
        float most = 0;
        for (int i = 0; i < ranks.length / 2; i++) {
            most = Math.max(most, ranks[ranks.length / 2 + i] == 1 ? ranks[i] - 1 : 0);
        }
        return Math.min(1, most);
    }

    private void grow(AvatarRenderState state) {
        this.flow.time = state.ageInTicks;
        float size = fused(state.getData(RANKS));
        ItemStack[] worn = {state.headEquipment, state.chestEquipment, state.legsEquipment, state.feetEquipment};
        for (Piece piece : this.pieces) {
            ModelPart part = piece.links().getFirst();
            part.visible = Material.of(worn[piece.rank()]) == this.armor;
            if (part.visible) {
                move(piece, part, state.ageInTicks);
                part.xScale *= size;
                part.yScale *= size;
                part.zScale *= size;
            }
        }
    }

    /** Expects every part in its own pose. */
    void show(float[] ranks, float time) {
        this.flow.time = time;
        for (int i = 0; i < this.pieces.size(); i++) {
            Piece piece = this.pieces.get(i);
            ModelPart part = piece.links().getFirst();
            // the pieces of a rank come one after the other
            float formed = Mth.clamp((ranks[piece.skill().ordinal()] - piece.rank() + 1) * 1.75F - i % 6 * 0.15F, 0, 1);
            part.visible = formed > 0;
            if (part.visible) {
                move(piece, part, time);
                float missing = (1 - formed) * (1 - formed);
                // comes flying at first, and later out of the equipment that it has become one with
                part.offsetPos(new Vector3f(piece.away()).mul(missing * Mth.lerp(ranks[ranks.length / 2 + piece.skill().ordinal()], 16, -8)));
                float size = Math.min(1, formed * 2);
                part.xScale *= size;
                part.yScale *= size;
                part.zScale *= size;
            }
        }
    }

    static void move(Piece piece, ModelPart part, float time) {
        float phase = piece.phase();
        switch (piece.motion()) {
            case SWAY -> {
                for (int i = 0; i < piece.links().size(); i++) {
                    ModelPart link = piece.links().get(i);
                    link.xRot += 0.05F * Mth.sin(time * 0.07F + phase - i * 0.5F);
                    link.zRot += 0.06F * Mth.sin(time * 0.05F + phase - i * 0.5F);
                }
            }
            case SPIN -> piece.links().getLast().yRot += time * 0.35F;
            case HOVER -> part.offsetPos(new Vector3f(piece.away()).mul(0.9F + 0.9F * Mth.sin(time * 0.08F + Math.abs(part.zRot) * 2)));
            case ORBIT -> { // its place is given as a radius and a part of the circle
                float angle = Mth.TWO_PI * part.z + time * (piece.rank() == 2 ? 0.035F : -0.05F);
                float radius = part.x;
                part.x = radius * Mth.sin(angle);
                part.z = radius * Mth.cos(angle);
                part.y += 0.7F * Mth.sin(time * 0.06F + angle * 2);
                part.yRot += angle;
            }
            case FLICKER -> part.yScale = 1 + 0.14F * Mth.sin(time * 0.31F + phase) + 0.08F * Mth.sin(time * 0.53F + phase * 1.7F);
            case RIPPLE -> {
                float way = Mth.frac(time * 0.03F + phase / 2.4F / 3);
                part.xScale = part.zScale = Mth.sin(way * Mth.PI);
                part.offsetPos(new Vector3f(piece.away()).mul(5 * way));
            }
            case STILL, STRING, ARROW -> {
            }
        }
    }
}
