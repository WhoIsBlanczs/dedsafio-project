package ar.hombrosafio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;

public final class PinChestRenderer implements BlockEntityRenderer<PinChestEntity, PinChestRenderer.State> {
   private final EnumMap<ChestType, PinChestRenderer.Mesh> meshes = new EnumMap(ChestType.class);
   private final List<PinChestRenderer.Mesh> doubleMesh;

   public PinChestRenderer(Context context) {
      for (ChestType kind : ChestType.values()) {
         this.meshes.put(kind, load(kind.getSerializedName()));
      }

      PinChestRenderer.Mesh right = (PinChestRenderer.Mesh)this.meshes.get(ChestType.RIGHT);
      this.doubleMesh = List.of(
         (PinChestRenderer.Mesh)this.meshes.get(ChestType.LEFT), new PinChestRenderer.Mesh(shift(right.body()), shift(right.lid()), right.texture())
      );
   }

   public boolean shouldRenderOffScreen() {
      return true;
   }

   private static List<PinChestRenderer.Face> shift(List<PinChestRenderer.Face> faces) {
      ArrayList<PinChestRenderer.Face> result = new ArrayList();

      for (PinChestRenderer.Face face : faces) {
         float[][] points = new float[4][3];

         for (int i = 0; i < 4; i++) {
            points[i] = (float[])face.points()[i].clone();
            points[i][0]++;
         }

         result.add(new PinChestRenderer.Face(points, face.u0(), face.v0(), face.u1(), face.v1(), face.normal()));
      }

      return List.copyOf(result);
   }

   public PinChestRenderer.State createRenderState() {
      return new PinChestRenderer.State();
   }

   public void extractRenderState(PinChestEntity entity, PinChestRenderer.State state, float partial, Vec3 camera, CrumblingOverlay overlay) {
      super.extractRenderState(entity, state, partial, camera, overlay);
      state.type = (ChestType)entity.getBlockState().getValue(PinChestBlock.TYPE);
      state.facing = (Direction)entity.getBlockState().getValue(PinChestBlock.FACING);
      state.paired = false;
      state.skip = false;
      if (state.type != ChestType.SINGLE && entity.getLevel() != null) {
         BlockPos neighborPos = ChestBlock.getConnectedBlockPos(entity.getBlockPos(), entity.getBlockState());
         if (entity.getLevel().hasChunkAt(neighborPos) && entity.getLevel().getBlockEntity(neighborPos) instanceof PinChestEntity other) {
            BlockState neighbor = other.getBlockState();
            state.paired = neighbor.is(ProtectedChests.BLOCK)
               && neighbor.getValue(PinChestBlock.FACING) == state.facing
               && neighbor.getValue(PinChestBlock.TYPE) != ChestType.SINGLE
               && neighbor.getValue(PinChestBlock.TYPE) != state.type;
            state.skip = state.paired && state.type == ChestType.RIGHT;
         }
      }

      float open = entity.openness(partial);
      state.open = 1.0F - (1.0F - open) * (1.0F - open) * (1.0F - open);
   }

   public void submit(PinChestRenderer.State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
      if (!state.skip) {
         List<PinChestRenderer.Mesh> parts = state.paired ? this.doubleMesh : List.of((PinChestRenderer.Mesh)this.meshes.get(state.type));
         pose.pushPose();
         pose.translate(0.5, 0.0, 0.5);

         float angle = switch (state.facing) {
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
         };
         pose.rotateDegrees(Axis.YP, angle);
         pose.translate(-0.5, 0.0, -0.5);
         int light = state.lightCoords;

         for (PinChestRenderer.Mesh mesh : parts) {
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(mesh.texture()), (transform, vertices) -> draw(mesh.body(), transform, vertices, light));
         }

         pose.translate(0.5, 0.5625, 0.9375);
         pose.rotateDegrees(Axis.XP, 90.0F * state.open);
         pose.translate(-0.5, -0.5625, -0.9375);

         for (PinChestRenderer.Mesh mesh : parts) {
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(mesh.texture()), (transform, vertices) -> draw(mesh.lid(), transform, vertices, light));
         }

