package ar.hombrosafio.limbo;

import ar.hombrosafio.limbo.client.FlashbangClient;
import ar.hombrosafio.limbo.client.LimboMist;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.block.FluidModel.Unbaked;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

public final class LimboClient {
   public static void register() {
      LimboTridentSpecialRenderer.register();
      FlashbangClient.register();
      LimboMist.register();
      EntityRendererRegistry.register(EntityTypes.TRIDENT, LimboTridentRenderer::new);
      EntityRendererRegistry.register(Limbo.REAPER, LimboClient.ReaperRenderer::new);

      for (EntityType<LimboGhost> type : LimboContent.GHOSTS) {
         EntityRendererRegistry.register(type, c -> new LimboClient.GhostRenderer(c, false, false));
      }

      EntityRendererRegistry.register(LimboContent.SOUL, c -> new LimboClient.GhostRenderer(c, true));
      EntityRendererRegistry.register(LimboContent.EYE, c -> new LimboClient.GhostRenderer(c, false, true));
   }

   static {
      FluidRenderingRegistry.register(
         LimboWater.STILL,
         LimboWater.FLOWING,
         new Unbaked(
            new Material(Identifier.withDefaultNamespace("block/water_still")),
            new Material(Identifier.withDefaultNamespace("block/water_flow")),
            null,
            state -> -8835938
         )
      );
   }

   private static final class EyeModel extends EntityModel<LimboClient.GhostState> {
      EyeModel() {
         super(layer().bakeRoot());
      }

      private static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition eye = mesh.getRoot()
            .addOrReplaceChild(
               "eye", CubeListBuilder.create().texOffs(-14, -14).addBox(-8.0F, -8.0F, -7.0F, 16.0F, 16.0F, 14.0F), PartPose.offset(0.0F, 10.0F, 0.0F)
            );

         for (int i = 0; i < 6; i++) {
            eye.addOrReplaceChild(
               "tentacle" + i,
               CubeListBuilder.create().texOffs(0, 96).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12 + i % 3 * 2, 2.0F, new CubeDeformation(0.0F), 8.0F, 8.0F),
               PartPose.offsetAndRotation(-6.0F + i * 2.4F, 7.0F, 2.0F, 0.2F, 0.0F, (i - 2.5F) * 0.12F)
            );
         }

