package net.anas.absolutemastery.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float absolutemastery$strengthen(float damage, @Local(argsOnly = true) DamageSource source) {
        LivingEntity target = (LivingEntity) (Object) this;
        return source.getEntity() instanceof ServerPlayer player && player != target ? AbsoluteMastery.doing(player).strengthen(player, target, source, damage) : damage;
    }

    @ModifyReturnValue(method = "applyItemBlocking", at = @At("RETURN"))
    private float absolutemastery$block(float blocked, @Local(argsOnly = true) DamageSource source) {
        if (blocked > 0 && (Object) this instanceof ServerPlayer player) {
            AbsoluteMastery.doing(player).blocked(player, source, blocked);
        }
        return blocked;
    }

    @ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
    private double absolutemastery$hide(double visibility) {
        return (Object) this instanceof ServerPlayer player && player.isDiscrete() ? visibility * (1 - 0.007 * AbsoluteMastery.level(player, Skill.STEALTH)) : visibility;
    }
}
