package ar.hombrosafio.space;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.space.ThalassaAnimals.Kind;
import ar.hombrosafio.space.ThalassaAnimals.SeaBeast;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import ar.hombrosafio.compat.cliente.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import ar.hombrosafio.compat.cliente.SubmitNodeCollector;
import ar.hombrosafio.compat.cliente.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.RenderLayer;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import ar.hombrosafio.compat.cliente.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;

public final class ThalassaAnimalsClient {
   private static final ResourceLocation TEXTURE = Spaceflight.id("textures/entity/thalassa_sea_life.png");
   private static final ResourceLocation GLOW = Spaceflight.id("textures/entity/thalassa_sea_life_glow.png");
   private static final int HIDE = 0;
   private static final int BELLY = 1;
   private static final int LIGHT = 2;
   private static final int MEMBRANE = 3;

   private ThalassaAnimalsClient() {
   }

   public static void register() {
      EntityRendererRegistry.register(
         (EntityType)ThalassaAnimals.TYPES.get(Kind.JELLYFISH), c -> new ThalassaAnimalsClient.Renderer(c, new ThalassaAnimalsClient.JellyfishModel(), 0.2F)
      );
      EntityRendererRegistry.register(
         (EntityType)ThalassaAnimals.TYPES.get(Kind.MANTA), c -> new ThalassaAnimalsClient.Renderer(c, new ThalassaAnimalsClient.MantaModel(), 0.6F)
      );
      EntityRendererRegistry.register(
         (EntityType)ThalassaAnimals.TYPES.get(Kind.LANTERNFISH),
         c -> new ThalassaAnimalsClient.Renderer(c, new ThalassaAnimalsClient.LanternfishModel(), 0.15F)
      );
      EntityRendererRegistry.register(
         (EntityType)ThalassaAnimals.TYPES.get(Kind.WHALE), c -> new ThalassaAnimalsClient.Renderer(c, new ThalassaAnimalsClient.WhaleModel(), 1.4F)
      );
   }

   private static CubeListBuilder box(int tile, float x, float y, float z, float w, float h, float d) {
      float s = Math.max(1.0F, Math.max(2.0F * (w + d) / 32.0F, (h + d) / 32.0F));
      return CubeListBuilder.create().texOffs(tile % 2 * 32, tile / 2 * 32).addBox(x, y, z, w, h, d, CubeDeformation.NONE, s, s);
   }

