package com.visualizador.client;

import com.visualizador.ProyectorBlock;
import com.visualizador.VisualizadorMod;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class VisualizadorClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(VisualizadorMod.PROYECTOR_ENTITY, context -> new ProyectorRenderer());
        ProyectorBlock.abrirMenu = be -> Minecraft.getInstance().setScreen(new ProyectorScreen(be));
        AudioCapture.start();
    }
}
