package net.anas.absolutemastery.client;

import net.anas.absolutemastery.Skill;
import net.anas.absolutemastery.client.Shard.Flow;
import net.anas.absolutemastery.client.Shard.Panel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static net.anas.absolutemastery.Skill.*;
import static net.anas.absolutemastery.client.Arsenal.Motion.*;
import static net.anas.absolutemastery.client.Shard.Panel.*;

/** Every piece of gear that forms on somebody who uses a skill, and where it sits. */
final class Arsenal {
    enum Motion {
        STILL, SWAY, SPIN, HOVER, ORBIT, FLICKER, RIPPLE,
        /** Of a bow, see {@link Relic}. */
        STRING, ARROW
    }

    /**
     * A piece in the finished model.
     *
     * @param away  the direction from which it flies in
     * @param links the parts that it bends at, the first one being the piece itself
     */
    record Piece(Skill skill, int rank, Motion motion, Vector3f away, float phase, List<ModelPart> links) {
    }

    private final Flow flow;
    private final boolean glow;
    private final Map<String, Map<String, ModelPart>> bones = new HashMap<>();
    private final List<Piece> pieces = new ArrayList<>();
    private Skill skill;
    private int rank;

    private Arsenal(Flow flow, boolean glow) {
        this.flow = flow;
        this.glow = glow;
    }

