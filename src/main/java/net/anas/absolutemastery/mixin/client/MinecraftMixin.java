package net.anas.absolutemastery.mixin.client;

import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BlockItem;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow
    private int rightClickDelay;
    @Shadow
    public @Nullable LocalPlayer player;

    /** Vanilla waits four ticks between two blocks. */
    @Inject(method = "startUseItem", at = @At("TAIL"))
    private void absolutemastery$quickHands(CallbackInfo info) {
        if (this.player != null && this.player.getMainHandItem().getItem() instanceof BlockItem && AbsoluteMastery.technique(this.player, Skill.BUILDING)) {
            this.rightClickDelay = Math.max(1, 4 - AbsoluteMastery.level(this.player, Skill.BUILDING) / 25);
        }
    }
}