         return LayerDefinition.create(mesh, 16, 16);
      }
   }

   public static final class GhostModel extends EntityModel<LimboClient.GhostState> {
      public GhostModel() {
         super(layer().bakeRoot(), RenderTypes::entityTranslucentCull);
      }

      public static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition body = mesh.getRoot()
            .addOrReplaceChild(
               "body", CubeListBuilder.create().texOffs(0, 4).addBox(-8.0F, 0.0F, -6.0F, 16.0F, 20.0F, 12.0F), PartPose.offset(0.0F, -1.0F, 0.0F)
            );
         int[] lengths = new int[]{2, 4, 1, 3, 2, 5, 2, 3};

         for (int i = 0; i < 8; i++) {
            body.addOrReplaceChild("hem" + i, CubeListBuilder.create().texOffs(36, 42).addBox(-8 + i * 2, 20.0F, -5.8F, 2.0F, lengths[i], 11.6F), PartPose.ZERO);
         }

         body.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 40).addBox(-6.0F, -3.0F, -5.0F, 12.0F, 3.0F, 10.0F), PartPose.ZERO);
         PartDefinition left = body.addOrReplaceChild(
            "arm_left",
            CubeListBuilder.create().texOffs(0, 40).addBox(0.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F),
            PartPose.offsetAndRotation(8.0F, 12.0F, 0.0F, -0.12F, 0.0F, -0.48F)
         );
         left.addOrReplaceChild(
            "sleeve",
            CubeListBuilder.create().texOffs(0, 40).addBox(-1.5F, 0.0F, -3.5F, 7.0F, 14.0F, 7.0F),
            PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.06F, 0.0F, 0.08F)
         );
         PartDefinition right = body.addOrReplaceChild(
            "arm_right",
            CubeListBuilder.create().texOffs(0, 40).addBox(-4.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F),
            PartPose.offsetAndRotation(-8.0F, 12.0F, 0.0F, -0.12F, 0.0F, 0.48F)
         );
         right.addOrReplaceChild(
            "sleeve",
            CubeListBuilder.create().texOffs(0, 40).addBox(-5.5F, 0.0F, -3.5F, 7.0F, 14.0F, 7.0F),
            PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.06F, 0.0F, -0.08F)
         );
         return LayerDefinition.create(mesh, 64, 64);
      }

      public void setupAnim(LimboClient.GhostState s) {
         super.setupAnim(s);
         ModelPart body = this.root().getChild("body");
         double time = s.ageInTicks + s.phase * 20.0F;
         body.y = body.y + (float)(Math.sin(time * 0.071) * 0.48 + Math.sin(time * 0.113) * 0.22);
         body.zRot = 0.0F;
         body.xRot = (float)Math.sin(time * 0.043) * 0.02F;
         body.yRot = GhostMotion.swing(s.attack) + Math.clamp(s.yRot * (float) (Math.PI / 180.0), -0.2F, 0.2F);
         body.z = body.z + s.recoil * 0.22F;

         for (int side : new int[]{-1, 1}) {
            ModelPart arm = body.getChild(side == 1 ? "arm_left" : "arm_right");
            double phase = time * 0.08 + side * 0.7;
            arm.zRot = arm.zRot + side * (float)(Math.sin(phase) * 0.075 + Math.sin(time * 0.107 + side) * 0.035);
            arm.xRot = arm.xRot + s.armPitch;
            arm.yRot = s.armLag + (float)Math.sin(time * 0.049 + side) * 0.025F;
            ModelPart sleeve = arm.getChild("sleeve");
            sleeve.yRot = s.sleeveLag - s.armLag;
            sleeve.xRot = sleeve.xRot + ((float)Math.sin(time * 0.08 + side * 0.7 - 0.5) * 0.035F + s.armPitch * 0.3F);
            sleeve.zRot = sleeve.zRot + side * (float)Math.sin(time * 0.08 + side * 0.7 - 0.7) * 0.025F;
         }
      }
   }

   private static final class GhostRenderer extends MobRenderer<LimboGhost, LimboClient.GhostState, EntityModel<LimboClient.GhostState>> {
      GhostRenderer(Context c) {
         this(c, false);
      }

      GhostRenderer(Context c, boolean soul) {
         this(c, soul, false);
      }

      GhostRenderer(Context c, boolean soul, boolean eye) {
         super(c, (EntityModel)(soul ? new LimboClient.SoulModel() : (eye ? new LimboClient.EyeModel() : new LimboClient.GhostModel())), 0.25F);
      }

      public LimboClient.GhostState createRenderState() {
         return new LimboClient.GhostState();
      }

      protected int getBlockLightLevel(LimboGhost e, BlockPos pos) {
         return 14;
      }

      public void extractRenderState(LimboGhost e, LimboClient.GhostState s, float partial) {
         super.extractRenderState(e, s, partial);
         s.attack = e.attackAnimation(partial);
         s.phase = e.motionPhase();
         s.armLag = e.motion().arm(partial);
         s.sleeveLag = e.motion().sleeve(partial);
         s.armPitch = e.motion().pitch(partial);
         s.recoil = e.motion().recoil(partial);
         s.eye = e.eye();
         s.soul = e.soul();
         int var10001;
         if (s.soul) {
            var10001 = -419430401;
         } else if (s.eye) {
            var10001 = -1;
         } else {
            switch (e.color()) {
               case "red":
                  var10001 = -637582016;
                  break;
               case "black":
                  var10001 = -433379533;
                  break;
               case "yellow":
                  var10001 = -637544877;
                  break;
               default:
                  var10001 = -637534209;
            }
         }

         s.tint = var10001;
      }

      public Identifier getTextureLocation(LimboClient.GhostState s) {
         Identifier var10000 = Limbo.id("textures/entity/" + (s.soul ? "limbo_soul" : (s.eye ? "limbo_eye" : "limbo_ghost_white_v2")) + ".png");
         this.model = NexoGhostModel.pick(this.model, s);
         return NexoGhostModel.texture(var10000, s);
      }

      protected int getModelTint(LimboClient.GhostState s) {
         int var10000 = s.tint;
         this.model = NexoGhostModel.pick(this.model, s);
         return NexoGhostModel.tint(var10000, s);
      }
   }

   private static final class GhostState extends LivingEntityRenderState {
      int tint;
      float attack;
      float phase;
      float armLag;
      float sleeveLag;
      float armPitch;
      float recoil;
      boolean soul;
      boolean eye;
   }

   public static final class ReaperModel extends EntityModel<LivingEntityRenderState> {
      public ReaperModel() {
         super(layer().bakeRoot());
      }

      private static CubeListBuilder box(int material, float x, float y, float z, float w, float h, float d) {
         return CubeListBuilder.create().texOffs(material % 2 * 32 + 1, material / 2 * 32 + 1).addBox(x, y, z, w, h, d, new CubeDeformation(0.0F), 2.0F, 2.0F);
      }

      private static void part(PartDefinition p, String name, int material, float x, float y, float z, float w, float h, float d) {
         p.addOrReplaceChild(name, box(material, x, y, z, w, h, d), PartPose.ZERO);
      }

      public static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition r = mesh.getRoot().addOrReplaceChild("reaper", CubeListBuilder.create(), PartPose.ZERO);
         PartDefinition body = r.addOrReplaceChild("robe", box(0, -2.6F, 7.0F, -1.6F, 5.2F, 9.0F, 3.2F), PartPose.ZERO);
         part(body, "mantle", 0, -3.5F, 7.1F, -2.0F, 7.0F, 3.0F, 4.0F);
         part(body, "skirt", 0, -3.4F, 15.0F, -2.0F, 6.8F, 3.0F, 4.0F);
         part(body, "cloak_back", 0, -3.7F, 9.0F, 1.35F, 7.4F, 10.0F, 1.0F);

         for (int i = 0; i < 5; i++) {
            part(body, "rag" + i, 0, -3.7F + i * 1.5F, 18.0F, 1.35F, 1.4F, 1 + i % 3, 1.0F);
         }

         part(body, "belt", 2, -2.8F, 13.7F, -1.8F, 5.6F, 0.7F, 3.6F);
         part(body, "sternum", 1, -0.35F, 8.0F, -1.85F, 0.7F, 4.5F, 0.45F);

         for (int i = 0; i < 3; i++) {
            part(body, "rib" + i, 1, -1.5F, 8.8F + i * 1.15F, -1.87F, 3.0F, 0.45F, 0.5F);
         }

         PartDefinition head = r.addOrReplaceChild("head", box(0, -3.2F, 0.3F, -2.7F, 6.4F, 7.1F, 5.8F), PartPose.ZERO);
         part(head, "hood_peak", 0, -2.65F, 0.0F, -2.3F, 5.3F, 1.0F, 5.0F);
         part(head, "skull", 1, -1.35F, 1.35F, -3.05F, 2.7F, 4.6F, 0.6F);
         part(head, "brow", 1, -1.65F, 2.35F, -3.18F, 3.3F, 0.7F, 0.6F);

         for (int side : new int[]{-1, 1}) {
            part(head, "socket" + side, 0, side < 0 ? -1.22F : 0.4F, 3.05F, -3.24F, 0.82F, 0.9F, 0.3F);
         }

         part(head, "nose", 1, -0.28F, 3.8F, -3.5F, 0.56F, 1.65F, 0.8F);
         part(head, "mouth", 0, -0.95F, 5.15F, -3.22F, 1.9F, 0.35F, 0.3F);
         part(head, "chin", 1, -0.85F, 5.65F, -3.2F, 1.7F, 0.7F, 0.6F);

         for (int side : new int[]{-1, 1}) {
            PartDefinition leg = r.addOrReplaceChild("leg" + side, box(1, -0.6F, 0.0F, -0.65F, 1.2F, 6.0F, 1.3F), PartPose.offset(side * 1.7F, 17.0F, 0.0F));
            part(leg, "foot", 1, -0.85F, 5.6F, -1.9F, 1.7F, 1.4F, 3.0F);
            PartDefinition arm = r.addOrReplaceChild(
               "arm" + side, box(0, -1.0F, 0.0F, -1.0F, 2.0F, 5.5F, 2.0F), PartPose.offsetAndRotation(side * 4, 8.0F, 0.0F, -0.18F, 0.0F, -side * 0.12F)
            );
            PartDefinition forearm = arm.addOrReplaceChild(
               "forearm", box(1, -0.55F, 0.0F, -0.55F, 1.1F, 4.0F, 1.1F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, -0.6F, 0.0F, 0.0F)
            );
            part(forearm, "cuff", 0, -1.15F, -0.4F, -1.15F, 2.3F, 1.7F, 2.3F);
            part(forearm, "hand", 1, -0.9F, 3.4F, -0.8F, 1.8F, 1.6F, 1.6F);
            if (side == -1) {
               PartDefinition weapon = forearm.addOrReplaceChild(
                  "scythe", box(2, -0.45F, -20.0F, -0.45F, 0.9F, 28.0F, 0.9F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.6F, 0.0F, 0.72F)
               );
               part(weapon, "cap", 3, -0.75F, -20.5F, -0.7F, 1.5F, 1.7F, 1.4F);
               PartDefinition blade = weapon.addOrReplaceChild("blade", box(3, -0.3F, -20.5F, -0.5F, 7.0F, 3.2F, 1.0F), PartPose.ZERO);
               blade.addOrReplaceChild("bend", box(3, 0.0F, -1.5F, -0.5F, 6.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(6.0F, -19.5F, 0.0F, 0.0F, 0.0F, 0.52F));
               blade.addOrReplaceChild("hook", box(3, 0.0F, -1.2F, -0.4F, 5.0F, 2.4F, 0.8F), PartPose.offsetAndRotation(10.8F, -16.9F, 0.0F, 0.0F, 0.0F, 1.05F));
               blade.addOrReplaceChild(
                  "point", box(3, 0.0F, -0.6F, -0.3F, 4.5F, 1.2F, 0.6F), PartPose.offsetAndRotation(13.0F, -12.8F, 0.0F, 0.0F, 0.0F, 1.85F)
               );
            }
         }

         return LayerDefinition.create(mesh, 32, 32);
      }

      public void setupAnim(LivingEntityRenderState s) {
         super.setupAnim(s);
         ModelPart r = this.root().getChild("reaper");
         r.getChild("head").yRot = Math.clamp(s.yRot * (float) Math.PI / 180.0F, -0.65F, 0.65F);
         r.getChild("head").xRot = Math.clamp(s.xRot * (float) Math.PI / 180.0F, -0.25F, 0.25F);

         for (int side : new int[]{-1, 1}) {
            r.getChild("leg" + side).xRot = (float)Math.cos(s.walkAnimationPos * 0.9 + side * Math.PI / 2.0) * s.walkAnimationSpeed * 0.6F;
            ModelPart var10000 = r.getChild("arm" + side);
            var10000.zRot = var10000.zRot + side * (float)Math.sin(s.ageInTicks * 0.065) * 0.035F;
         }
      }
   }

   private static final class ReaperRenderer extends MobRenderer<LimboReaper, LivingEntityRenderState, LimboClient.ReaperModel> {
      ReaperRenderer(Context c) {
         super(c, new LimboClient.ReaperModel(), 0.3F);
      }

      public LivingEntityRenderState createRenderState() {
         return new LivingEntityRenderState();
      }

      public Identifier getTextureLocation(LivingEntityRenderState s) {
         return Limbo.id("textures/entity/limbo_reaper.png");
      }
   }

   private static final class SoulModel extends EntityModel<LimboClient.GhostState> {
      SoulModel() {
         super(layer().bakeRoot(), RenderTypes::entityTranslucentCull);
      }

      private static CubeListBuilder material(boolean light, float x, float y, float z, float w, float h, float d) {
         return CubeListBuilder.create().texOffs(light ? 64 : 0, light ? 0 : 24).addBox(x, y, z, w, h, d, new CubeDeformation(0.0F), 4.0F, 4.0F);
      }

      private static CubeListBuilder plume(float x, float y, float z, float w, float h, float d) {
         return CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d, new CubeDeformation(0.0F), 4.0F, 4.0F);
      }

      private static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition body = mesh.getRoot()
            .addOrReplaceChild("soul", material(false, -4.0F, 0.0F, -2.0F, 8.0F, 10.0F, 4.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
         body.addOrReplaceChild("head", material(false, -4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
         PartDefinition halo = body.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0.0F, -8.8F, 0.0F));
         halo.addOrReplaceChild("front", material(true, -4.7F, 0.0F, -4.7F, 9.4F, 0.65F, 0.65F), PartPose.ZERO);
         halo.addOrReplaceChild("back", material(true, -4.7F, 0.0F, 4.05F, 9.4F, 0.65F, 0.65F), PartPose.ZERO);
         halo.addOrReplaceChild("left", material(true, -4.7F, 0.0F, -4.05F, 0.65F, 0.65F, 8.1F), PartPose.ZERO);
         halo.addOrReplaceChild("right", material(true, 4.05F, 0.0F, -4.05F, 0.65F, 0.65F, 8.1F), PartPose.ZERO);

         for (int side : new int[]{-1, 1}) {
            body.addOrReplaceChild(
               "leg" + side,
               material(false, -1.7F, 0.0F, -1.8F, 3.4F, 10.0F, 3.6F),
               PartPose.offsetAndRotation(side * 2, 10.0F, 0.0F, -0.06F, 0.0F, side * -0.08F)
            );
            body.addOrReplaceChild(
               "arm" + side,
               material(false, -1.4F, 0.0F, -1.5F, 2.8F, 10.0F, 3.0F),
               PartPose.offsetAndRotation(side * 5, 1.0F, 0.0F, -0.12F, 0.0F, -side * 0.24F)
            );
            PartDefinition wing = body.addOrReplaceChild(
               "wing" + side, CubeListBuilder.create(), PartPose.offsetAndRotation(side * 4, 1.0F, 2.5F, 0.0F, side * 0.12F, 0.0F)
            );
            float[] lengths = new float[]{10.0F, 12.0F, 13.0F, 12.0F, 10.0F, 8.0F, 5.0F};

            for (int i = 0; i < lengths.length; i++) {
               float x = side * (i * 2.4F + 1.0F);
               float y = -i * 1.85F;
               PartDefinition feather = wing.addOrReplaceChild(
                  "feather" + i,
                  plume(side < 0 ? -3.2F : 0.0F, 0.0F, -0.65F, 3.2F, lengths[i], 1.3F),
                  PartPose.offsetAndRotation(x, y, 0.0F, 0.0F, 0.0F, -side * 0.34F)
               );
               feather.addOrReplaceChild("tip", material(true, side < 0 ? -2.3F : 0.9F, lengths[i] - 1.0F, -0.7F, 2.3F, 1.5F, 1.4F), PartPose.ZERO);
               feather.addOrReplaceChild(
                  "quill", material(true, side < 0 ? -0.65F : 0.0F, 0.4F, -0.72F, 0.65F, Math.max(2.0F, lengths[i] - 2.0F), 1.44F), PartPose.ZERO
               );
            }

            wing.addOrReplaceChild(
               "upper_tip",
               material(true, side < 0 ? -2.0F : 0.0F, -3.0F, -0.55F, 2.0F, 5.0F, 1.1F),
               PartPose.offsetAndRotation(side * 17, -10.5F, 0.0F, 0.0F, 0.0F, side * 0.3F)
            );
         }

         return LayerDefinition.create(mesh, 32, 32);
      }

      public void setupAnim(LimboClient.GhostState s) {
         super.setupAnim(s);
         ModelPart b = this.root().getChild("soul");
         double phase = s.ageInTicks + s.phase * 20.0F;
         b.y = b.y + (float)Math.sin(phase * 0.065) * 0.45F;

         for (int side : new int[]{-1, 1}) {
            ModelPart wing = b.getChild("wing" + side);
            wing.yRot = wing.yRot + side * (float)Math.sin(phase * 0.08) * 0.1F;
            wing.zRot = side * (float)Math.sin(phase * 0.08) * 0.035F;
            ModelPart var10000 = b.getChild("leg" + side);
            var10000.xRot = var10000.xRot + (float)Math.sin(phase * 0.065 + side * 0.6) * 0.035F;
            var10000 = b.getChild("arm" + side);
            var10000.zRot = var10000.zRot + side * (float)Math.sin(phase * 0.065) * 0.035F;
         }
      }
   }
}
