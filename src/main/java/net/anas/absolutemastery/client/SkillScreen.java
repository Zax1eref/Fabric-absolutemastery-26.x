package net.anas.absolutemastery.client;

import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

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
        float[] ranks = new float[SKILLS.length * 2];
        ranks[chosen] = Math.min(3, age * 0.12F);
        ranks[SKILLS.length + chosen] = 1;
        state.setData(GearModel.RANKS, ranks);
        state.setData(Fusion.KEY, this.fusion(chosen, age, ItemStack.EMPTY));
        state.rightHandItemState.setData(Fusion.KEY, this.fusion(chosen, age, state.rightHandItemStack));
        state.leftHandItemState.setData(Fusion.KEY, this.fusion(chosen, age, state.leftHandItemStack));
    }

    /** Of an item, or of what is worn for an empty one. */
    private @Nullable Fusion fusion(int chosen, float age, ItemStack item) {
        Skill skill = SKILLS[chosen];
        float level = Math.min(Skill.MAX_LEVEL, age * 4);
        return !item.isEmpty() && !skill.tool.test(item) ? null : new Fusion(level, skill, Material.of(item), level == Skill.MAX_LEVEL ? Relic.of(skill, this.minecraft.player, item, 0) : null);
    }
}
