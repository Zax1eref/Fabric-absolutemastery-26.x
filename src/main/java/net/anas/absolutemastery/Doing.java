package net.anas.absolutemastery;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static net.anas.absolutemastery.AbsoluteMastery.level;
import static net.anas.absolutemastery.AbsoluteMastery.technique;
import static net.anas.absolutemastery.Skill.*;

/** What a player does right now, what is learned from it and which techniques come out of it. */
public final class Doing {
    /** What one action is worth, in percent of a mastered skill. */
    static final float HIT = 5;
    private static final float SHOT = 8, BLOCK = 8, AMBUSH = 20, STONE = 2, ORE = 8, LOG = 4, EARTH = 2, CROP = 4, SEED = 1, CATCH = 40, PLACED = 2, JUMP = 2;
    /** The same for every meter. */
    private static final float SPRINTED = 0.4F, SWUM = 1, SNEAKED = 1, FALLEN = 2;
    /** Ticks between two looks at what was learned, that the gear stays after the last use, and that a row of hits may pause. */
    private static final int LEARN = 10, SHOWN = 120, PAUSE = 60;

    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    private static final List<Skill> MELEE = List.of(UNARMED, BLADES, HEAVY, POLEARMS);

    private final Map<Skill, Float> learned = new EnumMap<>(Skill.class);
    private final Map<Skill, Integer> lastUse = new EnumMap<>(Skill.class);
    private int hits;
    private int lastHit;
    /** While a technique hits and breaks things, which must not set off the next one. */
    private boolean busy;
    /** Where all items and experience fall while a vein breaks. */
    public static @Nullable BlockPos heap;

    void practise(Skill skill, float amount) {
        this.learned.merge(skill, amount, Float::sum);
    }

