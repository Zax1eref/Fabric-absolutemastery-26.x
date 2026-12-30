package net.anas.absolutemastery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelType;

import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;

/** The gear of the skills that a player is using. */
public final class GearLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    /** What is solid and what is light. */
    private record Models(GearModel gear, GearModel light) {
        Models(boolean slim) {
            this(Arsenal.bake(slim, null, false), Arsenal.bake(slim, null, true));
        }

        /** What the armor of a material grows. */
        Models(Material armor) {
            this(Arsenal.bake(false, armor, false), Arsenal.bake(false, armor, true));
        }
    }

    /** Of its own, because the hand is drawn at another time than the players in the world. */
    private static Models hand;

    private final Models wide = new Models(false);
    private final Models slim = new Models(true);
    private final Map<Material, Models> armor = new EnumMap<>(Material.class);

    GearLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        if (state.getData(GearModel.RANKS) == null || state.isInvisible) {
            return;
        }
        this.submit(pose, collector, light, state, state.skin.model() == PlayerModelType.SLIM ? this.slim : this.wide, state.getData(Material.KEY), -1);
        Fusion fusion = state.getData(Fusion.KEY);
        if (fusion != null && GearModel.fused(state.getData(GearModel.RANKS)) > 0) {
            Stream.of(state.headEquipment, state.chestEquipment, state.legsEquipment, state.feetEquipment).map(Material::of).distinct()
                    .forEach(material -> this.submit(pose, collector, light, state, this.armor.computeIfAbsent(material, Models::new), material, Holo.fade(fusion.skill().color, 1)));
        }
    }

    private void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, Models models, Material material, int color) {
        collector.order(1).submitModel(models.gear, state, pose, material.solid, light, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
        collector.order(2).submitModel(models.light, state, pose, material.light, light, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
    }

    /** The arm of the player at the screen. */
    public static void submitHand(PoseStack pose, SubmitNodeCollector collector, int light, ModelPart arm, boolean right) {
        LocalPlayer player = Minecraft.getInstance().player;
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float[] ranks = player == null ? null : GearModel.ranks(player, partial);
        if (ranks == null) {
            return;
        }
        if (hand == null) {
            hand = new Models(false);
        }
        Material material = Material.of(player);
        collector.order(1).submitModelPart(armOf(hand.gear, ranks, player.tickCount + partial, arm, right), pose, material.solid, light, OverlayTexture.NO_OVERLAY, null);
        collector.order(2).submitModelPart(armOf(hand.light, ranks, player.tickCount + partial, arm, right), pose, material.light, light, OverlayTexture.NO_OVERLAY, null);
    }

    private static ModelPart armOf(GearModel model, float[] ranks, float time, ModelPart arm, boolean right) {
        model.resetPose();
        model.show(ranks, time);
        ModelPart pieces = right ? model.rightArm : model.leftArm;
        pieces.loadPose(arm.storePose());
        return pieces;
    }
}
