package net.anas.absolutemastery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.anas.absolutemastery.AbsoluteMastery;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    /** What has become one with the gear of a mastered skill does not wear out. */
    @ModifyExpressionValue(method = "processDurabilityChange", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;hasInfiniteMaterials()Z"))
    private boolean absolutemastery$last(boolean infinite, @Local(argsOnly = true) ServerPlayer player) {
        return infinite || AbsoluteMastery.fused(player, (ItemStack) (Object) this);
    }
}