    /** @param glow whether this is the light of the gear or what is solid */
    static GearModel bake(boolean slim, boolean glow) {
        ModelPart player = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64).bakeRoot();
        Flow flow = new Flow();
        Arsenal arsenal = new Arsenal(flow, glow);
        // the skeleton of a player with nothing on it
        Map<String, ModelPart> bones = new HashMap<>();
        Map.of("head", "hat", "body", "jacket", "right_arm", "right_sleeve", "left_arm", "left_sleeve", "right_leg", "right_pants", "left_leg", "left_pants").forEach((bone, cloth) -> {
            Map<String, ModelPart> children = new HashMap<>(Map.of(cloth, new ModelPart(List.of(), Map.of())));
            arsenal.bones.put(bone, children);
            ModelPart part = new ModelPart(List.of(), children);
            part.setInitialPose(player.getChild(bone).getInitialPose());
            bones.put(bone, part);
        });
        arsenal.build();
        return new GearModel(new ModelPart(List.of(), bones), slim, arsenal.pieces, flow);
    }

    private void build() {
        this.at(UNARMED, 1); // gauntlets
        this.pair("arm", PLATE, STILL, -2.8F, 6, 0, 0, 0, -90, 6, 1.3F, 5, 4.4F, 3, 0);
        this.pair("arm", PLATE, STILL, -1, 8.6F, 0, 180, 0, 0, 5.2F, 2.2F, 5.2F, 4.4F, 4.4F, 0);
        this.at(UNARMED, 2);
        for (int i = -1; i <= 1; i++) {
            this.pair("arm", CORE, STILL, -1, 10.6F, 1.6F * i, 180, 0, 0, 1.3F, 1.8F, 1.3F, 0.7F, 0.7F, 0);
        }
        this.pair("arm", VENT, STILL, -1, 3.6F, 1.8F, -70, 0, 0, 3, 2.4F, 3, 2, 2, 0);
        this.flames("arm", -1, 3, 4, -52, 0, 2, 9);
        this.at(UNARMED, 3); // the fists of a giant
        this.fist("right_arm", -1);
        this.fist("left_arm", 1);
        for (int i = 0; i < 3; i++) {
            this.pair("arm", RING, RIPPLE, -1, 12, 0, 180, 0, 0, 15, 0.2F, 15, 15, 15, 0);
        }

        this.at(BLADES, 1); // swords that wait behind the back
        this.swords(48, 9);
        this.at(BLADES, 2);
        this.swords(82, 10);
        this.at(BLADES, 3);
        this.swords(16, 11);
        this.swords(114, 11);
        this.at(HEAVY, 1);
        this.pair("arm", PLATE, STILL, -1.8F, -1.8F, 0, 0, 0, -20, 7, 2, 7, 4.6F, 4.6F, 0);
        this.at(HEAVY, 2);
        this.pair("arm", PLATE, STILL, -3, -0.4F, 0, 0, 0, -64, 5.6F, 1.8F, 7.4F, 3.4F, 5, 0);
        this.pair("arm", BLADE, STILL, -3.6F, -2.4F, 0, 0, 90, -44, 3, 7, 1.2F, 9, 0.2F, 0);
        this.at(HEAVY, 3); // two giant axes, crossed on the back
        this.axe(-42);
        this.axe(42);
        this.at(POLEARMS, 1);
        this.one("right_arm", BLADE, STILL, -3.8F, 4, 0, 180, 0, 0, 1.4F, 15, 2.6F, 0.1F, 0.2F, 0);
        this.one("right_arm", PLATE, STILL, -2.8F, 6, 0, 0, 0, -90, 6, 1.2F, 4.6F, 4, 3, 0);
        this.at(POLEARMS, 2);
        this.spear("body", STILL, pose(-7, 13, 3.4F, 0, 0, 38));
        this.spear("body", STILL, pose(7, 13, 4, 0, 0, -38));
        this.at(POLEARMS, 3);
        for (int i = 0; i < 6; i++) {
            this.spear("body", ORBIT, pose(14, 17, i / 6F, 0, 0, 0));
        }

        this.at(ARCHERY, 1); // a quiver with arrows of light
        this.one("body", PLATE, STILL, 1.6F, 9, 3.4F, -6, 0, 24, 3.4F, 9.4F, 2.6F, 3.8F, 3, 0);
        for (int i = -1; i <= 1; i++) {
            this.one("body", LIGHT, STILL, 5.2F + i, 0.8F, 4.2F, -6 + 5 * i, 0, 24 + 4 * i, 0.4F, 5, 0.4F, 0.4F, 0.4F, 0);
            this.one("body", ENERGY, STILL, 6.2F + 1.2F * i, -1.4F - 0.3F * i, 4.4F, -6 + 5 * i, 0, 24 + 4 * i, 1.6F, 3, 0.3F, 1.2F, 0.2F, 0);
        }
        this.at(ARCHERY, 2); // a bow on the left arm
        this.one("left_arm", CORE, STILL, 2.4F, 8.6F, 0, 0, 0, 90, 3, 1.6F, 3.4F, 2, 2.2F, 0);
        this.curve("left_arm", BLADE, STILL, pose(3.4F, 9.4F, -1, 112, 0, 0), 1.4F, 13, 2, 5, -16);
        this.curve("left_arm", BLADE, STILL, pose(3.4F, 9.4F, 1, -112, 0, 0), 1.4F, 13, 2, 5, 16);
        this.one("left_arm", LIGHT, STILL, 3.4F, 6.6F, 11, 90, 0, 0, 0.2F, 22, 0.2F, 0.2F, 0.2F, 0);
        this.at(ARCHERY, 3); // sights
        this.one("head", RING, STILL, -2, -4.2F, -6, 90, 0, 0, 6, 0.2F, 6, 6, 6, 0);
        this.one("head", RING, STILL, -2, -4.2F, -7.5F, 90, 0, 0, 3.4F, 0.2F, 3.4F, 3.4F, 3.4F, 0);
        this.one("head", PLATE, STILL, -4.2F, -4.2F, -1.6F, 0, 0, -90, 3, 1.2F, 5, 2, 3.4F, 0);
        for (int i = 0; i < 3; i++) {
            this.one("left_arm", RING, RIPPLE, 3.4F, 13, 0, 180, 0, 0, 12, 0.2F, 12, 12, 12, 0);
        }

        this.at(BLOCKING, 1);
        this.one("left_arm", PLATE, STILL, 2.8F, 5, 0, 0, 0, 90, 8, 1.4F, 7, 5, 4.4F, 0);
        this.at(BLOCKING, 2); // a tall shield in front of the arm
        this.kite("left_arm", PLATE, HOVER, 5.4F, 5, 0, 0, 90, 0, 9, 9, 13);
        this.kite("left_arm", ENERGY, HOVER, 6.4F, 5, 0, 0, 90, 0, 14, 12, 17);
        this.at(BLOCKING, 3);
        for (int i = 0; i < 5; i++) {
            this.kite("body", ENERGY, ORBIT, 15, 7, i / 5F, 0, 0, 0, 11, 9, 11);
            this.kite("body", PLATE, ORBIT, 14.4F, 7, i / 5F, 0, 0, 0, 5, 5, 6);
        }

        this.at(MINING, 1); // a lamp
        this.one("head", PLATE, STILL, 0, -6.6F, -3.8F, 90, 0, 0, 5, 1.4F, 3.4F, 3.6F, 2.8F, 0);
        this.one("head", LIGHT, STILL, 0, -6.6F, -5, 90, 0, 0, 2.4F, 0.6F, 2, 1.8F, 1.6F, 0);
        this.pair("head", PLATE, STILL, -4, -6.6F, 0.4F, 0, 0, -90, 2.4F, 0.9F, 8, 1.8F, 7, 0);
        this.at(MINING, 2); // a drill in front of the right hand
        this.one("right_arm", PLATE, STILL, -1, 7.4F, 0, 180, 0, 0, 5.4F, 3, 5.4F, 5.4F, 5.4F, 0);
        this.drill("right_arm", pose(-1, 10.4F, 0, 180, 0, 0));
        this.at(MINING, 3); // crystals
        for (int i = 0; i < 4; i++) {
            this.pair("body", CRYSTAL, STILL, -1.4F - 0.5F * i, 2 + 1.8F * i, 1.8F, -34, 45, -20 - 24 * i, 2.8F - 0.3F * i, 13 - 2 * i, 2.8F - 0.3F * i, 0.1F, 0.1F, 0);
        }
        this.pair("arm", CRYSTAL, STILL, -1.8F, -1.8F, 0, 0, 45, -26, 2.6F, 6, 2.6F, 0.1F, 0.1F, 0);
        this.pair("arm", CRYSTAL, STILL, -2.8F, -1.2F, -1.4F, 14, 45, -56, 2, 4.4F, 2, 0.1F, 0.1F, 0);

        this.at(WOODCUTTING, 1); // saws
        this.one("right_arm", PLATE, STILL, -2.8F, 6.4F, 0, 0, 0, -90, 6, 1.2F, 4.8F, 4.2F, 3, 0);
        this.saw("right_arm", pose(-4.4F, 8, 0, 0, 0, -90), 4.4F, 8);
        this.at(WOODCUTTING, 2);
        this.one("left_arm", PLATE, STILL, 2.8F, 6.4F, 0, 0, 0, 90, 6, 1.2F, 4.8F, 4.2F, 3, 0);
        this.saw("left_arm", pose(4.4F, 8, 0, 0, 0, 90), 4.4F, 8);
        this.pair("arm", PLATE, STILL, -1.8F, -1.6F, 0, 0, 0, -28, 6, 1.6F, 5.6F, 3.6F, 3.6F, 0);
        this.at(WOODCUTTING, 3);
        this.one("body", PLATE, STILL, 0, 4, 1.8F, -90, 45, 0, 5, 3, 5, 3, 3, 0);
        this.saw("body", pose(0, 4, 5.4F, -90, 0, 0), 12, 16);

        this.at(DIGGING, 1); // claws
        this.pair("arm", PLATE, STILL, -1, 7.6F, 0, 180, 0, 0, 5.4F, 3, 5.4F, 4.8F, 4.8F, 0);
        for (int i = -1; i <= 1; i++) {
            this.pair("arm", BLADE, STILL, -1.6F, 10.4F, 1.8F * i, 180 + 8 * i, 90, 0, 1.7F, 6, 1, 0.3F, 0.2F, 0);
        }
        this.at(DIGGING, 2);
        this.pair("leg", PLATE, STILL, 0, 4.6F, -1.8F, 84, 0, 0, 4.4F, 1.8F, 4.4F, 2.6F, 2, 0);
        this.pair("body", VENT, STILL, -2.4F, 5, 1.8F, -90, 0, 0, 3.4F, 3, 6, 2.6F, 5, 0);
        this.at(DIGGING, 3); // two more arms with buckets, over the shoulders
        this.digger("body", 1);
        this.digger("body", -1);

        this.at(FARMING, 1); // leaves
        for (int i = 0; i < 3; i++) {
            this.pair("arm", LEAF, STILL, -2.2F, -1.6F + 0.8F * i, -1.6F + 1.6F * i, 16 - 16 * i, 0, -44 - 18 * i, 3, 6 - 0.6F * i, 0.7F, 0.1F, 0.1F, 0);
        }
        this.at(FARMING, 2); // a wreath
        for (int i = 0; i < 12; i++) {
            float angle = Mth.TWO_PI * i / 12;
            this.one("head", i % 3 == 0 ? LIGHT : LEAF, STILL, 4.9F * Mth.sin(angle), -6.6F, 4.9F * Mth.cos(angle), 0, i * 30 + 90, i % 2 == 0 ? 38 : 62, 0.6F, 4, 2, 0.1F, 0.1F, 0);
        }
        this.at(FARMING, 3); // a scythe
        this.scythe();
        for (int i = 0; i < 2; i++) {
            this.pair("leg", LEAF, STILL, -1.8F, 10 - 3 * i, 0, 0, 0, -36 - 12 * i, 2.4F, 5, 0.7F, 0.1F, 0.1F, 0);
        }

        this.at(FISHING, 1); // fish of light swim around
        this.fish("body", 3, 10, 12, 0);
        this.at(FISHING, 2); // a hook on the back
        this.one("body", PLATE, STILL, -5, 13, 3.2F, 0, 0, 34, 1.2F, 22, 1.2F, 1, 1, 0);
        this.curve("body", BLADE, STILL, pose(7.4F, -5.2F, 3.2F, 0, 90, 34), 2.6F, 15, 1.4F, 7, 32);
        this.fish("body", 3, 12, 4, 0.5F);
        this.at(FISHING, 3); // circles of water
        this.one("body", RING, STILL, 0, 10, 0, 12, 0, 10, 28, 0.2F, 28, 28, 28, 0);
        this.one("body", RING, STILL, 0, 4, 0, -10, 0, -14, 24, 0.2F, 24, 24, 24, 0);
        this.fish("body", 5, 15, 8, 0.25F);

        this.at(RUNNING, 1); // wings on the heels
        for (int i = 0; i < 3; i++) {
            this.pair("leg", ENERGY, SWAY, -2, 10.6F - 1.4F * i, 1, -72 + 20 * i, 0, -26, 0.5F, 7 - i, 2.6F, 0.1F, 0.6F, 1);
        }
        this.at(RUNNING, 2); // jets on the calves
        this.pair("leg", VENT, STILL, 0, 6, 1.8F, -150, 0, 0, 3.2F, 4, 3, 2.4F, 2.4F, 0);
        this.flames("leg", 0, 9, 3.6F, -140, 0, 2.4F, 10);
        this.pair("leg", PLATE, STILL, 0, 7.6F, -1.8F, 90, 0, 0, 4, 1.2F, 7, 2.5F, 5, 0);
        this.at(RUNNING, 3); // ribbons of light and a helmet that cuts the wind
        for (int i = 0; i < 3; i++) {
            this.pair("body", ENERGY, SWAY, -3 + 0.6F * i, 2.6F + 3.4F * i, 1.8F, -84 - 7 * i, 0, 14 - 8 * i, 2.6F, 22 - 4 * i, 0.4F, 0.4F, 0.2F, 0);
        }
        this.one("head", BLADE, STILL, 0, -7.4F, -3.4F, -52, 0, 0, 1.2F, 11, 4, 0.2F, 0.6F, 2);
        this.pair("head", BLADE, STILL, -4.4F, -5.4F, -2, -72, 0, -10, 0.9F, 11, 2.8F, 0.2F, 0.4F, 0);

        this.at(SWIMMING, 1); // fins
        for (int i = 0; i < 3; i++) {
            this.pair("arm", ENERGY, SWAY, -2.4F, 1.6F + 2.4F * i, 1, -36, 0, -46, 0.5F, 10 - 1.6F * i, 3.8F, 0.1F, 0.4F, 2);
        }
        this.at(SWIMMING, 2);
        this.pair("leg", PLATE, STILL, 0, 10.6F, -1, 90, 0, 0, 4.6F, 2, 2.4F, 5, 1.4F, 0);
        this.pair("leg", ENERGY, SWAY, 0, 11, -2.6F, 98, 0, -8, 5, 8, 0.6F, 9, 0.2F, 0);
        this.at(SWIMMING, 3);
        for (int i = 0; i < 4; i++) {
            this.one("body", ENERGY, SWAY, 0, 1.4F + 2.6F * i, 1.8F, -30 - 14 * i, 0, 0, 0.6F, 15 - 3 * i, 5, 0.1F, 0.8F, 4);
        }
        this.pair("leg", ENERGY, SWAY, -1.6F, 6, 1.4F, -64, 0, -38, 0.5F, 9, 4, 0.1F, 0.4F, 2);
        this.pair("head", ENERGY, SWAY, -4, -4.6F, 0.6F, -44, 0, -44, 0.5F, 7, 4, 0.1F, 0.4F, 2);

        this.at(ACROBATICS, 1); // rings under the feet
        for (int i = 0; i < 3; i++) {
            this.one("body", RING, RIPPLE, 0, 23, 0, 0, 0, 0, 24, 0.2F, 24, 24, 24, 0);
        }
        this.at(ACROBATICS, 2); // springs
        this.bent("leg", BLADE, STILL, 0, 9.4F, 1.8F, -78, 0, 0, 1.6F, 12, 3.2F, 3, 17);
        this.pair("leg", PLATE, STILL, 0, 6.2F, 1.8F, -84, 0, 0, 3.8F, 1.7F, 7, 2, 4.2F, 0);
        this.at(ACROBATICS, 3); // small wings
        for (int i = 0; i < 5; i++) {
            this.pair("body", ENERGY, SWAY, -1.6F - 0.8F * i, 2.4F + 0.4F * i, 2.2F + 0.2F * i, -24, 0, -34 - 21 * i, 3.4F, 17 - 1.6F * i, 0.4F, 0.6F, 0.2F, 0);
            this.pair("body", BLADE, SWAY, -1.6F - 0.8F * i, 2.4F + 0.4F * i, 2.1F + 0.2F * i, -24, 0, -34 - 21 * i, 1.4F, 10 - i, 0.7F, 0.2F, 0.2F, 0);
        }

        this.at(STEALTH, 1); // a scarf
        this.one("body", ENERGY, STILL, 0, 1, 0, 0, 0, 0, 9.4F, 2.4F, 6, 8.4F, 5.4F, 0);
        this.scarf(-2, -12);
        this.at(STEALTH, 2); // a hood with narrow eyes
        this.one("head", ENERGY, STILL, 0, 0.4F, 0.6F, 0, 0, 0, 9.8F, 9, 9.6F, 7, 7, 1);
        this.pair("head", LIGHT, STILL, -1, -4, -4.5F, 0, 0, -76, 1, 2.8F, 0.5F, 0.2F, 0.3F, 0);
        this.scarf(2, 12);
        this.at(STEALTH, 3); // a cloak, and daggers at the hips
        for (int i = -2; i <= 2; i++) {
            this.one("body", ENERGY, SWAY, 1.9F * i, 0.6F, 2.4F, -168 + 4 * Math.abs(i), 0, -5 * i, 3, 21 - 1.5F * Math.abs(i), 0.4F, 4, 0.2F, 0);
        }
        this.pair("leg", BLADE, STILL, -2.6F, 0, 0, 168, 90, 0, 2, 9, 0.8F, 0.2F, 0.2F, 0);

        this.at(BUILDING, 1); // blocks of light
        this.blocks(3, 10, 13, 3, 0);
        this.at(BUILDING, 2);
        this.pair("body", PLATE, STILL, -3.6F, 11, 0, 0, 0, -90, 2.6F, 1.6F, 5, 2, 4, 0);
        this.one("body", CORE, STILL, 0, 11, -1.8F, 90, 45, 0, 2.6F, 1, 2.6F, 1.8F, 1.8F, 0);
        this.blocks(5, 13, 5, 3.6F, 0.5F);
        this.at(BUILDING, 3);
        this.blocks(8, 16, -4, 4.4F, 0.25F);
    }

    // ---------------------------------------------------------------- what the things in the hand turn into

    /** Held at zero, with the tip at -y and the edge at +x. */
    static Relic.Model relic(Skill skill, Relic.Shape shape, boolean glow) {
        Arsenal arsenal = new Arsenal(new Flow(), glow);
        Map<String, ModelPart> parts = new HashMap<>();
        arsenal.bones.put("item", parts);
        arsenal.flow.lit = true;
        arsenal.at(skill, 3);
        arsenal.build(shape);
        return new Relic.Model(new ModelPart(List.of(), parts), arsenal.pieces, arsenal.flow);
    }

    private void build(Relic.Shape shape) {
        switch (shape) {
            case SWORD -> { // one of the phantom blades, and two small ones that fly along
                this.haft(3, -2.4F, 1.3F);
                this.one("item", CORE, STILL, 0, -1.6F, 0, 0, 45, 0, 2, 1.8F, 2, 1.4F, 1.4F, 0);
                this.sides(PLATE, STILL, 0.4F, -2, 58, 2.2F, 5.6F, 1.4F, 0.4F, 0.5F);
                this.one("item", BLADE, STILL, 0, -3, 0, 0, 0, 0, 2.8F, 13, 0.9F, 2.2F, 0.6F, 0);
                this.one("item", BLADE, STILL, 0, -16, 0, 0, 0, 0, 2.2F, 4.4F, 0.6F, 0.1F, 0.1F, 0);
                this.one("item", ENERGY, STILL, 0, -3, 0, 0, 0, 0, 4.2F, 18.6F, 0.3F, 0.4F, 0.1F, 0);
                this.sides(BLADE, HOVER, 3.2F, -6, 5, 1.1F, 7, 0.5F, 0.1F, 0.1F);
            }
            case GREATAXE -> {
                this.haft(4, -17, 1.4F);
                this.sides(BLADE, STILL, 0.5F, -13, 90, 3.4F, 6, 1.4F, 11, 0.3F);
                this.sides(ENERGY, STILL, 0.5F, -13, 90, 5, 7, 0.3F, 13, 0.1F);
                this.one("item", CORE, STILL, 0, -11.4F, 0, 0, 0, 0, 2.8F, 3.2F, 2.4F, 2.4F, 2.2F, 0);
                this.one("item", LIGHT, STILL, 0, -17, 0, 0, 0, 0, 1.4F, 4.5F, 1.4F, 0.1F, 0.1F, 0);
            }
            case SAW -> {
                this.haft(4, -11, 1.5F);
                this.one("item", PLATE, STILL, 0, -8, 0, 0, 0, 0, 2.4F, 5, 3.4F, 4.4F, 3, 0);
                this.saw("item", pose(0.6F, -14.4F, 0, 90, 0, 0), 5.6F, 10);
                this.spinner("item", pose(0.6F, -14.4F, 0, 90, 0, 0), List.of(part(PartPose.ZERO, this.shard(BLADE, 0, 7.6F, 0.6F, 7.6F, 7.6F, 7.6F, 0)), part(pose(0, 0, 0, 0, 45, 0), this.shard(BLADE, 0, 7.6F, 0.5F, 7.6F, 7.6F, 7.6F, 0))));
            }
            case HAMMER -> {
                this.haft(4, -11, 1.5F);
                this.one("item", PLATE, STILL, 0, -10.6F, 0, 0, 0, 0, 5, 5.6F, 5, 5, 5, 0);
                this.sides(PLATE, STILL, 2.4F, -13.4F, 90, 4.6F, 2.6F, 4.6F, 6.2F, 6.2F);
                this.sides(ENERGY, STILL, 3, -13.4F, 90, 6, 3.4F, 6, 8, 8);
                for (int side = -1; side <= 1; side += 2) {
                    this.one("item", CORE, STILL, 0, -13.4F, 2.4F * side, 90 * side, 0, 0, 3, 0.8F, 3, 2.4F, 2.4F, 0);
                }
                this.one("item", BLADE, STILL, 0, -16.2F, 0, 0, 0, 0, 2.4F, 4.4F, 2.4F, 0.1F, 0.1F, 0);
            }
            case SPEAR -> {
                this.haft(15, -16, 1);
                this.one("item", BLADE, STILL, 0, 15, 0, 180, 0, 0, 1.4F, 3.6F, 1.4F, 0.1F, 0.1F, 0);
                this.one("item", CORE, STILL, 0, -15, 0, 0, 45, 0, 1.8F, 1.8F, 1.8F, 1.4F, 1.4F, 0);
                this.one("item", BLADE, STILL, 0, -16.4F, 0, 0, 0, 0, 3.2F, 9, 0.9F, 0.1F, 0.1F, 0);
                this.sides(BLADE, STILL, 0.5F, -15.6F, 36, 1.6F, 6, 0.8F, 0.1F, 0.1F);
                this.one("item", ENERGY, STILL, 0, -15.4F, 0, 0, 0, 0, 5.6F, 13, 0.3F, 0.1F, 0.1F, 0);
            }
            case TRIDENT -> {
                this.haft(26, 1.4F, 1.1F);
                this.one("item", BLADE, STILL, 0, 26, 0, 180, 0, 0, 1.4F, 3, 1.4F, 0.1F, 0.1F, 0);
                this.one("item", CORE, STILL, 0, 3, 0, 0, 45, 0, 2, 2, 2, 1.6F, 1.6F, 0);
                this.sides(PLATE, STILL, 0.2F, 2, 70, 1.6F, 3.8F, 1.4F, 1.3F, 1.1F);
                this.sides(BLADE, STILL, 3.6F, 1.4F, 4, 1.5F, 7.5F, 0.9F, 0.1F, 0.1F);
                this.one("item", BLADE, STILL, 0, 1.6F, 0, 0, 0, 0, 1.9F, 10.5F, 1, 0.1F, 0.1F, 0);
                this.one("item", ENERGY, STILL, 0, 2.6F, 0, 0, 0, 0, 4, 13, 0.3F, 9, 0.1F, 0);
            }
            case BOW -> {
                this.haft(2.6F, -2.6F, 1.7F);
                this.curve("item", BLADE, STILL, pose(0.8F, -1, 0, -10, 90, 0), 1.2F, 13, 2.8F, 5, 17);
                this.curve("item", BLADE, STILL, pose(0.8F, 1, 0, 10, 90, 180), 1.2F, 13, 2.8F, 5, -17);
                this.curve("item", ENERGY, STILL, pose(1.6F, -1.6F, 0, -34, 90, 0), 0.3F, 9, 3.4F, 4, 12);
                this.curve("item", ENERGY, STILL, pose(1.6F, 1.6F, 0, 34, 90, 180), 0.3F, 9, 3.4F, 4, -12);
                this.string(-4, 11.9F);
                this.arrow(15, 0);
            }
            case CROSSBOW -> {
                this.one("item", PLATE, STILL, -9.5F, 0, 0, 0, 0, 90, 2.6F, 6, 3.4F, 2, 2.4F, 0);
                this.one("item", PLATE, STILL, -3.6F, 0, -0.3F, 0, 0, 90, 2.2F, 9.6F, 2, 2.6F, 1.8F, 0);
                this.one("item", CORE, STILL, 5.4F, 0, -0.2F, 0, 0, 90, 3.2F, 1.8F, 2.6F, 2, 2, 0);
                this.curve("item", BLADE, STILL, pose(5.4F, -0.8F, 0, 0, 90, 0), 1.2F, 10.4F, 2.8F, 4, 19);
                this.curve("item", BLADE, STILL, pose(5.4F, 0.8F, 0, 0, 90, 180), 1.2F, 10.4F, 2.8F, 4, -19);
                this.curve("item", ENERGY, STILL, pose(6.4F, -1, 0, -30, 90, 0), 0.3F, 7, 3, 3, 14);
                this.curve("item", ENERGY, STILL, pose(6.4F, 1, 0, 30, 90, 180), 0.3F, 7, 3, 3, -14);
                this.one("item", RING, STILL, 1, 0, 3.2F, 0, 0, 90, 3.4F, 0.2F, 3.4F, 3.4F, 3.4F, 0);
                this.string(0.9F, 9.3F);
                this.arrow(12, 2.1F); // on top of the stock
            }
            case SHIELD -> { // tall, and behind it a taller one of light
                this.one("item", PLATE, STILL, 0, 3, 1.6F, 0, 0, 0, 1.6F, 6, 1.4F, 1.6F, 1.4F, 0);
                this.kite("item", PLATE, STILL, 0, -2, -1.6F, 0, 0, 0, 13, 9, 14);
                this.kite("item", PLATE, STILL, 0, -2, -2.3F, 0, 0, 0, 8, 6, 9.6F);
                this.kite("item", CORE, STILL, 0, -2, -2.9F, 0, 0, 0, 3.4F, 3, 4);
                this.sides(BLADE, STILL, 4.6F, 0, 26, 2.2F, 12, 0.9F, 0.1F, 0.1F);
                this.kite("item", ENERGY, HOVER, 0, -2, -0.6F, 0, 0, 0, 16, 10.5F, 16.5F);
            }
            case PICKAXE -> { // of the crystals that it breaks
                this.haft(4, -13, 1.4F);
                this.one("item", CORE, STILL, 0, -12.4F, 0, 0, 0, 0, 3.2F, 3.2F, 2.8F, 2.6F, 2.4F, 0);
                this.curve("item", CRYSTAL, STILL, pose(1, -14, 0, 14, 90, 90), 2, 11, 3.4F, 4, -13);
                this.curve("item", CRYSTAL, STILL, pose(-1, -14, 0, -14, 90, -90), 2, 11, 3.4F, 4, 13);
                this.one("item", CRYSTAL, STILL, 0, -15.4F, 0, 0, 45, 0, 2, 5.4F, 2, 0.1F, 0.1F, 0);
                this.sides(CRYSTAL, STILL, 0.6F, -15, 34, 1.5F, 4, 1.5F, 0.1F, 0.1F);
            }
            case SHOVEL -> { // the bucket of a digger
                this.haft(4, -10, 1.4F);
                this.one("item", VENT, STILL, 0, -8.4F, 0, 0, 0, 0, 2.2F, 2.4F, 2.2F, 3.4F, 2.6F, 0);
                this.one("item", PLATE, STILL, 0, -10.6F, 0, 0, 0, 0, 4, 4.6F, 2, 7, 1.4F, 0);
                for (int i = -1; i <= 1; i++) {
                    this.one("item", BLADE, STILL, 2.4F * i, -15, 0, 0, 0, 4 * i, 2, 5.6F - Math.abs(i), 1, 0.3F, 0.2F, 0);
                }
                this.one("item", ENERGY, STILL, 0, -13, 0, 0, 0, 0, 7.4F, 8, 0.3F, 4, 0.1F, 0);
            }
            case SCYTHE -> {
                this.haft(5, -16, 1.2F);
                this.one("item", CORE, STILL, 0, -15, 0, 0, 0, 0, 2.2F, 2.4F, 2, 1.8F, 1.6F, 0);
                this.curve("item", BLADE, STILL, pose(0, -16, 0, 18, 90, 90), 0.8F, 16, 4, 6, -16);
                this.curve("item", ENERGY, STILL, pose(0, -16.6F, 0, 24, 90, 90), 0.3F, 18, 5.4F, 6, -16);
                for (int i = 0; i < 3; i++) {
                    this.one("item", LEAF, STILL, -0.4F, -14.6F + 1.4F * i, 0, 0, 90 * i, -50 - 14 * i, 2.8F, 5.4F - 0.8F * i, 0.6F, 0.1F, 0.1F, 0);
                }
            }
            case ROD -> { // with a hook, and fish of light around it
                this.haft(4, -8, 1.4F);
                this.one("item", PLATE, STILL, 0, -8, 0, 0, 0, 0, 1, 8.4F, 1, 0.5F, 0.5F, 0);
                this.one("item", CORE, STILL, -0.6F, -1.4F, 0, 0, 0, -90, 2.4F, 2.2F, 2.4F, 2, 2, 0);
                this.one("item", RING, STILL, -2.9F, -1.4F, 0, 0, 0, -90, 4, 0.2F, 4, 4, 4, 0);
                this.curve("item", BLADE, STILL, pose(0, -10, 0, -14, 90, -90), 0.8F, 9, 1.8F, 6, 30);
                this.fish("item", 2, 4.6F, -9, 0);
            }
        }
    }

    private void haft(float from, float to, float w) {
        this.one("item", PLATE, STILL, 0, from, 0, 0, 0, 0, w, from - to, w, w * 0.9F, w * 0.9F, 0);
        this.one("item", LIGHT, STILL, 0, from + 0.8F, 0, 0, 0, 0, w * 1.3F, 1.2F, w * 1.3F, w * 1.3F, w * 1.3F, 0);
    }

    /** One to each side. */
    private void sides(Panel panel, Motion motion, float x, float y, float zRot, float w, float h, float d, float topW, float topD) {
        this.one("item", panel, motion, x, y, 0, 0, 0, zRot, w, h, d, topW, topD, 0);
        this.one("item", panel, motion, -x, y, 0, 0, 0, -zRot, w, h, d, topW, topD, 0);
    }

    /** Between the ends of the limbs. {@link Relic} makes both halves as long as they have to be. */
    private void string(float x, float y) {
        this.one("item", LIGHT, STRING, x, -y, 0, 0, 0, 0, 0.3F, 1, 0.3F, 0.3F, 0.3F, 0);
        this.one("item", LIGHT, STRING, x, y, 0, 0, 0, 0, 0.3F, 1, 0.3F, 0.3F, 0.3F, 0);
    }

    private void arrow(float h, float z) {
        this.one("item", LIGHT, ARROW, 0, 0, z, 0, 0, 90, 0.5F, h, 0.5F, 0.5F, 0.5F, 0);
        this.one("item", BLADE, ARROW, h, 0, z, 0, 0, 90, 1.6F, 2.6F, 0.6F, 0.1F, 0.1F, 0);
        this.one("item", ENERGY, ARROW, 0, 0, z, 0, 0, 90, 2.6F, 4, 0.3F, 0.6F, 0.1F, 0);
        this.one("item", ENERGY, ARROW, 0, 0, z, 0, 90, 90, 2.6F, 4, 0.3F, 0.6F, 0.1F, 0);
    }

    private void at(Skill skill, int rank) {
        this.skill = skill;
        this.rank = rank;
    }

    // ---------------------------------------------------------------- the special ones

    /** One on each side, pointing away from the middle of the back. */
    private void swords(float angle, float radius) {
        for (int side = -1; side <= 1; side += 2) {
            float x = side * radius * Mth.sin(angle * Mth.DEG_TO_RAD);
            float y = 5 - radius * Mth.cos(angle * Mth.DEG_TO_RAD);
            this.add("body", HOVER, pose(x, y, 6.4F, 0, 0, side * angle), this.shard(BLADE, 0, 2, 13, 0.8F, 1.6F, 0.3F, 0), this.shard(PLATE, 0, 5.6F, 1, 1.4F, 4, 0.8F, 0), this.shard(PLATE, 0, 0.9F, -3.6F, 0.9F, 0.7F, 0.7F, 0),
                    this.shard(ENERGY, 0, 3.6F, 15, 0.3F, 0.1F, 0.1F, 0));
        }
    }

    private void fist(String arm, int side) {
        List<ModelPart> parts = new ArrayList<>();
        parts.add(part(PartPose.ZERO, this.shard(PLATE, 0, 7, 5, 7.4F, 7, 7.4F, 0), this.shard(ENERGY, 0, 8, 9, 8.6F, 8, 8.6F, 0)));
        for (int i = 0; i < 4; i++) {
            parts.add(part(pose(0, -5.2F, -2.7F + 1.8F * i, 0, 0, 0), this.shard(CORE, 5, 5.6F, 2.6F, 1.6F, 4.8F, 1.3F, 0)));
        }
        parts.add(part(pose(-side * 3.6F, -1.4F, -2, 0, 0, 0), this.shard(PLATE, 2, 1.8F, 4.4F, 2.2F, 1.5F, 1.8F, 0)));
        this.group(arm, HOVER, pose(side, 8.6F, 0, 180, 0, 0), parts.toArray(ModelPart[]::new));
    }

    private void axe(float angle) {
        float side = Math.signum(angle);
        this.group("body", STILL, pose(-side * 8, 15, 3.6F + 0.4F * side, 0, 0, angle), part(PartPose.ZERO, this.shard(PLATE, 0, 1.3F, 26, 1.3F, 1.3F, 1.3F, 0), this.shard(CORE, 0, 2, -2, 2, 1, 1, 0)),
                part(pose(-0.4F, -21, 0, 0, 0, -90), this.shard(BLADE, 0, 3, 6, 1.4F, 11, 0.3F, 0)), part(pose(0.4F, -21, 0, 0, 0, 90), this.shard(BLADE, 0, 3, 6, 1.4F, 11, 0.3F, 0)),
                part(pose(0, -26, 0, 0, 0, 0), this.shard(LIGHT, 0, 1.2F, 4, 1.2F, 0.1F, 0.1F, 0)));
    }

    private void spear(String bone, Motion motion, PartPose pose) {
        this.group(bone, motion, pose, part(PartPose.ZERO, this.shard(PLATE, 0, 0.9F, 20, 0.9F, 0.8F, 0.8F, 0)), part(pose(0, -20, 0, 0, 0, 0), this.shard(BLADE, 0, 2.6F, 7, 0.9F, 0.1F, 0.1F, 0), this.shard(BLADE, 0, 2.6F, -2, 0.9F, 0.4F, 0.4F, 0)),
                part(pose(0, -19, 0, 0, 0, 0), this.shard(ENERGY, 0, 4.4F, 10, 0.3F, 0.1F, 0.1F, 0)));
    }

    private void drill(String bone, PartPose pose) {
        List<ModelPart> rings = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            float w = 5 - i;
            rings.add(part(pose(0, -1.8F * i, 0, 0, 36 * i, 0), this.shard(i % 2 == 0 ? BLADE : LIGHT, 2 * i, w, 1.9F, w, w - (i == 4 ? 0.9F : 1.4F), w - (i == 4 ? 0.9F : 1.4F), 0)));
        }
        this.spinner(bone, pose, rings);
    }

    private void saw(String bone, PartPose pose, float radius, int teeth) {
        List<ModelPart> parts = new ArrayList<>();
        parts.add(part(PartPose.ZERO, this.shard(RING, 0, radius * 1.9F, 0.4F, radius * 1.9F, radius * 1.9F, radius * 1.9F, 0), this.shard(CORE, 0, radius * 0.6F, 0.9F, radius * 0.6F, radius * 0.4F, radius * 0.4F, 0)));
        for (int i = 0; i < teeth; i++) {
            float angle = Mth.TWO_PI * i / teeth;
            ModelPart turned = new ModelPart(List.of(), Map.of("tooth", part(pose(0, -0.2F, radius * 0.72F, -90, 0, 24), this.shard(BLADE, 0, radius * 0.5F, radius * 0.42F, 0.5F, 0.1F, 0.2F, 0))));
            turned.setInitialPose(PartPose.rotation(0, angle, 0));
            turned.resetPose();
            parts.add(turned);
        }
        this.spinner(bone, pose, parts);
    }

    /** Turns around its own axis. */
    private void spinner(String bone, PartPose pose, List<ModelPart> parts) {
        ModelPart turning = bundle(List.of(), parts);
        this.add(bone, SPIN, pose, List.of(bundle(List.of(), List.of(turning)), turning));
    }

    private void digger(String bone, int side) {
        LinkedList<ModelPart> chain = new LinkedList<>();
        ModelPart bucket = bundle(List.of(this.shard(PLATE, 24, 6, 3, 3.4F, 7, 4, 0)), List.of(part(pose(-2.2F, -2.6F, 0, 14, 0, 0), this.shard(BLADE, 27, 1.8F, 4.6F, 1, 0.3F, 0.2F, 0)),
                part(pose(0, -2.6F, 0, 14, 0, 0), this.shard(BLADE, 27, 1.8F, 5, 1, 0.3F, 0.2F, 0)), part(pose(2.2F, -2.6F, 0, 14, 0, 0), this.shard(BLADE, 27, 1.8F, 4.6F, 1, 0.3F, 0.2F, 0))));
        chain.add(bucket);
        for (int i = 2; i >= 0; i--) {
            hang(chain, pose(0, -7.4F, 0, i == 2 ? 40 : i == 1 ? 74 : 52, 0, 0), this.shard(i == 1 ? VENT : PLATE, 8 * i, 2.6F - 0.3F * i, 7.6F, 2.8F - 0.3F * i, 2.2F - 0.3F * i, 2.2F - 0.3F * i, 0));
        }
        this.add(bone, SWAY, pose(side * 2.6F, 5, 2, -34, side * -14, side * 24), chain);
    }

    private void scythe() {
        LinkedList<ModelPart> chain = new LinkedList<>();
        int links = 6;
        for (int i = links - 1; i >= 0; i--) {
            float from = 1 - i / (links + 1F);
            float to = i == links - 1 ? 0.05F : 1 - (i + 1) / (links + 1F);
            hang(chain, pose(0, -3.2F, 0, 0, 0, 15), this.shard(BLADE, 20 + 3 * i, 3.8F * from, 3.3F, 0.9F, 3.8F * to, 0.5F, 0));
        }
        ModelPart blade = chain.getFirst();
        blade.setInitialPose(pose(0, -25, 0, 0, 0, 62));
        blade.resetPose();
        this.add("body", STILL, pose(8, 17, 3.6F, 0, 0, -34), List.of(bundle(List.of(this.shard(PLATE, 0, 1.2F, 27, 1.2F, 1.1F, 1.1F, 0), this.shard(CORE, 0, 1.8F, -1.6F, 1.8F, 1, 1, 0)), List.of(blade))));
    }

    private void scarf(float x, float zRot) {
        LinkedList<ModelPart> chain = new LinkedList<>();
        for (int i = 5; i >= 0; i--) {
            hang(chain, pose(0, -4, 0, i == 0 ? 0 : -7, 0, 0), this.shard(ENERGY, 4 * i, 3 - 0.2F * i, 4.1F, 0.5F, 2.8F - 0.2F * i, 0.5F, 0));
        }
        this.add("body", SWAY, pose(x, 0.4F, 2.6F, -104, 0, zRot), chain);
    }

    private void fish(String bone, int count, float radius, float y, float shift) {
        for (int i = 0; i < count; i++) {
            // they look along the circle
            this.group(bone, ORBIT, pose(radius, y + 2 * (i % 2), (i + shift) / count, 0, 0, this.rank == 2 ? 90 : -90), part(PartPose.ZERO, this.shard(ENERGY, 0, 3, 3.4F, 1.2F, 0.3F, 0.3F, 0), this.shard(LIGHT, 0, 3, -4, 1.2F, 0.4F, 0.3F, 0)),
                    part(pose(0, 3.4F, 0, 180, 0, 0), this.shard(ENERGY, 0, 0.4F, 2.6F, 0.4F, 3.4F, 0.2F, 0)));
        }
    }

    private void blocks(int count, float radius, float y, float size, float shift) {
        for (int i = 0; i < count; i++) {
            this.add("body", ORBIT, pose(radius, y + size / 2, (i + shift) / count, 0, 0, 0), this.shard(i % 2 == 0 ? CORE : PLATE, 0, size, size, size, size, size, 0), this.shard(ENERGY, 0, size + 0.8F, size + 0.4F, size + 0.8F, size + 0.8F, size + 0.8F, 0));
        }
    }

    // ---------------------------------------------------------------- what they are made of

    private void one(String bone, Panel panel, Motion motion, float x, float y, float z, float xRot, float yRot, float zRot, float w, float h, float d, float topW, float topD, float lean) {
        this.add(bone, motion, pose(x, y, z, xRot, yRot, zRot), this.shard(panel, 0, w, h, d, topW, topD, lean));
    }

    /** On the right side of the body, and mirrored on the left one. */
    private void pair(String limb, Panel panel, Motion motion, float x, float y, float z, float xRot, float yRot, float zRot, float w, float h, float d, float topW, float topD, float lean) {
        this.one(right(limb), panel, motion, x, y, z, xRot, yRot, zRot, w, h, d, topW, topD, lean);
        this.one(left(limb), panel, motion, -x, y, z, xRot, -yRot, -zRot, w, h, d, topW, topD, lean);
    }

    /** A pair of curved blades of several links that end in a point. */
    private void bent(String limb, Panel panel, Motion motion, float x, float y, float z, float xRot, float yRot, float zRot, float w, float h, float d, int links, float bend) {
        this.curve(right(limb), panel, motion, pose(x, y, z, xRot, yRot, zRot), w, h, d, links, bend);
        this.curve(left(limb), panel, motion, pose(-x, y, z, xRot, -yRot, -zRot), w, h, d, links, bend);
    }

    private void curve(String bone, Panel panel, Motion motion, PartPose pose, float w, float h, float d, int links, float bend) {
        LinkedList<ModelPart> chain = new LinkedList<>();
        for (int i = links - 1; i >= 0; i--) {
            float from = 1 - i / (float) links;
            float to = Math.max(0.08F, 1 - (i + 1F) / links);
            hang(chain, pose(0, -h / links, 0, bend, 0, 0), this.shard(panel, h * i / links, w * from, h / links + 0.05F, d * from, w * to, d * to, 0));
        }
        this.add(bone, motion, pose, chain);
    }

    /** With a hot middle. */
    private void flames(String limb, float x, float y, float z, float xRot, float zRot, float w, float h) {
        for (int side = 1; side >= -1; side -= 2) {
            this.add(side == 1 ? right(limb) : left(limb), FLICKER, pose(side * x, y, z, xRot, 0, side * zRot), this.shard(ENERGY, 0, w, h, w, 0.1F, 0.1F, 0), this.shard(LIGHT, 0, w * 0.5F, h * 0.55F, w * 0.5F, 0.1F, 0.1F, 0));
        }
    }

    /** Pointed at both ends. */
    private void kite(String bone, Panel panel, Motion motion, float x, float y, float z, float xRot, float yRot, float zRot, float w, float up, float down) {
        this.add(bone, motion, pose(x, y, z, xRot, yRot, zRot), this.shard(panel, 0, w, up, 0.8F, 0.1F, 0.1F, 0), this.shard(panel, 0, w, -down, 0.8F, 0.1F, 0.1F, 0));
    }

    private void group(String bone, Motion motion, PartPose pose, ModelPart... parts) {
        this.add(bone, motion, pose, List.of(bundle(List.of(), List.of(parts))));
    }

    private void add(String bone, Motion motion, PartPose pose, Shard... shards) {
        this.add(bone, motion, pose, List.of(new ModelPart(List.of(shards), Map.of())));
    }

    private void add(String bone, Motion motion, PartPose pose, List<ModelPart> links) {
        links.getFirst().setInitialPose(pose);
        links.getFirst().resetPose();
        this.bones.get(bone).put("piece" + this.pieces.size(), links.getFirst());
        Vector3f away = new Vector3f(0, -1, 0).rotate(new Quaternionf().rotationZYX(pose.zRot(), pose.yRot(), pose.xRot()));
        this.pieces.add(new Piece(this.skill, this.rank, motion, away, this.pieces.size() * 2.4F, links));
    }

    private Shard shard(Panel panel, float from, float w, float h, float d, float topW, float topD, float lean) {
        return new Shard(panel, this.flow, this.glow, this.skill.color, from, w, h, d, topW, topD, lean);
    }

    /** Puts a link in front of the others, which then hang on it in the given pose. */
    private static void hang(LinkedList<ModelPart> chain, PartPose rest, Shard... shards) {
        if (!chain.isEmpty()) {
            chain.getFirst().setInitialPose(rest);
            chain.getFirst().resetPose();
        }
        chain.addFirst(new ModelPart(List.of(shards), chain.isEmpty() ? Map.of() : Map.of("next", chain.getFirst())));
    }

    private static ModelPart part(PartPose pose, Shard... shards) {
        ModelPart part = new ModelPart(List.of(shards), Map.of());
        part.setInitialPose(pose);
        part.resetPose();
        return part;
    }

    private static ModelPart bundle(List<ModelPart.Cube> cubes, List<ModelPart> parts) {
        Map<String, ModelPart> children = new HashMap<>();
        parts.forEach(part -> children.put("part" + children.size(), part));
        return new ModelPart(cubes, children);
    }

    private static PartPose pose(float x, float y, float z, float xRot, float yRot, float zRot) {
        return PartPose.offsetAndRotation(x, y, z, xRot * Mth.DEG_TO_RAD, yRot * Mth.DEG_TO_RAD, zRot * Mth.DEG_TO_RAD);
    }

    private static String right(String limb) {
        return limb.equals("head") || limb.equals("body") ? limb : "right_" + limb;
    }

    private static String left(String limb) {
        return limb.equals("head") || limb.equals("body") ? limb : "left_" + limb;
    }
}
