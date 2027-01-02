package ar.hombrosafio.limbo;

import ar.hombrosafio.limbo.LimboClient.GhostModel;
import ar.hombrosafio.limbo.LimboClient.GhostState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.ResourceLocation;

public final class NexoGhostModel extends EntityModel<GhostState> {
   static final int RED = -637582016;
   static final int WHITE = -637534209;
   static NexoGhostModel INSTANCE;
   static EntityModel<?> ORIGINAL;
   private final ModelPart main = this.root().getChild("fantasmarojo");
   private final ModelPart body = this.main.getChild("body");
   private final ModelPart rightArm;
   private final ModelPart leftArm;

   public NexoGhostModel() {
      super(layer().bakeRoot(), RenderTypes::entityTranslucentCull);
      ModelPart var1 = this.main.getChild("brazos");
      this.rightArm = var1.getChild("right_arm");
      this.leftArm = var1.getChild("left_arm");
   }

   public static LayerDefinition layer() {
      MeshDefinition var0 = new MeshDefinition();
      PartDefinition var1 = var0.getRoot();
      PartDefinition var2 = var1.addOrReplaceChild("fantasmarojo", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.0F, -0.0F, 0.0F));
      PartDefinition var3 = var2.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-7.0F, -17.16667F, -7.0F, 14.0F, 22.0F, 14.0F)
            .texOffs(0, 36)
            .addBox(-5.0F, -18.66667F, -5.0F, 10.0F, 3.0F, 10.0F)
            .texOffs(0, 49)
            .addBox(-7.0F, 4.83333F, -7.0F, 14.0F, 2.0F, 0.0F)
            .texOffs(0, 49)
            .addBox(-7.0F, 4.83333F, 7.0F, 14.0F, 2.0F, 0.0F),
         PartPose.offsetAndRotation(0.0F, -15.83333F, 0.0F, -0.0F, -0.0F, 0.0F)
      );
      var3.addOrReplaceChild(
         "body_r0",
         CubeListBuilder.create().texOffs(0, 49).addBox(-7.0F, -1.0F, 0.0F, 14.0F, 2.0F, 0.0F),
         PartPose.offsetAndRotation(7.0F, 5.83333F, 0.0F, -0.0F, -1.5708F, 0.0F)
      );
      var3.addOrReplaceChild(
         "body_r1",
         CubeListBuilder.create().texOffs(0, 49).addBox(-7.0F, -1.0F, 0.0F, 14.0F, 2.0F, 0.0F),
         PartPose.offsetAndRotation(-7.0F, 5.83333F, 0.0F, -0.0F, -1.5708F, 0.0F)
      );
      PartDefinition var4 = var2.addOrReplaceChild("brazos", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, -0.0F, -0.0F, 0.0F));
      PartDefinition var5 = var4.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offsetAndRotation(-10.5F, -2.1F, 0.5F, -0.0F, -0.0F, 0.0F));
      var5.addOrReplaceChild(
         "right_arm_r0",
         CubeListBuilder.create().texOffs(40, 36).addBox(-2.2819F, -0.00476F, -2.5F, 5.0F, 13.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.1F, 0.0F, -0.0F, -0.0F, 0.04363F)
      );
      PartDefinition var6 = var4.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offsetAndRotation(10.5F, -2.1F, 0.5F, -0.0F, -0.0F, 0.0F));
      var6.addOrReplaceChild(
         "left_arm_r0",
         CubeListBuilder.create().texOffs(40, 36).addBox(-2.7181F, -0.00476F, -2.5F, 5.0F, 13.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.1F, 0.0F, -0.0F, -0.0F, -0.04363F)
      );
      return LayerDefinition.create(var0, 64, 64);
   }

   public void setupAnim(GhostState var1) {
      super.setupAnim(var1);
      double var2 = var1.ageInTicks + var1.phase * 20.0F;
      float var4 = GhostMotion.swing(var1.attack);
      this.main.y = this.main.y + (float)(Math.sin(var2 * 0.071) * 1.2 + Math.sin(var2 * 0.113) * 0.4);
      this.main.z = this.main.z + var1.recoil * 0.22F;
      this.body.xRot = this.body.xRot + ((float)Math.sin(var2 * 0.043) * 0.03F + var4 * 0.25F);
      this.body.zRot = this.body.zRot + (float)Math.sin(var2 * 0.05) * 0.03F;
      float var5 = (float)Math.sin(var2 * 0.09) * 0.12F;
      this.rightArm.xRot = this.rightArm.xRot + (-0.15F + var5 + var1.armPitch - var4 * 1.7F);
      this.leftArm.xRot = this.leftArm.xRot + (-0.15F - var5 + var1.armPitch - var4 * 1.7F);
      this.rightArm.zRot = this.rightArm.zRot + ((float)Math.sin(var2 * 0.06) * 0.06F + var1.armLag * 0.2F);
      this.leftArm.zRot = this.leftArm.zRot - ((float)Math.sin(var2 * 0.06) * 0.06F + var1.armLag * 0.2F);
   }

   static boolean isNexo0(GhostState var0) {
      return !var0.soul && !var0.eye && (var0.tint == -637582016 || var0.tint == -637534209);
   }

   public static EntityModel<?> pick(EntityModel<?> var0, GhostState var1) {
      if (var0 instanceof GhostModel) {
         ORIGINAL = var0;
      }

      if (!(var0 instanceof GhostModel) && !(var0 instanceof NexoGhostModel)) {
         return var0;
      }

      if (isNexo(var1)) {
         if (INSTANCE == null) {
            INSTANCE = new NexoGhostModel();
         }

         return INSTANCE;
      } else {
         return ORIGINAL != null ? ORIGINAL : var0;
      }
   }

   public static ResourceLocation texture0(ResourceLocation var0, GhostState var1) {
      return !isNexo(var1)
         ? var0
         : ResourceLocation.fromNamespaceAndPath(
            "hombrosafio", var1.tint == -637582016 ? "textures/entity/limbo_ghost_nexo_red.png" : "textures/entity/limbo_ghost_nexo_white.png"
         );
   }

   public static int tint(int var0, GhostState var1) {
      return isNexo(var1) ? -1 : var0;
   }

   static boolean isNexo(GhostState var0) {
      return NegroModminds.forma(var0);
   }

   public static ResourceLocation texture(ResourceLocation var0, GhostState var1) {
      return NegroModminds.textura(var0, var1);
   }
}
