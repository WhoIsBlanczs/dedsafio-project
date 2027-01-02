package ar.hombrosafio.dungeon.client;

import ar.hombrosafio.dungeon.DungeonCreatures;
import ar.hombrosafio.dungeon.DungeonCreatures.Reptile;
import ar.hombrosafio.dungeon.DungeonCreatures.Roach;
import ar.hombrosafio.dungeon.client.CryptModels.Archer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.PillagerRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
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
      ModelLayerRegistry.registerModelLayer(REPTILE, () -> CryptModels.reptile(false));
      ModelLayerRegistry.registerModelLayer(CANTOR, () -> CryptModels.reptile(true));
      ModelLayerRegistry.registerModelLayer(ROACH, CryptModels::roach);
      EntityRendererRegistry.register(DungeonCreatures.GUARD, c -> new DungeonClient.ReptileRenderer(c, false));
      EntityRendererRegistry.register(DungeonCreatures.CANTOR, c -> new DungeonClient.ReptileRenderer(c, true));
      EntityRendererRegistry.register(DungeonCreatures.ARCHER, DungeonClient.ArcherRenderer::new);
      EntityRendererRegistry.register(DungeonCreatures.ROACH, DungeonClient.RoachRenderer::new);
      EntityRendererRegistry.register(DungeonCreatures.ACID, c -> new ThrownItemRenderer(c, 0.65F, false));
   }

   private static final class ArcherRenderer extends PillagerRenderer {
      ArcherRenderer(Context c) {
         super(c);
         this.model = new Archer(c.bakeLayer(DungeonClient.REPTILE));
      }

      public ResourceLocation getTextureLocation(IllagerRenderState s) {
         return DungeonClient.texture("archer");
      }
   }

   private static final class ReptileRenderer extends HumanoidMobRenderer<Reptile, ZombieRenderState, ar.hombrosafio.dungeon.client.CryptModels.Reptile> {
      private final ResourceLocation texture;

      ReptileRenderer(Context c, boolean cantor) {
         super(c, new ar.hombrosafio.dungeon.client.CryptModels.Reptile(c.bakeLayer(cantor ? DungeonClient.CANTOR : DungeonClient.REPTILE)), 0.5F);
         this.texture = DungeonClient.texture(cantor ? "cantor" : "guard");
         this.addLayer(
            new HumanoidArmorLayer(this, ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, c.getModelSet(), HumanoidModel::new), c.getEquipmentRenderer())
         );
      }

      public ZombieRenderState createRenderState() {
         return new ZombieRenderState();
      }

      public ResourceLocation getTextureLocation(ZombieRenderState s) {
         return this.texture;
      }

      public void extractRenderState(Reptile entity, ZombieRenderState state, float partial) {
         super.extractRenderState(entity, state, partial);
         state.isAggressive = entity.isAggressive();
         state.isConverting = entity.isUnderWaterConverting();
      }

      protected ArmPose getArmPose(Reptile entity, HumanoidArm arm) {
         if (entity.isUsingItem() && entity.getUsedItemHand().asArm(entity.getMainArm()) == arm) {
            return ArmPose.BLOCK;
         } else {
            return entity.getItemHeldByArm(arm).isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
         }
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
