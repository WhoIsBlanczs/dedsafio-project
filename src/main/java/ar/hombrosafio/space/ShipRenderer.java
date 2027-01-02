package ar.hombrosafio.space;

import ar.hombrosafio.compat.cliente.C;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.SubmitNodeCollector;
import ar.hombrosafio.compat.cliente.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import ar.hombrosafio.compat.cliente.RenderTypes;
import ar.hombrosafio.compat.cliente.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ShipRenderer extends EntityRenderer<Spaceship, ShipRenderer.State> {
   private static final float PX = 0.078125F;
   private static final float[][] NOZZLES = new float[][]{{0.0F, 0.0F, 0.3515625F}, {-0.46875F, 0.0F, -0.3125F}, {0.46875F, 0.0F, -0.3125F}};
   private final List<ShipRenderer.Mesh> meshes;
   private final Map<String, ShipRenderer.Part> parts = new HashMap();
   private static final List<ShipRenderer.Face> FLAME = flame();

   public ShipRenderer(Context c) {
      super(c);
      this.shadowRadius = 1.8F;
      this.meshes = this.load();
   }

   public ShipRenderer.State createRenderState() {
      return new ShipRenderer.State();
   }

   public void extractRenderState(Spaceship e, ShipRenderer.State s, float partial) {
      super.extractRenderState(e, s, partial);
      s.color = e.color();
      s.phase = e.phase();
      s.yaw = Mth.rotLerp(partial, e.yRotO, e.getYRot());
      s.tilt = e.tilt(partial);
      s.speed = (float)e.getDeltaMovement().length();
      s.canopy = e.canopyOpen(partial);
      s.legs = e.legsOut(partial);
      s.lights = s.phase != 1 && s.phase != 2
         ? (e.flying() ? 1.0F : 0.55F + 0.25F * (float)Math.sin(s.ageInTicks * 0.08F))
         : ((int)(s.ageInTicks / 5.0F) % 2 == 0 ? 1.0F : 0.15F);
   }

   public void submit(ShipRenderer.State s, PoseStack p, SubmitNodeCollector nodes, CameraRenderState camera) {
      p.pushPose();
      C.rotateDegrees(p, Axis.YP, 180.0F - s.yaw);
      C.rotateDegrees(p, Axis.XP, -s.tilt);

      for (ShipRenderer.Mesh mesh : this.meshes) {
         int color = mesh.tint ? 0xFF000000 | bright(s.color) : -1;
         int light = s.lightCoords;
         if (mesh.material.equals("luz")) {
            int b = (int)(255.0F * Math.clamp(s.lights, 0.0F, 1.0F));
            color = 0xFF000000 | b << 16 | b << 8 | b;
            light = 15728880;
         }

         ShipRenderer.Part part = (ShipRenderer.Part)this.parts.get(mesh.part);
         if (part != null) {
            float drive = part.driver.equals("canopy") ? s.canopy : (part.driver.equals("legs") ? 1.0F - s.legs : 0.0F);
            if (drive > 0.0F) {
               p.pushPose();
               p.rotateAround(new Quaternionf().fromAxisAngleDeg(part.axis, part.angle * drive), part.pivot.x, part.pivot.y, part.pivot.z);
               draw(mesh.faces, mesh.texture, color, mesh.glass, p, nodes, light);
               p.popPose();
               continue;
            }
         }

         draw(mesh.faces, mesh.texture, color, mesh.glass, p, nodes, light);
      }

      if (s.phase == 3 || s.phase == 6 || s.phase == 2 || s.phase == 7 || s.phase == 9 || s.phase == 10 || s.phase == 14 || s.phase == 13 || s.phase == 15) {
         float power = s.phase == 2
            ? 0.22F
            : (s.phase == 6 || s.phase == 14 ? 0.8F : (s.phase == 15 ? 0.2F + 0.8F * Math.clamp(s.speed / 1.5F, 0.0F, 1.0F) : 1.0F));

         for (int i = 0; i < NOZZLES.length; i++) {
            float[] n = NOZZLES[i];
            p.pushPose();
            p.translate(n[0], n[1], n[2]);
            float flicker = 1.0F + 0.05F * (float)Math.sin(s.ageInTicks * 2.4 + i * 1.7);
            float size = 0.62F;
            p.scale(size * flicker, size * power * (1.0F + 0.07F * (float)Math.sin(s.ageInTicks * 1.8 + i)), size * flicker);
            drawFlame(p, nodes, false);
            p.scale(0.52F, 0.73F, 0.52F);
            drawFlame(p, nodes, true);
            p.popPose();
         }
      }

      p.popPose();
      super.submit(s, p, nodes, camera);
   }

   private static void draw(List<ShipRenderer.Face> faces, ResourceLocation texture, int color, boolean glass, PoseStack p, SubmitNodeCollector n, int light) {
      n.submitCustomGeometry(
         p,
         glass ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture),
         (pose, v) -> {
            for (ShipRenderer.Face face : faces) {
               for (int i = 0; i < 4; i++) {
                  float[] q = face.xyz[i];
                  v.addVertex(pose, q[0], q[1], q[2])
                     .setColor(color)
                     .setUv(face.uv[i][0], face.uv[i][1])
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(light)
                     .setNormal(pose, face.normal[0], face.normal[1], face.normal[2]);
               }
            }
         }
      );
   }

   private List<ShipRenderer.Mesh> load() {
      try {
         BufferedReader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(Spaceflight.id("space/spaceship_v5.json")).openAsReader();

         List var28;
         try {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray materials = root.getAsJsonArray("materials");
            if (root.has("parts")) {
               for (Entry<String, JsonElement> entry : root.getAsJsonObject("parts").entrySet()) {
                  JsonObject o = ((JsonElement)entry.getValue()).getAsJsonObject();
                  JsonArray pv = o.getAsJsonArray("pivot");
                  JsonArray ax = o.getAsJsonArray("axis");
                  this.parts
                     .put(
                        (String)entry.getKey(),
                        new ShipRenderer.Part(
                           new Vector3f(pv.get(0).getAsFloat() * 0.078125F, pv.get(1).getAsFloat() * 0.078125F, pv.get(2).getAsFloat() * 0.078125F),
                           new Vector3f(ax.get(0).getAsFloat(), ax.get(1).getAsFloat(), ax.get(2).getAsFloat()).normalize(),
                           o.get("angle").getAsFloat(),
                           o.get("driver").getAsString()
                        )
                     );
               }
            }

            LinkedHashMap<String, List<ShipRenderer.Face>> grouped = new LinkedHashMap();

            for (JsonElement item : root.getAsJsonArray("faces")) {
               JsonObject face = item.getAsJsonObject();
               JsonArray points = face.getAsJsonArray("xyz");
               JsonArray uv = face.getAsJsonArray("uv");
               int count = points.size();
               String key = face.get("material").getAsInt() + "|" + (face.has("part") ? face.get("part").getAsString() : "body");
               int faces = count == 4 ? 1 : count - 2;

               for (int triangle = 0; triangle < faces; triangle++) {
                  int[] order = count == 4 ? new int[]{0, 1, 2, 3} : new int[]{0, triangle + 1, triangle + 2, triangle + 2};
                  float[][] q = new float[4][3];
                  float[][] tex = new float[4][2];

                  for (int i = 0; i < 4; i++) {
                     for (int j = 0; j < 3; j++) {
                        q[i][j] = points.get(order[i]).getAsJsonArray().get(j).getAsFloat() * 0.078125F;
                     }

                     for (int j = 0; j < 2; j++) {
                        tex[i][j] = uv.get(order[i]).getAsJsonArray().get(j).getAsFloat() / 64.0F;
                     }
                  }

                  Vector3f a = new Vector3f(q[1]).sub(new Vector3f(q[0]));
                  Vector3f b = new Vector3f(q[2]).sub(new Vector3f(q[0]));
                  Vector3f normal = a.cross(b).normalize();
                  ((List)grouped.computeIfAbsent(key, k -> new ArrayList())).add(new ShipRenderer.Face(q, new float[]{normal.x, normal.y, normal.z}, tex));
               }
            }

            ArrayList<ShipRenderer.Mesh> result = new ArrayList();

            for (Entry<String, List<ShipRenderer.Face>> entry : grouped.entrySet()) {
               String[] key = ((String)entry.getKey()).split("\\|", 2);
               JsonObject m = materials.get(Integer.parseInt(key[0])).getAsJsonObject();
               result.add(
                  new ShipRenderer.Mesh(
                     m.get("name").getAsString(),
                     key[1],
                     ResourceLocation.parse(m.get("texture").getAsString()),
                     List.copyOf((Collection)entry.getValue()),
                     m.get("tint").getAsBoolean(),
                     m.get("glass").getAsBoolean()
                  )
               );
            }

            result.sort(Comparator.comparing(ShipRenderer.Mesh::glass));
            var28 = List.copyOf(result);
         } catch (Throwable var21) {
            if (reader != null) {
               try {
                  reader.close();
               } catch (Throwable var20) {
                  var21.addSuppressed(var20);
               }
            }

            throw var21;
         }

         if (reader != null) {
            reader.close();
         }

         return var28;
      } catch (IOException ex) {
         throw new IllegalStateException("Missing spacecraft mesh", ex);
      }
   }

   private static List<ShipRenderer.Face> flame() {
      ArrayList<ShipRenderer.Face> result = new ArrayList();
      float[] ys = new float[]{0.02F, -0.22F, -0.72F, -1.3F, -2.1F};
      float[] r = new float[]{0.4F, 0.49F, 0.32F, 0.18F, 0.005F};

      for (int j = 0; j < ys.length - 1; j++) {
         for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0;
            double b = (i + 1) * Math.PI / 4.0;
            result.add(
               new ShipRenderer.Face(
                  new float[][]{
                     {r[j] * (float)Math.cos(a), ys[j], r[j] * (float)Math.sin(a)},
                     {r[j] * (float)Math.cos(b), ys[j], r[j] * (float)Math.sin(b)},
                     {r[j + 1] * (float)Math.cos(b), ys[j + 1], r[j + 1] * (float)Math.sin(b)},
                     {r[j + 1] * (float)Math.cos(a), ys[j + 1], r[j + 1] * (float)Math.sin(a)}
                  },
                  new float[]{0.0F, -1.0F, 0.0F},
                  new float[][]{{0.0F, 0.0F}, {0.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, 0.0F}}
               )
            );
         }
      }

      return List.copyOf(result);
   }

   private static void drawFlame(PoseStack p, SubmitNodeCollector nodes, boolean core) {
      nodes.submitCustomGeometry(
         p,
         RenderTypes.eyes(Spaceflight.id("textures/block/ship_flame.png")),
         (pose, v) -> {
            for (ShipRenderer.Face face : FLAME) {
               for (int i = 0; i < 4; i++) {
                  float[] q = face.xyz[i];
                  float t = Math.clamp(-q[1] / 2.1F, 0.0F, 1.0F);
                  int color = core
                     ? -117443912
                     : -1610612736 | (int)Mth.lerp(t, 105.0F, 255.0F) << 16 | (int)Mth.lerp(t, 200.0F, 115.0F) << 8 | (int)Mth.lerp(t, 255.0F, 25.0F);
                  v.addVertex(pose, q[0], q[1], q[2])
                     .setColor(color)
                     .setUv(0.5F, 0.5F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(pose, 0.0F, -1.0F, 0.0F);
               }
            }
         }
      );
   }

   private static int bright(int rgb) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      r += (255 - r) / 4;
      g += (255 - g) / 4;
      b += (255 - b) / 4;
      return r << 16 | g << 8 | b;
   }

   private record Face(float[][] xyz, float[] normal, float[][] uv) {
   }

   private record Mesh(String material, String part, ResourceLocation texture, List<ShipRenderer.Face> faces, boolean tint, boolean glass) {
   }

   private record Part(Vector3f pivot, Vector3f axis, float angle, String driver) {
   }

   public static final class State extends EntityRenderState {
      int color;
      int phase;
      float yaw;
      float tilt;
      float speed;
      float canopy;
      float legs;
      float lights;
   }
}
