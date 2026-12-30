package net.anas.absolutemastery.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.anas.absolutemastery.AbsoluteMastery;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class AbsoluteMasteryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, layers, context) -> {
            if (renderer instanceof AvatarRenderer<?> players) {
                layers.register(new GearLayer(players));
            }
        });
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(AbsoluteMastery.id("fusion"), (ResourceManagerReloadListener) resources -> Fusion.forget());
        HudElementRegistry.addLast(AbsoluteMastery.id("progress"), new ProgressBars());
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.absolute-mastery.skills", InputConstants.KEY_K, KeyMapping.Category.GAMEPLAY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick() && client.player != null) {
                client.gui.setScreen(new SkillScreen(key, client.player));
            }
        });
    }
}
