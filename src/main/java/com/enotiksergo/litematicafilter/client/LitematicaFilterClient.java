package com.enotiksergo.litematicafilter.client;

import com.enotiksergo.litematicafilter.LitematicaFilterMod;
import com.enotiksergo.litematicafilter.config.FilterConfig;
import com.enotiksergo.litematicafilter.hud.MaterialHudRenderer;
import com.enotiksergo.litematicafilter.screen.MaterialFilterScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class LitematicaFilterClient implements ClientModInitializer {
    private static KeyMapping openGuiKey;
    private static KeyMapping prevPageKey;
    private static KeyMapping nextPageKey;

    @Override
    public void onInitializeClient() {
        FilterConfig.getInstance();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(LitematicaFilterMod.MOD_ID, "main"));
        openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.litematicafilter.open_gui",
                InputConstants.Type.KEYBOARD,
                78,
                category
        ));
        // Page Up / Page Down
        prevPageKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.litematicafilter.page_prev",
                InputConstants.Type.KEYBOARD,
                266,
                category
        ));
        nextPageKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.litematicafilter.page_next",
                InputConstants.Type.KEYBOARD,
                267,
                category
        ));

        MaterialHudRenderer.setPageKeys(prevPageKey, nextPageKey);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new MaterialFilterScreen(null));
                }
            }
            while (prevPageKey.consumeClick()) MaterialHudRenderer.prevPage();
            while (nextPageKey.consumeClick()) MaterialHudRenderer.nextPage();
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(LitematicaFilterMod.MOD_ID, "material_hud"),
                MaterialHudRenderer::render
        );
    }
}