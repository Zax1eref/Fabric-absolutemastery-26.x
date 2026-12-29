package net.anas.absolutemastery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingRodItem.class)
abstract class FishingRodItemMixin {
    /** In seconds. */
    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getFishingTimeReduction(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;)F"))
    private float absolutemastery$lure(float seconds, @Local(argsOnly = true) Player player) {
        return seconds + 0.1F * AbsoluteMastery.level(player, Skill.FISHING);
    }
}
