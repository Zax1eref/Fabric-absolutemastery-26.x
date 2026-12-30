package net.anas.absolutemastery.test;

import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static net.anas.absolutemastery.Skill.*;

public class AbsoluteMasteryTest {
    @GameTest
    public void textsTellTheNumbers(GameTestHelper helper) {
        equal(helper, MINING.gain(50), "75% faster with a pickaxe, 25% chance of twice the ore");
        equal(helper, UNARMED.gain(5), "+0.5 damage, 2.5% faster hits, more knockback");
        equal(helper, MINING.technique(1), "Vein breaker: up to 6 connected ores break at once. Sneak to break only one.");
        helper.succeed();
    }

    /** What the game counts anyway is practice, and it turns into attributes. */
    /** What the gear grows together with. */
    @GameTest
    public void everyToolHasItsSkill(GameTestHelper helper) {
        Map<Item, List<Skill>> tools = Map.of(Items.DIAMOND_SWORD, List.of(BLADES), Items.IRON_AXE, List.of(HEAVY, WOODCUTTING), Items.TRIDENT, List.of(POLEARMS), Items.CROSSBOW, List.of(ARCHERY),
                Items.SHIELD, List.of(BLOCKING), Items.GOLDEN_HOE, List.of(FARMING), Items.FISHING_ROD, List.of(FISHING), Items.STONE, List.of(BUILDING), Items.AIR, List.of(UNARMED), Items.APPLE, List.of());
        tools.forEach((item, skills) -> equal(helper, Arrays.stream(Skill.values()).filter(skill -> skill.tool.test(new ItemStack(item))).toList(), skills));
        helper.succeed();
    }

    /** What is fused completely does not wear out, and its bow needs no arrows. */
    @GameTest(maxTicks = 60)
    public void fusedThingsLast(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack axe = new ItemStack(Items.IRON_AXE), bow = new ItemStack(Items.BOW), chest = new ItemStack(Items.IRON_CHESTPLATE), pickaxe = new ItemStack(Items.IRON_PICKAXE);
        List<ItemStack> all = List.of(axe, bow, chest, pickaxe);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        set(player, WOODCUTTING, 99);
        set(player, ARCHERY, 99);
        worn(helper, player, all, 1, 1, 1, 1);
        helper.assertTrue(player.getProjectile(bow).isEmpty(), Component.literal("an arrow out of nothing"));
        set(player, WOODCUTTING, 100);
        set(player, ARCHERY, 100);
        worn(helper, player, all, 0, 0, 1, 1); // the gear is not out yet
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shoot(helper, player, bow);
        player.getInventory().setItem(9, new ItemStack(Items.ARROW, 1));
        shoot(helper, player, bow);
        equal(helper, player.getInventory().getItem(9).getCount(), 1);
        equal(helper, bow.getDamageValue(), 0);
        helper.runAfterDelay(12, () -> {
            worn(helper, player, all, 0, 0, 0, 1);
            done(helper, player);
        });
    }

    private static void shoot(GameTestHelper helper, ServerPlayer player, ItemStack bow) {
        equal(helper, bow.use(player.level(), player, InteractionHand.MAIN_HAND), InteractionResult.CONSUME);
        bow.releaseUsing(player.level(), player, bow.getUseDuration(player) - 20);
        player.stopUsingItem();
        List<Arrow> arrows = player.level().getEntitiesOfClass(Arrow.class, player.getBoundingBox().inflate(3));
        equal(helper, arrows.size(), 1);
        equal(helper, arrows.getFirst().pickup, AbstractArrow.Pickup.CREATIVE_ONLY);
        arrows.getFirst().discard();
    }

    private static void worn(GameTestHelper helper, ServerPlayer player, List<ItemStack> items, Integer... expected) {
        equal(helper, items.stream().map(item -> {
            item.setDamageValue(0);
            item.hurtAndBreak(1, player.level(), player, broken -> { });
            return item.getDamageValue();
        }).toList(), List.of(expected));
    }

