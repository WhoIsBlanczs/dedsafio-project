package ar.hombrosafio.space;

import ar.hombrosafio.compat.cliente.C;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.Arrays;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import ar.hombrosafio.compat.cliente.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import ar.hombrosafio.compat.cliente.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import ar.hombrosafio.compat.cliente.SubmitNodeCollector;
import ar.hombrosafio.compat.cliente.EntityRenderer;
import ar.hombrosafio.compat.cliente.MobRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EyesLayer;
import ar.hombrosafio.compat.cliente.RenderLayer;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import ar.hombrosafio.compat.cliente.HumanoidRenderState;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import net.minecraft.client.renderer.RenderType;
import ar.hombrosafio.compat.cliente.RenderTypes;
import ar.hombrosafio.compat.cliente.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CubeClient {
   private static int state = 0;
   private static int minutes;
   private static BlockPos center;
   private static final int[][] FACES = new int[][]{{0, 2, 6, 4}, {1, 5, 7, 3}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 1, 3, 2}, {4, 6, 7, 5}};
   private static final double[][] NORMALS = new double[][]{
      {-1.0, 0.0, 0.0}, {1.0, 0.0, 0.0}, {0.0, -1.0, 0.0}, {0.0, 1.0, 0.0}, {0.0, 0.0, -1.0}, {0.0, 0.0, 1.0}
   };
   private static final int[] SHADES = new int[]{1909537, 1514266, 724237, 2765101, 1711901, 1316887};
   private static final ResourceLocation DRONE = Spaceflight.id("textures/entity/cube_drone.png");
   private static final ResourceLocation DRONE_GLOW = Spaceflight.id("textures/entity/cube_drone_glow.png");
   private static final ResourceLocation BEAM = Spaceflight.id("textures/entity/laser_beam.png");
   private static final ResourceLocation JETPACK = Spaceflight.id("textures/entity/space_suit_jetpack.png");
   private static final float[][] JETPACK_BOXES = new float[][]{
      {0.0F, 0.0F, -4.0F, 1.0F, 8.0F, 8.0F, 8.0F, 2.0F},
      {20.0F, 0.0F, -4.5F, 0.0F, 10.0F, 3.0F, 11.0F, 3.0F},
      {20.0F, 0.0F, 1.5F, 0.0F, 10.0F, 3.0F, 11.0F, 3.0F},
      {32.0F, 0.0F, -4.0F, 11.0F, 10.5F, 2.0F, 2.0F, 2.0F},
      {32.0F, 0.0F, 2.0F, 11.0F, 10.5F, 2.0F, 2.0F, 2.0F}
   };

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(CubePayload.TYPE, (v, c) -> c.client().execute(() -> {
         state = v.state();
         minutes = v.minutes();
         center = v.center() == Long.MIN_VALUE ? null : BlockPos.of(v.center());
      }));
      EntityRendererRegistry.register(Spaceflight.CUBE_DRONE, CubeClient.DroneRenderer::new);
      EntityRendererRegistry.register(
         Spaceflight.CUBE_GUNSHIP, c -> new CubeClient.ShipMobRenderer(c, new CubeClient.ShipModel(gunshipLayer()), "cube_gunship", 1.3F, 1.4F)
      );
      EntityRendererRegistry.register(
         Spaceflight.CUBE_CARRIER, c -> new CubeClient.ShipMobRenderer(c, new CubeClient.ShipModel(carrierLayer()), "cube_carrier", 2.0F, 3.0F)
      );
      EntityRendererRegistry.register(Spaceflight.CUBE_REACTOR, NoopRenderer::new);
      EntityRendererRegistry.register(Spaceflight.LASER_BOLT, CubeClient.LaserRenderer::new);
      BlasterClient.register();
      registerJetpack();
      HudElementRegistry.addLast(Spaceflight.id("cube_marker"), (g, d) -> marker(g));
   }

   private static boolean standing() {
      return center != null && (state == 1 || state == 2 || state == 3);
   }

   public static boolean inside(Minecraft mc, Vec3 pos) {
      if (standing() && CubeWorld.is(mc.level)) {
         double h = 39.5;
         return Math.abs(pos.x - center.getX() - 0.5) <= h && Math.abs(pos.y - center.getY() - 0.5) <= h && Math.abs(pos.z - center.getZ() - 0.5) <= h;
      } else {
         return false;
      }
   }

   private static void marker(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui && CubeWorld.is(mc.level) && standing()) {
         int w = g.guiWidth();
         int h = g.guiHeight();
         Camera camera = C.mainCamera(mc.gameRenderer);
         Vec3 d = Vec3.atCenterOf(center).subtract(C.position(camera));
         double dist = d.length();
         if (!(dist < 51.0) && !inside(mc, C.position(camera))) {
            double[] at = SpaceClient.project(mc, d, w, h);
            double view = mc.options.getEffectiveRenderDistance() * 16.0;
            if (at != null && dist > view - 24.0) {
               miniCube(g, mc, C.position(camera), w, h, (float)Math.clamp((dist - (view - 24.0)) / 32.0, 0.0, 1.0));
            }

            int cyan = -6033935;
            int red = -38310;
            int color = state == 3 ? red : cyan;
            int margin = 24;
            Font font = mc.font;
            String name = state == 3
               ? "CUBO PHORA · AUTODESTRUCCIÓN"
               : "CUBO PHORA · " + (dist >= 1000.0 ? String.format(Locale.ROOT, "%.1f km", new Object[]{dist / 1000.0}) : Math.round(dist) + " m");
            if (at != null && at[0] > margin && at[0] < w - margin && at[1] > margin && at[1] < h - margin) {
               int x = (int)Math.round(at[0]);
               int y = (int)Math.round(at[1]);
               double focal = h / 2.0 / Math.tan(Math.toRadians(C.getFov(camera) / 2.0));
               int s = (int)Math.clamp(focal * 79.0 / dist / 2.0 + 4.0, 10.0, 200.0);

               for (int sx = -1; sx <= 1; sx += 2) {
                  for (int sy = -1; sy <= 1; sy += 2) {
                     int cx = x + sx * s;
                     int cy = y + sy * s;
                     g.fill(Math.min(cx, cx - sx * 6), cy, Math.max(cx, cx - sx * 6) + 1, cy + 1, color);
                     g.fill(cx, Math.min(cy, cy - sy * 6), cx + 1, Math.max(cy, cy - sy * 6) + 1, color);
                  }
               }

               g.centeredText(font, name, x, y - s - 11, color);
            } else {
               double angle = SpaceClient.screenAngle(mc, d);
               int cx = w / 2;
               int cy = h / 2;
               int ex = cx + (int)(Math.cos(angle) * (w / 2 - margin));
               int ey = cy + (int)(Math.sin(angle) * (h / 2 - margin));
               ex = Math.clamp(ex, margin + 50, w - margin - 50);
               ey = Math.clamp(ey, 40, h - 70);
               String arrow = Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle)) ? (Math.cos(angle) > 0.0 ? "▶" : "◀") : (Math.sin(angle) > 0.0 ? "▼" : "▲");
               g.centeredText(font, arrow + " " + name, ex, ey - 4, color);
            }
         }
      }
   }

   private static void miniCube(GuiGraphicsExtractor g, Minecraft mc, Vec3 cam, int w, int h, float fade) {
      if (!(fade <= 0.0F)) {
         double hs = 39.5;
         Vec3 c = Vec3.atCenterOf(center);
         double[][] s = new double[8][];

         for (int i = 0; i < 8; i++) {
            Vec3 corner = c.add((i & 1) == 0 ? -hs : hs, (i & 2) == 0 ? -hs : hs, (i & 4) == 0 ? -hs : hs);
            s[i] = SpaceClient.project(mc, corner.subtract(cam), w, h);
            if (s[i] == null) {
               return;
            }
         }

         int a = Math.round(fade * 255.0F) << 24;

         for (int f = 0; f < 6; f++) {
            double[] n = NORMALS[f];
            Vec3 faceMid = c.add(n[0] * hs, n[1] * hs, n[2] * hs);
            Vec3 toCam = cam.subtract(faceMid);
            if (!(n[0] * toCam.x + n[1] * toCam.y + n[2] * toCam.z <= 0.0)) {
               int[] q = FACES[f];
               double[] p0 = s[q[0]];
               double[] p1 = s[q[1]];
               double[] p2 = s[q[2]];
               double[] p3 = s[q[3]];
               quad(g, new double[][]{p0, p1, p2, p3}, a | SHADES[f]);
               double size = Math.max(Math.hypot(p1[0] - p0[0], p1[1] - p0[1]), Math.hypot(p3[0] - p0[0], p3[1] - p0[1]));
               int cells = size > 220.0 ? 1 : 3;

               for (int k = 1; k < cells; k++) {
                  double t = (double)k / cells;
                  int col = a | (k % 3 == 0 ? 724237 : 1053715);
                  line(g, lerp(p0, p1, t), lerp(p3, p2, t), col);
                  line(g, lerp(p0, p3, t), lerp(p1, p2, t), col);
               }

               int dots = size < 6.0 ? 0 : (size < 20.0 ? 4 : (size < 60.0 ? 9 : 12));

               for (int u = 0; u < dots; u++) {
                  for (int v = 0; v < dots; v++) {
                     int hash = u * 73856093 ^ v * 19349663 ^ f * 83492791;
                     hash ^= hash >>> 13;
                     if (Math.floorMod(hash, 11) == 0) {
                        double[] pt = bilerp(p0, p1, p2, p3, (u + 0.5) / dots, (v + 0.5) / dots);
                        int x = (int)Math.round(pt[0]);
                        int y = (int)Math.round(pt[1]);
                        g.fill(x, y, x + 1, y + 1, a | (Math.floorMod(hash >>> 4, 3) == 0 ? 11992970 : 6283338));
                     }
                  }
               }

               for (int e = 0; e < 4; e++) {
                  line(g, s[q[e]], s[q[(e + 1) % 4]], a | 3818302);
               }
            }
         }
      }
   }

   private static double[] lerp(double[] a, double[] b, double t) {
      return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
   }

   private static double[] bilerp(double[] p0, double[] p1, double[] p2, double[] p3, double u, double v) {
      return lerp(lerp(p0, p1, u), lerp(p3, p2, u), v);
   }

   private static void quad(GuiGraphicsExtractor g, double[][] p, int color) {
      double top = Double.MAX_VALUE;
      double bottom = -Double.MAX_VALUE;

      for (double[] q : p) {
         top = Math.min(top, q[1]);
         bottom = Math.max(bottom, q[1]);
      }

      for (int y = (int)Math.ceil(top); y <= (int)Math.floor(bottom); y++) {
         double l = Double.MAX_VALUE;
         double r = -Double.MAX_VALUE;

         for (int e = 0; e < 4; e++) {
            double[] a = p[e];
            double[] b = p[(e + 1) % 4];
            if (!(y < Math.min(a[1], b[1])) && !(y > Math.max(a[1], b[1])) && !(Math.abs(b[1] - a[1]) < 1.0E-9)) {
               double x = edge(a, b, y);
               l = Math.min(l, x);
               r = Math.max(r, x);
            }
         }

         if (r >= l) {
            g.fill((int)Math.round(l), y, (int)Math.round(r) + 1, y + 1, color);
         }
      }
   }

   private static void triangle(GuiGraphicsExtractor g, double[] a, double[] b, double[] c, int color) {
      double[][] p = new double[][]{a, b, c};
      Arrays.sort(p, (x, yx) -> Double.compare(x[1], yx[1]));
      int y0 = (int)Math.ceil(p[0][1]);
      int y2 = (int)Math.floor(p[2][1]);

      for (int y = y0; y <= y2; y++) {
         double xa = edge(p[0], p[2], y);
         double xb = y < p[1][1] ? edge(p[0], p[1], y) : edge(p[1], p[2], y);
         int l = (int)Math.round(Math.min(xa, xb));
         int r = (int)Math.round(Math.max(xa, xb));
         if (r >= l) {
            g.fill(l, y, r + 1, y + 1, color);
         }
      }
   }

   private static double edge(double[] a, double[] b, double y) {
      return Math.abs(b[1] - a[1]) < 1.0E-6 ? a[0] : a[0] + (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]);
   }

   private static void line(GuiGraphicsExtractor g, double[] a, double[] b, int color) {
      int steps = (int)Math.max(1.0, Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1])));
      boolean wide = Math.abs(b[0] - a[0]) >= Math.abs(b[1] - a[1]);
      int runX = (int)Math.round(a[0]);
      int runY = (int)Math.round(a[1]);
      int endX = runX;
      int endY = runY;

      for (int i = 1; i <= steps; i++) {
         int x = (int)Math.round(a[0] + (b[0] - a[0]) * i / steps);
         int y = (int)Math.round(a[1] + (b[1] - a[1]) * i / steps);
         if (wide ? y != runY : x != runX) {
            g.fill(Math.min(runX, endX), Math.min(runY, endY), Math.max(runX, endX) + 1, Math.max(runY, endY) + 1, color);
            endX = x;
            runX = x;
            endY = y;
            runY = y;
         } else {
            endX = x;
            endY = y;
         }
      }

      g.fill(Math.min(runX, endX), Math.min(runY, endY), Math.max(runX, endX) + 1, Math.max(runY, endY) + 1, color);
   }

   private static CubeListBuilder part(int u, int v, float x, float y, float z, float w, float h, float d) {
      return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
   }

   private static CubeListBuilder mirror(int u, int v, float x, float y, float z, float w, float h, float d) {
      return CubeListBuilder.create().texOffs(u, v).mirror().addBox(x, y, z, w, h, d);
   }

   static LayerDefinition gunshipLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition b = mesh.getRoot().addOrReplaceChild("body", part(0, 0, -8.0F, -5.0F, -16.0F, 16.0F, 10.0F, 32.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
      b.addOrReplaceChild("prow", part(96, 0, -6.0F, -4.0F, -23.0F, 12.0F, 8.0F, 7.0F), PartPose.ZERO);
      b.addOrReplaceChild("eye", part(134, 0, -5.0F, -1.5F, -24.0F, 10.0F, 2.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("keel", part(156, 0, -5.0F, 5.0F, -13.0F, 10.0F, 3.0F, 26.0F), PartPose.ZERO);
      b.addOrReplaceChild("bridge", part(0, 42, -4.0F, -11.0F, -3.0F, 8.0F, 6.0F, 11.0F), PartPose.ZERO);
      b.addOrReplaceChild("spine", part(38, 42, -1.0F, -15.0F, 3.0F, 2.0F, 4.0F, 9.0F), PartPose.ZERO);
      b.addOrReplaceChild("armor_right", part(60, 42, 8.0F, -4.0F, -13.0F, 3.0F, 8.0F, 23.0F), PartPose.ZERO);
      b.addOrReplaceChild("armor_left", mirror(60, 42, -11.0F, -4.0F, -13.0F, 3.0F, 8.0F, 23.0F), PartPose.ZERO);
      b.addOrReplaceChild("wing_right", part(112, 42, 11.0F, -1.0F, -6.0F, 12.0F, 3.0F, 17.0F), PartPose.ZERO);
      b.addOrReplaceChild("wing_left", mirror(112, 42, -23.0F, -1.0F, -6.0F, 12.0F, 3.0F, 17.0F), PartPose.ZERO);
      b.addOrReplaceChild("turret_right", part(170, 42, 23.0F, -3.0F, -5.0F, 3.0F, 6.0F, 11.0F), PartPose.ZERO);
      b.addOrReplaceChild("turret_left", mirror(170, 42, -26.0F, -3.0F, -5.0F, 3.0F, 6.0F, 11.0F), PartPose.ZERO);
      b.addOrReplaceChild("engine_right", part(198, 42, 4.0F, -4.0F, 16.0F, 7.0F, 8.0F, 10.0F), PartPose.ZERO);
      b.addOrReplaceChild("engine_left", mirror(198, 42, -11.0F, -4.0F, 16.0F, 7.0F, 8.0F, 10.0F), PartPose.ZERO);
      b.addOrReplaceChild("nozzle_right", part(232, 42, 4.5F, -3.5F, 26.0F, 6.0F, 7.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("nozzle_left", mirror(232, 42, -10.5F, -3.5F, 26.0F, 6.0F, 7.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("engine_mid", part(0, 73, -3.0F, -3.0F, 16.0F, 6.0F, 6.0F, 8.0F), PartPose.ZERO);
      b.addOrReplaceChild("nozzle_mid", part(28, 73, -2.5F, -2.5F, 24.0F, 5.0F, 5.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("cannon_right", part(40, 73, 4.0F, 2.0F, -29.0F, 3.0F, 3.0F, 15.0F), PartPose.ZERO);
      b.addOrReplaceChild("cannon_left", mirror(40, 73, -7.0F, 2.0F, -29.0F, 3.0F, 3.0F, 15.0F), PartPose.ZERO);
      b.addOrReplaceChild("muzzle_right", part(76, 73, 4.0F, 2.0F, -30.0F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("muzzle_left", mirror(76, 73, -7.0F, 2.0F, -30.0F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
      return LayerDefinition.create(mesh, 256, 128);
   }

   static LayerDefinition carrierLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition b = mesh.getRoot().addOrReplaceChild("body", part(0, 0, -12.0F, -6.0F, -26.0F, 24.0F, 12.0F, 52.0F), PartPose.offset(0.0F, 15.0F, 0.0F));
      b.addOrReplaceChild("prow", part(152, 0, -9.0F, -5.0F, -35.0F, 18.0F, 10.0F, 9.0F), PartPose.ZERO);
      b.addOrReplaceChild("eye", part(206, 0, -7.0F, -2.0F, -36.0F, 14.0F, 2.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("deck", part(0, 64, -8.0F, -12.0F, -14.0F, 16.0F, 6.0F, 30.0F), PartPose.ZERO);
      b.addOrReplaceChild("bridge", part(92, 64, -5.0F, -19.0F, 4.0F, 10.0F, 7.0F, 11.0F), PartPose.ZERO);
      b.addOrReplaceChild("mast", part(134, 64, -1.0F, -25.0F, 9.0F, 2.0F, 6.0F, 3.0F), PartPose.ZERO);
      b.addOrReplaceChild("cannon", part(144, 64, -2.5F, -16.0F, -32.0F, 5.0F, 5.0F, 22.0F), PartPose.ZERO);
      b.addOrReplaceChild("cannon_tip", part(198, 64, -2.5F, -16.0F, -33.0F, 5.0F, 5.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("belly", part(0, 100, -10.0F, 6.0F, -22.0F, 20.0F, 3.0F, 42.0F), PartPose.ZERO);
      b.addOrReplaceChild("pod_right", part(124, 100, 12.0F, -5.0F, -18.0F, 10.0F, 10.0F, 38.0F), PartPose.ZERO);
      b.addOrReplaceChild("pod_left", mirror(124, 100, -22.0F, -5.0F, -18.0F, 10.0F, 10.0F, 38.0F), PartPose.ZERO);
      b.addOrReplaceChild("bay_right", part(220, 100, 13.0F, -3.0F, -19.0F, 8.0F, 6.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("bay_left", mirror(220, 100, -21.0F, -3.0F, -19.0F, 8.0F, 6.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("rail_right", part(0, 148, 12.0F, -7.0F, -14.0F, 10.0F, 2.0F, 30.0F), PartPose.ZERO);
      b.addOrReplaceChild("rail_left", mirror(0, 148, -22.0F, -7.0F, -14.0F, 10.0F, 2.0F, 30.0F), PartPose.ZERO);
      b.addOrReplaceChild("engine_right", part(80, 148, 13.0F, -4.0F, 20.0F, 8.0F, 8.0F, 10.0F), PartPose.ZERO);
      b.addOrReplaceChild("engine_left", mirror(80, 148, -21.0F, -4.0F, 20.0F, 8.0F, 8.0F, 10.0F), PartPose.ZERO);
      b.addOrReplaceChild("nozzle_right", part(116, 148, 13.5F, -3.5F, 30.0F, 7.0F, 7.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("nozzle_left", mirror(116, 148, -20.5F, -3.5F, 30.0F, 7.0F, 7.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("engine_mid", part(132, 148, -6.0F, -4.0F, 26.0F, 12.0F, 8.0F, 8.0F), PartPose.ZERO);
      b.addOrReplaceChild("nozzle_mid", part(172, 148, -5.5F, -3.5F, 34.0F, 11.0F, 7.0F, 1.0F), PartPose.ZERO);
      b.addOrReplaceChild("fin_right", part(196, 148, 20.0F, -17.0F, 6.0F, 2.0F, 12.0F, 14.0F), PartPose.ZERO);
      b.addOrReplaceChild("fin_left", mirror(196, 148, -22.0F, -17.0F, 6.0F, 2.0F, 12.0F, 14.0F), PartPose.ZERO);
      b.addOrReplaceChild("turret_right", part(228, 148, 8.0F, -9.0F, -22.0F, 4.0F, 3.0F, 6.0F), PartPose.ZERO);
      b.addOrReplaceChild("turret_left", mirror(228, 148, -12.0F, -9.0F, -22.0F, 4.0F, 3.0F, 6.0F), PartPose.ZERO);
      return LayerDefinition.create(mesh, 256, 256);
   }

   private static void box(Pose pose, VertexConsumer vc, int light, float[] b) {
      float u = b[0];
      float v = b[1];
      float x0 = b[2] / 16.0F;
      float y0 = b[3] / 16.0F;
      float z0 = b[4] / 16.0F;
      float w = b[5];
      float h = b[6];
      float d = b[7];
      float x1 = x0 + w / 16.0F;
      float y1 = y0 + h / 16.0F;
      float z1 = z0 + d / 16.0F;
      float[][][] faces = new float[][][]{
         {{x1, y0, z1}, {x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {u + d, v, u + d + w, v + d}, {0.0F, -1.0F, 0.0F}},
         {{x1, y1, z0}, {x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {u + d + w, v + d, u + d + w + w, v}, {0.0F, 1.0F, 0.0F}},
         {{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}, {u, v + d, u + d, v + d + h}, {-1.0F, 0.0F, 0.0F}},
         {{x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {u + d, v + d, u + d + w, v + d + h}, {0.0F, 0.0F, -1.0F}},
         {{x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {u + d + w, v + d, u + d + w + d, v + d + h}, {1.0F, 0.0F, 0.0F}},
         {{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}, {u + d + w + d, v + d, u + 2.0F * d + 2.0F * w, v + d + h}, {0.0F, 0.0F, 1.0F}}
      };

      for (float[][] f : faces) {
         float[] r = f[4];
         float[][] uv = new float[][]{{r[2], r[1]}, {r[0], r[1]}, {r[0], r[3]}, {r[2], r[3]}};

         for (int k = 0; k < 4; k++) {
            vc.addVertex(pose, f[k][0], f[k][1], f[k][2])
               .setColor(-1)
               .setUv(uv[k][0] / 64.0F, uv[k][1] / 32.0F)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(pose, f[5][0], f[5][1], f[5][2]);
         }
      }
   }

   private static void registerJetpack() {
      net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
         if (renderer.getModel() instanceof HumanoidModel) {
            helper.register(new Jetpack(renderer));
         }
      });
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static final class Jetpack extends net.minecraft.client.renderer.entity.layers.RenderLayer {
      Jetpack(net.minecraft.client.renderer.entity.RenderLayerParent parent) {
         super(parent);
      }

      public void render(PoseStack p, net.minecraft.client.renderer.MultiBufferSource buffers, int light, net.minecraft.world.entity.Entity e, float a, float b, float c, float d, float f, float g) {
         if (e instanceof net.minecraft.world.entity.LivingEntity who && who.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(SpaceSuit.CHESTPLATE) && !who.isInvisible()) {
            p.pushPose();
            ((HumanoidModel)this.getParentModel()).body.translateAndRotate(p);
            new SubmitNodeCollector(buffers).submitCustomGeometry(p, RenderTypes.entityCutout(CubeClient.JETPACK), (pose, vc) -> {
               for (float[] box : CubeClient.JETPACK_BOXES) {
                  CubeClient.box(pose, vc, light, box);
               }
            });
            p.popPose();
         }
      }
   }

   private CubeClient() {
   }

   public static final class DroneModel extends EntityModel<LivingEntityRenderState> {
      private final ModelPart body = this.root().getChild("body");

      public DroneModel() {
         super(layer().bakeRoot());
      }

      public static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition b = mesh.getRoot()
            .addOrReplaceChild("body", CubeClient.part(0, 0, -5.0F, -4.0F, -10.0F, 10.0F, 8.0F, 20.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
         b.addOrReplaceChild("nose", CubeClient.part(60, 0, -4.0F, -3.0F, -15.0F, 8.0F, 6.0F, 5.0F), PartPose.ZERO);
         b.addOrReplaceChild("eye", CubeClient.part(86, 0, -3.0F, -1.5F, -16.0F, 6.0F, 2.0F, 1.0F), PartPose.ZERO);
         b.addOrReplaceChild("canopy", CubeClient.part(0, 28, -3.0F, -7.0F, -7.0F, 6.0F, 3.0F, 9.0F), PartPose.ZERO);
         b.addOrReplaceChild("spine", CubeClient.part(30, 28, -0.5F, -10.0F, 1.0F, 1.0F, 6.0F, 8.0F), PartPose.ZERO);
         b.addOrReplaceChild("belly", CubeClient.part(48, 28, -4.0F, 4.0F, -8.0F, 8.0F, 2.0F, 15.0F), PartPose.ZERO);
         b.addOrReplaceChild("wing_right", CubeClient.part(0, 45, 5.0F, -1.0F, -6.0F, 9.0F, 3.0F, 13.0F), PartPose.ZERO);
         b.addOrReplaceChild("wing_left", CubeClient.mirror(0, 45, -14.0F, -1.0F, -6.0F, 9.0F, 3.0F, 13.0F), PartPose.ZERO);
         b.addOrReplaceChild("tip_right", CubeClient.part(44, 45, 14.0F, -3.0F, -7.0F, 3.0F, 6.0F, 11.0F), PartPose.ZERO);
         b.addOrReplaceChild("tip_left", CubeClient.mirror(44, 45, -17.0F, -3.0F, -7.0F, 3.0F, 6.0F, 11.0F), PartPose.ZERO);
         b.addOrReplaceChild("engine_right", CubeClient.part(72, 45, 3.0F, -3.0F, 9.0F, 5.0F, 6.0F, 8.0F), PartPose.ZERO);
         b.addOrReplaceChild("engine_left", CubeClient.mirror(72, 45, -8.0F, -3.0F, 9.0F, 5.0F, 6.0F, 8.0F), PartPose.ZERO);
         b.addOrReplaceChild("nozzle_right", CubeClient.part(98, 45, 3.5F, -2.5F, 17.0F, 4.0F, 5.0F, 1.0F), PartPose.ZERO);
         b.addOrReplaceChild("nozzle_left", CubeClient.mirror(98, 45, -7.5F, -2.5F, 17.0F, 4.0F, 5.0F, 1.0F), PartPose.ZERO);
         b.addOrReplaceChild("gun_right", CubeClient.part(0, 62, 5.0F, 1.5F, -15.0F, 2.0F, 2.0F, 10.0F), PartPose.ZERO);
         b.addOrReplaceChild("gun_left", CubeClient.mirror(0, 62, -7.0F, 1.5F, -15.0F, 2.0F, 2.0F, 10.0F), PartPose.ZERO);
         b.addOrReplaceChild("muzzle_right", CubeClient.part(24, 62, 5.0F, 1.5F, -16.0F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
         b.addOrReplaceChild("muzzle_left", CubeClient.mirror(24, 62, -7.0F, 1.5F, -16.0F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
         return LayerDefinition.create(mesh, 128, 128);
      }

      public void setupAnim(LivingEntityRenderState s) {
         super.setupAnim(s);
         this.body.xRot = s.xRot * (float) (Math.PI / 180.0);
         this.body.y = this.body.y + (float)Math.sin(s.ageInTicks * 0.12) * 0.6F;
         this.body.zRot = (float)Math.sin(s.ageInTicks * 0.05) * 0.06F;
      }
   }

   private static final class DroneRenderer extends MobRenderer<CubeDrone, LivingEntityRenderState, CubeClient.DroneModel> {
      DroneRenderer(Context c) {
         super(c, new CubeClient.DroneModel(), 0.7F);
         this.addLayer(new EyesLayer<LivingEntityRenderState, CubeClient.DroneModel>(this) {
            public RenderType renderType() {
               return RenderTypes.eyes(CubeClient.DRONE_GLOW);
            }
         });
      }

      public LivingEntityRenderState createRenderState() {
         return new LivingEntityRenderState();
      }

      public ResourceLocation getTextureLocation(LivingEntityRenderState s) {
         return CubeClient.DRONE;
      }

      protected void scale(LivingEntityRenderState s, PoseStack pose) {
         pose.scale(1.15F, 1.15F, 1.15F);
      }
   }

   private static final class LaserRenderer extends EntityRenderer<LaserBolt, CubeClient.LaserState> {
      LaserRenderer(Context c) {
         super(c);
         this.shadowRadius = 0.0F;
      }

      public CubeClient.LaserState createRenderState() {
         return new CubeClient.LaserState();
      }

      protected AABB getBoundingBoxForCulling(LaserBolt e, float partial) {
         return new AABB(e.position(), e.end()).inflate(1.0);
      }

      public void extractRenderState(LaserBolt e, CubeClient.LaserState s, float partial) {
         super.extractRenderState(e, s, partial);
         s.span = e.end().subtract(e.position());
         s.age = e.tickCount + partial;
         s.width = e.width();
         s.life = e.life();
      }

      public void submit(CubeClient.LaserState s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
         double len = s.span.length();
         if (len < 0.05) {
            super.submit(s, p, n, camera);
         } else {
            Vec3 d = s.span.scale(1.0 / len);
            Vec3 side = d.cross(Math.abs(d.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
            Vec3 up = side.cross(d).normalize();
            float life = Math.clamp(1.0F - s.age / Math.max(1, s.life), 0.0F, 1.0F);
            float width = s.width * (0.35F + 0.65F * life) * (s.age < 1.0F ? 1.4F : 1.0F);
            int shade = Math.round(255.0F * life);
            int color = 0xFF000000 | shade << 16 | shade << 8 | shade;
            n.submitCustomGeometry(
               p,
               RenderTypes.eyes(CubeClient.BEAM),
               (pose, vc) -> {
                  for (int k = 0; k < 3; k++) {
                     double a = k * Math.PI / 3.0;
                     Vec3 w = side.scale(Math.cos(a)).add(up.scale(Math.sin(a))).scale(width / 2.0F);
                     Vec3 head = s.span;
                     Vec3 tail = Vec3.ZERO;
                     Vec3[] q = new Vec3[]{tail.subtract(w), tail.add(w), head.add(w), head.subtract(w)};
                     float[][] uv = new float[][]{{0.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, 0.0F}, {0.0F, 0.0F}};

                     for (int face = 0; face < 2; face++) {
                        for (int i = 0; i < 4; i++) {
                           int j = face == 0 ? i : 3 - i;
                           Vec3 v = q[j];
                           vc.addVertex(pose, (float)v.x, (float)v.y, (float)v.z)
                              .setColor(color)
                              .setUv(uv[j][0], uv[j][1])
                              .setOverlay(OverlayTexture.NO_OVERLAY)
                              .setLight(15728880)
                              .setNormal(pose, 0.0F, 1.0F, 0.0F);
                        }
                     }
                  }
               }
            );
            super.submit(s, p, n, camera);
         }
      }
   }

   private static final class LaserState extends EntityRenderState {
      Vec3 span = Vec3.ZERO;
      float age;
      float width;
      int life;
   }

   private static final class ShipMobRenderer<T extends CubeDrone> extends MobRenderer<T, LivingEntityRenderState, CubeClient.ShipModel> {
      private final ResourceLocation texture;
      private final float scale;

      ShipMobRenderer(Context c, CubeClient.ShipModel model, String name, float scale, float shadow) {
         super(c, model, shadow);
         this.texture = Spaceflight.id("textures/entity/" + name + ".png");
         this.scale = scale;
         final ResourceLocation glow = Spaceflight.id("textures/entity/" + name + "_glow.png");
         this.addLayer(new EyesLayer<LivingEntityRenderState, CubeClient.ShipModel>(this) {
            public RenderType renderType() {
               return RenderTypes.eyes(glow);
            }
         });
      }

      public LivingEntityRenderState createRenderState() {
         return new LivingEntityRenderState();
      }

      public ResourceLocation getTextureLocation(LivingEntityRenderState s) {
         return this.texture;
      }

      protected void scale(LivingEntityRenderState s, PoseStack pose) {
         pose.scale(this.scale, this.scale, this.scale);
      }
   }

   public static final class ShipModel extends EntityModel<LivingEntityRenderState> {
      private final ModelPart body = this.root().getChild("body");

      public ShipModel(LayerDefinition layer) {
         super(layer.bakeRoot());
      }

      public void setupAnim(LivingEntityRenderState s) {
         super.setupAnim(s);
         this.body.xRot = s.xRot * (float) (Math.PI / 180.0);
         this.body.y = this.body.y + (float)Math.sin(s.ageInTicks * 0.08) * 0.5F;
         this.body.zRot = (float)Math.sin(s.ageInTicks * 0.035) * 0.04F;
      }
   }
}
