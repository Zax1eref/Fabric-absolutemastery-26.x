package net.anas.absolutemastery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileWeaponItem.class)
abstract class ProjectileWeaponItemMixin {
    /** Such arrows cannot be picked up again, so none come out of nothing. */
    @ModifyExpressionValue(method = "useAmmo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hasInfiniteMaterials()Z"))
    private static boolean absolutemastery$endless(boolean infinite, @Local(argsOnly = true) LivingEntity holder) {
        return infinite || holder instanceof Player player && AbsoluteMastery.mastered(player, Skill.ARCHERY);
    }
}