         pose.popPose();
      }
   }

   private static void draw(List<PinChestRenderer.Face> faces, Pose pose, VertexConsumer vertices, int light) {
      for (PinChestRenderer.Face face : faces) {
         float[][] uv = face.normal.getAxis() == net.minecraft.core.Direction.Axis.Y
            ? new float[][]{{face.u0, face.v1}, {face.u1, face.v1}, {face.u1, face.v0}, {face.u0, face.v0}}
            : new float[][]{{face.u0, face.v0}, {face.u0, face.v1}, {face.u1, face.v1}, {face.u1, face.v0}};

         for (int i = 0; i < 4; i++) {
            float[] p = face.points[i];
            vertices.addVertex(pose, p[0], p[1], p[2])
               .setColor(-1)
               .setUv(uv[i][0], uv[i][1])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(pose, face.normal.getStepX(), face.normal.getStepY(), face.normal.getStepZ());
         }
      }
   }

   private static PinChestRenderer.Mesh load(String kind) {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("hombrosafio", "geometry/protected_chest_" + kind + ".json");

      try {
         InputStream resource = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).open();

         PinChestRenderer.Mesh var37;
         try {
            InputStreamReader reader = new InputStreamReader(resource, StandardCharsets.UTF_8);

            try {
               JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
               JsonObject cells = root.getAsJsonObject("cells");
               ArrayList<PinChestRenderer.Face> body = new ArrayList();
               ArrayList<PinChestRenderer.Face> lid = new ArrayList();

               for (JsonElement entry : root.getAsJsonArray("elements")) {
                  JsonObject element = entry.getAsJsonObject();
                  JsonArray from = element.getAsJsonArray("from");
                  JsonArray to = element.getAsJsonArray("to");
                  float x1 = value(from, 0);
                  float y1 = value(from, 1);
                  float z1 = value(from, 2);
                  float x2 = value(to, 0);
                  float y2 = value(to, 1);
                  float z2 = value(to, 2);
                  ArrayList<PinChestRenderer.Face> target = !(y1 >= 0.5625F) && element.get("console") == null ? body : lid;

                  for (Entry<String, JsonElement> faceEntry : element.getAsJsonObject("faces").entrySet()) {
                     JsonObject face = ((JsonElement)faceEntry.getValue()).getAsJsonObject();
                     int cell = cells.get(face.get("texture").getAsString().substring(1)).getAsInt();
                     JsonArray uv = face.getAsJsonArray("uv");
                     float u0 = (cell % 8 * 16 + uv.get(0).getAsFloat()) / 128.0F;
                     float v0 = (cell / 8 * 16 + uv.get(1).getAsFloat()) / 32.0F;
                     float u1 = (cell % 8 * 16 + uv.get(2).getAsFloat()) / 128.0F;
                     float v1 = (cell / 8 * 16 + uv.get(3).getAsFloat()) / 32.0F;

                     float[][] points = switch ((String)faceEntry.getKey()) {
                        case "north" -> new float[][]{{x2, y2, z1}, {x2, y1, z1}, {x1, y1, z1}, {x1, y2, z1}};
                        case "south" -> new float[][]{{x1, y2, z2}, {x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}};
                        case "west" -> new float[][]{{x1, y2, z1}, {x1, y1, z1}, {x1, y1, z2}, {x1, y2, z2}};
                        case "east" -> new float[][]{{x2, y2, z2}, {x2, y1, z2}, {x2, y1, z1}, {x2, y2, z1}};
                        case "up" -> new float[][]{{x1, y2, z2}, {x2, y2, z2}, {x2, y2, z1}, {x1, y2, z1}};
                        default -> new float[][]{{x1, y1, z1}, {x2, y1, z1}, {x2, y1, z2}, {x1, y1, z2}};
                     };
                     target.add(new PinChestRenderer.Face(points, u0, v0, u1, v1, Direction.byName((String)faceEntry.getKey())));
                  }
               }

               var37 = new PinChestRenderer.Mesh(
                  List.copyOf(body), List.copyOf(lid), ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/entity/protected_chest_" + kind + ".png")
               );
            } catch (Throwable var34) {
               try {
                  reader.close();
               } catch (Throwable var33) {
                  var34.addSuppressed(var33);
               }

               throw var34;
            }

            reader.close();
         } catch (Throwable var35) {
            if (resource != null) {
               try {
                  resource.close();
               } catch (Throwable var32) {
                  var35.addSuppressed(var32);
               }
            }

            throw var35;
         }

         if (resource != null) {
            resource.close();
         }

         return var37;
      } catch (Exception error) {
         throw new IllegalStateException("Cannot load protected chest geometry: " + id, error);
      }
   }

   private static float value(JsonArray array, int index) {
      return array.get(index).getAsFloat() / 16.0F;
   }

   private record Face(float[][] points, float u0, float v0, float u1, float v1, Direction normal) {
   }

   private record Mesh(List<PinChestRenderer.Face> body, List<PinChestRenderer.Face> lid, ResourceLocation texture) {
   }

   public static final class State extends BlockEntityRenderState {
      ChestType type;
      Direction facing;
      float open;
      boolean paired;
      boolean skip;
   }
}
