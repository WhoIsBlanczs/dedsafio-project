package ar.hombrosafio.limbo.client;

import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboFlashbang;
import ar.hombrosafio.limbo.LimboFlashbang.Flash;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class FlashbangClient {
   static final long FADE = 2000L;
   private static long start;
   private static long duration;
   private static long hold;
   private static SoundInstance ringing;

   public static void register() {
      EntityRendererRegistry.register(LimboFlashbang.TYPE, FlashbangClient.Renderer::new);
      ClientPlayNetworking.registerGlobalReceiver(Flash.TYPE, (p, c) -> c.client().execute(() -> flash(p.ticks())));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         duration = 0L;
         stopRinging();
      });
      HudElementRegistry.addLast(Limbo.id("flashbang_whiteout"), (g, d) -> {
         int a = alpha();
         if (a > 0) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), a << 24 | 16777215);
         }
      });
   }

   public static void flash(int ticks) {
      long now = System.currentTimeMillis();
      long solid = Math.min(500L, ticks * 50L / 5L);
      long length = solid + 2000L;
      if (start + duration - now < length) {
         start = now;
         duration = length;
         hold = solid;
      }

      stopRinging();
      ringing = new SimpleSoundInstance(
         LimboFlashbang.RINGING.location(),
         SoundSource.PLAYERS,
         Math.clamp(ticks / 50.0F, 0.4F, 1.0F),
         1.0F,
         RandomSource.create(),
         false,
         0,
         Attenuation.NONE,
         0.0,
         0.0,
         0.0,
         true
      );
      Minecraft.getInstance().getSoundManager().play(ringing);
   }

   static int alpha() {
      if (duration <= 0L) {
         return 0;
      } else {
         long t = System.currentTimeMillis() - start;
         if (t >= duration) {
            duration = 0L;
            return 0;
         } else {
            return t < hold ? 255 : (int)Math.round(255.0 * (1.0 - (double)(t - hold) / (duration - hold)));
         }
      }
   }

   private static void stopRinging() {
      if (ringing != null) {
         Minecraft.getInstance().getSoundManager().stop(ringing);
      }

      ringing = null;
   }

   private FlashbangClient() {
   }

   static final class Model extends EntityModel<LivingEntityRenderState> {
      Model() {
         super(layer().bakeRoot(), RenderTypes::entityCutout);
      }

      private static CubeListBuilder ink(float x, float y, float z, float w, float h, float d) {
         return CubeListBuilder.create().texOffs(16, 16).addBox(x, y, z, w, h, d);
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition r = mesh.getRoot().addOrReplaceChild("stick", CubeListBuilder.create(), PartPose.ZERO);
         r.addOrReplaceChild("torso", ink(-0.6F, 0.0F, -0.6F, 1.2F, 11.0F, 1.2F), PartPose.offset(0.0F, 1.0F, 0.0F));
         PartDefinition head = r.addOrReplaceChild("head", ink(-0.4F, -1.0F, -0.4F, 0.8F, 2.0F, 0.8F), PartPose.offset(0.0F, 1.0F, 0.0F));
         head.addOrReplaceChild(
            "face",
            CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -8.0F, -0.5F, 6.0F, 8.0F, 1.0F),
            PartPose.offsetAndRotation(0.0F, -0.6F, 0.0F, 0.0F, 0.0F, 0.06F)
         );

         for (int side : new int[]{-1, 1}) {
            r.addOrReplaceChild(
               "leg" + side, ink(-0.5F, 0.0F, -0.5F, 1.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(side * 0.9F, 12.0F, 0.0F, 0.0F, 0.0F, -side * 0.05F)
            );
            PartDefinition arm = r.addOrReplaceChild(
               "arm" + side, ink(-0.5F, 0.0F, -0.5F, 1.0F, 7.5F, 1.0F), PartPose.offsetAndRotation(side * 1.3F, 2.0F, 0.0F, 0.0F, 0.0F, -side * 0.3F)
            );
            PartDefinition forearm = arm.addOrReplaceChild(
               "forearm", ink(-0.45F, 0.0F, -0.45F, 0.9F, 6.5F, 0.9F), PartPose.offsetAndRotation(0.0F, 7.3F, 0.0F, -0.28F, 0.0F, side * 0.08F)
            );
            PartDefinition hand = forearm.addOrReplaceChild("hand", ink(-0.6F, 0.0F, -0.6F, 1.2F, 1.0F, 1.2F), PartPose.offset(0.0F, 6.3F, 0.0F));

            for (int f = -1; f <= 1; f++) {
               hand.addOrReplaceChild(
                  "claw" + (f + 1), ink(-0.25F, 0.0F, -0.25F, 0.5F, 1.8F, 0.5F), PartPose.offsetAndRotation(f * 0.45F, 0.8F, -0.2F, -0.5F, 0.0F, f * 0.35F)
               );
            }
         }

         return LayerDefinition.create(mesh, 32, 32);
      }

      public void setupAnim(LivingEntityRenderState s) {
         super.setupAnim(s);
         ModelPart r = this.root().getChild("stick");
         float walk = s.walkAnimationPos * 0.8F;
         float speed = Math.min(1.0F, s.walkAnimationSpeed);
         ModelPart head = r.getChild("head");
         head.yRot = Math.clamp(s.yRot * (float) Math.PI / 180.0F, -0.7F, 0.7F);
         head.xRot = Math.clamp(s.xRot * (float) Math.PI / 180.0F, -0.3F, 0.3F);
         head.zRot = (float)Math.sin(s.ageInTicks * 0.05) * 0.08F;

         for (int side : new int[]{-1, 1}) {
            r.getChild("leg" + side).xRot = (float)Math.cos(walk + (side < 0 ? 0.0 : Math.PI)) * speed * 0.8F;
            ModelPart arm = r.getChild("arm" + side);
            arm.xRot = (float)Math.cos(walk + (side < 0 ? Math.PI : 0.0)) * speed * 0.55F + (float)Math.sin(s.ageInTicks * 0.07 + side) * 0.05F;
            arm.zRot = arm.zRot + -side * (float)Math.sin(s.ageInTicks * 0.09) * 0.04F;
         }
      }
   }

   private static final class Renderer extends MobRenderer<LimboFlashbang, LivingEntityRenderState, FlashbangClient.Model> {
      Renderer(Context c) {
         super(c, new FlashbangClient.Model(), 0.3F);
      }

      public LivingEntityRenderState createRenderState() {
         return new LivingEntityRenderState();
      }

      public ResourceLocation getTextureLocation(LivingEntityRenderState s) {
         return Limbo.id("textures/entity/limbo_flashbang.png");
      }
   }
}