    void tick(ServerPlayer player) {
        for (Skill skill : Skill.values()) {
            double part = skill.active.test(player) ? level(player, skill) / (double) MAX_LEVEL : 0;
            for (Bonus bonus : skill.bonuses) {
                modify(player, bonus.attribute(), skill, bonus.operation(), bonus.most() * part);
            }
        }
        modify(player, Attributes.STEP_HEIGHT, RUNNING, AttributeModifier.Operation.ADD_VALUE, player.isSprinting() && technique(player, RUNNING) ? 0.5 : 0);
        if (player.isSwimming() && technique(player, SWIMMING)) {
            player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 10, 0, true, false, false));
        }
        if (player.tickCount % LEARN == 0) {
            this.learn(player);
        }
    }

    private void learn(ServerPlayer player) {
        this.learned.forEach((skill, amount) -> {
            this.lastUse.put(skill, player.tickCount);
            float practice = AbsoluteMastery.practice(player, skill);
            if (amount > 0 && practice < MAX_LEVEL) {
                AbsoluteMastery.setPractice(player, skill, practice + amount);
                if (rank(level(player, skill)) > rank((int) practice)) {
                    rankUp(player, skill);
                }
            }
        });
        this.learned.clear();
        this.lastUse.values().removeIf(tick -> player.tickCount - tick > SHOWN);
        Map<Skill, Integer> ranks = new EnumMap<>(Skill.class);
        this.lastUse.keySet().forEach(skill -> ranks.put(skill, rank(level(player, skill))));
        AbsoluteMastery.show(player, ranks);
    }

    private static void rankUp(ServerPlayer player, Skill skill) {
        sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1);
        circle(player.level(), skill, player.position(), 1.5);
    }

    private static void modify(ServerPlayer player, Holder<Attribute> attribute, Skill skill, AttributeModifier.Operation operation, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        Identifier id = AbsoluteMastery.id(skill.getSerializedName());
        AttributeModifier old = instance.getModifier(id);
        if (amount == 0) {
            if (old != null) {
                instance.removeModifier(id);
            }
        } else if (old == null || old.amount() != amount) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    // ---------------------------------------------------------------- moving, building: the game counts that already

    public void counted(ServerPlayer player, Stat<?> stat, int count) {
        if (stat.getType() == Stats.ITEM_USED && stat.getValue() instanceof BlockItem item) {
            boolean seed = item.getBlock() instanceof CropBlock || item.getBlock() == Blocks.NETHER_WART;
            this.practise(seed ? FARMING : BUILDING, seed ? SEED : PLACED);
        } else if (stat.getType() == Stats.CUSTOM) {
            Object what = stat.getValue();
            float meters = count / 100F;
            if (what.equals(Stats.SPRINT_ONE_CM)) {
                this.practise(RUNNING, meters * SPRINTED);
            } else if (what.equals(Stats.SWIM_ONE_CM) || what.equals(Stats.WALK_UNDER_WATER_ONE_CM)) {
                this.practise(SWIMMING, meters * SWUM);
            } else if (what.equals(Stats.CROUCH_ONE_CM)) {
                this.practise(STEALTH, meters * SNEAKED);
            } else if (what.equals(Stats.JUMP)) {
                this.practise(ACROBATICS, JUMP);
            } else if (what.equals(Stats.FALL_ONE_CM)) {
                this.practise(ACROBATICS, meters * FALLEN);
                if (meters >= 4 && technique(player, ACROBATICS)) {
                    int level = level(player, ACROBATICS);
                    this.shockwave(player, ACROBATICS, player.position(), 2 + level / 25F, meters * level / 50);
                }
            }
        }
    }

    // ---------------------------------------------------------------- fighting

    /** What a blow of this player does to somebody. */
    public float strengthen(ServerPlayer player, LivingEntity target, DamageSource source, float damage) {
        if (this.busy) {
            return damage;
        }
        if (source.getDirectEntity() instanceof Projectile projectile && !(projectile instanceof ThrownTrident)) {
            damage *= 1 + level(player, ARCHERY) / 100F;
        }
        if (player.isDiscrete() && target instanceof Mob mob && mob.getTarget() != player) {
            this.practise(STEALTH, AMBUSH);
            if (technique(player, STEALTH)) {
                damage *= 1 + level(player, STEALTH) / 50F;
                sparks(player.level(), STEALTH, target.getBoundingBox().getCenter(), 20, 0.4);
                sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.6F);
            }
        }
        return damage;
    }

    void hit(ServerPlayer player, LivingEntity target, DamageSource source, float dealt) {
        if (this.busy) {
            return;
        }
        Skill skill;
        if (source.getDirectEntity() == player) {
            skill = MELEE.stream().filter(it -> it.active.test(player)).findFirst().orElse(null);
        } else {
            skill = source.getDirectEntity() instanceof ThrownTrident ? POLEARMS : source.getDirectEntity() instanceof Projectile ? ARCHERY : null;
        }
        if (skill == null) {
            return;
        }
        this.practise(skill, skill == ARCHERY ? SHOT : HIT);
        int level = level(player, skill);
        if (player.tickCount - this.lastHit > PAUSE) {
            this.hits = 0;
        }
        this.lastHit = player.tickCount;
        // every fifth hit in a row at first, every second one in the end
        if (level < TECHNIQUE || skill != ARCHERY && ++this.hits < 6 - level / 25) {
            return;
        }
        this.hits = 0;
        float damage = source.getDirectEntity() == player ? (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) : dealt;
        switch (skill) {
            case UNARMED -> this.shockwave(player, skill, target.position(), 2.5F + level / 50F, damage * 0.75F);
            case BLADES -> {
                List<LivingEntity> others = enemies(player, target.getBoundingBox().inflate(7), target, level / 25);
                this.strike(player, skill, player.getEyePosition(), target, damage);
                others.forEach(other -> this.strike(player, skill, target.getBoundingBox().getCenter(), other, damage));
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F);
            }
            case HEAVY -> {
                this.busy = true;
                target.damageCooldownTime = 0;
                target.hurtServer(player.level(), player.damageSources().indirectMagic(player, player), damage); // armor does not help against magic
                this.busy = false;
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 5), player);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1), player);
                sparks(player.level(), skill, target.getBoundingBox().getCenter(), 40, 0.5);
                sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.8F);
            }
            case POLEARMS -> {
                Vec3 from = player.getEyePosition();
                Vec3 to = target.getBoundingBox().getCenter().subtract(from).normalize().scale(10).add(from);
                for (LivingEntity other : enemies(player, new AABB(from, to).inflate(1), target, 20)) {
                    if (other.getBoundingBox().inflate(0.6).clip(from, to).isPresent()) {
                        this.strike(player, skill, from, other, damage);
                    }
                }
                beam(player.level(), skill, from, to);
                sound(player, SoundEvents.TRIDENT_THROW.value(), 0.7F);
            }
            case ARCHERY -> {
                Vec3 from = target.getBoundingBox().getCenter();
                for (LivingEntity other : enemies(player, target.getBoundingBox().inflate(9), target, level / 25)) {
                    this.strike(player, skill, from, other, damage * 0.6F);
                    from = other.getBoundingBox().getCenter();
                }
            }
            default -> {
            }
        }
    }

    public void blocked(ServerPlayer player, DamageSource source, float damage) {
        this.practise(BLOCKING, BLOCK);
        if (!this.busy && source.getEntity() instanceof LivingEntity attacker && attacker != player && technique(player, BLOCKING)) {
            this.strike(player, BLOCKING, player.getEyePosition(), attacker, damage * level(player, BLOCKING) / 100);
            sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F);
        }
    }

    /** Those that would hurt the player, the nearest first. Pets, villagers and other players are safe. */
    private static List<LivingEntity> enemies(ServerPlayer player, AABB where, @Nullable LivingEntity except, int most) {
        return player.level().getEntitiesOfClass(LivingEntity.class, where, entity -> entity != except && entity.isAlive() && (entity instanceof Enemy || entity instanceof Mob mob && mob.getTarget() == player))
                .stream().sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(where.getCenter()))).limit(most).toList();
    }

    private void strike(ServerPlayer player, Skill skill, Vec3 from, LivingEntity target, float damage) {
        boolean before = this.busy;
        this.busy = true;
        target.damageCooldownTime = 0;
        target.hurtServer(player.level(), player.damageSources().playerAttack(player), damage);
        this.busy = before;
        beam(player.level(), skill, from, target.getBoundingBox().getCenter());
        player.level().sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
    }

    private void shockwave(ServerPlayer player, Skill skill, Vec3 center, float radius, float damage) {
        for (LivingEntity enemy : enemies(player, AABB.ofSize(center, radius * 2, 4, radius * 2), null, 50)) {
            this.strike(player, skill, center, enemy, damage);
            Vec3 away = enemy.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            enemy.push(away.x * 0.9, 0.4, away.z * 0.9);
            enemy.syncVelocity = true;
        }
        circle(player.level(), skill, center, radius);
        player.level().sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 1, 0, 0, 0, 0);
        sound(player, SoundEvents.MACE_SMASH_GROUND, 0.8F);
    }

    // ---------------------------------------------------------------- gathering

    void broke(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        ItemStack tool = player.getMainHandItem();
        if (ripe(state)) {
            this.practise(FARMING, CROP);
            int farming = level(player, FARMING);
            if (player.getRandom().nextInt(100) < farming) {
                again(player, level, pos, state, blockEntity, tool);
            }
            if (farming >= TECHNIQUE) {
                level.setBlockAndUpdate(pos, state.getBlock().defaultBlockState());
                int reach = farming / 25;
                List<BlockPos> field = new ArrayList<>();
                BlockPos.betweenClosed(pos.offset(-reach, -1, -reach), pos.offset(reach, 1, reach)).forEach(at -> field.add(at.immutable()));
                this.breakAll(player, field, Doing::ripe, null);
            }
            return;
        }
        Skill skill;
        int most;
        boolean ore = state.is(ORES);
        if (state.is(BlockTags.LOGS)) {
            skill = WOODCUTTING;
            this.practise(skill, LOG);
            most = tool.is(ItemTags.AXES) ? level(player, skill) : 0;
        } else if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) && tool.is(ItemTags.PICKAXES)) {
            skill = MINING;
            this.practise(skill, ore ? ORE : STONE);
            most = ore ? level(player, skill) / 4 : 0;
        } else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL) && tool.is(ItemTags.SHOVELS)) {
            skill = DIGGING;
            this.practise(skill, EARTH);
            most = level(player, skill) / 12;
        } else {
            return;
        }
        if (skill == MINING && ore && player.getRandom().nextInt(200) < level(player, skill)) {
            again(player, level, pos, state, blockEntity, tool);
        }
        if (!this.busy && most > 0 && technique(player, skill) && !player.isShiftKeyDown()) {
            List<BlockPos> more = connected(level, pos, state.getBlock(), most, skill);
            this.breakAll(player, more, other -> other.is(state.getBlock()), skill == MINING ? pos : null);
        }
    }

    private static boolean ripe(BlockState state) {
        return state.getBlock() instanceof CropBlock crop ? crop.isMaxAge(state) : state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
    }

    private static void again(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (player.preventsBlockDrops() || !player.hasCorrectToolForDrops(state)) {
            return;
        }
        for (ItemStack drop : Block.getDrops(state, level, pos, blockEntity, player, tool)) {
            if (!(drop.getItem() instanceof BlockItem block && block.getBlock() == state.getBlock() && !ripe(state))) { // silk touch: could be placed and broken for ever
                Block.popResource(level, pos, drop);
            }
        }
    }

    /** Blocks of the same kind that hang together, the nearest first. Only ores are looked for below. */
    private static List<BlockPos> connected(ServerLevel level, BlockPos start, Block block, int most, Skill skill) {
        Set<BlockPos> found = new LinkedHashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(start));
        boolean tree = false;
        while (!next.isEmpty() && found.size() < most) {
            BlockPos from = next.poll();
            for (BlockPos at : BlockPos.betweenClosed(from.offset(-1, -1, -1), from.offset(1, 1, 1))) {
                BlockState state = level.getBlockState(at);
                tree |= state.is(BlockTags.LEAVES);
                if (found.size() < most && state.is(block) && (skill == MINING || at.getY() >= start.getY()) && !at.equals(start) && found.add(at.immutable())) {
                    next.add(at.immutable());
                }
            }
        }
        // a house has no leaves
        return skill == WOODCUTTING && !tree ? List.of() : List.copyOf(found);
    }

    private void breakAll(ServerPlayer player, List<BlockPos> blocks, Predicate<BlockState> which, @Nullable BlockPos together) {
        if (this.busy) {
            return;
        }
        Item tool = player.getMainHandItem().getItem();
        this.busy = true;
        heap = together;
        try {
            for (BlockPos pos : blocks) {
                if (!player.getMainHandItem().is(tool)) {
                    break; // it broke
                }
                if (which.test(player.level().getBlockState(pos))) {
                    player.gameMode.destroyBlock(pos);
                }
            }
        } finally {
            heap = null;
            this.busy = false;
        }
    }

    public List<ItemStack> caught(ServerPlayer player, List<ItemStack> items) {
        this.practise(FISHING, CATCH);
        if (technique(player, FISHING) && player.getRandom().nextInt(100) < level(player, FISHING)) {
            sparks(player.level(), FISHING, player.getEyePosition(), 20, 0.5);
            return Stream.concat(items.stream(), items.stream().map(ItemStack::copy)).toList();
        }
        return items;
    }

    // ---------------------------------------------------------------- light and sound

    private static void sparks(ServerLevel level, Skill skill, Vec3 at, int count, double spread) {
        level.sendParticles(new DustParticleOptions(skill.color, 0.8F), at.x, at.y, at.z, count, spread, spread, spread, 0);
    }

    private static void circle(ServerLevel level, Skill skill, Vec3 center, double radius) {
        for (int i = 0; i < 40; i++) {
            double angle = i * Math.PI / 20;
            sparks(level, skill, center.add(Math.sin(angle) * radius, 0.2, Math.cos(angle) * radius), 1, 0.05);
        }
    }

    private static void beam(ServerLevel level, Skill skill, Vec3 from, Vec3 to) {
        int steps = (int) (from.distanceTo(to) * 4) + 1;
        for (int i = 7; i <= steps; i++) { // not right in front of the eyes
            sparks(level, skill, from.lerp(to, i / (double) steps), 1, 0);
        }
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player, sound, SoundSource.PLAYERS, 0.8F, pitch);
    }
}
