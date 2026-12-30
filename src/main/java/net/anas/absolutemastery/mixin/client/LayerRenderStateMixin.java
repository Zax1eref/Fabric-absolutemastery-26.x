package net.anas.absolutemastery.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.absolutemastery.client.Fusion;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStackRenderState.LayerRenderState.class)
abstract class LayerRenderStateMixin {
    @Shadow
    @Final
    ItemStackRenderState this$0;

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILnet/minecraft/client/resources/model/geometry/ItemQuads;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"))
    private void absolutemastery$item(SubmitNodeCollector collector, PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline, int[] tints, ItemQuads quads, ItemStackRenderState.FoilType foil, Operation<Void> original) {
        Fusion fusion = this.this$0.getData(Fusion.KEY);
        if (fusion != null && fusion.submitRelic(pose, collector, light, !context.firstPerson() ? 0 : context.leftHand() ? 1 : -1)) {
            return;
        }
        original.call(collector, pose, context, light, overlay, outline, tints, quads, foil);
        if (fusion != null) {
            fusion.submitItem(pose, collector, light, quads.all());
        }
    }

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/special/SpecialModelRenderer;submit(Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V"))
    private void absolutemastery$special(SpecialModelRenderer<Object> renderer, Object argument, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline, Operation<Void> original) {
        Fusion fusion = this.this$0.getData(Fusion.KEY);
        if (fusion != null && fusion.submitRelic(pose, collector, light, 0)) {
            return;
        }
        original.call(renderer, argument, pose, fusion == null ? collector : fusion.watch(collector), light, overlay, foil, outline);
    }
}