   private static LayerDefinition sheet(MeshDefinition mesh) {
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static final class GlowLayer extends RenderLayer<ThalassaAnimalsClient.State, EntityModel<ThalassaAnimalsClient.State>> {
      GlowLayer(RenderLayerParent<ThalassaAnimalsClient.State, EntityModel<ThalassaAnimalsClient.State>> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector n, int light, ThalassaAnimalsClient.State s, float yRot, float xRot) {
         n.order(1)
            .submitModel(
               this.getParentModel(), s, pose, RenderTypes.eyes(ThalassaAnimalsClient.GLOW), light, OverlayTexture.NO_OVERLAY, -1, null, s.outlineColor
            );
      }
   }

   static final class JellyfishModel extends EntityModel<ThalassaAnimalsClient.State> {
      private final ModelPart bell;
      private final ModelPart[] tentacles = new ModelPart[8];

      JellyfishModel() {
         super(layer().bakeRoot(), RenderTypes::entityTranslucent);
         this.bell = this.root().getChild("bell");

         for (int i = 0; i < 8; i++) {
            this.tentacles[i] = this.root().getChild("tentacle" + i);
         }
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition r = mesh.getRoot();
         PartDefinition bell = r.addOrReplaceChild("bell", CubeListBuilder.create(), PartPose.offset(0.0F, 12.0F, 0.0F));
         bell.addOrReplaceChild("dome", ThalassaAnimalsClient.box(3, -4.5F, -6.0F, -4.5F, 9.0F, 6.0F, 9.0F), PartPose.ZERO);
         bell.addOrReplaceChild("cap", ThalassaAnimalsClient.box(3, -3.0F, -7.5F, -3.0F, 6.0F, 1.5F, 6.0F), PartPose.ZERO);
         bell.addOrReplaceChild("core", ThalassaAnimalsClient.box(2, -2.0F, -4.5F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.ZERO);
         bell.addOrReplaceChild("rim", ThalassaAnimalsClient.box(2, -5.0F, -0.5F, -5.0F, 10.0F, 1.0F, 10.0F), PartPose.ZERO);

         for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0;
            float x = (float)Math.cos(a) * 3.4F;
            float z = (float)Math.sin(a) * 3.4F;
            r.addOrReplaceChild(
               "tentacle" + i, ThalassaAnimalsClient.box(i % 2 == 0 ? 2 : 3, -0.4F, 0.0F, -0.4F, 0.8F, 7 + i % 3 * 2, 0.8F), PartPose.offset(x, 12.5F, z)
            );
         }

         return ThalassaAnimalsClient.sheet(mesh);
      }

      public void setupAnim(ThalassaAnimalsClient.State s) {
         super.setupAnim(s);
         float beat = Mth.sin(s.ageInTicks * 0.185F);
         this.bell.yScale = 1.0F + beat * 0.12F;
         this.bell.xScale = this.bell.zScale = 1.0F - beat * 0.07F;

         for (int i = 0; i < 8; i++) {
            this.tentacles[i].xRot = Mth.sin(s.ageInTicks * 0.09F + i) * 0.22F;
            this.tentacles[i].zRot = Mth.cos(s.ageInTicks * 0.08F + i * 1.3F) * 0.22F;
         }
      }
   }

   static final class LanternfishModel extends EntityModel<ThalassaAnimalsClient.State> {
      private final ModelPart tail;
      private final ModelPart lure;

      LanternfishModel() {
         super(layer().bakeRoot(), RenderTypes::entityCutout);
         ModelPart b = this.root().getChild("body");
         this.tail = b.getChild("tail");
         this.lure = b.getChild("lure");
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition b = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 21.5F, 0.0F));
         b.addOrReplaceChild("trunk", ThalassaAnimalsClient.box(0, -1.5F, -2.0F, -4.0F, 3.0F, 3.5F, 7.0F), PartPose.ZERO);
         b.addOrReplaceChild("jaw", ThalassaAnimalsClient.box(1, -1.2F, 1.0F, -4.4F, 2.4F, 0.8F, 4.0F), PartPose.ZERO);

         for (int side : new int[]{-1, 1}) {
            b.addOrReplaceChild("eye" + side, ThalassaAnimalsClient.box(2, side < 0 ? -1.7F : 1.1F, -1.4F, -3.6F, 0.6F, 1.3F, 1.3F), PartPose.ZERO);

            for (int i = 0; i < 3; i++) {
               b.addOrReplaceChild(
                  "dot" + side + i, ThalassaAnimalsClient.box(2, side < 0 ? -1.65F : 1.25F, 0.6F, -1.5F + i * 1.6F, 0.4F, 0.5F, 0.6F), PartPose.ZERO
               );
            }

            b.addOrReplaceChild(
               "fin" + side,
               ThalassaAnimalsClient.box(0, -0.2F, -0.5F, 0.0F, 0.4F, 1.5F, 2.0F),
               PartPose.offsetAndRotation(side * 1.5F, 0.8F, -1.5F, 0.4F, 0.0F, side * 0.6F)
            );
         }

         b.addOrReplaceChild("dorsal", ThalassaAnimalsClient.box(0, -0.25F, -3.2F, -1.0F, 0.5F, 1.4F, 3.0F), PartPose.ZERO);
         PartDefinition tail = b.addOrReplaceChild(
            "tail", ThalassaAnimalsClient.box(0, -0.3F, -1.8F, 0.0F, 0.6F, 3.6F, 3.0F), PartPose.offset(0.0F, 0.0F, 3.0F)
         );
         tail.addOrReplaceChild("tip", ThalassaAnimalsClient.box(2, -0.2F, -0.3F, 2.6F, 0.4F, 0.6F, 0.6F), PartPose.ZERO);
         PartDefinition lure = b.addOrReplaceChild(
            "lure", ThalassaAnimalsClient.box(0, -0.2F, -3.0F, -0.2F, 0.4F, 3.0F, 0.4F), PartPose.offsetAndRotation(0.0F, -2.0F, -3.0F, -0.6F, 0.0F, 0.0F)
         );
         lure.addOrReplaceChild("bulb", ThalassaAnimalsClient.box(2, -0.7F, -4.2F, -0.7F, 1.4F, 1.4F, 1.4F), PartPose.ZERO);
         return ThalassaAnimalsClient.sheet(mesh);
      }

