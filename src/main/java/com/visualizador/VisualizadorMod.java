package com.visualizador;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;

public class VisualizadorMod implements ModInitializer {
    public static ProyectorBlock PROYECTOR;
    public static BlockEntityType<ProyectorBlockEntity> PROYECTOR_ENTITY;

    @Override
    public void onInitialize() {
        Identifier id = Identifier.fromNamespaceAndPath("visualizador", "proyector");
        PROYECTOR = Registry.register(BuiltInRegistries.BLOCK, id, new ProyectorBlock(
                BlockBehaviour.Properties.of().strength(1.5f).lightLevel(s -> 10)
                        .setId(ResourceKey.create(Registries.BLOCK, id))));
        BlockItem item = Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(PROYECTOR,
                new Item.Properties().useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, id))));
        PROYECTOR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id,
                FabricBlockEntityTypeBuilder.create(ProyectorBlockEntity::new, PROYECTOR).build());
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(e -> e.accept(item));

        PayloadTypeRegistry.playC2S().register(AjustesPayload.TYPE, AjustesPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AjustesPayload.TYPE, (payload, context) -> {
            var player = context.player();
            var level = player.level();
            // solo se acepta si el jugador está cerca y puede construir
            if (player.mayBuild() && level.isLoaded(payload.pos())
                    && player.distanceToSqr(Vec3.atCenterOf(payload.pos())) <= 100
                    && level.getBlockEntity(payload.pos()) instanceof ProyectorBlockEntity be) {
                be.aplicar(payload.ajustes());
                be.setChanged();
                var state = be.getBlockState();
                level.sendBlockUpdated(payload.pos(), state, state, 3);
            }
        });
    }
}