    @GameTest(maxTicks = 300)
    public void everythingCounts(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.awardStat(Stats.SPRINT_ONE_CM, 2500);
        player.awardStat(Stats.SWIM_ONE_CM, 5000);
        player.awardStat(Stats.CROUCH_ONE_CM, 1000);
        player.awardStat(Stats.JUMP);
        player.awardStat(Stats.ITEM_USED.get(Items.STONE));
        player.awardStat(Stats.ITEM_USED.get(Items.WHEAT_SEEDS));
        player.awardStat(Stats.ITEM_USED.get(Items.STICK));
        helper.runAfterDelay(12, () -> {
            near(helper, AbsoluteMastery.practice(player, RUNNING), 10);
            near(helper, AbsoluteMastery.practice(player, SWIMMING), 50);
            near(helper, AbsoluteMastery.practice(player, STEALTH), 10);
            near(helper, AbsoluteMastery.practice(player, ACROBATICS), 2);
            near(helper, AbsoluteMastery.practice(player, BUILDING), 2);
            near(helper, AbsoluteMastery.practice(player, FARMING), 1);
            equal(helper, AbsoluteMastery.level(player, RUNNING), 10);
            equal(helper, AbsoluteMastery.shown(player, RUNNING), 1);
            equal(helper, AbsoluteMastery.shown(player, MINING), 0);
            near(helper, player.getAttributeValue(Attributes.SNEAKING_SPEED), 0.342);
            near(helper, player.getAttributeValue(Attributes.OXYGEN_BONUS), 2.5);
            player.setSprinting(true);
            set(player, RUNNING, 100);
        });
        helper.runAfterDelay(26, () -> {
            near(helper, player.getAttributeValue(Attributes.STEP_HEIGHT), 1.1);
            near(helper, player.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(AbsoluteMastery.id("running")).amount(), 0.4);
            player.setSprinting(false);
        });
        helper.runAfterDelay(28, () -> near(helper, player.getAttributeValue(Attributes.STEP_HEIGHT), 0.6));
        helper.runAfterDelay(250, () -> {
            equal(helper, AbsoluteMastery.shown(player, RUNNING), 0); // the gear goes, the level stays
            equal(helper, AbsoluteMastery.level(player, RUNNING), 100);
            done(helper, player);
        });
    }

    @GameTest(maxTicks = 100)
    public void techniquesHit(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie target = zombie(helper, 3, 1);
        Zombie behind = zombie(helper, 5, 1);
        Zombie aside = zombie(helper, 3, 4);
        LivingEntity villager = tough(helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, 3, 1, 2));
        List<LivingEntity> all = List.of(target, behind, aside, villager);