      public void setupAnim(ThalassaAnimalsClient.State s) {
         super.setupAnim(s);
         this.tail.yRot = Mth.sin(s.ageInTicks * 0.6F) * 0.55F;
         this.lure.xRot = -0.6F + Mth.sin(s.ageInTicks * 0.15F) * 0.12F;
      }
   }

   static final class MantaModel extends EntityModel<ThalassaAnimalsClient.State> {
      private final ModelPart left;
      private final ModelPart right;
      private final ModelPart leftTip;
      private final ModelPart rightTip;
      private final ModelPart tail;

      MantaModel() {
         super(layer().bakeRoot(), RenderTypes::entityCutout);
         ModelPart b = this.root().getChild("body");
         this.left = b.getChild("left");
         this.right = b.getChild("right");
         this.leftTip = this.left.getChild("tip");
         this.rightTip = this.right.getChild("tip");
         this.tail = b.getChild("tail");
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition b = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 21.0F, 0.0F));
         b.addOrReplaceChild("back", ThalassaAnimalsClient.box(0, -4.0F, -2.0F, -8.0F, 8.0F, 3.0F, 15.0F), PartPose.ZERO);
         b.addOrReplaceChild("belly", ThalassaAnimalsClient.box(1, -3.5F, 1.0F, -7.0F, 7.0F, 0.8F, 13.0F), PartPose.ZERO);

         for (int side : new int[]{-1, 1}) {
            PartDefinition wing = b.addOrReplaceChild(
               side < 0 ? "left" : "right",
               ThalassaAnimalsClient.box(0, side < 0 ? -10.0F : 0.0F, -0.6F, -6.0F, 10.0F, 1.4F, 11.0F),
               PartPose.offset(side * 4, 0.0F, 0.0F)
            );
            wing.addOrReplaceChild("spot", ThalassaAnimalsClient.box(2, side < 0 ? -7.0F : 3.0F, -0.8F, -3.0F, 2.0F, 0.4F, 2.0F), PartPose.ZERO);
            wing.addOrReplaceChild("spot2", ThalassaAnimalsClient.box(2, side < 0 ? -4.0F : 1.5F, -0.8F, 1.0F, 2.5F, 0.4F, 2.5F), PartPose.ZERO);
            wing.addOrReplaceChild(
               "tip", ThalassaAnimalsClient.box(0, side < 0 ? -6.0F : 0.0F, -0.4F, -4.0F, 6.0F, 1.0F, 6.0F), PartPose.offset(side * 10, 0.0F, 0.0F)
            );
            b.addOrReplaceChild(
               "horn" + side,
               ThalassaAnimalsClient.box(0, -0.7F, -0.6F, -3.5F, 1.4F, 1.2F, 3.5F),
               PartPose.offsetAndRotation(side * 2.8F, 0.0F, -8.0F, 0.0F, side * -0.25F, 0.0F)
            );
            b.addOrReplaceChild("eye" + side, ThalassaAnimalsClient.box(2, side < 0 ? -4.3F : 3.6F, -1.5F, -6.5F, 0.7F, 1.0F, 1.4F), PartPose.ZERO);
         }

         b.addOrReplaceChild("ridge", ThalassaAnimalsClient.box(2, -0.5F, -2.4F, -6.0F, 1.0F, 0.5F, 11.0F), PartPose.ZERO);
         b.addOrReplaceChild("tail", ThalassaAnimalsClient.box(0, -0.4F, -0.4F, 0.0F, 0.8F, 0.8F, 16.0F), PartPose.offset(0.0F, 0.0F, 7.0F));
         return ThalassaAnimalsClient.sheet(mesh);
      }

      public void setupAnim(ThalassaAnimalsClient.State s) {
         super.setupAnim(s);
         float flap = Mth.sin(s.ageInTicks * 0.13F);
         this.left.zRot = flap * 0.42F;
         this.right.zRot = -flap * 0.42F;
         this.leftTip.zRot = Mth.sin(s.ageInTicks * 0.13F - 0.9F) * 0.4F;
         this.rightTip.zRot = -this.leftTip.zRot;
         this.tail.yRot = Mth.sin(s.ageInTicks * 0.07F) * 0.25F;
         this.tail.xRot = -0.06F + Mth.cos(s.ageInTicks * 0.13F) * 0.05F;
      }
   }

   private static final class Renderer extends MobRenderer<SeaBeast, ThalassaAnimalsClient.State, EntityModel<ThalassaAnimalsClient.State>> {
      Renderer(Context c, EntityModel<ThalassaAnimalsClient.State> model, float shadow) {
         super(c, model, shadow);
         this.addLayer(new ThalassaAnimalsClient.GlowLayer(this));
      }

      public ThalassaAnimalsClient.State createRenderState() {
         return new ThalassaAnimalsClient.State();
      }

      public void extractRenderState(SeaBeast e, ThalassaAnimalsClient.State s, float partial) {
         super.extractRenderState(e, s, partial);
         s.pitch = C.getXRot(e, partial);
      }

      public ResourceLocation getTextureLocation(ThalassaAnimalsClient.State s) {
         return ThalassaAnimalsClient.TEXTURE;
      }

      protected int getBlockLightLevel(SeaBeast e, BlockPos pos) {
         return Math.max(11, super.getBlockLightLevel(e, pos));
      }

      protected void setupRotations(ThalassaAnimalsClient.State s, PoseStack pose, float bodyRot, float scale) {
         super.setupRotations(s, pose, bodyRot, scale);
         pose.translate(0.0F, s.boundingBoxHeight * 0.5F, 0.0F);
         C.rotateDegrees(pose, Axis.XP, s.pitch);
         pose.translate(0.0F, -s.boundingBoxHeight * 0.5F, 0.0F);
      }
   }

   static final class State extends LivingEntityRenderState {
      float pitch;
   }

   static final class WhaleModel extends EntityModel<ThalassaAnimalsClient.State> {
      private final ModelPart tail;
      private final ModelPart flukes;
      private final ModelPart left;
      private final ModelPart right;

      WhaleModel() {
         super(layer().bakeRoot(), RenderTypes::entityCutout);
         ModelPart b = this.root().getChild("body");
         this.tail = b.getChild("tail");
         this.flukes = this.tail.getChild("flukes");
         this.left = b.getChild("flipper-1");
         this.right = b.getChild("flipper1");
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition b = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 8.0F, 0.0F));
         b.addOrReplaceChild("trunk", ThalassaAnimalsClient.box(0, -13.0F, -13.0F, -24.0F, 26.0F, 26.0F, 40.0F), PartPose.ZERO);
         b.addOrReplaceChild("head", ThalassaAnimalsClient.box(0, -11.0F, -11.0F, -38.0F, 22.0F, 21.0F, 14.0F), PartPose.ZERO);
         b.addOrReplaceChild("snout", ThalassaAnimalsClient.box(0, -8.0F, -8.0F, -44.0F, 16.0F, 15.0F, 6.0F), PartPose.ZERO);
         b.addOrReplaceChild("throat", ThalassaAnimalsClient.box(1, -10.0F, 10.0F, -42.0F, 20.0F, 3.0F, 46.0F), PartPose.ZERO);

         for (int side : new int[]{-1, 1}) {
            b.addOrReplaceChild("eye" + side, ThalassaAnimalsClient.box(2, side < 0 ? -11.4F : 10.6F, -2.0F, -33.0F, 0.8F, 2.5F, 3.0F), PartPose.ZERO);
            b.addOrReplaceChild("stripe" + side, ThalassaAnimalsClient.box(2, side < 0 ? -13.4F : 12.6F, -6.0F, -20.0F, 0.8F, 1.5F, 34.0F), PartPose.ZERO);
            b.addOrReplaceChild("stripe_low" + side, ThalassaAnimalsClient.box(2, side < 0 ? -13.4F : 12.6F, 3.0F, -14.0F, 0.8F, 1.0F, 24.0F), PartPose.ZERO);
            b.addOrReplaceChild(
               "flipper" + side,
               ThalassaAnimalsClient.box(0, side < 0 ? -16.0F : 0.0F, -1.5F, -5.0F, 16.0F, 3.0F, 10.0F),
               PartPose.offsetAndRotation(side * 12, 8.0F, -16.0F, 0.0F, side * -0.35F, side * 0.35F)
            );
         }

         b.addOrReplaceChild("dorsal", ThalassaAnimalsClient.box(0, -1.5F, -18.0F, 2.0F, 3.0F, 6.0F, 10.0F), PartPose.ZERO);
         b.addOrReplaceChild("spine", ThalassaAnimalsClient.box(2, -0.8F, -13.6F, -20.0F, 1.6F, 0.8F, 30.0F), PartPose.ZERO);
         PartDefinition tail = b.addOrReplaceChild(
            "tail", ThalassaAnimalsClient.box(0, -8.0F, -8.0F, 0.0F, 16.0F, 16.0F, 22.0F), PartPose.offset(0.0F, 0.0F, 16.0F)
         );
         tail.addOrReplaceChild("tail_end", ThalassaAnimalsClient.box(0, -5.0F, -5.0F, 20.0F, 10.0F, 10.0F, 10.0F), PartPose.ZERO);
         tail.addOrReplaceChild("flukes", ThalassaAnimalsClient.box(0, -20.0F, -1.5F, 0.0F, 40.0F, 3.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 28.0F));
         return LayerDefinition.create(mesh, 64, 64);
      }

      public void setupAnim(ThalassaAnimalsClient.State s) {
         super.setupAnim(s);
         float swim = Mth.sin(s.ageInTicks * 0.06F);
         this.tail.xRot = swim * 0.16F;
         this.flukes.xRot = Mth.sin(s.ageInTicks * 0.06F - 0.8F) * 0.3F;
         this.left.zRot = -0.35F + swim * 0.12F;
         this.right.zRot = 0.35F - swim * 0.12F;
      }
   }
}
