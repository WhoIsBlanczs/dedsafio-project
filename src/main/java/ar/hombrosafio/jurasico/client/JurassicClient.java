package ar.hombrosafio.jurasico.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.jurasico.CarnivorousQueen;
import ar.hombrosafio.jurasico.JurassicContent;
import ar.hombrosafio.jurasico.JurassicDinosaur;
import ar.hombrosafio.jurasico.JurassicEntities;
import ar.hombrosafio.jurasico.JurassicProjectile;
import ar.hombrosafio.jurasico.JurassicRoot;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import ar.hombrosafio.compat.cliente.GeoModel;
import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import ar.hombrosafio.compat.cliente.GeoRenderState;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.RenderPassInfo;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import net.minecraft.client.renderer.RenderType;
import ar.hombrosafio.compat.cliente.RenderTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public final class JurassicClient implements ClientModInitializer {
   private static final DataTicket<Boolean> PHASE = ar.hombrosafio.compat.P.create("hombrosafio_queen_phase", Boolean.class);
   private static final DataTicket<Float> ROOT_SCALE = ar.hombrosafio.compat.P.create("hombrosafio_root_scale", Float.class);
   private static final DataTicket<Float> SHOT_YAW = ar.hombrosafio.compat.P.create("hombrosafio_shot_yaw", Float.class);
   private static final DataTicket<Float> SHOT_PITCH = ar.hombrosafio.compat.P.create("hombrosafio_shot_pitch", Float.class);

   public void onInitializeClient() {
      JurassicCreeperClient.register();
      QueenArenaAtmosphere.register();
      QueenAttackClient.register();
      PreservationHud.register();
      BlockColorRegistry.register(List.of(BlockTintSources.grass()), new Block[]{JurassicContent.block("jurassic_grass_block")});
      BlockColorRegistry.register(
         List.of(BlockTintSources.grass()), (Block[])JurassicContent.OLD_DECORATIONS.stream().map(JurassicContent::block).toArray(Block[]::new)
      );
      JurassicEntities.DINOSAURS.forEach((name, type) -> EntityRendererRegistry.register(type, c -> new JurassicClient.Renderer(c, name)));
      EntityRendererRegistry.register(JurassicEntities.QUEEN, c -> new JurassicClient.Renderer(c, "carnivorous_queen"));
      EntityRendererRegistry.register(JurassicEntities.QUEEN_BULB, c -> new JurassicClient.Renderer(c, "queen_bulb"));
      EntityRendererRegistry.register(JurassicEntities.QUEEN_HEALER, c -> new JurassicClient.Renderer(c, "queen_healer"));
      EntityRendererRegistry.register(JurassicEntities.ROOT, c -> new JurassicClient.Renderer(c, "boss_root"));
      EntityRendererRegistry.register(JurassicEntities.GLOB, c -> new JurassicClient.ProjectileRenderer(c, "venom_glob"));
      EntityRendererRegistry.register(JurassicEntities.DART, c -> new JurassicClient.ProjectileRenderer(c, "spike_dart"));
   }

   public static final class Model<T extends Entity & GeoEntity> extends GeoModel<T> {
      private final String name;

      Model(String name) {
         this.name = name;
      }

      public ResourceLocation getModelResource(GeoRenderState s) {
         return JurassicContent.id("entity/" + this.name);
      }

      public ResourceLocation getTextureResource(GeoRenderState s) {
         return JurassicContent.id(
            "textures/entity/"
               + (!this.name.equals("queen_bulb") && !this.name.equals("queen_healer") ? this.name : "plant_minion")
               + (s.getOrDefaultGeckolibData(JurassicClient.PHASE, false) ? "_phase2" : "")
               + ".png"
         );
      }

      public ResourceLocation getAnimationResource(T a) {
         return JurassicContent.id("entity/" + this.name);
      }
   }

   public static final class ProjectileRenderer extends GeoEntityRenderer<JurassicProjectile, EntityRenderState> {
      ProjectileRenderer(Context context, String name) {
         super(context, new JurassicClient.Model(name));
         this.shadowRadius = 0.0F;
      }

      public void addRenderData(JurassicProjectile entity, Void related, EntityRenderState state, float partial) {
         GeoRenderState geo = state;
         Vec3 velocity = entity.getDeltaMovement();
         geo.addGeckolibData(JurassicClient.SHOT_YAW, (float)Math.toDegrees(Math.atan2(velocity.x, velocity.z)));
         geo.addGeckolibData(JurassicClient.SHOT_PITCH, (float)Math.toDegrees(Math.atan2(velocity.y, Math.max(1.0E-5, velocity.horizontalDistance()))));
      }

      protected void applyRotations(RenderPassInfo<EntityRenderState> pass, PoseStack poses, float scale) {
         GeoRenderState state = pass.renderState();
         C.rotateDegrees(poses, Axis.YP, 180.0F + (Float)state.getOrDefaultGeckolibData(JurassicClient.SHOT_YAW, 0.0F));
         C.rotateDegrees(poses, Axis.XP, (Float)state.getOrDefaultGeckolibData(JurassicClient.SHOT_PITCH, 0.0F));
      }
   }

   public static final class Renderer<T extends Entity & GeoEntity> extends GeoEntityRenderer<T, EntityRenderState> {
      Renderer(Context c, String name) {
         super(c, new JurassicClient.Model(name));
         this.shadowRadius = name.equals("carnivorous_queen") ? 12.0F : (name.equals("ancient_mosquito") ? 0.2F : 0.8F);
         if (name.equals("carnivorous_queen")) {
            this.withRenderLayer(new AutoGlowingGeoLayer<T, Void, EntityRenderState>(this) {
               protected RenderType getRenderType(EntityRenderState state) {
                  return state.isInvisible ? super.getRenderType(state) : RenderTypes.entityTranslucentEmissive(this.getTextureResource(state));
               }
            });
         }
      }

      public void addRenderData(T entity, Void related, EntityRenderState state, float partial) {
         GeoRenderState geo = state;
         geo.addGeckolibData(JurassicClient.PHASE, entity instanceof CarnivorousQueen q && q.secondPhase());
         if (entity instanceof JurassicDinosaur dinosaur) {
            geo.addGeckolibData(JurassicDinosaur.CHASING_ANIMATION, dinosaur.isChasing());
            double motion = Math.max(entity.getDeltaMovement().horizontalDistance(), Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo));
            boolean running = dinosaur.isChasing();

            double stride = switch (dinosaur.species()) {
               case "rexodon" -> running ? 26.1 : 20.88;
               case "veloxar" -> running ? 9.84 : 7.8;
               case "toxilofo" -> running ? 15.84 : 12.24;
               case "espinotor" -> running ? 12.48 : 11.7;
               case "titanodon" -> running ? 20.88 : 19.8;
               default -> 16.0;
            };

            double cycle = switch (dinosaur.species()) {
               case "rexodon" -> running ? 0.95 : 1.65;
               case "veloxar" -> running ? 0.62 : 1.1;
               case "toxilofo" -> running ? 0.82 : 1.35;
               case "espinotor" -> running ? 1.05 : 1.8;
               case "titanodon" -> running ? 1.6 : 2.4;
               default -> 1.0;
            };
            double stance = dinosaur.species().equals("titanodon") ? 0.72 : (dinosaur.species().equals("espinotor") ? 0.66 : 0.6);
            double reference = stride / (16.0 * cycle * stance * 20.0);
            geo.addGeckolibData(JurassicDinosaur.MOTION_RATE_ANIMATION, (float)Math.clamp(motion / reference, 0.45, 4.0));
         }

         if (entity instanceof JurassicRoot root) {
            int age = root.age();
            geo.addGeckolibData(
               JurassicClient.ROOT_SCALE, age < 40 ? 0.0F : (age > 58 ? Math.max(0.0F, 1.0F - (age - 58) / 10.0F) : Math.min(1.0F, (age - 40) / 8.0F))
            );
         }
      }

      public void scaleModelForRender(RenderPassInfo<EntityRenderState> pass, float width, float height) {
         float scale = (Float)pass.renderState().getOrDefaultGeckolibData(JurassicClient.ROOT_SCALE, 1.0F);
         if (((EntityRenderState)pass.renderState()).entityType == JurassicEntities.QUEEN) {
            scale *= 4.0F;
         }

         super.scaleModelForRender(pass, width * scale, height * scale);
      }
   }
}