        hit(player, target); // a beginner hits one enemy, and the sun does not burn a husk
        hit(player, target);
        same(helper, all, "-+++");
        player.hurtServer(helper.getLevel(), player.damageSources().mobAttack(target), 0);
        for (Skill skill : new Skill[]{UNARMED, BLADES, HEAVY, POLEARMS, ARCHERY, BLOCKING}) {
            set(player, skill, 100);
        }
        helper.runAfterDelay(2, () -> {
            near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), 10);
            hit(player, target);
            same(helper, all, "-+++");
            hit(player, target); // every second hit
            same(helper, all, "---+");
            hold(player, Items.DIAMOND_SWORD);
        });
        helper.runAfterDelay(4, () -> {
            near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), 11.2); // 7 and 60 percent
            hit(player, target);
            hit(player, target);
            near(helper, behind.getHealth(), 500 - 11.2);
            same(helper, all, "---+");
            hold(player, Items.TRIDENT);
        });
        helper.runAfterDelay(6, () -> {
            hit(player, target);
            hit(player, target);
            same(helper, all, "--++"); // only what stands in the line
            hold(player, Items.DIAMOND_AXE);
        });
        helper.runAfterDelay(8, () -> {
            target.getAttribute(Attributes.ARMOR).setBaseValue(30);
            hit(player, target);
            float before = target.getHealth();
            hit(player, target);
            helper.assertTrue(before - target.getHealth() > 14, Component.literal("sundered only " + (before - target.getHealth())));
            helper.assertTrue(target.getActiveEffects().size() == 2, Component.literal("not stunned"));
            target.getAttribute(Attributes.ARMOR).setBaseValue(0);
            same(helper, all, "-+++");

            Arrow arrow = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
            target.damageCooldownTime = 0;
            target.hurtServer(helper.getLevel(), player.damageSources().arrow(arrow, player), 10);
            near(helper, target.getHealth(), 480); // twice the damage
            near(helper, behind.getHealth(), 488);
            same(helper, all, "---+");

            hold(player, Items.SHIELD);
            player.startUsingItem(InteractionHand.MAIN_HAND);
            for (int i = 0; i < 10; i++) {
                player.doTick();
            }
        });
        helper.runAfterDelay(20, () -> {
            float health = player.getHealth();
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.position());
            player.setYHeadRot(player.getYRot());
            player.hurtServer(helper.getLevel(), player.damageSources().mobAttack(target), 8);
            near(helper, player.getHealth(), health);
            near(helper, target.getHealth(), 492);
            same(helper, all, "-+++");
        });
        helper.runAfterDelay(35, () -> {
            for (Skill skill : new Skill[]{UNARMED, BLADES, HEAVY, POLEARMS, ARCHERY, BLOCKING}) {
                helper.assertTrue(AbsoluteMastery.shown(player, skill) == 3, Component.literal(skill + " does not show"));
            }
            all.forEach(LivingEntity::discard);
            done(helper, player);
        });
    }

    @GameTest
    public void veinDropsWhereYouDig(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<BlockPos> row = BlockPos.betweenClosedStream(1, 1, 5, 7, 1, 5).map(BlockPos::immutable).toList();
        fill(helper, row, Blocks.DIAMOND_ORE);
        hold(player, Items.DIAMOND_PICKAXE);
        set(player, MINING, 100);
        dig(helper, player, row.getFirst());
        equal(helper, count(helper, Blocks.DIAMOND_ORE), 0);
        List<Entity> drops = drops(helper, row.getFirst());
        helper.assertTrue(drops.stream().mapToInt(drop -> drop instanceof ItemEntity item ? item.getItem().getCount() : 0).sum() >= 7, Component.literal("diamonds are missing"));
        helper.assertTrue(drops.stream().anyMatch(ExperienceOrb.class::isInstance), Component.literal("no experience"));
        // later blocks drop at their own place again
        fill(helper, List.of(row.getLast()), Blocks.DIAMOND_ORE);
        dig(helper, player, row.getLast());
        drops(helper, row.getLast());
        done(helper, player);
    }

    /** All items and experience around, which have to be in this block. */
    private static List<Entity> drops(GameTestHelper helper, BlockPos where) {
        List<Entity> drops = helper.getLevel().getEntities((Entity) null, helper.getBounds(), entity -> entity instanceof ItemEntity || entity instanceof ExperienceOrb);
        helper.assertFalse(drops.isEmpty(), Component.literal("nothing dropped"));
        for (Entity drop : drops) {
            equal(helper, drop.blockPosition(), helper.absolutePos(where));
            drop.discard();
        }
        return drops;
    }

    @GameTest(maxTicks = 100)
    public void techniquesGather(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<BlockPos> row = List.of(new BlockPos(2, 1, 2), new BlockPos(3, 2, 3), new BlockPos(4, 1, 4));
        fill(helper, row, Blocks.IRON_ORE);
        hold(player, Items.DIAMOND_PICKAXE);
        dig(helper, player, row.getFirst());
        equal(helper, count(helper, Blocks.IRON_ORE), 2); // a beginner breaks one block
        set(player, MINING, 100);
        fill(helper, row, Blocks.IRON_ORE);
        player.setShiftKeyDown(true);
        dig(helper, player, row.getFirst());
        equal(helper, count(helper, Blocks.IRON_ORE), 2);
        player.setShiftKeyDown(false);
        dig(helper, player, row.get(1));
        equal(helper, count(helper, Blocks.IRON_ORE), 0);
        fill(helper, row, Blocks.STONE);
        dig(helper, player, row.getFirst());
        equal(helper, count(helper, Blocks.STONE), 2);
        fill(helper, row, Blocks.AIR);

        List<BlockPos> trunk = List.of(new BlockPos(2, 1, 2), new BlockPos(2, 2, 2), new BlockPos(2, 3, 2), new BlockPos(3, 4, 2));
        hold(player, Items.DIAMOND_AXE);
        set(player, WOODCUTTING, 30);
        fill(helper, trunk, Blocks.OAK_LOG);
        dig(helper, player, trunk.getFirst());
        equal(helper, count(helper, Blocks.OAK_LOG), 3); // no leaves: it could be a house
        fill(helper, trunk, Blocks.OAK_LOG);
        helper.setBlock(2, 5, 2, Blocks.OAK_LEAVES);
        dig(helper, player, trunk.get(1));
        equal(helper, count(helper, Blocks.OAK_LOG), 1); // the stump below stays
        helper.setBlock(2, 5, 2, Blocks.AIR);
        fill(helper, trunk, Blocks.AIR);

        hold(player, Items.DIAMOND_SHOVEL);
        set(player, DIGGING, 100);
        List<BlockPos> field = BlockPos.betweenClosedStream(1, 1, 1, 5, 1, 5).map(BlockPos::immutable).toList();
        fill(helper, field, Blocks.SAND);
        dig(helper, player, new BlockPos(3, 1, 3));
        equal(helper, count(helper, Blocks.SAND), 25 - 1 - 8);
        fill(helper, field, Blocks.AIR);

        set(player, FARMING, 50);
        hold(player, Items.AIR);
        field.forEach(at -> {
            helper.setBlock(at, Blocks.FARMLAND);
            helper.setBlock(at.above(), ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        });
        dig(helper, player, new BlockPos(3, 2, 3));
        equal(helper, count(helper, Blocks.WHEAT), 25); // planted again
        equal(helper, (int) field.stream().filter(at -> ((CropBlock) Blocks.WHEAT).isMaxAge(helper.getBlockState(at.above()))).count(), 0);

        List<ItemStack> fish = List.of(new ItemStack(Items.COD));
        equal(helper, AbsoluteMastery.doing(player).caught(player, fish).size(), 1);
        set(player, FISHING, 100);
        equal(helper, AbsoluteMastery.doing(player).caught(player, fish).size(), 2);
        done(helper, player);
    }

    private static void set(ServerPlayer player, Skill skill, int level) {
        player.level().getServer().getCommands().performPrefixedCommand(player.level().getServer().createCommandSourceStack().withEntity(player), "mastery set " + skill.getSerializedName() + " " + level);
        if (AbsoluteMastery.level(player, skill) != level) {
            throw new IllegalStateException("the command does not work");
        }
    }

    private static void hold(ServerPlayer player, Item item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        player.doTick(); // nobody is connected who would do it
    }

    private static void hit(ServerPlayer player, LivingEntity target) {
        target.damageCooldownTime = 0;
        player.attack(target);
    }

    private static Zombie zombie(GameTestHelper helper, int x, int z) {
        return (Zombie) tough(helper.spawnWithNoFreeWill(EntityTypes.HUSK, x, 1, z));
    }

    private static LivingEntity tough(LivingEntity entity) {
        entity.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        if (entity.getAttribute(Attributes.ARMOR) != null) {
            entity.getAttribute(Attributes.ARMOR).setBaseValue(0);
        }
        entity.setHealth(500);
        entity.setNoGravity(true);
        return entity;
    }

    /** One sign for each: - was hurt, + was not. Everybody is well again afterwards. */
    private static void same(GameTestHelper helper, List<LivingEntity> all, String expected) {
        StringBuilder found = new StringBuilder();
        all.forEach(entity -> {
            found.append(entity.getHealth() < 500 ? '-' : '+');
            entity.setHealth(500);
        });
        equal(helper, found.toString(), expected);
    }

    private static void fill(GameTestHelper helper, List<BlockPos> where, Block block) {
        where.forEach(at -> helper.setBlock(at, block));
    }

    private static void dig(GameTestHelper helper, ServerPlayer player, BlockPos at) {
        player.gameMode.destroyBlock(helper.absolutePos(at));
    }

    private static int count(GameTestHelper helper, Block block) {
        return (int) BlockPos.betweenClosedStream(0, 0, 0, 7, 6, 7).filter(at -> helper.getBlockState(at).is(block)).count();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        player.setNoGravity(true);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        player.teleportTo(at.x, at.y, at.z);
        return player;
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    private static void near(GameTestHelper helper, double found, double expected) {
        helper.assertTrue(Math.abs(found - expected) < 0.01, Component.literal("expected " + expected + " but found " + found));
    }

    private static void equal(GameTestHelper helper, Object found, Object expected) {
        helper.assertTrue(found.equals(expected), Component.literal("expected " + expected + " but found " + found));
    }
}
