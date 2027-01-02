package com.nahuel.hombroafio.entity.client;

import com.nahuel.hombroafio.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class HombroafioClient implements ClientModInitializer {
   public void onInitializeClient() {
      EntityRendererRegistry.register(ModEntities.VOID_STALKER, VoidStalkerRenderer::new);
      EntityRendererRegistry.register(ModEntities.SULFUR_CREEPER, SulfurCreeperRenderer::new);
      EntityRendererRegistry.register(ModEntities.CLOCKWORK_GOLEM, ClockworkGolemRenderer::new);
      EntityRendererRegistry.register(ModEntities.SULFUR_ZOMBIE, SulfurZombieRenderer::new);
      EntityRendererRegistry.register(ModEntities.SULFUR_SKELETON, SulfurSkeletonRenderer::new);
      EntityRendererRegistry.register(ModEntities.SULFUR_SPIDER, SulfurSpiderRenderer::new);
      EntityRendererRegistry.register(ModEntities.SULFUR_GOLEM, SulfurGolemRenderer::new);
      EntityRendererRegistry.register(ModEntities.DAPPLED_CREEPER, DappledCreeperRenderer::new);
      EntityRendererRegistry.register(ModEntities.DAPPLED_ZOMBIE, DappledZombieRenderer::new);
      EntityRendererRegistry.register(ModEntities.DAPPLED_SKELETON, DappledSkeletonRenderer::new);
      EntityRendererRegistry.register(ModEntities.DAPPLED_SPIDER, DappledSpiderRenderer::new);
      EntityRendererRegistry.register(ModEntities.DAPPLED_TREANT, DappledTreantRenderer::new);
   }
}
