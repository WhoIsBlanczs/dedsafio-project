package ar.hombrosafio.gleba;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

final class GlebaDevourerGeometry {
   static LayerDefinition layer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition p_root = mesh.getRoot();
      PartDefinition p_body = p_root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-12.0F, -11.0F, -7.0F, 24.0F, 24.0F, 15.0F)
            .texOffs(5, 3)
            .addBox(-10.0F, 11.0F, -6.0F, 20.0F, 5.0F, 13.0F),
         PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_back_fat = p_body.addOrReplaceChild(
         "back_fat",
         CubeListBuilder.create().texOffs(135, 5).addBox(-12.0F, -12.0F, 3.0F, 24.0F, 23.0F, 10.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_vertebra0 = p_body.addOrReplaceChild(
         "vertebra0",
         CubeListBuilder.create().texOffs(142, 10).addBox(-3.0F, -12.0F, 12.0F, 6.0F, 3.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_vertebra1 = p_body.addOrReplaceChild(
         "vertebra1",
         CubeListBuilder.create().texOffs(130, 15).addBox(-3.0F, -7.0F, 12.0F, 6.0F, 3.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_vertebra2 = p_body.addOrReplaceChild(
         "vertebra2",
         CubeListBuilder.create().texOffs(137, 3).addBox(-3.0F, -2.0F, 12.0F, 6.0F, 3.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_vertebra3 = p_body.addOrReplaceChild(
         "vertebra3",
         CubeListBuilder.create().texOffs(144, 8).addBox(-3.0F, 3.0F, 12.0F, 6.0F, 3.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_vertebra4 = p_body.addOrReplaceChild(
         "vertebra4",
         CubeListBuilder.create().texOffs(132, 13).addBox(-3.0F, 8.0F, 12.0F, 6.0F, 3.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_left_flank = p_body.addOrReplaceChild(
         "left_flank",
         CubeListBuilder.create().texOffs(139, 1).addBox(-5.0F, -7.0F, -6.0F, 10.0F, 20.0F, 15.0F),
         PartPose.offsetAndRotation(-11.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.12F)
      );
      PartDefinition p_left_back_lobe = p_body.addOrReplaceChild(
         "left_back_lobe",
         CubeListBuilder.create().texOffs(146, 6).addBox(-6.0F, -6.0F, -2.0F, 12.0F, 12.0F, 11.0F),
         PartPose.offsetAndRotation(-8.0F, -9.0F, 8.0F, -0.12F, 0.0F, -0.12F)
      );
      PartDefinition p_left_organ_pipe = p_body.addOrReplaceChild(
         "left_organ_pipe",
         CubeListBuilder.create()
            .texOffs(6, 11)
            .addBox(-3.0F, -10.0F, -3.0F, 6.0F, 12.0F, 6.0F)
            .texOffs(139, 14)
            .addBox(-4.0F, -11.0F, -4.0F, 8.0F, 3.0F, 8.0F)
            .texOffs(144, 128)
            .addBox(-2.0F, -11.1F, -2.0F, 4.0F, 1.0F, 4.0F),
         PartPose.offsetAndRotation(-8.0F, -12.0F, 9.0F, -0.25F, 0.0F, -0.2F)
      );
      PartDefinition p_right_flank = p_body.addOrReplaceChild(
         "right_flank",
         CubeListBuilder.create().texOffs(141, 16).addBox(-5.0F, -7.0F, -6.0F, 10.0F, 20.0F, 15.0F),
         PartPose.offsetAndRotation(11.0F, 0.0F, 2.0F, 0.0F, 0.0F, -0.12F)
      );
      PartDefinition p_right_back_lobe = p_body.addOrReplaceChild(
         "right_back_lobe",
         CubeListBuilder.create().texOffs(129, 4).addBox(-6.0F, -6.0F, -2.0F, 12.0F, 12.0F, 11.0F),
         PartPose.offsetAndRotation(8.0F, -9.0F, 8.0F, 0.12F, 0.0F, 0.12F)
      );
      PartDefinition p_right_organ_pipe = p_body.addOrReplaceChild(
         "right_organ_pipe",
         CubeListBuilder.create()
            .texOffs(8, 9)
            .addBox(-3.0F, -10.0F, -3.0F, 6.0F, 12.0F, 6.0F)
            .texOffs(141, 12)
            .addBox(-4.0F, -11.0F, -4.0F, 8.0F, 3.0F, 8.0F)
            .texOffs(146, 143)
            .addBox(-2.0F, -11.1F, -2.0F, 4.0F, 1.0F, 4.0F),
         PartPose.offsetAndRotation(8.0F, -12.0F, 9.0F, -0.25F, 0.0F, 0.2F)
      );
      PartDefinition p_chest_cavity = p_body.addOrReplaceChild(
         "chest_cavity",
         CubeListBuilder.create().texOffs(143, 142).addBox(-8.0F, -9.0F, -10.0F, 16.0F, 18.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_heart = p_body.addOrReplaceChild(
         "heart",
         CubeListBuilder.create()
            .texOffs(3, 130)
            .addBox(-6.0F, -6.0F, -3.0F, 6.0F, 9.0F, 5.0F)
            .texOffs(8, 133)
            .addBox(0.0F, -7.0F, -3.0F, 6.0F, 9.0F, 5.0F)
            .texOffs(13, 136)
            .addBox(-4.0F, 2.0F, -2.8F, 8.0F, 5.0F, 4.5F)
            .texOffs(18, 139)
            .addBox(-2.0F, 7.0F, -2.0F, 4.0F, 2.0F, 3.0F)
            .texOffs(4, 14)
            .addBox(-3.0F, -11.0F, -1.0F, 3.0F, 6.0F, 3.0F)
            .texOffs(9, 0)
            .addBox(2.0F, -10.0F, -0.5F, 3.0F, 5.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_left_rib0 = p_body.addOrReplaceChild(
         "left_rib0",
         CubeListBuilder.create().texOffs(138, 7).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(-9.0F, -7.0F, -11.0F, 0.0F, 0.0F, -0.26F)
      );
      PartDefinition p_right_rib0 = p_body.addOrReplaceChild(
         "right_rib0",
         CubeListBuilder.create().texOffs(145, 12).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(9.0F, -7.0F, -11.0F, 0.0F, 0.0F, 2.88159F)
      );
      PartDefinition p_left_rib1 = p_body.addOrReplaceChild(
         "left_rib1",
         CubeListBuilder.create().texOffs(133, 0).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(-9.0F, -3.0F, -11.0F, 0.0F, 0.0F, -0.12F)
      );
      PartDefinition p_right_rib1 = p_body.addOrReplaceChild(
         "right_rib1",
         CubeListBuilder.create().texOffs(140, 5).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(9.0F, -3.0F, -11.0F, 0.0F, 0.0F, 3.02159F)
      );
      PartDefinition p_left_rib2 = p_body.addOrReplaceChild(
         "left_rib2",
         CubeListBuilder.create().texOffs(128, 10).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(-9.0F, 1.0F, -11.0F, 0.0F, 0.0F, 0.02F)
      );
      PartDefinition p_right_rib2 = p_body.addOrReplaceChild(
         "right_rib2",
         CubeListBuilder.create().texOffs(135, 15).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(9.0F, 1.0F, -11.0F, 0.0F, 0.0F, 3.16159F)
      );
      PartDefinition p_left_rib3 = p_body.addOrReplaceChild(
         "left_rib3",
         CubeListBuilder.create().texOffs(142, 3).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(-9.0F, 5.0F, -11.0F, 0.0F, 0.0F, 0.16F)
      );
      PartDefinition p_right_rib3 = p_body.addOrReplaceChild(
         "right_rib3",
         CubeListBuilder.create().texOffs(130, 8).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(9.0F, 5.0F, -11.0F, 0.0F, 0.0F, 3.30159F)
      );
      PartDefinition p_intestine0 = p_body.addOrReplaceChild(
         "intestine0",
         CubeListBuilder.create().texOffs(9, 141).addBox(-7.0F, -1.5F, -2.0F, 14.0F, 3.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 9.0F, -9.0F, 0.0F, 0.12F, 0.12F)
      );
      PartDefinition p_intestine1 = p_body.addOrReplaceChild(
         "intestine1",
         CubeListBuilder.create().texOffs(16, 129).addBox(-7.0F, -1.5F, -2.0F, 14.0F, 3.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 11.8F, -9.0F, 0.0F, -0.12F, -0.12F)
      );
      PartDefinition p_intestine2 = p_body.addOrReplaceChild(
         "intestine2",
         CubeListBuilder.create().texOffs(4, 134).addBox(-7.0F, -1.5F, -2.0F, 14.0F, 3.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 14.6F, -9.0F, 0.0F, 0.12F, 0.12F)
      );
      PartDefinition p_head = p_body.addOrReplaceChild(
         "head",
         CubeListBuilder.create()
            .texOffs(11, 11)
            .addBox(-7.0F, -7.0F, -7.0F, 14.0F, 13.0F, 13.0F)
            .texOffs(144, 14)
            .addBox(-8.0F, -9.0F, -6.0F, 16.0F, 6.0F, 12.0F)
            .texOffs(130, 0)
            .addBox(-9.0F, -5.0F, -6.0F, 4.0F, 10.0F, 12.0F)
            .texOffs(135, 3)
            .addBox(5.0F, -5.0F, -6.0F, 4.0F, 10.0F, 12.0F)
            .texOffs(140, 134)
            .addBox(-6.0F, 0.0F, -10.0F, 12.0F, 7.0F, 4.0F)
            .texOffs(145, 137)
            .addBox(-6.4F, -3.0F, -7.4F, 3.0F, 2.0F, 1.0F)
            .texOffs(131, 140)
            .addBox(3.4F, -3.0F, -7.4F, 3.0F, 2.0F, 1.0F)
            .texOffs(8, 143)
            .addBox(-5.6F, -2.8F, -7.6F, 1.0F, 1.0F, 1.0F)
            .texOffs(13, 129)
            .addBox(4.6F, -2.8F, -7.6F, 1.0F, 1.0F, 1.0F)
            .texOffs(146, 4)
            .addBox(-5.0F, -0.2F, -10.3F, 1.5F, 3.0F, 2.0F)
            .texOffs(132, 7)
            .addBox(-2.8F, -0.2F, -10.3F, 1.5F, 4.0F, 2.0F)
            .texOffs(137, 10)
            .addBox(-0.6F, -0.2F, -10.3F, 1.5F, 3.0F, 2.0F)
            .texOffs(142, 13)
            .addBox(1.6F, -0.2F, -10.3F, 1.5F, 4.0F, 2.0F)
            .texOffs(128, 16)
            .addBox(3.8F, -0.2F, -10.3F, 1.5F, 3.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -15.0F, -4.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_jaw = p_head.addOrReplaceChild(
         "jaw",
         CubeListBuilder.create()
            .texOffs(18, 16)
            .addBox(-7.0F, -1.0F, -6.0F, 14.0F, 4.0F, 10.0F)
            .texOffs(132, 2)
            .addBox(-7.0F, 1.0F, -6.0F, 14.0F, 3.0F, 9.0F)
            .texOffs(137, 5)
            .addBox(-4.5F, -3.0F, -6.3F, 1.5F, 3.0F, 2.0F)
            .texOffs(142, 8)
            .addBox(-1.5F, -3.0F, -6.3F, 1.5F, 3.0F, 2.0F)
            .texOffs(128, 11)
            .addBox(1.5F, -3.0F, -6.3F, 1.5F, 3.0F, 2.0F)
            .texOffs(133, 14)
            .addBox(4.5F, -3.0F, -6.3F, 1.5F, 3.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 6.0F, -5.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_tongue = p_jaw.addOrReplaceChild(
         "tongue",
         CubeListBuilder.create().texOffs(6, 132).addBox(-2.0F, -0.5F, -8.0F, 4.0F, 1.0F, 7.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_left_arm = p_body.addOrReplaceChild(
         "left_arm",
         CubeListBuilder.create()
            .texOffs(13, 9)
            .addBox(-5.0F, -3.0F, -5.0F, 10.0F, 17.0F, 11.0F)
            .texOffs(146, 12)
            .addBox(-6.0F, -5.0F, -4.0F, 12.0F, 8.0F, 11.0F),
         PartPose.offsetAndRotation(-15.0F, -8.0F, 0.0F, 0.0F, 0.0F, 0.08F)
      );
      PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild(
         "left_forearm",
         CubeListBuilder.create()
            .texOffs(1, 14)
            .addBox(-6.0F, -1.0F, -5.0F, 12.0F, 14.0F, 11.0F)
            .texOffs(134, 0)
            .addBox(-6.0F, 3.0F, 0.0F, 12.0F, 9.0F, 7.0F)
            .texOffs(11, 3)
            .addBox(-7.0F, 12.0F, -6.0F, 14.0F, 6.0F, 12.0F)
            .texOffs(144, 6)
            .addBox(-6.0F, 16.0F, -6.0F, 2.5F, 5.0F, 5.0F)
            .texOffs(130, 9)
            .addBox(-2.0F, 16.0F, -6.0F, 2.5F, 5.0F, 5.0F)
            .texOffs(135, 12)
            .addBox(2.0F, 16.0F, -6.0F, 2.5F, 5.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.08F, 0.0F, 0.0F)
      );
      PartDefinition p_left_leg = p_body.addOrReplaceChild(
         "left_leg",
         CubeListBuilder.create().texOffs(8, 2).addBox(-5.0F, 0.0F, -5.0F, 10.0F, 13.0F, 11.0F).texOffs(141, 5).addBox(-5.0F, -1.0F, -4.0F, 10.0F, 7.0F, 10.0F),
         PartPose.offsetAndRotation(-8.0F, 12.0F, 2.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_left_shin = p_left_leg.addOrReplaceChild(
         "left_shin",
         CubeListBuilder.create()
            .texOffs(15, 7)
            .addBox(-4.0F, 0.0F, -4.0F, 8.0F, 8.0F, 8.0F)
            .texOffs(129, 10)
            .addBox(-5.0F, 5.0F, -8.0F, 10.0F, 5.0F, 14.0F)
            .texOffs(134, 13)
            .addBox(-4.0F, 7.0F, -10.0F, 2.0F, 3.0F, 5.0F)
            .texOffs(139, 16)
            .addBox(-1.0F, 7.0F, -10.0F, 2.0F, 3.0F, 5.0F)
            .texOffs(144, 2)
            .addBox(2.0F, 7.0F, -10.0F, 2.0F, 3.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_right_arm = p_body.addOrReplaceChild(
         "right_arm",
         CubeListBuilder.create()
            .texOffs(3, 12)
            .addBox(-5.0F, -3.0F, -5.0F, 10.0F, 17.0F, 11.0F)
            .texOffs(136, 15)
            .addBox(-6.0F, -5.0F, -4.0F, 12.0F, 8.0F, 11.0F),
         PartPose.offsetAndRotation(15.0F, -8.0F, 0.0F, 0.0F, 0.0F, -0.08F)
      );
      PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild(
         "right_forearm",
         CubeListBuilder.create()
            .texOffs(10, 0)
            .addBox(-5.0F, -1.0F, -5.0F, 10.0F, 14.0F, 11.0F)
            .texOffs(143, 3)
            .addBox(-5.0F, 3.0F, 0.0F, 10.0F, 9.0F, 7.0F)
            .texOffs(1, 6)
            .addBox(-6.0F, 12.0F, -6.0F, 12.0F, 6.0F, 12.0F)
            .texOffs(134, 9)
            .addBox(-5.0F, 16.0F, -6.0F, 2.5F, 5.0F, 5.0F)
            .texOffs(139, 12)
            .addBox(-1.0F, 16.0F, -6.0F, 2.5F, 5.0F, 5.0F)
            .texOffs(144, 15)
            .addBox(3.0F, 16.0F, -6.0F, 2.5F, 5.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.08F, 0.0F, 0.0F)
      );
      PartDefinition p_right_leg = p_body.addOrReplaceChild(
         "right_leg",
         CubeListBuilder.create()
            .texOffs(17, 5)
            .addBox(-5.0F, 0.0F, -5.0F, 10.0F, 13.0F, 11.0F)
            .texOffs(131, 8)
            .addBox(-5.0F, -1.0F, -4.0F, 10.0F, 7.0F, 10.0F),
         PartPose.offsetAndRotation(8.0F, 12.0F, 2.0F, 0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_right_shin = p_right_leg.addOrReplaceChild(
         "right_shin",
         CubeListBuilder.create()
            .texOffs(5, 10)
            .addBox(-4.0F, 0.0F, -4.0F, 8.0F, 8.0F, 8.0F)
            .texOffs(138, 13)
            .addBox(-5.0F, 5.0F, -8.0F, 10.0F, 5.0F, 14.0F)
            .texOffs(143, 16)
            .addBox(-4.0F, 7.0F, -10.0F, 2.0F, 3.0F, 5.0F)
            .texOffs(129, 2)
            .addBox(-1.0F, 7.0F, -10.0F, 2.0F, 3.0F, 5.0F)
            .texOffs(134, 5)
            .addBox(2.0F, 7.0F, -10.0F, 2.0F, 3.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 256, 256);
   }

   private GlebaDevourerGeometry() {
   }
}
