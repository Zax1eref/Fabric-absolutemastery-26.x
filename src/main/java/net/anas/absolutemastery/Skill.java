package net.anas.absolutemastery;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;

/** What can be practised. The names are written into saves. */
public enum Skill implements StringRepresentable {
    UNARMED("Unarmed", 0xFFC23C, "+{9} damage, {50}% faster hits, more knockback",
            "Shockwave: every few hits a wave throws back all enemies around", ItemStack::isEmpty,
            new Bonus(Attributes.ATTACK_DAMAGE, ADD_VALUE, 9), new Bonus(Attributes.ATTACK_SPEED, ADD_MULTIPLIED_BASE, 0.5), new Bonus(Attributes.ATTACK_KNOCKBACK, ADD_VALUE, 1)),
    BLADES("Blades", 0x4FA8FF, "{60}% more damage, {40}% faster hits with swords",
            "Phantom blades: every few hits blades of light strike up to 5 enemies", item -> item.is(ItemTags.SWORDS),
            new Bonus(Attributes.ATTACK_DAMAGE, ADD_MULTIPLIED_BASE, 0.6), new Bonus(Attributes.ATTACK_SPEED, ADD_MULTIPLIED_BASE, 0.4), new Bonus(Attributes.SWEEPING_DAMAGE_RATIO, ADD_VALUE, 0.75)),
    HEAVY("Heavy weapons", 0xFF3B30, "{60}% more damage, {40}% faster hits with axes and maces",
            "Sunder: every few hits the blow goes through armor and stuns", item -> item.is(ItemTags.AXES) || item.is(Items.MACE),
            new Bonus(Attributes.ATTACK_DAMAGE, ADD_MULTIPLIED_BASE, 0.6), new Bonus(Attributes.ATTACK_SPEED, ADD_MULTIPLIED_BASE, 0.4)),
    POLEARMS("Polearms", 0x1FE0C4, "{60}% more damage, {1.5} blocks more reach with spears and tridents",
            "Impale: every few hits everything in a line behind the enemy is hit too", item -> item.is(ItemTags.SPEARS) || item.is(Items.TRIDENT),
            new Bonus(Attributes.ATTACK_DAMAGE, ADD_MULTIPLIED_BASE, 0.6), new Bonus(Attributes.ENTITY_INTERACTION_RANGE, ADD_VALUE, 1.5)),
    ARCHERY("Archery", 0x7CFF4F, "{100}% more damage with everything you shoot", "Ricochet: every arrow goes on to up to 4 more enemies",
            item -> item.getItem() instanceof ProjectileWeaponItem, player -> false),
    BLOCKING("Blocking", 0xF4F8FF, "{100}% less knockback behind a shield", "Riposte: {100}% of the damage you block goes back to the attacker",
            item -> item.is(Items.SHIELD), LivingEntity::isBlocking, new Bonus(Attributes.KNOCKBACK_RESISTANCE, ADD_VALUE, 1)),
    MINING("Mining", 0x4FE9FF, "{150}% faster with a pickaxe, {50}% chance of twice the ore", "Vein breaker: up to {25} connected ores break at once. Sneak to break only one.",
            item -> item.is(ItemTags.PICKAXES), new Bonus(Attributes.BLOCK_BREAK_SPEED, ADD_MULTIPLIED_BASE, 1.5)),
    WOODCUTTING("Woodcutting", 0xFF8B2B, "{150}% faster with an axe", "Timber: up to {100} logs of a tree fall at once. Sneak to cut only one.",
            item -> item.is(ItemTags.AXES), new Bonus(Attributes.BLOCK_BREAK_SPEED, ADD_MULTIPLIED_BASE, 1.5)),
    DIGGING("Digging", 0xE0A866, "{150}% faster with a shovel", "Earth mover: up to {8} more blocks around break at once. Sneak to dig only one.",
            item -> item.is(ItemTags.SHOVELS), new Bonus(Attributes.BLOCK_BREAK_SPEED, ADD_MULTIPLIED_BASE, 1.5)),
    FARMING("Farming", 0xC8F03C, "{100}% chance of a double harvest", "Great harvest: ripe crops up to {4} blocks around are cut too, and all of them are planted again",
            item -> item.is(ItemTags.HOES), player -> false),
    FISHING("Fishing", 0x3C7BFF, "Fish bite up to {10} seconds sooner, +{3} luck", "Full net: {100}% chance to catch twice as much",
            item -> item.is(Items.FISHING_ROD), player -> player.getMainHandItem().is(Items.FISHING_ROD) || player.getOffhandItem().is(Items.FISHING_ROD), new Bonus(Attributes.LUCK, ADD_VALUE, 3)),
    RUNNING("Running", 0xFFF23C, "{40}% faster sprint that costs {70}% less food", "Free runner: you sprint up whole blocks without a jump",
            item -> false, LivingEntity::isSprinting, new Bonus(Attributes.MOVEMENT_SPEED, ADD_MULTIPLIED_BASE, 0.4)),
    SWIMMING("Swimming", 0x2BC8FF, "{70}% less drag under water, air lasts {5} times longer, faster mining there", "Current rider: a dolphin's grace whenever you swim",
            item -> false, LivingEntity::isAlive, new Bonus(Attributes.WATER_MOVEMENT_EFFICIENCY, ADD_VALUE, 0.7), new Bonus(Attributes.OXYGEN_BONUS, ADD_VALUE, 5), new Bonus(Attributes.SUBMERGED_MINING_SPEED, ADD_VALUE, 0.8)),
    ACROBATICS("Acrobatics", 0xFF6BD6, "Higher jumps, {7} blocks more without harm, {50}% less damage from falls", "Meteor landing: a deep fall ends in a shockwave",
            item -> false, LivingEntity::isAlive, new Bonus(Attributes.JUMP_STRENGTH, ADD_VALUE, 0.1), new Bonus(Attributes.SAFE_FALL_DISTANCE, ADD_VALUE, 7), new Bonus(Attributes.FALL_DAMAGE_MULTIPLIER, ADD_VALUE, -0.5)),
    STEALTH("Stealth", 0x8A4DFF, "{140}% faster sneaking, mobs notice you from {70}% less far", "Ambush: up to three times the damage to mobs that have not noticed you",
            item -> false, LivingEntity::isAlive, new Bonus(Attributes.SNEAKING_SPEED, ADD_VALUE, 0.42)),
    BUILDING("Building", 0xFF7A66, "{3} blocks more reach with a block in your hand", "Quick hands: you place blocks up to four times as fast",
            item -> item.getItem() instanceof BlockItem, new Bonus(Attributes.BLOCK_INTERACTION_RANGE, ADD_VALUE, 3));

