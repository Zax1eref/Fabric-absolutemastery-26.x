package net.anas.absolutemastery.mixin;

import net.anas.absolutemastery.Doing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Block.class)
abstract class BlockMixin {
    @ModifyVariable(method = {"popResource", "popExperience"}, at = @At("HEAD"), argsOnly = true)
    private static BlockPos absolutemastery$gather(BlockPos pos) {
        return Doing.heap == null ? pos : Doing.heap;
    }
}
