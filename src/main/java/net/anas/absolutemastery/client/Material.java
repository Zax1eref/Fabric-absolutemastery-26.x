package net.anas.absolutemastery.client;

import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

/** What a thing was made of before it became one with the gear, which decides what it is made of now. */
public enum Material {
    STONE("stone"), COPPER("copper"), IRON("iron"), GOLD("gold"), DIAMOND("diamond"), NETHERITE("netherite"), LEATHER("leather"), CHAIN("chain"), SEA("trident", "turtle"),
    /** After the others, because other mods have a diamond bow. */
    WOOD("wood", "bow", "shield", "fishing_rod"),
    /** Everything else. */
    PORCELAIN;

    /** Of the gear around a player. */
    public static final RenderStateDataKey<Material> KEY = RenderStateDataKey.create(() -> "absolute-mastery:material");

    /** Shows its colors too, see tools/textures.py. */
    final Identifier texture = AbsoluteMastery.id("textures/entity/gear_" + this.name().toLowerCase(Locale.ROOT) + ".png");
    final RenderType solid = RenderTypes.entityCutout(this.texture);
    final RenderType light = RenderTypes.eyes(this.texture.withPath(path -> path.replace(".png", "_light.png")));
    private static final Map<Item, Material> KNOWN = new IdentityHashMap<>();
    private final String[] names;

    Material(String... names) {
        this.names = names;
    }

    /** By the name of the item, so that most things of other mods are found too. */
    static Material of(ItemStack item) {
        return KNOWN.computeIfAbsent(item.getItem(), key -> {
            String name = BuiltInRegistries.ITEM.getKey(key).getPath();
            return Arrays.stream(values()).filter(material -> Arrays.stream(material.names).anyMatch(name::contains)).findFirst().orElse(PORCELAIN);
        });
    }

    /** That of the tool in the hand, or else that of the armor. */
    public static Material of(Player player) {
        ItemStack held = player.getMainHandItem();
        return of(!held.isEmpty() && Arrays.stream(Skill.values()).anyMatch(skill -> skill.tool.test(held)) ? held : player.getItemBySlot(EquipmentSlot.CHEST));
    }
}
