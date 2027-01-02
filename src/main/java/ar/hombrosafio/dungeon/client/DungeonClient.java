package ar.hombrosafio.dungeon.client;

import ar.hombrosafio.dungeon.DungeonCreatures;
import ar.hombrosafio.dungeon.DungeonCreatures.Roach;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import ar.hombrosafio.compat.cliente.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

public final class DungeonClient {
   private static final ModelLayerLocation REPTILE = layer("crypt_reptile");
   private static final ModelLayerLocation CANTOR = layer("crypt_cantor");
   private static final ModelLayerLocation ROACH = layer("crypt_roach");

   private static ModelLayerLocation layer(String name) {
      return new ModelLayerLocation(DungeonCreatures.id(name), "main");
   }

   private static ResourceLocation texture(String role) {
      return DungeonCreatures.id("textures/entity/crypt_" + role + ".png");
   }

   public static void register() {
      EntityModelLayerRegistry.registerModelLayer(REPTILE, () -> CryptModels.reptile(false));
      EntityModelLayerRegistry.registerModelLayer(CANTOR, () -> CryptModels.reptile(true));
      EntityModelLayerRegistry.registerModelLayer(ROACH, CryptModels::roach);
      EntityRendererRegistry.register(DungeonCreatures.GUARD, c -> new DungeonClient.ReptileRenderer(c, false));
      EntityRendererRegistry.register(DungeonCreatures.CANTOR, c -> new DungeonClient.ReptileRenderer(c, true));
      EntityRendererRegistry.register(DungeonCreatures.ARCHER, DungeonClient.ArcherRenderer::new);
      EntityRendererRegistry.register(DungeonCreatures.ROACH, DungeonClient.RoachRenderer::new);
      EntityRendererRegistry.register(DungeonCreatures.ACID, c -> new ThrownItemRenderer(c, 0.65F, false));
   }

   private static final class ArcherRenderer extends net.minecraft.client.renderer.entity.PillagerRenderer {
      ArcherRenderer(Context c) {
         super(c);
         this.model = new CryptModels.Archer(c.bakeLayer(DungeonClient.REPTILE));
      }

      public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Pillager s) {
         return DungeonClient.texture("archer");
      }
   }

   private static final class ReptileRenderer extends net.minecraft.client.renderer.entity.HumanoidMobRenderer<DungeonCreatures.Reptile, CryptModels.Reptile> {
      private final ResourceLocation texture;

      ReptileRenderer(Context c, boolean cantor) {
         super(c, new CryptModels.Reptile(c.bakeLayer(cantor ? DungeonClient.CANTOR : DungeonClient.REPTILE)), 0.5F);
         this.texture = DungeonClient.texture(cantor ? "cantor" : "guard");
         this.addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this, new HumanoidModel<DungeonCreatures.Reptile>(c.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)), new HumanoidModel<DungeonCreatures.Reptile>(c.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)), c.getModelManager()));
      }

      public ResourceLocation getTextureLocation(DungeonCreatures.Reptile s) {
         return this.texture;
      }
   }

   private static final class RoachRenderer extends MobRenderer<Roach, LivingEntityRenderState, ar.hombrosafio.dungeon.client.CryptModels.Roach> {
      RoachRenderer(Context c) {
         super(c, new ar.hombrosafio.dungeon.client.CryptModels.Roach(c.bakeLayer(DungeonClient.ROACH)), 0.3F);
      }

      public LivingEntityRenderState createRenderState() {
         return new LivingEntityRenderState();
      }

      public ResourceLocation getTextureLocation(LivingEntityRenderState s) {
         return DungeonClient.texture("roach");
      }
   }
}
