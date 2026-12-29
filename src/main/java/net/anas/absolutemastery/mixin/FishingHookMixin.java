package net.anas.absolutemastery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.anas.absolutemastery.AbsoluteMastery;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

@Mixin(FishingHook.class)
abstract class FishingHookMixin {
    @ModifyExpressionValue(method = "retrieve", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> absolutemastery$catch(ObjectArrayList<ItemStack> items) {
        return ((FishingHook) (Object) this).getPlayerOwner() instanceof ServerPlayer player ? new ObjectArrayList<>(AbsoluteMastery.doing(player).caught(player, items)) : items;
    }
}
