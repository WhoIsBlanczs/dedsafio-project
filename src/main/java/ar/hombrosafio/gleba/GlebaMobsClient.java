package ar.hombrosafio.gleba;

import ar.hombrosafio.space.Spaceflight;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public final class GlebaMobsClient {
   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(FluidHallucinationPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         Minecraft mc = context.client();
         if (mc.player != null && mc.player.isAlive() && (mc.gui.screen() == null || mc.gui.screen() instanceof FluidHallucinationScreen)) {
            mc.gui.setScreen(new FluidHallucinationScreen());
         }
      }));
      EntityRendererRegistry.register(GlebaMobs.CREEPER, c -> new CreeperRenderer(c) {
         public ResourceLocation getTextureLocation(CreeperRenderState s) {
            return GlebaMobsClient.texture("yellow_creeper");
         }
      });
      EntityRendererRegistry.register(GlebaMobs.NAUTILUS, GlebaMobsClient.NautilusRenderer::new);
      EntityRendererRegistry.register(GlebaMobs.HEADCRAB, GlebaMobsClient.HeadcrabRenderer::new);
      EntityRendererRegistry.register(GlebaMobs.RED_BRAIN, c -> new GlebaMobsClient.HeadcrabRenderer(c, true));
      EntityRendererRegistry.register(GlebaMobs.WORM, c -> new GlebaParasiteRenderer(c, 0));
      EntityRendererRegistry.register(GlebaMobs.FLYING_PARASITE, c -> new GlebaParasiteRenderer(c, 1));
      EntityRendererRegistry.register(GlebaMobs.TICK, c -> new GlebaParasiteRenderer(c, 2));
      EntityRendererRegistry.register(GlebaMobs.WATER_PARASITE, c -> new GlebaParasiteRenderer(c, 3));
   }

   private static ResourceLocation texture(String name) {
      return Spaceflight.id("textures/entity/" + name + ".png");
   }

   private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
      return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
   }

   private GlebaMobsClient() {
   }

   public static final class HeadcrabModel extends EntityModel<LivingEntityRenderState> {
      private final ModelPart[] legs = new ModelPart[8];
      private final boolean red;

      public HeadcrabModel() {
         this(false);
      }

      public HeadcrabModel(boolean red) {
         super(layer(red).bakeRoot());
         this.red = red;
         ModelPart body = this.root().getChild("body");

         for (int i = 0; i < 8; i++) {
            this.legs[i] = body.getChild("leg" + i);
         }
      }

      public static LayerDefinition layer() {
         return layer(false);
      }

      private static LayerDefinition layer(boolean red) {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 15.0F, 0.0F));
         if (red) {
            PartDefinition brain = body.addOrReplaceChild("carapace", CubeListBuilder.create(), PartPose.ZERO);
            brain.addOrReplaceChild(
               "left_lobe",
               GlebaMobsClient.box(0, 0, -6.8F, -11.5F, -5.8F, 6.3F, 10.0F, 12.0F),
               PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.06F)
            );
            brain.addOrReplaceChild(
               "right_lobe",
               GlebaMobsClient.box(0, 0, 0.5F, -11.5F, -5.8F, 6.3F, 10.0F, 12.0F),
               PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.06F)
            );
            brain.addOrReplaceChild("frontal_lobe", GlebaMobsClient.box(0, 0, -5.5F, -8.0F, -7.1F, 11.0F, 6.0F, 2.0F), PartPose.ZERO);
         } else {
            body.addOrReplaceChild("carapace", GlebaMobsClient.box(0, 0, -7.0F, -11.0F, -6.0F, 14.0F, 11.0F, 12.0F), PartPose.ZERO);
         }

         body.addOrReplaceChild("top_ridge", GlebaMobsClient.box(26, 0, -5.0F, -12.0F, -5.0F, 10.0F, 2.0F, 10.0F), PartPose.ZERO);
         body.addOrReplaceChild("pov_roof", GlebaMobsClient.box(0, 64, -15.0F, -2.0F, -17.0F, 30.0F, 2.0F, 10.0F), PartPose.ZERO);
         body.addOrReplaceChild("underside", GlebaMobsClient.box(0, 64, -5.0F, -1.0F, -5.0F, 10.0F, 3.0F, 10.0F), PartPose.ZERO);
         body.addOrReplaceChild("mouth", GlebaMobsClient.box(96, 112, -3.0F, 1.0F, -4.0F, 6.0F, 2.0F, 6.0F), PartPose.ZERO);

         for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            int pair = i / 2;
            float yaw = side * (0.65F - pair * 0.42F);
            PartDefinition leg = body.addOrReplaceChild(
               "leg" + i,
               GlebaMobsClient.box(32, 64, side < 0 ? -10.0F : 0.0F, -1.5F, -1.5F, 10.0F, 3.0F, 3.0F),
               PartPose.offsetAndRotation(side * 5, 0.0F, -4.0F + pair * 2.6F, 0.0F, yaw, side * 0.25F)
            );
            PartDefinition lower = leg.addOrReplaceChild(
               "lower",
               GlebaMobsClient.box(60, 64, -1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F),
               PartPose.offsetAndRotation(side * 9, 0.0F, 0.0F, 0.0F, 0.0F, side * 0.35F)
            );
            lower.addOrReplaceChild("claw", GlebaMobsClient.box(96, 64, -2.0F, 5.0F, -3.0F, 4.0F, 2.0F, 5.0F), PartPose.ZERO);
         }

         return LayerDefinition.create(mesh, 128, 128);
      }

      public void setupAnim(LivingEntityRenderState s) {
         super.setupAnim(s);
         ModelPart body = this.root().getChild("body");
         boolean first = s instanceof GlebaMobsClient.HeadcrabState h && h.firstPerson;

         for (String name : new String[]{"carapace", "top_ridge", "underside", "mouth"}) {
            body.getChild(name).visible = !first;
         }

         body.getChild("pov_roof").visible = first;
         if (this.red) {
            float pulse = (float)Math.sin(s.ageInTicks * 0.2) * 0.025F;
            body.getChild("carapace").getChild("left_lobe").xScale = 1.0F + pulse;
            body.getChild("carapace").getChild("right_lobe").xScale = 1.0F - pulse;
         }

         if (first) {
            body.z -= 8.0F;
         }

         float movement = Math.min(1.0F, s.walkAnimationSpeed * 3.0F);
         float phase = s.walkAnimationPos * 1.8F;

         for (int i = 0; i < 8; i++) {
            this.legs[i].yRot = this.legs[i].yRot + (float)Math.sin(phase + i * 0.9) * 0.38F * movement;
            this.legs[i].zRot = this.legs[i].zRot + (float)Math.cos(phase + i * 0.9) * 0.22F * movement;
            ModelPart var13 = this.legs[i].getChild("lower");
            var13.xRot = var13.xRot + (float)Math.sin(s.ageInTicks * 0.1 + i) * 0.06F;
         }
      }
   }

   private static final class HeadcrabRenderer extends MobRenderer<GlebaHeadcrab, LivingEntityRenderState, GlebaMobsClient.HeadcrabModel> {
      HeadcrabRenderer(Context c) {
         this(c, false);
      }

      HeadcrabRenderer(Context c, boolean red) {
         super(c, new GlebaMobsClient.HeadcrabModel(red), 0.5F);
      }

      public LivingEntityRenderState createRenderState() {
         return new GlebaMobsClient.HeadcrabState();
      }

      protected void scale(LivingEntityRenderState state, PoseStack pose) {
         pose.scale(0.8F, 0.8F, 0.8F);
      }

      public void extractRenderState(GlebaHeadcrab e, LivingEntityRenderState state, float partial) {
         super.extractRenderState(e, state, partial);
         Minecraft mc = Minecraft.getInstance();
         ((GlebaMobsClient.HeadcrabState)state).firstPerson = mc.player != null
            && mc.getCameraEntity() == mc.player
            && mc.options.getCameraType().isFirstPerson()
            && e.hostEntityId() == mc.player.getId();
         ((GlebaMobsClient.HeadcrabState)state).red = e.getType() == GlebaMobs.RED_BRAIN;
      }

      public ResourceLocation getTextureLocation(LivingEntityRenderState s) {
         return GlebaMobsClient.texture(((GlebaMobsClient.HeadcrabState)s).red ? "gleba_red_brain" : "gleba_headcrab");
      }
   }

   private static final class HeadcrabState extends LivingEntityRenderState {
      boolean firstPerson;
      boolean red;
   }

   public static final class NautilusModel extends EntityModel<LivingEntityRenderState> {
      private final ModelPart body;
      private final ModelPart[] arms = new ModelPart[8];

      public NautilusModel() {
         super(layer().bakeRoot());
         this.body = this.root().getChild("body");

         for (int i = 0; i < 8; i++) {
            this.arms[i] = this.body.getChild("arm" + i);
         }
      }

      public static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition r = mesh.getRoot();
         PartDefinition body = r.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 14.0F, 0.0F));
         body.addOrReplaceChild("segment0", GlebaMobsClient.box(0, 0, -6.5F, -5.0F, -20.0F, 13.0F, 12.0F, 10.0F), PartPose.ZERO);
         body.addOrReplaceChild("segment1", GlebaMobsClient.box(0, 0, -8.5F, -9.0F, -10.0F, 17.0F, 16.0F, 13.0F), PartPose.ZERO);
         body.addOrReplaceChild("segment2", GlebaMobsClient.box(0, 0, -10.0F, -11.0F, 3.0F, 20.0F, 18.0F, 15.0F), PartPose.ZERO);

         for (int i = 0; i < 3; i++) {
            float z = i == 0 ? -15.0F : (i == 1 ? -3.5F : 10.5F);
            float top = i == 0 ? -5.0F : (i == 1 ? -9.0F : -11.0F);
            PartDefinition thorn = body.addOrReplaceChild(
               "dorsal_thorn" + i, GlebaMobsClient.box(80, 0, -0.4F, -3.0F, 0.0F, 0.8F, 3.0F, 0.8F), PartPose.offsetAndRotation(0.0F, top, z, 0.1F, 0.0F, 0.0F)
            );
            thorn.addOrReplaceChild(
               "point", GlebaMobsClient.box(80, 0, -0.15F, -1.8F, 0.0F, 0.3F, 1.8F, 0.3F), PartPose.offsetAndRotation(0.0F, -2.7F, 0.0F, -0.12F, 0.0F, 0.0F)
            );
         }

         for (int side : new int[]{-1, 1}) {
            body.addOrReplaceChild("eye" + side, GlebaMobsClient.box(112, 112, side < 0 ? -6.8F : 6.4F, 0.5F, -18.5F, 0.4F, 2.0F, 3.2F), PartPose.ZERO);

            for (int pair = 0; pair < 2; pair++) {
               PartDefinition hook = body.addOrReplaceChild(
                  "flank_hook" + side + "_" + pair,
                  GlebaMobsClient.box(80, 0, 0.0F, -1.1F, -1.2F, 3.2F, 2.2F, 2.4F),
                  PartPose.offsetAndRotation(side * (8.5F + pair * 1.5F), 1.0F, -4 + pair * 11, 0.0F, side < 0 ? 3.35F : -0.2F, side * 0.2F)
               );
               PartDefinition joint = hook.addOrReplaceChild(
                  "joint", GlebaMobsClient.box(80, 0, 0.0F, -0.65F, -0.7F, 2.4F, 1.3F, 1.4F), PartPose.offsetAndRotation(2.8F, 0.0F, 0.0F, 0.0F, 0.5F, -0.65F)
               );
               joint.addOrReplaceChild(
                  "tip", GlebaMobsClient.box(80, 0, 0.0F, -0.35F, -0.35F, 1.3F, 0.7F, 0.7F), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.2F, -0.5F)
               );
            }
         }

         body.addOrReplaceChild("tail_base", GlebaMobsClient.box(0, 64, -5.0F, -4.0F, 17.5F, 10.0F, 8.0F, 5.0F), PartPose.ZERO);

         for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            int pair = i / 2;
            float pitch = 0.55F - pair * 0.34F;
            PartDefinition arm = body.addOrReplaceChild(
               "arm" + i,
               GlebaMobsClient.box(0, 64, -1.7F, -1.3F, 0.0F, 3.4F, 2.6F, 9.0F),
               PartPose.offsetAndRotation(side * (2.0F + pair * 1.3F), -5.0F + pair * 3.2F, 18.0F, pitch, side * (0.18F + pair * 0.11F), 0.0F)
            );
            PartDefinition tip = arm.addOrReplaceChild(
               "tip",
               GlebaMobsClient.box(24, 82, -1.3F, -1.0F, 0.0F, 2.6F, 2.0F, 7.0F),
               PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, pitch > 0.0F ? 0.55F : -0.55F, side * 0.23F, 0.0F)
            );
            tip.addOrReplaceChild(
               "curl",
               GlebaMobsClient.box(40, 100, -0.6F, -0.6F, 0.0F, 1.2F, 1.2F, 4.5F),
               PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, pitch > 0.0F ? 0.65F : -0.65F, side * 0.15F, 0.0F)
            );
         }

         return LayerDefinition.create(mesh, 128, 128);
      }

      public void setupAnim(LivingEntityRenderState s) {
         super.setupAnim(s);
         this.body.y = (float)(this.body.y + Math.sin(s.ageInTicks * 0.09) * 1.1F);
         this.body.xRot = this.body.xRot + (float)Math.sin(s.ageInTicks * 0.055) * 0.045F;

         for (int i = 0; i < this.arms.length; i++) {
            this.arms[i].xRot = this.arms[i].xRot + (float)Math.sin(s.ageInTicks * 0.16 + i * 0.8) * 0.18F;
            this.arms[i].yRot = this.arms[i].yRot + (float)Math.cos(s.ageInTicks * 0.11 + i) * 0.12F;
            ModelPart var10000 = this.arms[i].getChild("tip");
            var10000.xRot = var10000.xRot + (float)Math.sin(s.ageInTicks * 0.16 + i * 0.8 - 0.8) * 0.23F;
         }
      }
   }

   private static final class NautilusRenderer extends MobRenderer<BloodNautilus, LivingEntityRenderState, GlebaMobsClient.NautilusModel> {
      NautilusRenderer(Context c) {
         super(c, new GlebaMobsClient.NautilusModel(), 0.7F);
      }

      public LivingEntityRenderState createRenderState() {
         return new LivingEntityRenderState();
      }

      public ResourceLocation getTextureLocation(LivingEntityRenderState s) {
         return GlebaMobsClient.texture("blood_nautilus");
      }
   }
}
