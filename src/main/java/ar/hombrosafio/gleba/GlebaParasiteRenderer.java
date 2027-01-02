package ar.hombrosafio.gleba;

import ar.hombrosafio.space.Spaceflight;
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
import net.minecraft.resources.ResourceLocation;

public final class GlebaParasiteRenderer extends MobRenderer<GlebaParasite, GlebaParasiteRenderer.State, GlebaParasiteRenderer.Model> {
   private final int variant;

   public GlebaParasiteRenderer(Context c, int variant) {
      super(c, new GlebaParasiteRenderer.Model(variant), variant == 2 ? 0.18F : (variant == 3 ? 0.6F : 0.35F));
      this.variant = variant;
   }

   public GlebaParasiteRenderer.State createRenderState() {
      return new GlebaParasiteRenderer.State();
   }

   public void extractRenderState(GlebaParasite e, GlebaParasiteRenderer.State s, float partial) {
      super.extractRenderState(e, s, partial);
      s.bite = Math.max(0.0F, e.biteTicks() - partial) / 12.0F;
      s.movement = (float)Math.min(1.0, e.getDeltaMovement().length() * 4.0);
      s.climbing = e.onClimbable();
   }

   public ResourceLocation getTextureLocation(GlebaParasiteRenderer.State s) {
      return Spaceflight.id("textures/entity/" + switch (this.variant) {
         case 0 -> "gleba_flesh_worm";
         case 1 -> "gleba_flying_parasite";
         case 2 -> "gleba_brain_tick";
         default -> "gleba_water_parasite";
      } + ".png");
   }

   public static final class Model extends EntityModel<GlebaParasiteRenderer.State> {
      private final int variant;

      Model(int variant) {
         super(layer(variant).bakeRoot());
         this.variant = variant;
      }

      private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
         return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
      }

      private static void fang(PartDefinition parent, String name, float x, float y, float z, float pitch, float roll) {
         PartDefinition fang = parent.addOrReplaceChild(
            name, box(128, 128, -0.65F, 0.0F, -0.65F, 1.3F, 2.5F, 1.3F), PartPose.offsetAndRotation(x, y, z, pitch, 0.0F, roll)
         );
         fang.addOrReplaceChild("point", box(140, 128, -0.35F, 0.0F, -0.35F, 0.7F, 1.8F, 0.7F), PartPose.offset(0.0F, 2.2F, 0.0F));
      }

      public static LayerDefinition layer(int variant) {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition root = mesh.getRoot();
         if (variant == 0) {
            worm(root);
         } else if (variant == 1) {
            fly(root);
         } else if (variant == 2) {
            tick(root);
         } else {
            octopus(root);
         }

         return LayerDefinition.create(mesh, 256, 256);
      }

      private static void worm(PartDefinition root) {
         PartDefinition parent = root;

         for (int i = 0; i < 7; i++) {
            float w = 7.5F - Math.abs(i - 2) * 0.65F;
            float h = 4.0F - Math.abs(i - 2) * 0.2F;
            PartDefinition part = parent.addOrReplaceChild(
               "segment" + i, box(0, 0, -w / 2.0F, -h, 0.0F, w, h, 3.6F), PartPose.offset(0.0F, i == 0 ? 24.0F : 0.0F, i == 0 ? -11.0F : 3.1F)
            );
            part.addOrReplaceChild("ridge", box(0, 128, -w / 2.0F - 0.25F, -h - 0.2F, 0.3F, w + 0.5F, 0.8F, 0.8F), PartPose.ZERO);
            if (i == 0) {
               part.addOrReplaceChild("mouth", box(128, 0, -2.4F, -3.3F, -0.7F, 4.8F, 2.8F, 1.0F), PartPose.ZERO);

               for (int side : new int[]{-1, 1}) {
                  fang(part, "fang" + side, side * 2.2F, -3.0F, -0.8F, 0.35F, side * 0.7F);
               }
            }

            parent = part;
         }
      }

