package ar.hombrosafio.limbo.leviatan;

import com.mojang.math.Axis;
import ar.hombrosafio.limbo.Limbo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import ar.hombrosafio.compat.cliente.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import ar.hombrosafio.compat.cliente.SubmitNodeCollector;
import ar.hombrosafio.compat.cliente.EntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.BoatRenderState;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import net.minecraft.client.renderer.RenderType;
import ar.hombrosafio.compat.cliente.RenderTypes;
import ar.hombrosafio.compat.cliente.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class LeviatanClient {
   static final ModelLayerLocation CANOE = new ModelLayerLocation(Limbo.id("leviatan_canoe"), "main");
   static final ModelLayerLocation CANOE_PATCH = new ModelLayerLocation(Limbo.id("leviatan_canoe"), "water_patch");
   static final ResourceLocation CANOE_TEXTURE = Limbo.id("textures/entity/leviatan_canoe.png");
   static final ResourceLocation SKIN = Limbo.id("textures/entity/leviatan_skin.png");
   static final ResourceLocation GLOW = Limbo.id("textures/entity/leviatan_glow.png");
   static final ResourceLocation LIGHT = Limbo.id("textures/entity/leviatan_light.png");
   static final ResourceLocation WATER = Limbo.id("textures/entity/leviatan_water.png");
   private static final int FULL = 15728880;
   static final double STEP = 1.4;
   static final double HEAD = 1.5;
   private static final int BONE = -1911060;
   private static final int DARK = -14018504;
   private static final int PUPIL = -16317940;
   private static final int EYE = -796417;

   private LeviatanClient() {
   }

   public static void register() {
      EntityModelLayerRegistry.registerModelLayer(CANOE, LeviatanClient::canoeLayer);
      EntityModelLayerRegistry.registerModelLayer(CANOE_PATCH, LeviatanClient::patchLayer);
      EntityRendererRegistry.register(Leviatan.CANOE, LeviatanClient.CanoeRenderer::new);
      EntityRendererRegistry.register(Leviatan.BOSS, LeviatanClient.BossRenderer::new);
      EntityRendererRegistry.register(Leviatan.PART, NoopRenderer::new);
      EntityRendererRegistry.register(Leviatan.HAZARD, LeviatanClient.HazardRenderer::new);
   }

   static void add(SubmitNodeCollector n, PoseStack p, RenderType type, int light, Consumer<LeviatanMesh> draw) {
      n.submitCustomGeometry(p, type, (pose, v) -> draw.accept(new LeviatanMesh(pose, v, light)));
   }

   private static LayerDefinition canoeLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      root.addOrReplaceChild("bottom", CubeListBuilder.create().texOffs(0, 0).addBox(-56.0F, 4.0F, -6.0F, 112.0F, 2.0F, 12.0F), PartPose.ZERO);
      root.addOrReplaceChild("left", CubeListBuilder.create().texOffs(0, 16).addBox(-56.0F, -3.0F, 6.0F, 112.0F, 8.0F, 2.0F), PartPose.ZERO);
      root.addOrReplaceChild("right", CubeListBuilder.create().texOffs(0, 28).addBox(-56.0F, -3.0F, -8.0F, 112.0F, 8.0F, 2.0F), PartPose.ZERO);
      root.addOrReplaceChild("rail_left", CubeListBuilder.create().texOffs(0, 40).addBox(-56.0F, -4.0F, 5.5F, 112.0F, 1.0F, 3.0F), PartPose.ZERO);
      root.addOrReplaceChild("rail_right", CubeListBuilder.create().texOffs(0, 46).addBox(-56.0F, -4.0F, -8.5F, 112.0F, 1.0F, 3.0F), PartPose.ZERO);
      root.addOrReplaceChild(
         "bow",
         CubeListBuilder.create()
            .texOffs(0, 52)
            .addBox(56.0F, -3.0F, -5.0F, 5.0F, 9.0F, 10.0F)
            .texOffs(32, 52)
            .addBox(61.0F, -4.0F, -3.0F, 5.0F, 9.0F, 6.0F)
            .texOffs(56, 52)
            .addBox(66.0F, -7.0F, -1.5F, 3.0F, 11.0F, 3.0F)
            .texOffs(72, 52)
            .addBox(68.0F, -11.0F, -1.0F, 2.0F, 5.0F, 2.0F),
         PartPose.ZERO
      );
      root.addOrReplaceChild(
         "stern",
         CubeListBuilder.create()
            .texOffs(0, 52)
            .addBox(-61.0F, -3.0F, -5.0F, 5.0F, 9.0F, 10.0F)
            .texOffs(32, 52)
            .addBox(-66.0F, -4.0F, -3.0F, 5.0F, 9.0F, 6.0F)
            .texOffs(56, 52)
            .addBox(-69.0F, -7.0F, -1.5F, 3.0F, 11.0F, 3.0F),
         PartPose.ZERO
      );
      CubeListBuilder benches = CubeListBuilder.create();

      for (int i = 0; i < 6; i++) {
         benches.texOffs(84, 52).addBox((float)(LeviatanCanoe.SEAT[i] * 16.0) - 1.5F, 0.0F, -6.0F, 3.0F, 1.0F, 12.0F);
      }

      root.addOrReplaceChild("benches", benches, PartPose.ZERO);
      root.addOrReplaceChild("bow_eye", CubeListBuilder.create().texOffs(150, 52).addBox(68.5F, -10.0F, -1.5F, 1.0F, 2.0F, 3.0F), PartPose.ZERO);
      root.addOrReplaceChild(
         "left_paddle",
         CubeListBuilder.create().texOffs(160, 64).addBox(-1.0F, 0.0F, -5.0F, 2.0F, 2.0F, 18.0F).addBox(-1.001F, -3.0F, 8.0F, 1.0F, 6.0F, 7.0F),
         PartPose.offsetAndRotation(-48.0F, -5.0F, 6.0F, 0.0F, 0.0F, (float) (Math.PI / 16))
      );
      root.addOrReplaceChild(
         "right_paddle",
         CubeListBuilder.create().texOffs(160, 88).addBox(-1.0F, 0.0F, -5.0F, 2.0F, 2.0F, 18.0F).addBox(0.001F, -3.0F, 8.0F, 1.0F, 6.0F, 7.0F),
         PartPose.offsetAndRotation(-48.0F, -5.0F, -6.0F, 0.0F, (float) Math.PI, (float) (Math.PI / 16))
      );
      return LayerDefinition.create(mesh, 256, 128);
   }

   private static LayerDefinition patchLayer() {
      MeshDefinition mesh = new MeshDefinition();
      mesh.getRoot()
         .addOrReplaceChild(
            "water_patch",
            CubeListBuilder.create().texOffs(0, 0).addBox(-58.0F, -6.0F, -3.0F, 116.0F, 12.0F, 3.0F),
            PartPose.offsetAndRotation(0.0F, -3.0F, 1.0F, (float) (Math.PI / 2), 0.0F, 0.0F)
         );
      return LayerDefinition.create(mesh, 0, 0);
   }

   static float radius(double t) {
      double s = t < 0.22 ? 1.0 : 1.0 - Math.pow((t - 0.22) / 0.78, 1.35);
      double k = Math.clamp(t / 0.13, 0.0, 1.0);
      double neck = 0.55 + 0.45 * k * k * (3.0 - 2.0 * k);
      return (float)(0.45 + 2.9 * s * neck);
   }

   static Vec3 eyeAt(Vec3 f, Vec3 up, Vec3 side, int sgn, double k) {
      return f.scale(3.3 * k).add(up.scale(1.05 * k)).add(side.scale(sgn * 1.56 * k));
   }

   private static final class BossRenderer extends EntityRenderer<LeviatanBoss, LeviatanClient.BossState> {
      BossRenderer(Context c) {
         super(c);
         this.shadowRadius = 0.0F;
      }

      public LeviatanClient.BossState createRenderState() {
         return new LeviatanClient.BossState();
      }

      protected AABB getBoundingBoxForCulling(LeviatanBoss e, float partial) {
         return e.getBoundingBox().inflate(70.0);
      }

      public void extractRenderState(LeviatanBoss e, LeviatanClient.BossState s, float partial) {
         super.extractRenderState(e, s, partial);
         Vec3 base = e.getPosition(partial);
         double lag = e.position().distanceTo(base);
         int rings = 42;
         s.body = new Vec3[rings];
         s.body[0] = Vec3.ZERO;

         for (int i = 1; i < rings; i++) {
            s.body[i] = e.alongBody(lag + i * 1.4).subtract(base);
         }

         s.forward = Vec3.directionFromRotation(e.getViewXRot(partial), e.getViewYRot(partial));
         s.jaw = e.jaw(partial);
         s.time = e.tickCount + partial;
         s.phase = e.phase();
         s.hurt = e.hurtTime > 0;
      }

      public void submit(LeviatanClient.BossState s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
         if (s.body.length < 2) {
            super.submit(s, p, n, camera);
         } else {
            int skin = s.hurt ? -25904 : -1;
            int light = Math.max(s.lightCoords, 5242960);
            float time = s.time;
            Vec3 f = s.forward;
            Vec3[] fr = LeviatanMesh.frame(f);
            Vec3 up = fr[0];
            Vec3 side = fr[1];
            int n0 = s.body.length;
            Vec3[] points = new Vec3[n0];
            float[] radii = new float[n0];

            for (int i = 0; i < n0; i++) {
               double t = (double)i / (n0 - 1);
               radii[i] = LeviatanClient.radius(t) * (1.0F + 0.05F * (float)Math.sin(i * 2.2));
               points[i] = s.body[i].add(f.scale(i == 0 ? 1.8 : 0.0));
            }

            Vec3[] bent = new Vec3[n0];

            for (int i = 0; i < n0; i++) {
               Vec3 dir = i < n0 - 1 ? points[i + 1].subtract(points[i]) : points[i].subtract(points[i - 1]);
               Vec3[] lf = LeviatanMesh.frame(dir.lengthSqr() < 1.0E-6 ? f.scale(-1.0) : dir.normalize());
               double t = (double)i / (n0 - 1);
               double amp = Math.min(1.0, i / 5.0) * (0.25 + 1.3 * t);
               bent[i] = points[i]
                  .add(lf[1].scale(Math.sin(time * 0.16 - i * 0.42) * amp))
                  .add(lf[0].scale(Math.sin(time * 0.1 - i * 0.3) * 0.2 * Math.min(1.0, i / 6.0)));
            }

            Vec3[][] frames = new Vec3[n0][];

            for (int i = 0; i < n0; i++) {
               Vec3 dir = i < n0 - 1 ? bent[i + 1].subtract(bent[i]) : bent[i].subtract(bent[i - 1]);
               frames[i] = LeviatanMesh.frame(dir.lengthSqr() < 1.0E-6 ? f.scale(-1.0) : dir.normalize());
            }

            LeviatanClient.add(n, p, RenderTypes.entityCutout(LeviatanClient.SKIN), light, m -> m.tube(bent, radii, 18, skin, 0.16F, 0.0F));
            float pulse = 0.75F + 0.25F * (float)Math.sin(time * 0.15);
            float[] glowRadii = (float[])radii.clone();

            for (int i = 0; i < glowRadii.length; i++) {
               glowRadii[i] *= 1.012F;
            }

            LeviatanClient.add(
               n, p, RenderTypes.eyes(LeviatanClient.GLOW), 15728880, m -> m.tube(bent, glowRadii, 18, LeviatanMesh.argb(16777215, pulse), 0.16F, 0.0F)
            );
            LeviatanClient.add(n, p, RenderTypes.entityCutout(LeviatanClient.LIGHT), light, m -> {
               for (int i = 2; i < n0 - 4; i += 2) {
                  double t = (double)i / (n0 - 1);
                  double h = 1.1 + 2.6 * (1.0 - t);
                  Vec3 top = frames[i][0];
                  Vec3 backx = bent[i + 1].subtract(bent[i]).normalize();
                  Vec3 base = bent[i].add(top.scale(radii[i] * 0.85));
                  m.cone(base, base.add(top.scale(h)).add(backx.scale(h * 0.55)), 0.32F * (float)(1.4 - t), 6, -14018504);
               }
            });
            LeviatanClient.add(n, p, RenderTypes.eyes(LeviatanClient.LIGHT), 15728880, m -> {
               for (int i = 2; i < n0 - 4; i += 2) {
                  double t = (double)i / (n0 - 1);
                  double h = 1.1 + 2.6 * (1.0 - t);
                  Vec3 top = frames[i][0];
                  Vec3 backx = bent[i + 1].subtract(bent[i]).normalize();
                  Vec3 base = bent[i].add(top.scale(radii[i] * 0.85));
                  Vec3 tip = base.add(top.scale(h)).add(backx.scale(h * 0.55));
                  Vec3 next = bent[i + 2].add(frames[i + 2][0].scale(radii[i + 2] * 0.85));
                  Vec3 low = base.add(tip.subtract(base).scale(0.7));
                  m.fin(base, next, low, LeviatanMesh.argb(6954928, 0.22F * pulse), LeviatanMesh.argb(11816191, 0.38F));
                  m.sphere(tip, 0.16F * (float)(1.6 - t), 4, 6, LeviatanMesh.argb(15124735, 0.9F * pulse));
               }

               fins(m, bent, frames, radii, 3, 4.2, time, 0.0);
               fins(m, bent, frames, radii, (int)(n0 * 0.55), 2.6, time, 1.3);

               for (int g = 0; g < 3; g++) {
                  int i = 1 + g;
                  if (i >= n0) {
                     break;
                  }

                  for (int sgn = -1; sgn <= 1; sgn += 2) {
                     Vec3[] arc = new Vec3[5];
                     float[] r = new float[5];

                     for (int kx = 0; kx < 5; kx++) {
                        double a = Math.toRadians(70 + kx * 10) * sgn;
                        arc[kx] = bent[i].add(frames[i][0].scale(Math.cos(a) * radii[i] * 1.02)).add(frames[i][1].scale(Math.sin(a) * radii[i] * 1.02));
                        r[kx] = 0.09F;
                     }

                     m.tube(arc, r, 4, LeviatanMesh.argb(11816191, 0.6F + 0.4F * pulse), 0.5F, 0.0F);
                  }
               }

               Vec3 tail = bent[n0 - 1];
               Vec3 dir = tail.subtract(bent[n0 - 3]);
               if (dir.lengthSqr() > 1.0E-6) {
                  dir = dir.normalize();
                  Vec3[] tf = frames[n0 - 1];
                  double sway = Math.sin(time * 0.2) * 0.8;
                  Vec3 tip = tail.add(dir.scale(5.0));

                  for (int sgn = -1; sgn <= 1; sgn += 2) {
                     Vec3 outer = tip.add(tf[1].scale(sgn * 4 + sway)).add(tf[0].scale(0.6));
                     m.fin(tail, outer, tip.add(tf[0].scale(0.3)), LeviatanMesh.argb(6954928, 0.55F), LeviatanMesh.argb(11816191, 0.65F));
                     m.tube(new Vec3[]{tail, outer}, new float[]{0.14F, 0.05F}, 4, LeviatanMesh.argb(15124735, 0.8F), 0.3F, 0.0F);
                  }
               }
            });
            double jaw = Math.toRadians(12.0F + s.jaw * 38.0F);
            double k = 1.5;
            Vec3 jawDir = f.scale(Math.cos(jaw)).subtract(up.scale(Math.sin(jaw)));
            Vec3 jawCross = side.cross(jawDir).normalize();
            Vec3 jawUp = jawCross.dot(up) < 0.0 ? jawCross.scale(-1.0) : jawCross;
            Vec3 hinge = f.scale(1.0 * k).subtract(up.scale(0.5 * k));
            Vec3[] hornL = new Vec3[5];
            Vec3[] hornR = new Vec3[5];
            float[] hornRadius = new float[]{0.55F * (float)k, 0.45F * (float)k, 0.32F * (float)k, 0.18F * (float)k, 0.04F * (float)k};

            for (int i = 0; i < 5; i++) {
               Vec3 back = f.scale((1.6 - i * 1.35) * k).add(up.scale((1.7 + i * 0.45 + (i > 2 ? (i - 2) * 0.5 : 0.0)) * k));
               hornL[i] = back.add(side.scale((1.2 + i * 0.42) * k));
               hornR[i] = back.subtract(side.scale((1.2 + i * 0.42) * k));
            }

            LeviatanClient.add(
               n,
               p,
               RenderTypes.entityCutout(LeviatanClient.SKIN),
               light,
               m -> {
                  m.ellipsoid(f.scale(1.5 * k).add(up.scale(0.55 * k)), side.scale(2.25 * k), up.scale(1.75 * k), f.scale(2.5 * k), 10, 14, skin);
                  m.ellipsoid(f.scale(4.6 * k).add(up.scale(0.45 * k)), side.scale(1.65 * k), up.scale(0.82 * k), f.scale(3.2 * k), 8, 14, skin);
                  m.ellipsoid(hinge.add(jawDir.scale(2.9 * k)), side.scale(1.5 * k), jawUp.scale(0.62 * k), jawDir.scale(3.3 * k), 8, 14, skin);
                  m.cone(hinge.add(jawDir.scale(5.9 * k)), hinge.add(jawDir.scale(6.6 * k)).add(jawUp.scale(0.7 * k)), 0.35F * (float)k, 6, skin);
                  m.tube(hornL, hornRadius, 8, skin, 0.3F, 0.0F);
                  m.tube(hornR, hornRadius, 8, skin, 0.3F, 0.0F);

                  for (int sgn = -1; sgn <= 1; sgn += 2) {
                     Vec3 low = f.scale(0.6 * k).add(up.scale(0.6 * k)).add(side.scale(sgn * 1.9 * k));
                     m.cone(low, low.subtract(f.scale(2.4 * k)).add(side.scale(sgn * 0.7 * k)).subtract(up.scale(0.3 * k)), 0.32F * (float)k, 6, skin);
                     Vec3[] brow = new Vec3[]{
                        f.scale(2.0 * k).add(up.scale(1.95 * k)).add(side.scale(sgn * 1.45 * k)),
                        f.scale(3.3 * k).add(up.scale(1.6 * k)).add(side.scale(sgn * 1.5 * k)),
                        f.scale(4.5 * k).add(up.scale(1.05 * k)).add(side.scale(sgn * 1.15 * k))
                     };
                     m.tube(brow, new float[]{0.5F * (float)k, 0.42F * (float)k, 0.18F * (float)k}, 8, skin, 0.3F, 0.0F);

                     for (int c = 0; c < 3; c++) {
                        Vec3 at = f.scale((2.0 + c * 0.75) * k).add(up.scale((2.15 - c * 0.2) * k)).add(side.scale(sgn * 1.45 * k));
                        m.cone(at, at.add(up.scale((0.8 - c * 0.18) * k)).subtract(f.scale(0.55 * k)), 0.17F * (float)k, 5, skin);
                     }

                     for (int c = 0; c < 3; c++) {
                        Vec3 at = f.scale((0.8 + c * 0.8) * k).add(side.scale(sgn * 2.0 * k)).subtract(up.scale((0.3 + c * 0.1) * k));
                        m.cone(at, at.add(side.scale(sgn * (1.1 - c * 0.25) * k)).subtract(f.scale(0.9 * k)), 0.24F * (float)k, 5, skin);
                     }

                     m.ellipsoid(
                        LeviatanClient.eyeAt(f, up, side, sgn, k).add(side.scale(sgn * -0.14 * k)),
                        side.scale(0.2 * k),
                        up.scale(0.5 * k),
                        f.scale(1.0 * k),
                        6,
                        10,
                        -14018504
                     );
                  }

                  for (int c = 0; c < 4; c++) {
                     Vec3 at = f.scale((0.2 + c * 0.9) * k).add(up.scale((2.2 - c * 0.05) * k));
                     m.cone(at, at.add(up.scale((1.1 - c * 0.18) * k)).subtract(f.scale(0.8 * k)), 0.22F * (float)k, 5, skin);
                  }

                  m.ellipsoid(
                     f.scale(3.4 * k).subtract(up.scale(0.35 * k)).add(jawDir.scale(0.3 * k)),
                     side.scale(1.25 * k),
                     up.scale(0.35 * k + s.jaw * 0.6 * k),
                     f.scale(2.6 * k),
                     6,
                     10,
                     -14018504
                  );
               }
            );
            LeviatanClient.add(n, p, RenderTypes.entityCutout(LeviatanClient.LIGHT), light, m -> {
               for (int t = 0; t < 8; t++) {
                  for (int sgn = -1; sgn <= 1; sgn += 2) {
                     double along = (2.0 + t * 0.72) * k;
                     double width = (1.42 - t * 0.13) * k;
                     double len = (0.55 + (t * 7 + (sgn > 0 ? 3 : 0)) % 5 * 0.13 + (t > 5 ? 0.3 : 0.0)) * k;
                     Vec3 upper = f.scale(along).subtract(up.scale(0.1 * k)).add(side.scale(sgn * width));
                     m.cone(upper, upper.subtract(up.scale(len)).add(side.scale(sgn * 0.08 * k)), 0.12F * (float)k, 4, -1911060);
                  }
               }

               for (int t = 0; t < 7; t++) {
                  for (int sgn = -1; sgn <= 1; sgn += 2) {
                     double along = (1.2 + t * 0.72) * k;
                     double width = (1.3 - t * 0.13) * k;
                     double len = (0.45 + (t * 5 + (sgn > 0 ? 1 : 0)) % 4 * 0.12) * k;
                     Vec3 lowerAt = hinge.add(jawDir.scale(along)).add(side.scale(sgn * width)).add(jawUp.scale(0.45 * k));
                     m.cone(lowerAt, lowerAt.add(jawUp.scale(len)), 0.11F * (float)k, 4, -1911060);
                  }
               }

               for (int sgn = -1; sgn <= 1; sgn += 2) {
                  Vec3 fang = f.scale(6.9 * k).add(side.scale(sgn * 0.6 * k)).subtract(up.scale(0.2 * k));
                  m.cone(fang, fang.subtract(up.scale(1.7 * k)).subtract(f.scale(0.2 * k)), 0.22F * (float)k, 5, -1911060);
                  Vec3 tusk = hinge.add(jawDir.scale(5.2 * k)).add(side.scale(sgn * 1.15 * k)).add(jawUp.scale(0.4 * k));
                  m.cone(tusk, tusk.add(jawUp.scale(1.5 * k)).add(side.scale(sgn * 0.35 * k)).subtract(jawDir.scale(0.3 * k)), 0.24F * (float)k, 5, -1911060);
               }
            });
            float eyeGlow = s.phase >= 3 ? 1.0F : 0.88F;
            LeviatanClient.add(n, p, RenderTypes.entityCutout(LeviatanClient.LIGHT), light, m -> {
               Vec3 slant = up.scale(Math.cos(Math.toRadians(35.0))).add(f.scale(-Math.sin(Math.toRadians(35.0))));
               Vec3 along = f.scale(Math.cos(Math.toRadians(35.0))).add(up.scale(Math.sin(Math.toRadians(35.0))));
               double width = (0.07 + 0.06 * s.jaw) * k;

               for (int sgn = -1; sgn <= 1; sgn += 2) {
                  m.ellipsoid(LeviatanClient.eyeAt(f, up, side, sgn, k), side.scale(0.205 * k), slant.scale(0.33 * k), along.scale(width), 8, 10, -16317940);
               }
            });
            LeviatanClient.add(
               n,
               p,
               RenderTypes.eyes(LeviatanClient.LIGHT),
               15728880,
               m -> {
                  Vec3 slant = up.scale(Math.cos(Math.toRadians(35.0))).add(f.scale(-Math.sin(Math.toRadians(35.0))));
                  Vec3 along = f.scale(Math.cos(Math.toRadians(35.0))).add(up.scale(Math.sin(Math.toRadians(35.0))));

                  for (int sgn = -1; sgn <= 1; sgn += 2) {
                     Vec3 eye = LeviatanClient.eyeAt(f, up, side, sgn, k);
                     m.ellipsoid(
                        eye.add(side.scale(sgn * -0.03 * k)),
                        side.scale(0.17 * k),
                        slant.scale(0.44 * k),
                        along.scale(0.9 * k),
                        8,
                        12,
                        LeviatanMesh.argb(11816191, 0.85F * eyeGlow)
                     );
                     m.ellipsoid(eye, side.scale(0.2 * k), slant.scale(0.34 * k), along.scale(0.7 * k), 8, 12, LeviatanMesh.argb(-796417, eyeGlow));
                     m.ellipsoid(
                        f.scale(7.1 * k).add(up.scale(0.95 * k)).add(side.scale(sgn * 0.45 * k)),
                        side.scale(0.08 * k),
                        up.scale(0.06 * k),
                        f.scale(0.32 * k),
                        4,
                        6,
                        LeviatanMesh.argb(11816191, 0.9F * eyeGlow)
                     );
                     Vec3[] vein = new Vec3[5];
                     float[] vr = new float[5];

                     for (int v = 0; v < 5; v++) {
                        vein[v] = f.scale((6.4 - v * 1.5) * k)
                           .add(up.scale((1.25 + v * 0.2 + (v == 1 ? 0.2 : 0.0)) * k))
                           .add(side.scale(sgn * (0.35 + v * 0.2) * k));
                        vr[v] = 0.06F * (float)k;
                     }

                     m.tube(vein, vr, 4, LeviatanMesh.argb(11816191, 0.55F + 0.35F * pulse), 0.3F, 0.0F);
                     Vec3 prev = null;

                     for (int r = 0; r < 4; r++) {
                        double a = Math.toRadians(30 + r * 26 + s.jaw * 14.0F);
                        Vec3 root = f.scale(0.1 * k).add(up.scale(0.5 * k)).add(side.scale(sgn * 1.9 * k));
                        Vec3 tip = root.add(up.scale(Math.cos(a) * 2.4 * k))
                           .add(side.scale(sgn * Math.sin(a) * 2.4 * k))
                           .subtract(f.scale(1.8 * k))
                           .add(f.scale(Math.sin(time * 0.13 + r) * 0.15));
                        m.tube(new Vec3[]{root, tip}, new float[]{0.16F * (float)k, 0.04F}, 5, LeviatanMesh.argb(15124735, 0.85F), 0.3F, 0.0F);
                        if (prev != null) {
                           m.fin(root, prev, tip, LeviatanMesh.argb(6954928, 0.6F * pulse), LeviatanMesh.argb(11816191, 0.75F));
                        }

                        prev = tip;
                     }

                     Vec3[] whisker = new Vec3[6];
                     float[] wr = new float[6];

                     for (int w = 0; w < 6; w++) {
                        double sway = Math.sin(time * 0.14 - w * 0.6) * 0.35 * w;
                        whisker[w] = hinge.add(jawDir.scale((5.4 - w * 1.0) * k))
                           .add(side.scale(sgn * (1.0 + w * 0.4 + sway * 0.3) * k))
                           .subtract(jawUp.scale((0.4 + w * 0.35) * k));
                        wr[w] = (float)((0.13 - w * 0.018) * k);
                     }

                     m.tube(whisker, wr, 5, LeviatanMesh.argb(11816191, 0.8F), 0.3F, 0.0F);
                  }

                  m.tube(new Vec3[]{hornL[3], hornL[4]}, new float[]{0.2F * (float)k, 0.05F}, 6, LeviatanMesh.argb(11816191, 0.85F), 0.3F, 0.0F);
                  m.tube(new Vec3[]{hornR[3], hornR[4]}, new float[]{0.2F * (float)k, 0.05F}, 6, LeviatanMesh.argb(11816191, 0.85F), 0.3F, 0.0F);
                  float open = Math.max(0.15F, s.jaw);
                  m.sphere(
                     f.scale(2.4 * k).subtract(up.scale(0.3 * k)), (0.7F + 0.6F * s.jaw) * (float)k, 6, 8, LeviatanMesh.argb(11816191, 0.55F + 0.4F * open)
                  );
                  if (s.jaw > 0.25F) {
                     for (int d = 0; d < 3; d++) {
                        double reach = (3.0 + d * 1.2) * k;
                        double off = (d - 1) * 0.7 * k;
                        Vec3 top = f.scale(reach).subtract(up.scale(0.35 * k)).add(side.scale(off));
                        Vec3 bottom = hinge.add(jawDir.scale(reach - 0.9 * k)).add(side.scale(off)).add(jawUp.scale(0.45 * k));
                        Vec3 mid = top.add(bottom).scale(0.5).subtract(f.scale(0.4 * k)).add(side.scale(Math.sin(time * 0.2 + d) * 0.15));
                        m.tube(
                           new Vec3[]{top, mid, bottom},
                           new float[]{0.07F * (float)k, 0.04F * (float)k, 0.07F * (float)k},
                           4,
                           LeviatanMesh.argb(11816191, 0.7F * s.jaw),
                           0.3F,
                           0.0F
                        );
                     }
                  }
               }
            );
            super.submit(s, p, n, camera);
         }
      }

      private static void fins(LeviatanMesh m, Vec3[] bent, Vec3[][] frames, float[] radii, int i, double size, float time, double phase) {
         if (i >= 1 && i < bent.length - 1) {
            Vec3 back = bent[i + 1].subtract(bent[i]).normalize();
            double beat = Math.sin(time * 0.18 + phase) * 0.6;

            for (int sgn = -1; sgn <= 1; sgn += 2) {
               Vec3 root = bent[i].add(frames[i][1].scale(sgn * radii[i] * 0.9)).subtract(frames[i][0].scale(radii[i] * 0.3));
               Vec3 prev = null;

               for (int r = 0; r < 4; r++) {
                  double spread = r / 3.0;
                  Vec3 tip = root.add(frames[i][1].scale(sgn * size * (1.0 - spread * 0.35)))
                     .add(back.scale(size * (0.2 + spread * 0.9)))
                     .subtract(frames[i][0].scale(size * (0.15 + beat * 0.5) * (1.0 - spread * 0.5)));
                  m.tube(new Vec3[]{root, tip}, new float[]{0.13F, 0.04F}, 4, LeviatanMesh.argb(15124735, 0.75F), 0.3F, 0.0F);
                  if (prev != null) {
                     m.fin(root, prev, tip, LeviatanMesh.argb(6954928, 0.6F), LeviatanMesh.argb(11816191, 0.75F));
                  }

                  prev = tip;
               }
            }
         }
      }
   }

   static final class BossState extends EntityRenderState {
      Vec3[] body = new Vec3[0];
      Vec3 forward = new Vec3(0.0, 0.0, 1.0);
      float jaw;
      float time;
      int phase;
      boolean hurt;
   }

   private static final class CanoeRenderer extends net.minecraft.client.renderer.entity.EntityRenderer<LeviatanCanoe> {
      private final ModelPart model;
      private final ModelPart patch;

      CanoeRenderer(Context c) {
         super(c);
         this.shadowRadius = 1.6F;
         this.model = c.bakeLayer(LeviatanClient.CANOE);
         this.patch = c.bakeLayer(LeviatanClient.CANOE_PATCH);
      }

      public ResourceLocation getTextureLocation(LeviatanCanoe canoe) {
         return LeviatanClient.CANOE_TEXTURE;
      }

      public void render(LeviatanCanoe canoe, float yaw, float partial, PoseStack p, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
         p.pushPose();
         p.translate(0.0F, 0.375F, 0.0F);
         p.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
         float hurt = canoe.getHurtTime() - partial;
         if (hurt > 0.0F) {
            p.mulPose(Axis.XP.rotationDegrees(net.minecraft.util.Mth.sin(hurt) * hurt * Math.max(canoe.getDamage() - partial, 0.0F) / 10.0F * canoe.getHurtDir()));
         }

         p.scale(-1.0F, -1.0F, 1.0F);
         p.mulPose(Axis.YP.rotationDegrees(90.0F));
         for (int side = 0; side < 2; side++) {
            String name = side == 0 ? "left_paddle" : "right_paddle";
            if (this.model.hasChild(name)) {
               ModelPart paddle = this.model.getChild(name);
               float time = canoe.getRowingTime(side, partial);
               paddle.xRot = net.minecraft.util.Mth.clampedLerp((float)(-Math.PI / 3), (float)(-Math.PI / 12), (net.minecraft.util.Mth.sin(-time) + 1.0F) / 2.0F);
               paddle.yRot = net.minecraft.util.Mth.clampedLerp((float)(-Math.PI / 4), (float)(Math.PI / 4), (net.minecraft.util.Mth.sin(-time + 1.0F) + 1.0F) / 2.0F);
               if (side == 1) {
                  paddle.yRot = (float)Math.PI - paddle.yRot;
               }
            }
         }

         this.model.render(p, buffers.getBuffer(RenderTypes.entityCutout(LeviatanClient.CANOE_TEXTURE)), light, OverlayTexture.NO_OVERLAY);
         if (!canoe.isUnderWater()) {
            this.patch.render(p, buffers.getBuffer(RenderTypes.waterMask()), light, OverlayTexture.NO_OVERLAY);
         }

         p.popPose();
         super.render(canoe, yaw, partial, p, buffers, light);
      }
   }

   private static final class HazardRenderer extends EntityRenderer<LeviatanHazard, LeviatanClient.HazardState> {
      HazardRenderer(Context c) {
         super(c);
         this.shadowRadius = 0.0F;
      }

      public LeviatanClient.HazardState createRenderState() {
         return new LeviatanClient.HazardState();
      }

      protected AABB getBoundingBoxForCulling(LeviatanHazard e, float partial) {
         return e.getBoundingBox().inflate(70.0);
      }

      public void extractRenderState(LeviatanHazard e, LeviatanClient.HazardState s, float partial) {
         super.extractRenderState(e, s, partial);
         s.kind = e.kind();
         s.fuse = e.fuse();
         s.life = e.life();
         s.age = e.age(partial);
         s.a = e.a();
         s.b = e.b();
         s.angle = e.angle();
         s.origin = e.origin().subtract(e.getPosition(partial));
      }

      public void submit(LeviatanClient.HazardState s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
         switch (s.kind) {
            case 0:
               charge(s, p, n);
               break;
            case 1:
               spit(s, p, n);
               break;
            case 2:
               wave(s, p, n);
               break;
            case 3:
               tide(s, p, n);
               break;
            case 4:
               burst(s, p, n);
         }

         super.submit(s, p, n, camera);
      }

      private static float clamp(float v) {
         return Math.clamp(v, 0.0F, 1.0F);
      }

      private static void charge(LeviatanClient.HazardState s, PoseStack p, SubmitNodeCollector n) {
         float t = clamp(s.age / s.fuse);
         float after = s.age - s.fuse;
         float fade = after < 0.0F ? 1.0F : clamp(1.0F - after / 20.0F);
         Vec3 in = new Vec3(-Math.cos(s.angle), 0.0, -Math.sin(s.angle));
         Vec3 side = new Vec3(-in.z, 0.0, in.x);
         double w = s.b;
         double len = s.a;
         double fill = len * t;
         float y = 0.08F;
         LeviatanClient.add(
            n,
            p,
            RenderTypes.entityTranslucent(LeviatanClient.WATER),
            15728880,
            m -> {
               m.flat(
                  side.scale(w).add(0.0, y, 0.0),
                  side.scale(w).add(in.scale(len)).add(0.0, y, 0.0),
                  side.scale(-w).add(in.scale(len)).add(0.0, y, 0.0),
                  side.scale(-w).add(0.0, y, 0.0),
                  0.0F,
                  0.0F,
                  2.0F,
                  6.0F,
                  LeviatanMesh.argb(2755136, 0.45F * fade)
               );
               m.flat(
                  side.scale(w).add(0.0, y + 0.01, 0.0),
                  side.scale(w).add(in.scale(fill)).add(0.0, y + 0.01, 0.0),
                  side.scale(-w).add(in.scale(fill)).add(0.0, y + 0.01, 0.0),
                  side.scale(-w).add(0.0, y + 0.01, 0.0),
                  0.0F,
                  0.0F,
                  2.0F,
                  4.0F,
                  LeviatanMesh.argb(11816191, (0.35F + 0.4F * t) * fade)
               );
            }
         );
         LeviatanClient.add(
            n,
            p,
            RenderTypes.eyes(LeviatanClient.LIGHT),
            15728880,
            m -> {
               for (int sgn = -1; sgn <= 1; sgn += 2) {
                  Vec3 edge = side.scale(sgn * w);
                  Vec3 inner = side.scale(sgn * (w - 0.35));
                  m.flat(
                     edge.add(0.0, y + 0.02, 0.0),
                     edge.add(in.scale(len)).add(0.0, y + 0.02, 0.0),
                     inner.add(in.scale(len)).add(0.0, y + 0.02, 0.0),
                     inner.add(0.0, y + 0.02, 0.0),
                     0.4F,
                     0.4F,
                     0.6F,
                     0.6F,
                     LeviatanMesh.argb(11816191, fade)
                  );
               }

               Vec3 front = in.scale(fill);
               m.flat(
                  side.scale(w).add(front).add(0.0, y + 0.03, 0.0),
                  side.scale(w).add(front).add(in.scale(0.5)).add(0.0, y + 0.03, 0.0),
                  side.scale(-w).add(front).add(in.scale(0.5)).add(0.0, y + 0.03, 0.0),
                  side.scale(-w).add(front).add(0.0, y + 0.03, 0.0),
                  0.4F,
                  0.4F,
                  0.6F,
                  0.6F,
                  LeviatanMesh.argb(15124735, fade * (after < 0.0F ? 1 : 0))
               );
            }
         );
      }

      private static void spit(LeviatanClient.HazardState s, PoseStack p, SubmitNodeCollector n) {
         float r = s.a;
         float t = clamp(s.age / s.fuse);
         if (s.age < s.fuse) {
            LeviatanClient.add(
               n,
               p,
               RenderTypes.entityTranslucent(LeviatanClient.WATER),
               15728880,
               m -> m.annulus(
                  0.0, r * t, 0.0, Math.PI * 2, 36, 0.08F, LeviatanMesh.argb(2755136, 0.4F + t * 0.3F), LeviatanMesh.argb(6954928, 0.55F + t * 0.3F)
               )
            );
            LeviatanClient.add(n, p, RenderTypes.eyes(LeviatanClient.LIGHT), 15728880, m -> {
               m.annulus(r - 0.2, r + 0.2, 0.0, Math.PI * 2, 36, 0.1F, LeviatanMesh.argb(11816191, 0.8F), LeviatanMesh.argb(11816191, 0.8F));

               for (int trail = 0; trail < 5; trail++) {
                  float at = Math.max(0.0F, t - trail * 0.03F);
                  Vec3 pos = s.origin.lerp(Vec3.ZERO, at).add(0.0, Math.sin(at * Math.PI) * 12.0, 0.0);
                  m.sphere(pos, 1.1F - trail * 0.18F, 6, 8, LeviatanMesh.argb(11816191, 1.0F - trail * 0.18F));
               }
            });
         } else {
            float after = s.age - s.fuse;
            float k = clamp(after / 14.0F);
            LeviatanClient.add(
               n,
               p,
               RenderTypes.eyes(LeviatanClient.LIGHT),
               15728880,
               m -> m.annulus(r * k, r * k + 0.6, 0.0, Math.PI * 2, 36, 0.1F, LeviatanMesh.argb(15124735, 1.0F - k), LeviatanMesh.argb(11816191, 0.0F))
            );
            LeviatanClient.add(
               n,
               p,
               RenderTypes.entityTranslucent(LeviatanClient.WATER),
               15728880,
               m -> m.annulus(
                  0.0,
                  r,
                  0.0,
                  Math.PI * 2,
                  36,
                  0.08F,
                  LeviatanMesh.argb(6954928, 0.6F * (1.0F - clamp(after / 20.0F))),
                  LeviatanMesh.argb(2755136, 0.3F * (1.0F - clamp(after / 20.0F)))
               )
            );
         }
      }

      private static void wave(LeviatanClient.HazardState s, PoseStack p, SubmitNodeCollector n) {
         Vec3 dir = new Vec3(Math.cos(s.angle), 0.0, Math.sin(s.angle));
         Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
         double half = s.a;
         if (s.age < s.fuse) {
            float t = clamp(s.age / s.fuse);
            Vec3 line = dir.scale(-half);
            LeviatanClient.add(
               n,
               p,
               RenderTypes.eyes(LeviatanClient.LIGHT),
               15728880,
               m -> m.flat(
                  line.add(side.scale(half)).add(0.0, 0.1, 0.0),
                  line.add(side.scale(half)).add(dir.scale(1.2)).add(0.0, 0.1, 0.0),
                  line.add(side.scale(-half)).add(dir.scale(1.2)).add(0.0, 0.1, 0.0),
                  line.add(side.scale(-half)).add(0.0, 0.1, 0.0),
                  0.4F,
                  0.4F,
                  0.6F,
                  0.6F,
                  LeviatanMesh.argb(11816191, t)
               )
            );
         } else {
            float t = clamp((s.age - s.fuse) / 80.0F);
            if (!(t >= 1.0F)) {
               Vec3 front = dir.scale(-half + t * 2.0F * half);
               double h = s.b;
               LeviatanClient.add(
                  n,
                  p,
                  RenderTypes.entityTranslucent(LeviatanClient.WATER),
                  15728880,
                  m -> {
                     int cuts = 24;

                     for (int i = 0; i < cuts; i++) {
                        double a = -half + 2.0 * half * i / cuts;
                        double b = -half + 2.0 * half * (i + 1) / cuts;
                        double ha = h * (1.0 + 0.18 * Math.sin(a * 0.7 + s.age * 0.4));
                        double hb = h * (1.0 + 0.18 * Math.sin(b * 0.7 + s.age * 0.4));
                        Vec3 fa = front.add(side.scale(a));
                        Vec3 fb = front.add(side.scale(b));
                        m.flat(
                           fa,
                           fa.add(0.0, ha, 0.0),
                           fb.add(0.0, hb, 0.0),
                           fb,
                           (float)i / cuts,
                           0.0F,
                           (float)(i + 1) / cuts,
                           1.0F,
                           LeviatanMesh.argb(10115800, 0.55F)
                        );
                        m.flat(
                           fa.add(0.0, ha, 0.0),
                           fa.add(dir.scale(-4.5)),
                           fb.add(dir.scale(-4.5)),
                           fb.add(0.0, hb, 0.0),
                           (float)i / cuts,
                           0.0F,
                           (float)(i + 1) / cuts,
                           1.0F,
                           LeviatanMesh.argb(6954928, 0.45F)
                        );
                     }
                  }
               );
               LeviatanClient.add(
                  n,
                  p,
                  RenderTypes.eyes(LeviatanClient.LIGHT),
                  15728880,
                  m -> {
                     int cuts = 24;

                     for (int i = 0; i < cuts; i++) {
                        double a = -half + 2.0 * half * i / cuts;
                        double b = -half + 2.0 * half * (i + 1) / cuts;
                        double ha = h * (1.0 + 0.18 * Math.sin(a * 0.7 + s.age * 0.4));
                        double hb = h * (1.0 + 0.18 * Math.sin(b * 0.7 + s.age * 0.4));
                        Vec3 fa = front.add(side.scale(a)).add(0.0, ha, 0.0);
                        Vec3 fb = front.add(side.scale(b)).add(0.0, hb, 0.0);
                        m.flat(
                           fa.add(0.0, -0.25, 0.0),
                           fa.add(0.0, 0.12, 0.0),
                           fb.add(0.0, 0.12, 0.0),
                           fb.add(0.0, -0.25, 0.0),
                           0.4F,
                           0.4F,
                           0.6F,
                           0.6F,
                           LeviatanMesh.argb(15124735, 0.9F)
                        );
                     }
                  }
               );
            }
         }
      }

      private static void tide(LeviatanClient.HazardState s, PoseStack p, SubmitNodeCollector n) {
         float rise = clamp(s.age / s.fuse);
         float fall = clamp((s.age - s.fuse - 200.0F) / 30.0F);
         float level = s.b * rise * (1.0F - fall) + 0.05F;
         float r = s.a;
         LeviatanClient.add(n, p, RenderTypes.entityTranslucent(LeviatanClient.WATER), 15728880, m -> {
            m.annulus(0.0, r, 0.0, Math.PI * 2, 64, level, LeviatanMesh.argb(2755136, 0.82F), LeviatanMesh.argb(6954928, 0.75F));

            for (int i = 0; i < 64; i++) {
               double a = (Math.PI * 2) * i / 64.0;
               double b = (Math.PI * 2) * (i + 1) / 64.0;
               Vec3 pa = new Vec3(Math.cos(a) * r, 0.0, Math.sin(a) * r);
               Vec3 pb = new Vec3(Math.cos(b) * r, 0.0, Math.sin(b) * r);
               m.flat(pa, pa.add(0.0, level, 0.0), pb.add(0.0, level, 0.0), pb, i / 8.0F, 0.0F, (i + 1) / 8.0F, 1.0F, LeviatanMesh.argb(6954928, 0.7F));
            }
         });
         LeviatanClient.add(
            n,
            p,
            RenderTypes.eyes(LeviatanClient.LIGHT),
            15728880,
            m -> m.annulus(
               r - 0.4,
               r,
               0.0,
               Math.PI * 2,
               64,
               level + 0.02F,
               LeviatanMesh.argb(11816191, 0.9F * (1.0F - fall)),
               LeviatanMesh.argb(11816191, 0.9F * (1.0F - fall))
            )
         );
      }

      private static void burst(LeviatanClient.HazardState s, PoseStack p, SubmitNodeCollector n) {
         float t = clamp(s.age / s.life);
         float r = 4.0F + t * 24.0F * s.a;
         LeviatanClient.add(n, p, RenderTypes.eyes(LeviatanClient.LIGHT), 15728880, m -> {
            m.annulus(Math.max(0.0, r - 2.5), r, 0.0, Math.PI * 2, 48, 0.3F, LeviatanMesh.argb(11816191, 0.0F), LeviatanMesh.argb(15124735, 1.0F - t));
            m.sphere(Vec3.ZERO, 2.0F + t * 6.0F, 8, 10, LeviatanMesh.argb(11816191, (1.0F - t) * 0.5F));
         });
      }
   }

   static final class HazardState extends EntityRenderState {
      int kind;
      int fuse;
      int life;
      float age;
      float a;
      float b;
      float angle;
      Vec3 origin = Vec3.ZERO;
   }
}
