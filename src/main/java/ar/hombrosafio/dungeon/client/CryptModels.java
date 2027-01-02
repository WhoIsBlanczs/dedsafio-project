package ar.hombrosafio.dungeon.client;

import ar.hombrosafio.compat.cliente.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.IllagerModel;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;

final class CryptModels {
   private CryptModels() {
   }

   static LayerDefinition reptile(boolean cantor) {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition head = root.addOrReplaceChild("head", box(0, 0, -4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
      head.addOrReplaceChild("snout", box(0, 40, -4.0F, -4.0F, -8.0F, 8.0F, 3.0F, 4.0F), PartPose.ZERO);
      head.addOrReplaceChild(
         "brows", box(32, 0, -4.0F, -6.2F, -4.5F, 3.0F, 1.0F, 2.0F).texOffs(32, 0).addBox(1.0F, -6.2F, -4.5F, 3.0F, 1.0F, 2.0F), PartPose.ZERO
      );
      head.addOrReplaceChild(
         "teeth", box(44, 0, -3.0F, -1.2F, -8.1F, 1.0F, 1.0F, 1.0F).texOffs(44, 0).addBox(2.0F, -1.2F, -8.1F, 1.0F, 1.0F, 1.0F), PartPose.ZERO
      );
      head.addOrReplaceChild("crest", box(32, 5, -0.5F, -10.0F, -1.0F, 1.0F, 3.0F, 4.0F), PartPose.ZERO);
      head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
      head.addOrReplaceChild("nose", CubeListBuilder.create(), PartPose.ZERO);
      root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
      PartDefinition body = root.addOrReplaceChild("body", box(0, 20, -4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.ZERO);
      root.addOrReplaceChild("right_arm", box(32, 20, -3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
      root.addOrReplaceChild("left_arm", box(32, 20, -1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
      root.addOrReplaceChild("right_leg", box(48, 20, -2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-1.9F, 12.0F, 0.0F));
      root.addOrReplaceChild("left_leg", box(48, 20, -2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(1.9F, 12.0F, 0.0F));
      root.addOrReplaceChild(
         "arms",
         box(32, 20, -8.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
            .texOffs(32, 20)
            .addBox(4.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
            .texOffs(32, 20)
            .addBox(-4.0F, 2.0F, -2.0F, 8.0F, 4.0F, 4.0F),
         PartPose.offset(0.0F, 3.0F, -1.0F)
      );
      PartDefinition tail = body.addOrReplaceChild(
         "tail", box(0, 52, -2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 9.0F, 2.0F, -0.13F, 0.0F, 0.0F)
      );
      PartDefinition mid = tail.addOrReplaceChild(
         "middle", box(24, 52, -1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, -0.12F, 0.0F, 0.0F)
      );
      PartDefinition end = mid.addOrReplaceChild(
         "end", box(44, 52, -1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, -0.12F, 0.0F, 0.0F)
      );
      end.addOrReplaceChild("tip", box(56, 52, -0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, -0.12F, 0.0F, 0.0F));
      body.addOrReplaceChild(
         "back_spines", box(32, 5, -0.5F, 2.0F, 2.0F, 1.0F, 3.0F, 4.0F).texOffs(32, 5).addBox(-0.5F, 6.0F, 2.0F, 1.0F, 3.0F, 4.0F), PartPose.ZERO
      );
      if (cantor) {
         head.addOrReplaceChild(
            "ritual_frill", box(48, 40, -6.0F, -7.0F, 2.0F, 2.0F, 6.0F, 2.0F).texOffs(48, 40).addBox(4.0F, -7.0F, 2.0F, 2.0F, 6.0F, 2.0F), PartPose.ZERO
         );
      }

      return LayerDefinition.create(mesh, 64, 64);
   }

   static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
      return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
   }

   static void tail(ModelPart tail, LivingEntityRenderState state) {
      tail.yRot = (float)Math.sin(state.walkAnimationPos * 0.65F) * Math.min(1.0F, state.walkAnimationSpeed) * 0.35F;
      tail.getChild("middle").yRot = tail.yRot * 0.7F;
      tail.getChild("middle").getChild("end").yRot = tail.yRot * 0.5F;
   }

   static LayerDefinition roach() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition abdomen = root.addOrReplaceChild(
         "abdomen",
         box(0, 0, -6.0F, -3.0F, -2.0F, 12.0F, 4.0F, 15.0F).texOffs(0, 0).addBox(-5.0F, -2.5F, 13.0F, 10.0F, 3.0F, 3.0F),
         PartPose.offset(0.0F, 20.0F, 0.0F)
      );
      abdomen.addOrReplaceChild(
         "elytra", box(0, 22, -6.0F, -4.5F, -1.0F, 5.8F, 2.0F, 12.0F).texOffs(0, 22).addBox(0.2F, -4.5F, -1.0F, 5.8F, 2.0F, 12.0F), PartPose.ZERO
      );
      root.addOrReplaceChild("thorax", box(0, 38, -5.0F, -4.0F, -7.0F, 10.0F, 5.0F, 7.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
      PartDefinition head = root.addOrReplaceChild("head", box(36, 38, -3.5F, -2.0F, -4.0F, 7.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 20.0F, -7.0F));
      head.addOrReplaceChild(
         "eyes", box(52, 54, -3.7F, -1.7F, -3.5F, 1.0F, 1.0F, 1.0F).texOffs(52, 54).addBox(2.7F, -1.7F, -3.5F, 1.0F, 1.0F, 1.0F), PartPose.ZERO
      );

      for (int side : new int[]{-1, 1}) {
         PartDefinition jaw = head.addOrReplaceChild(
            side < 0 ? "jaw_left" : "jaw_right",
            box(44, 0, -0.8F, -0.8F, -4.0F, 1.6F, 1.6F, 4.0F),
            PartPose.offsetAndRotation(side * 2, 1.0F, -3.5F, 0.0F, -side * 0.25F, 0.0F)
         );
         jaw.addOrReplaceChild(
            "fang", box(44, 0, -0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, side * 0.65F, 0.0F)
         );
         PartDefinition antenna = head.addOrReplaceChild(
            side < 0 ? "antenna_left" : "antenna_right",
            box(32, 54, -0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 7.0F),
            PartPose.offsetAndRotation(side * 2, -1.5F, -3.5F, -0.15F, -side * 0.35F, 0.0F)
         );
         antenna.addOrReplaceChild(
            "tip", box(32, 54, -0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, -0.2F, -side * 0.12F, 0.0F)
         );

         for (int n = 0; n < 3; n++) {
            PartDefinition leg = root.addOrReplaceChild(
               "leg_" + side + "_" + n,
               box(0, 54, side < 0 ? -6.0F : 0.0F, -0.5F, -0.5F, 6.0F, 1.0F, 1.0F),
               PartPose.offsetAndRotation(side * 4.5F, 21.0F, -5 + n * 6, 0.0F, side * (n - 1) * 0.45F, side * 0.2F)
            );
            leg.addOrReplaceChild(
               "foot",
               box(16, 54, side < 0 ? -5.0F : 0.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F),
               PartPose.offsetAndRotation(side * 6, 0.0F, 0.0F, 0.0F, 0.0F, side * 0.65F)
            );
         }
      }

      return LayerDefinition.create(mesh, 64, 64);
   }

   static LivingEntityRenderState paso(float pos, float speed) {
      LivingEntityRenderState s = new LivingEntityRenderState();
      s.walkAnimationPos = pos;
      s.walkAnimationSpeed = speed;
      return s;
   }

   static final class Archer extends IllagerModel<net.minecraft.world.entity.monster.Pillager> {
      private final ModelPart tail;

      Archer(ModelPart root) {
         super(root);
         this.tail = root.getChild("body").getChild("tail");
      }

      public void setupAnim(net.minecraft.world.entity.monster.Pillager e, float pos, float speed, float age, float yaw, float pitch) {
         super.setupAnim(e, pos, speed, age, yaw, pitch);
         CryptModels.tail(this.tail, paso(pos, speed));
      }
   }

   static final class Reptile extends HumanoidModel<ar.hombrosafio.dungeon.DungeonCreatures.Reptile> {
      private final ModelPart tail = this.body.getChild("tail");

      Reptile(ModelPart root) {
         super(root);
      }

      public void setupAnim(ar.hombrosafio.dungeon.DungeonCreatures.Reptile e, float pos, float speed, float age, float yaw, float pitch) {
         this.rightArmPose = e.isUsingItem() ? ArmPose.BLOCK : e.getMainHandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
         this.leftArmPose = e.getOffhandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
         super.setupAnim(e, pos, speed, age, yaw, pitch);
         CryptModels.tail(this.tail, paso(pos, speed));
      }
   }

   static final class Roach extends EntityModel<LivingEntityRenderState> {
      private final ModelPart[][] legs = new ModelPart[2][3];
      private final ModelPart leftAntenna;
      private final ModelPart rightAntenna;
      private final ModelPart leftJaw;
      private final ModelPart rightJaw;

      Roach(ModelPart root) {
         super(root);

         for (int s = 0; s < 2; s++) {
            for (int n = 0; n < 3; n++) {
               this.legs[s][n] = root.getChild("leg_" + (s == 0 ? -1 : 1) + "_" + n);
            }
         }

         this.leftAntenna = root.getChild("head").getChild("antenna_left");
         this.rightAntenna = root.getChild("head").getChild("antenna_right");
         this.leftJaw = root.getChild("head").getChild("jaw_left");
         this.rightJaw = root.getChild("head").getChild("jaw_right");
      }

      public void setupAnim(LivingEntityRenderState s) {
         super.setupAnim(s);

         for (int side = 0; side < 2; side++) {
            for (int n = 0; n < 3; n++) {
               ModelPart leg = this.legs[side][n];
               float sign = side == 0 ? -1.0F : 1.0F;
               float phase = s.walkAnimationPos * 1.8F + (n + side) % 2 * (float) Math.PI;
               leg.yRot = sign * (n - 1) * 0.45F + (float)Math.cos(phase) * s.walkAnimationSpeed * 0.45F;
               leg.zRot = sign * (0.2F + (float)Math.sin(phase) * s.walkAnimationSpeed * 0.18F);
            }
         }

         this.leftAntenna.yRot = 0.35F + (float)Math.sin(s.walkAnimationPos) * s.walkAnimationSpeed * 0.1F;
         this.rightAntenna.yRot = -this.leftAntenna.yRot;
         this.leftJaw.yRot = 0.25F + (float)Math.sin(s.ageInTicks * 0.3F) * 0.12F;
         this.rightJaw.yRot = -this.leftJaw.yRot;
      }
   }
}
