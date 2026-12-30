package net.anas.absolutemastery;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

public final class AbsoluteMastery implements ModInitializer {
    /** How well every skill is mastered, from 0 to {@link Skill#MAX_LEVEL}. */
    private static final AttachmentType<Map<Skill, Float>> PRACTICE = AttachmentRegistry.create(id("practice"), builder -> builder
            .persistent(Codec.unboundedMap(Skill.CODEC, Codec.FLOAT)).copyOnDeath()
            .syncWith(ByteBufCodecs.map(size -> new EnumMap<>(Skill.class), Skill.STREAM_CODEC, ByteBufCodecs.FLOAT), AttachmentSyncPredicate.all()));

    /** The ranks of the skills that were used a moment ago: everybody can see their gear. */
    private static final AttachmentType<Map<Skill, Integer>> SHOWN = AttachmentRegistry.create(id("shown"), builder -> builder
            .syncWith(ByteBufCodecs.map(size -> new EnumMap<>(Skill.class), Skill.STREAM_CODEC, ByteBufCodecs.VAR_INT), AttachmentSyncPredicate.all()));

    private static final AttachmentType<Doing> DOING = AttachmentRegistry.create(id("doing"));

    @Override
    public void onInitialize() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, before, damage, blocked) -> {
            if (source.getEntity() instanceof ServerPlayer player && player != entity) {
                doing(player).hit(player, entity, source, damage);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getEntity() instanceof ServerPlayer player && player != entity) {
                doing(player).hit(player, entity, source, Doing.HIT);
            }
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer digger) {
                doing(digger).broke(digger, (ServerLevel) level, pos, state, blockEntity);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(player -> {
            if (player.isAlive()) {
                doing(player).tick(player);
            }
        }));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(Commands.literal("mastery")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("set")
                        .then(Commands.argument("skill", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Skill.values()).map(Skill::getSerializedName), builder))
                                .then(Commands.argument("level", IntegerArgumentType.integer(0, Skill.MAX_LEVEL))
                                        .executes(context -> set(context.getSource(), StringArgumentType.getString(context, "skill"), IntegerArgumentType.getInteger(context, "level"))))))
                .then(Commands.literal("reset").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    player.removeAttached(PRACTICE);
                    player.removeAttached(SHOWN);
                    player.removeAttached(DOING);
                    context.getSource().sendSuccess(() -> Component.literal("You have to learn everything again"), true);
                    return 1;
                }))));
    }

    /** Works on both sides, for every player. */
    public static float practice(Player player, Skill skill) {
        return player.getAttachedOrElse(PRACTICE, Map.of()).getOrDefault(skill, 0F);
    }

    public static int level(Player player, Skill skill) {
        return (int) practice(player, skill);
    }

    public static boolean technique(Player player, Skill skill) {
        return level(player, skill) >= Skill.TECHNIQUE;
    }

    public static boolean mastered(Player player, Skill skill) {
        return level(player, skill) >= Skill.MAX_LEVEL;
    }

    /** Whether nothing is left of the old surface: of a tool always, of what is worn while the gear is out. */
    public static boolean fused(Player player, ItemStack item) {
        Equippable worn = item.get(DataComponents.EQUIPPABLE);
        boolean armor = worn != null && worn.slot().isArmor();
        return Arrays.stream(Skill.values()).anyMatch(skill -> mastered(player, skill) && (skill.tool.test(item) || armor && shown(player, skill) > 0));
    }

    static void setPractice(ServerPlayer player, Skill skill, float practice) {
        Map<Skill, Float> changed = new EnumMap<>(Skill.class);
        changed.putAll(player.getAttachedOrElse(PRACTICE, Map.of()));
        changed.put(skill, Math.min(practice, Skill.MAX_LEVEL));
        player.setAttached(PRACTICE, changed);
    }

    /** Works on both sides, for every player. */
    public static int shown(Player player, Skill skill) {
        return player.getAttachedOrElse(SHOWN, Map.of()).getOrDefault(skill, 0);
    }

    static void show(ServerPlayer player, Map<Skill, Integer> ranks) {
        if (!ranks.equals(player.getAttachedOrElse(SHOWN, Map.of()))) {
            player.setAttached(SHOWN, ranks);
        }
    }

    public static Doing doing(ServerPlayer player) {
        return player.getAttachedOrCreate(DOING, Doing::new);
    }

    private static int set(CommandSourceStack source, String name, int level) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        for (Skill skill : Skill.values()) {
            if (skill.getSerializedName().equals(name)) {
                setPractice(player, skill, level);
                doing(player).practise(skill, 0);
                source.sendSuccess(() -> Component.literal(skill.label + " is now at " + level + "%"), true);
                return 1;
            }
        }
        source.sendFailure(Component.literal("There is no skill called " + name));
        return 0;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("absolute-mastery", path);
    }
}
