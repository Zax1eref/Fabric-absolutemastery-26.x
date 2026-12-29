package net.anas.absolutemastery.client;

import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** All skills at a glance, and the gear that comes with the chosen one. */
final class SkillScreen extends Wheel {
    private static final Skill[] SKILLS = Skill.values();

    SkillScreen(KeyMapping key, LocalPlayer player) {
        super("The Absolute Mastery", "Shown: gear at 100%", key,
                Arrays.stream(SKILLS).max(Comparator.comparing(skill -> AbsoluteMastery.practice(player, skill))).orElseThrow().ordinal());
    }

    @Override
    int size() {
        return SKILLS.length;
    }

    @Override
    Entry entry(int index) {
        Skill skill = SKILLS[index];
        int level = AbsoluteMastery.level(this.minecraft.player, skill);
        boolean mastered = level == Skill.MAX_LEVEL;
        List<Section> sections = new ArrayList<>();
        if (level > 0) {
            sections.add(new Section("Now", skill.gain(level), true));
        }
        if (!mastered) {
            sections.add(new Section("When mastered", skill.gain(Skill.MAX_LEVEL), false));
        }
        String[] technique = skill.technique(level).split(": ", 2);
        boolean known = level >= Skill.TECHNIQUE;
        sections.add(new Section(technique[0] + (known ? "" : " at " + Skill.TECHNIQUE + "%"), Character.toUpperCase(technique[1].charAt(0)) + technique[1].substring(1), known));
        return new Entry(skill.getSerializedName(), skill.label, skill.color, AbsoluteMastery.practice(this.minecraft.player, skill) / Skill.MAX_LEVEL,
                mastered ? "Mastered" : level + "%", sections);
    }

    @Override
    String summary() {
        return Arrays.stream(SKILLS).filter(skill -> AbsoluteMastery.level(this.minecraft.player, skill) == Skill.MAX_LEVEL).count() + " of " + SKILLS.length + " mastered";
    }

    @Override
    void dress(AvatarRenderState state, int chosen, float age) {
        float[] ranks = new float[SKILLS.length];
        ranks[chosen] = Math.min(3, age * 0.12F);
        state.setData(GearModel.RANKS, ranks);
    }
}
