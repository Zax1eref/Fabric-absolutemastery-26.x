package net.anas.absolutemastery.mixin;

import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Player.class)
abstract class PlayerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float absolutemastery$breathe(float amount) {
        Player player = (Player) (Object) this;
        return player.isSprinting() ? amount * (1 - 0.007F * AbsoluteMastery.level(player, Skill.RUNNING)) : amount;
    }
}
