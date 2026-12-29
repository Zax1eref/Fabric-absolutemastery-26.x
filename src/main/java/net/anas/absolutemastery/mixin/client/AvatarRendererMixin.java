package net.anas.absolutemastery.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.absolutemastery.client.GearLayer;
import net.anas.absolutemastery.client.GearModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void absolutemastery$ranks(Avatar avatar, AvatarRenderState state, float partialTicks, CallbackInfo info) {
        state.setData(GearModel.RANKS, avatar instanceof Player player ? GearModel.ranks(player, partialTicks) : null);
    }

    @Inject(method = "renderHand", at = @At("TAIL"))
    private void absolutemastery$hand(PoseStack pose, SubmitNodeCollector collector, int light, Identifier skin, ModelPart arm, boolean sleeve, CallbackInfo info) {
        GearLayer.submitHand(pose, collector, light, arm, arm == ((AvatarRenderer<?>) (Object) this).getModel().rightArm);
    }
}