      private static void fly(PartDefinition root) {
         PartDefinition body = root.addOrReplaceChild("body", box(0, 0, -3.5F, -3.0F, -4.0F, 7.0F, 6.0F, 8.0F), PartPose.offset(0.0F, 15.0F, 0.0F));
         body.addOrReplaceChild("abdomen", box(0, 128, -2.7F, -2.0F, 3.0F, 5.4F, 4.5F, 6.0F), PartPose.ZERO);
         body.addOrReplaceChild("head", box(0, 0, -3.0F, -2.5F, -7.0F, 6.0F, 5.0F, 4.0F), PartPose.ZERO);

         for (int side : new int[]{-1, 1}) {
            body.addOrReplaceChild("eye" + side, box(128, 0, -0.8F, -1.0F, -0.6F, 1.6F, 2.0F, 1.2F), PartPose.offset(side * 2.1F, -0.6F, -7.1F));
            fang(body, "mandible" + side, side * 1.8F, 1.0F, -7.0F, -0.55F, side * 0.4F);
            PartDefinition wing = body.addOrReplaceChild(
               "wing" + side,
               box(0, 128, side < 0 ? -11.0F : 0.0F, -0.2F, -5.0F, 11.0F, 0.4F, 9.0F),
               PartPose.offsetAndRotation(side * 3, -2.0F, 0.0F, 0.0F, side * 0.15F, side * 0.15F)
            );
            wing.addOrReplaceChild("leading_bone", box(128, 128, side < 0 ? -12.0F : 0.0F, -0.5F, -5.2F, 12.0F, 1.0F, 1.0F), PartPose.ZERO);
            wing.addOrReplaceChild(
               "tip",
               box(0, 128, side < 0 ? -8.0F : 0.0F, -0.2F, -3.0F, 8.0F, 0.4F, 5.0F),
               PartPose.offsetAndRotation(side * 10, 0.0F, 0.0F, 0.0F, side * 0.25F, 0.0F)
            );
         }

         for (int i = 0; i < 6; i++) {
            PartDefinition leg = body.addOrReplaceChild(
               "leg" + i,
               box(0, 128, -0.6F, 0.0F, -0.6F, 1.2F, 4.0F, 1.2F),
               PartPose.offsetAndRotation(i % 2 == 0 ? -2.7F : 2.7F, 2.0F, -2 + i / 2 * 2, 0.0F, 0.0F, i % 2 == 0 ? 0.35F : -0.35F)
            );
            leg.addOrReplaceChild("hook", box(128, 128, -0.4F, 0.0F, -1.5F, 0.8F, 2.5F, 1.0F), PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, -0.6F, 0.0F, 0.0F));
         }
      }

      private static void tick(PartDefinition root) {
         PartDefinition body = root.addOrReplaceChild("body", box(0, 0, -3.8F, -3.7F, -4.0F, 7.6F, 3.7F, 8.0F), PartPose.offset(0.0F, 23.0F, 0.0F));
         body.addOrReplaceChild("abdomen", box(0, 0, -3.0F, -4.5F, 1.5F, 6.0F, 2.0F, 4.0F), PartPose.ZERO);
         body.addOrReplaceChild("belly", box(0, 128, -2.8F, -0.5F, -3.0F, 5.6F, 1.2F, 6.0F), PartPose.ZERO);
         body.addOrReplaceChild("mouth", box(128, 0, -1.3F, -1.5F, -4.8F, 2.6F, 1.8F, 1.0F), PartPose.ZERO);

         for (int side : new int[]{-1, 1}) {
            fang(body, "fang" + side, side * 1.2F, -1.5F, -4.5F, -1.1F, side * 0.3F);
         }

         for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            float yaw = side * (0.65F - i / 2 * 0.38F);
            PartDefinition leg = body.addOrReplaceChild(
               "leg" + i,
               box(0, 128, side < 0 ? -3.2F : 0.0F, -0.4F, -0.4F, 3.2F, 0.8F, 0.8F),
               PartPose.offsetAndRotation(side * 3, -1.1F, -3 + i / 2 * 2, 0.0F, yaw, side * -0.15F)
            );
            leg.addOrReplaceChild(
               "tip",
               box(128, 128, side < 0 ? -2.4F : 0.0F, -0.3F, -0.3F, 2.4F, 0.6F, 0.6F),
               PartPose.offsetAndRotation(side * 3, 0.0F, 0.0F, 0.0F, 0.0F, side * 0.45F)
            );
         }
      }

      private static void octopus(PartDefinition root) {
         PartDefinition body = root.addOrReplaceChild("body", box(0, 0, -8.0F, -8.0F, -6.5F, 16.0F, 11.0F, 14.0F), PartPose.offset(0.0F, 15.0F, 0.0F));
         body.addOrReplaceChild("crown", box(0, 0, -6.0F, -10.0F, -5.0F, 12.0F, 3.0F, 11.0F), PartPose.ZERO);
         body.addOrReplaceChild("neck", box(0, 128, -6.0F, 2.0F, -5.0F, 12.0F, 3.0F, 11.0F), PartPose.ZERO);
         body.addOrReplaceChild("mouth", box(128, 0, -5.5F, -3.5F, -7.1F, 11.0F, 7.0F, 1.0F), PartPose.ZERO);
         PartDefinition jaw = body.addOrReplaceChild("jaw", box(0, 128, -6.0F, -0.8F, -2.0F, 12.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 3.0F, -6.0F));

         for (int i = 0; i < 5; i++) {
            fang(body, "upper_tooth" + i, -4 + i * 2, -4.0F, -7.8F, -0.12F, (i - 2) * 0.07F);
            fang(jaw, "lower_tooth" + i, -4 + i * 2, -0.5F, -1.8F, 3.2615926F, (i - 2) * -0.07F);
         }

         for (int side : new int[]{-1, 1}) {
            body.addOrReplaceChild("eye_socket" + side, box(128, 0, -1.3F, -1.0F, -0.6F, 2.6F, 2.0F, 1.0F), PartPose.offset(side * 5.8F, -4.0F, -6.7F));
            body.addOrReplaceChild("eye_glint" + side, box(128, 128, -0.3F, -0.4F, -0.3F, 0.6F, 0.8F, 0.6F), PartPose.offset(side * 5.7F, -4.0F, -7.2F));
         }

         for (int i = 0; i < 8; i++) {
            float a = (float)(i * Math.PI / 4.0);
            float x = (float)Math.sin(a) * 5.5F;
            float z = (float)Math.cos(a) * 5.0F;
            PartDefinition arm = body.addOrReplaceChild(
               "arm" + i,
               box(0, 128, -1.8F, 0.0F, -1.8F, 3.6F, 4.5F, 3.6F),
               PartPose.offsetAndRotation(x, 3.0F, z, 0.28F * (float)Math.cos(a), 0.0F, -0.28F * (float)Math.sin(a))
            );
            PartDefinition mid = arm.addOrReplaceChild(
               "mid", box(0, 128, -1.4F, 0.0F, -1.4F, 2.8F, 4.0F, 2.8F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.25F, 0.0F, 0.0F)
            );
            PartDefinition tip = mid.addOrReplaceChild(
               "tip", box(0, 128, -0.9F, 0.0F, -0.9F, 1.8F, 3.2F, 1.8F), PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, 0.7F, 0.0F, 0.0F)
            );

            for (int n = 0; n < 2; n++) {
               mid.addOrReplaceChild("sucker" + n, box(128, 128, -0.65F, -0.45F, -0.25F, 1.3F, 0.9F, 0.5F), PartPose.offset(0.0F, 1.0F + n * 1.7F, -1.55F));
            }

            tip.addOrReplaceChild("sucker", box(128, 128, -0.45F, 0.0F, -0.25F, 0.9F, 0.7F, 0.5F), PartPose.offset(0.0F, 1.0F, -1.1F));
         }
      }

      public void setupAnim(GlebaParasiteRenderer.State s) {
         super.setupAnim(s);
         float bite = (float)Math.sin(Math.min(1.0F, s.bite) * Math.PI);
         float phase = s.ageInTicks * 0.18F;
         if (this.variant == 0) {
            ModelPart part = this.root().getChild("segment0");

            for (int i = 0; i < 7; i++) {
               part.yRot = part.yRot + (float)Math.sin(s.walkAnimationPos * 1.8F - i * 0.7F) * (0.02F + s.walkAnimationSpeed * 0.16F);
               part.zRot = part.zRot + (float)Math.sin(phase - i * 0.5F) * 0.025F;
               if (i < 6) {
                  part = part.getChild("segment" + (i + 1));
               }
            }

            this.root().getChild("segment0").xRot -= bite * 0.35F;
         } else if (this.variant == 1) {
            ModelPart body = this.root().getChild("body");
            body.y = body.y + (float)Math.sin(phase) * 0.6F;

            for (int side : new int[]{-1, 1}) {
               ModelPart var19 = body.getChild("wing" + side);
               var19.zRot = var19.zRot + side * (float)Math.sin(s.ageInTicks * 1.15) * (0.7F + s.movement * 0.25F);
            }

            for (int i = 0; i < 6; i++) {
               ModelPart var20 = body.getChild("leg" + i);
               var20.xRot = var20.xRot + (float)Math.sin(phase + i) * 0.15F;
            }

            body.xRot -= bite * 0.3F;
         } else if (this.variant == 2) {
            ModelPart body = this.root().getChild("body");
            if (s.climbing) {
               body.xRot -= 0.4F;
            }

            for (int i = 0; i < 8; i++) {
               ModelPart leg = body.getChild("leg" + i);
               leg.yRot = leg.yRot + (float)Math.sin(s.walkAnimationPos * 3.0F + i * 0.85F) * s.walkAnimationSpeed * 0.65F;
               leg.zRot = leg.zRot + (float)Math.cos(s.walkAnimationPos * 3.0F + i * 0.85F) * s.walkAnimationSpeed * 0.35F;
            }

            body.xRot -= bite * 0.2F;
         } else {
            ModelPart body = this.root().getChild("body");
            body.xRot = s.isInWater ? s.xRot * (float) Math.PI / 180.0F * 0.35F : 0.0F;
            body.y = body.y + (float)Math.sin(phase) * 0.35F;
            body.getChild("jaw").xRot += 0.1F + bite * 0.7F;
            body.getChild("crown").yScale = 1.0F + (float)Math.sin(phase) * 0.035F;

            for (int i = 0; i < 8; i++) {
               ModelPart arm = body.getChild("arm" + i);
               float wave = (float)Math.sin(phase - i * 0.65F);
               arm.xRot = arm.xRot + (wave * (0.15F + s.movement * 0.2F) + bite * 0.18F);
               arm.zRot = arm.zRot + (float)Math.cos(phase - i * 0.65F) * 0.18F;
               ModelPart var22 = arm.getChild("mid");
               var22.xRot = var22.xRot + (float)Math.sin(phase - i * 0.65F - 0.8F) * 0.32F;
               var22 = arm.getChild("mid").getChild("tip");
               var22.xRot = var22.xRot + (float)Math.sin(phase - i * 0.65F - 1.6F) * 0.38F;
            }
         }
      }
   }

   public static final class State extends LivingEntityRenderState {
      public float bite;
      public float movement;
      public boolean climbing;
   }
}