    /** Levels are percents: about a minute of use is enough for all of them. */
    public static final int MAX_LEVEL = 100;
    /** The level that unlocks the technique. */
    public static final int TECHNIQUE = 25;

    public static final Codec<Skill> CODEC = StringRepresentable.fromEnum(Skill::values);
    static final StreamCodec<ByteBuf, Skill> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], Skill::ordinal);
    private static final Pattern NUMBER = Pattern.compile("\\{([0-9.]+)}");

    /** What an attribute gains at the highest level. */
    record Bonus(Holder<Attribute> attribute, Operation operation, double most) {
    }

    private final String id = this.name().toLowerCase(Locale.ROOT);
    public final String label;
    /** Of its light, as RGB. */
    public final int color;
    private final String gain;
    private final String technique;
    /** What its gear grows together with. */
    public final Predicate<ItemStack> tool;
    /** When its bonuses count. */
    final Predicate<Player> active;
    final List<Bonus> bonuses;

    Skill(String label, int color, String gain, String technique, Predicate<ItemStack> tool, Bonus... bonuses) {
        this(label, color, gain, technique, tool, player -> tool.test(player.getMainHandItem()), bonuses);
    }

    Skill(String label, int color, String gain, String technique, Predicate<ItemStack> tool, Predicate<Player> active, Bonus... bonuses) {
        this.label = label;
        this.color = color;
        this.gain = gain;
        this.technique = technique;
        this.tool = tool;
        this.active = active;
        this.bonuses = List.of(bonuses);
    }

    /** From 1 to 3: how much of the gear can be seen. */
    public static int rank(int level) {
        return level >= MAX_LEVEL ? 3 : level >= TECHNIQUE ? 2 : 1;
    }

    public String gain(int level) {
        return at(this.gain, level);
    }

    public String technique(int level) {
        return at(this.technique, Math.max(level, TECHNIQUE));
    }

    /** Numbers in braces are those of the highest level. */
    private static String at(String text, int level) {
        return NUMBER.matcher(text).replaceAll(number -> {
            double value = Double.parseDouble(number.group(1)) * level / MAX_LEVEL;
            return value >= 5 || value == Math.rint(value) ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
        });
    }

    @Override
    public String getSerializedName() {
        return this.id;
    }
}
