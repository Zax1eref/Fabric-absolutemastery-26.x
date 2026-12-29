package net.anas.absolutemastery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.absolutemastery.AbsoluteMastery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelType;

/** The gear of the skills that a player is using. */
public final class GearLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final RenderType GEAR = RenderTypes.entityCutout(AbsoluteMastery.id("textures/entity/gear.png"));
    private static final RenderType LIGHT = RenderTypes.eyes(AbsoluteMastery.id("textures/entity/gear_light.png"));

    /** What is solid and what is light. */
    private record Models(GearModel gear, GearModel light) {
        Models(boolean slim) {
            this(Arsenal.bake(slim, false), Arsenal.bake(slim, true));
        }
    }

    /** Of its own, because the hand is drawn at another time than the players in the world. */
    private static Models hand;

    private final Models wide = new Models(false);
    private final Models slim = new Models(true);

    GearLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        if (state.getData(GearModel.RANKS) == null || state.isInvisible) {
            return;
        }
        Models models = state.skin.model() == PlayerModelType.SLIM ? this.slim : this.wide;
        collector.order(1).submitModel(models.gear, state, pose, GEAR, light, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
        collector.order(2).submitModel(models.light, state, pose, LIGHT, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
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
        collector.order(1).submitModelPart(armOf(hand.gear, ranks, player.tickCount + partial, arm, right), pose, GEAR, light, OverlayTexture.NO_OVERLAY, null);
        collector.order(2).submitModelPart(armOf(hand.light, ranks, player.tickCount + partial, arm, right), pose, LIGHT, light, OverlayTexture.NO_OVERLAY, null);
    }

    private static ModelPart armOf(GearModel model, float[] ranks, float time, ModelPart arm, boolean right) {
        model.resetPose();
        model.show(ranks, time);
        ModelPart pieces = right ? model.rightArm : model.leftArm;
        pieces.loadPose(arm.storePose());
        return pieces;
    }
}
