package ar.hombrosafio;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SlotMachineRenderer implements BlockEntityRenderer<SlotMachineEntity, SlotMachineRenderer.State> {
   private static final float TAU = (float) (Math.PI * 2);
   private static final float U = 0.0625F;
   private static final float TEX_SIZE = 256.0F;
   private static final int FULL_LIGHT = 15728880;
   private static final int REEL_LIGHT = LightCoordsUtil.pack(14, 15);
   private static final float LEVER_REST_ANGLE = 0.44F;
   private static final double FULL_ITEM_DIST_SQ = 784.0;
   private static final double CENTER_ITEM_DIST_SQ = 1936.0;
   private static final float FACET_COS_MIN = 0.1F;
   private static final int LIGHT_CACHE_TICKS = 8;
   private static final int[] LIGHT_SAMPLE_OFFSETS = new int[]{0, 0, 0, 0, 1, 0, 0, 2, 0, 1, 0, 1, 1, 1, 1, 1, 2, 1};
   private static final ResourceLocation CABINET_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/entity/slot_machine.png");
   private static final ResourceLocation EMISSIVE_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/entity/slot_machine_emissive.png");
   private static final int[] UV_FRONT_BASE = new int[]{0, 0, 54, 28};
   private static final int[] UV_SIDE_BUTTONS = new int[]{60, 0, 104, 28};
   private static final int[] UV_SIDE_WHEEL = new int[]{110, 0, 144, 34};
   private static final int[] UV_TOP_FRONT = new int[]{150, 0, 204, 14};
   private static final int[] UV_TOP_SIDE_RECT = new int[]{164, 18, 194, 32};
   private static final int[] UV_VISOR_SLOPE = new int[]{0, 42, 54, 58};
   private static final int[] UV_WHITE_PANEL = new int[]{60, 42, 114, 74};
   private static final int[] UV_BACK_VENT = new int[]{120, 42, 174, 74};
   private static final int[] UV_DECK = new int[]{0, 80, 48, 96};
   private static final int[] UV_STEEL = new int[]{56, 80, 72, 96};
   private static final int[] UV_BLACK = new int[]{76, 80, 92, 96};
   private static final int[] UV_LEVER_BOX = new int[]{96, 80, 112, 96};
   private static final int[] UV_RED = new int[]{0, 104, 16, 120};
   private static final int[] UV_REEL_FACET = new int[]{20, 104, 44, 124};
   private static final int[] UV_REEL_CAP = new int[]{48, 104, 64, 120};
   private static final int[] UV_WHITE_SOLID = new int[]{68, 104, 84, 120};
   private static final List<SlotMachineRenderer.Quad> CABINET_QUADS;
   private static final List<SlotMachineRenderer.Quad> EMISSIVE_QUADS;
   private static final List<SlotMachineRenderer.Quad> LEVER_ARM_QUADS;
   private static final List<SlotMachineRenderer.Quad> BUTTON_QUADS;
   private static final List<SlotMachineRenderer.Quad> REEL_DRUM_QUADS = buildReelDrum(2.95F, 5.9F, false);
   private static final List<SlotMachineRenderer.Quad> IDLE_BODY_QUADS;
   private static final List<SlotMachineRenderer.Quad> IDLE_REELS_QUADS;
   private final ItemStackRenderState[] symbols;
   private final ItemModelResolver itemResolver;
   private final List<Item> prizeItems = Casino.decorativePrizeItems();
   private final IdentityHashMap<Item, Integer> itemIndices = new IdentityHashMap();
   private final int[] idleTopItems = new int[3];
   private final int[] idleBotItems = new int[3];
   private final MutableBlockPos lightCursor = new MutableBlockPos();
   private boolean itemsResolved;

   public SlotMachineRenderer(Context context) {
      this.itemResolver = context.itemModelResolver();
      this.symbols = new ItemStackRenderState[this.prizeItems.size()];

      for (int i = 0; i < this.symbols.length; i++) {
         this.symbols[i] = new ItemStackRenderState();
         this.itemIndices.put((Item)this.prizeItems.get(i), i);
      }

      for (int reel = 0; reel < 3; reel++) {
         this.idleTopItems[reel] = Casino.decorativeSymbol(reel, 1, 100.0F, this.symbols.length);
         this.idleBotItems[reel] = Casino.decorativeSymbol(reel, 7, 100.0F, this.symbols.length);
      }
   }

   public SlotMachineRenderer.State createRenderState() {
      return new SlotMachineRenderer.State();
   }

   public boolean shouldRenderOffScreen() {
      return true;
   }

   public void extractRenderState(SlotMachineEntity entity, SlotMachineRenderer.State state, float partial, Vec3 camera, CrumblingOverlay overlay) {
      super.extractRenderState(entity, state, partial, camera, overlay);
      if (!this.itemsResolved && entity.getLevel() != null) {
         for (int i = 0; i < this.symbols.length; i++) {
            this.itemResolver
               .updateForTopItem(this.symbols[i], new ItemStack((ItemLike)this.prizeItems.get(i)), ItemDisplayContext.FIXED, entity.getLevel(), null, i);
         }

         this.itemsResolved = true;
      }

      Direction facing = (Direction)entity.getBlockState().getValue(SlotMachineBlock.FACING);
      state.facing = facing;
      state.ticks = entity.animationTicks(partial);
      state.idle = state.ticks >= 86.0F && Casino.leverPull(state.ticks) == 0.0F;
      state.cullBox = entity.cullBox();
      BlockPos base = entity.getBlockPos();
      state.distSq = camera.distanceToSqr(base.getX() + 0.5, base.getY() + 1.5, base.getZ() + 0.5);
      if (entity.getLevel() != null) {
         long now = entity.getLevel().getGameTime();
         if (entity.lightSampleTick == Long.MIN_VALUE || Math.abs(now - entity.lightSampleTick) >= 8L) {
            int bx = base.getX();
            int by = base.getY();
            int bz = base.getZ();
            int fx = facing.getStepX();
            int fz = facing.getStepZ();
            int maxB = 2;
            int maxS = 0;

            for (int i = 0; i < LIGHT_SAMPLE_OFFSETS.length; i += 3) {
               this.lightCursor.set(bx + LIGHT_SAMPLE_OFFSETS[i] * fx, by + LIGHT_SAMPLE_OFFSETS[i + 1], bz + LIGHT_SAMPLE_OFFSETS[i + 2] * fz);
               maxB = Math.max(maxB, entity.getLevel().getBrightness(LightLayer.BLOCK, this.lightCursor));
               maxS = Math.max(maxS, entity.getLevel().getBrightness(LightLayer.SKY, this.lightCursor));
            }

            entity.cachedRoomLight = LightCoordsUtil.pack(maxB, maxS);
            entity.lightSampleTick = now;
         }

         state.roomLight = entity.cachedRoomLight;
      } else {
         state.roomLight = state.lightCoords;
      }

      for (int i = 0; i < 3; i++) {
         state.symbols[i] = entity.symbol(i);
      }

      int matched = Casino.matchingSymbol(state.symbols);
      int tier = Casino.matchCount(state.symbols);

      for (int i = 0; i < 3; i++) {
         state.finalItems[i] = (Integer)this.itemIndices.getOrDefault(Casino.prizeDisplayItem(state.symbols[i], state.symbols[i] == matched ? tier : 0), 0);
      }
   }

   public void submit(SlotMachineRenderer.State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
      if (camera.cullFrustum == null || state.cullBox == null || camera.cullFrustum.isVisible(state.cullBox)) {
         pose.pushPose();
         pose.translate(0.5, 0.0, 0.5);

         pose.rotateDegrees(Axis.YP, switch (state.facing) {
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
         });
         int light = state.roomLight;
         int reelLight = LightCoordsUtil.max(light, REEL_LIGHT);
         double distSq = state.distSq;
         if (state.idle) {
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(CABINET_TEX), (p, vc) -> drawQuads(IDLE_BODY_QUADS, p, vc, light));
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(CABINET_TEX), (p, vc) -> drawQuads(IDLE_REELS_QUADS, p, vc, reelLight));
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(EMISSIVE_TEX), (p, vc) -> drawQuads(EMISSIVE_QUADS, p, vc, 15728880));
            if (distSq < 1936.0) {
               boolean showTopBot = distSq < 784.0;

               for (int reel = 0; reel < 3; reel++) {
                  pose.pushPose();
                  pose.translate((7.15F - reel * 7.15F) * 0.0625F, 1.49375F, -0.0875F);
                  this.submitFacetItem(pose, nodes, 0.0F, state.finalItems[reel]);
                  if (showTopBot) {
                     this.submitFacetItem(pose, nodes, (float) (Math.PI / 4), this.idleTopItems[reel]);
                     this.submitFacetItem(pose, nodes, (float) Math.PI * 7.0F / 4.0F, this.idleBotItems[reel]);
                  }

                  pose.popPose();
               }
            }

            pose.popPose();
         } else {
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(CABINET_TEX), (p, vc) -> drawQuads(CABINET_QUADS, p, vc, light));
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(EMISSIVE_TEX), (p, vc) -> drawQuads(EMISSIVE_QUADS, p, vc, 15728880));
            float pull = Casino.leverPull(state.ticks);
            pose.pushPose();
            pose.translate(0.0F, -0.028125F * Math.min(1.0F, pull / 0.92F), 0.0F);
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(CABINET_TEX), (p, vc) -> drawQuads(BUTTON_QUADS, p, vc, light));
            pose.popPose();
            pose.pushPose();
            pose.translate(0.896875F, 1.01875F, -0.225F);
            pose.rotate(Axis.XP, -0.44F - pull);
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(CABINET_TEX), (p, vc) -> drawQuads(LEVER_ARM_QUADS, p, vc, light));
            pose.popPose();
            float minCos = distSq < 784.0 ? 0.1F : 0.8F;
            boolean drawItems = distSq < 1936.0;

            for (int reel = 0; reel < 3; reel++) {
               float angle = Casino.reelAngle(state.ticks, 46 + reel * 20);
               pose.pushPose();
               pose.translate((7.15F - reel * 7.15F) * 0.0625F, 1.49375F, -0.0875F);
               pose.rotate(Axis.XP, angle);
               nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(CABINET_TEX), (p, vc) -> drawQuads(REEL_DRUM_QUADS, p, vc, reelLight));
               if (drawItems) {
                  for (int facet = 0; facet < 8; facet++) {
                     float facetAngle = facet * (float) (Math.PI / 4);
                     if (!(Math.cos(angle + facetAngle) <= minCos)) {
                        int itemIdx = facet == 0 ? state.finalItems[reel] : Casino.decorativeSymbol(reel, facet, state.ticks, this.symbols.length);
                        this.submitFacetItem(pose, nodes, facetAngle, itemIdx);
                     }
                  }
               }

               pose.popPose();
            }

            pose.popPose();
         }
      }
   }

   private void submitFacetItem(PoseStack pose, SubmitNodeCollector nodes, float facetAngle, int itemIdx) {
      pose.pushPose();
      if (facetAngle != 0.0F) {
         pose.rotate(Axis.XP, facetAngle);
      }

      pose.translate(0.0F, 0.0F, -0.37675F);
      pose.scale(0.235F, 0.235F, 0.235F);
      pose.rotateDegrees(Axis.YP, 180.0F);
      this.symbols[itemIdx].submit(pose, nodes, 15728880, OverlayTexture.NO_OVERLAY, 0);
      pose.popPose();
   }

   private static List<SlotMachineRenderer.Quad> transformQuads(List<SlotMachineRenderer.Quad> src, float rotX, float tx, float ty, float tz) {
      float cos = (float)Math.cos(rotX);
      float sin = (float)Math.sin(rotX);
      ArrayList<SlotMachineRenderer.Quad> out = new ArrayList(src.size());

      for (SlotMachineRenderer.Quad q : src) {
         float[][] xyz = new float[4][3];

         for (int i = 0; i < 4; i++) {
            float x = q.xyz[i][0];
            float y = q.xyz[i][1];
            float z = q.xyz[i][2];
            xyz[i][0] = x + tx;
            xyz[i][1] = (rotX == 0.0F ? y : y * cos - z * sin) + ty;
            xyz[i][2] = (rotX == 0.0F ? z : y * sin + z * cos) + tz;
         }

         float[] n = q.normal;
         float[] normOut = rotX == 0.0F ? n : new float[]{n[0], n[1] * cos - n[2] * sin, n[1] * sin + n[2] * cos};
         out.add(new SlotMachineRenderer.Quad(xyz, q.uv, normOut));
      }

      return out;
   }

   private static void drawQuads(List<SlotMachineRenderer.Quad> quads, Pose pose, VertexConsumer vc, int light) {
      for (SlotMachineRenderer.Quad q : quads) {
         float n0 = q.normal[0];
         float n1 = q.normal[1];
         float n2 = q.normal[2];

         for (int i = 0; i < 4; i++) {
            float[] v = q.xyz[i];
            float[] uv = q.uv[i];
            vc.addVertex(pose, v[0], v[1], v[2])
               .setColor(-1)
               .setUv(uv[0], uv[1])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(pose, n0, n1, n2);
         }
      }
   }

   private static List<SlotMachineRenderer.Quad> buildReelDrum(float halfW, float rAp, boolean frontHalfOnly) {
      ArrayList<SlotMachineRenderer.Quad> list = new ArrayList(frontHalfOnly ? 15 : 24);
      float rVert = rAp / (float)Math.cos(Math.PI / 8);
      float xL = halfW * 0.0625F;
      float xR = -halfW * 0.0625F;
      float rV = rVert * 0.0625F;

      for (int k = 0; k < 8; k++) {
         if (!frontHalfOnly || k < 3 || k > 5) {
            double a0 = (k - 0.5) * Math.PI / 4.0;
            double a1 = (k + 0.5) * Math.PI / 4.0;
            double aMid = k * Math.PI / 4.0;
            float y0 = (float)Math.sin(a0) * rV;
            float z0 = -((float)Math.cos(a0)) * rV;
            float y1 = (float)Math.sin(a1) * rV;
            float z1 = -((float)Math.cos(a1)) * rV;
            float ny = (float)Math.sin(aMid);
            float nz = -((float)Math.cos(aMid));
            list.add(
               new SlotMachineRenderer.Quad(
                  new float[][]{{xL, y1, z1}, {xL, y0, z0}, {xR, y0, z0}, {xR, y1, z1}},
                  wallUv(UV_REEL_FACET[0], UV_REEL_FACET[1], UV_REEL_FACET[2], UV_REEL_FACET[3]),
                  new float[]{0.0F, ny, nz}
               )
            );
            list.add(
               new SlotMachineRenderer.Quad(
                  new float[][]{{xL, 0.0F, 0.0F}, {xL, y0, z0}, {xL, y1, z1}, {xL, y1, z1}},
                  wallUv(UV_REEL_CAP[0], UV_REEL_CAP[1], UV_REEL_CAP[2], UV_REEL_CAP[3]),
                  new float[]{1.0F, 0.0F, 0.0F}
               )
            );
            list.add(
               new SlotMachineRenderer.Quad(
                  new float[][]{{xR, 0.0F, 0.0F}, {xR, y1, z1}, {xR, y0, z0}, {xR, y0, z0}},
                  wallUv(UV_REEL_CAP[0], UV_REEL_CAP[1], UV_REEL_CAP[2], UV_REEL_CAP[3]),
                  new float[]{-1.0F, 0.0F, 0.0F}
               )
            );
         }
      }

      return List.copyOf(list);
   }

   private static void addBox(
      List<SlotMachineRenderer.Quad> out, float x1, float y1, float z1, float x2, float y2, float z2, int[] uv, boolean inside, boolean includeTop
   ) {
      if (!inside) {
         addBoxFaces(out, x1, y1, z1, x2, y2, z2, uv, true, true, true, true, includeTop, true);
      } else {
         addNorthWall(out, x2, x1, y1, y2, z2, uv);
         addEastWall(out, x1, y1, y2, z1, z2, uv);
         addWestWall(out, x2, y1, y2, z1, z2, uv);
         addUpFace(out, x1, x2, z1, z2, y1, uv[0], uv[1], uv[2], uv[3]);
         addDownFace(out, x1, x2, z1, z2, y2, uv[0], uv[1], uv[2], uv[3]);
      }
   }

   private static void addBoxFaces(
      List<SlotMachineRenderer.Quad> out,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      int[] uv,
      boolean n,
      boolean s,
      boolean e,
      boolean w,
      boolean up,
      boolean down
   ) {
      if (n) {
         addNorthWall(out, x2, x1, y1, y2, z1, uv);
      }

      if (s) {
         addSouthWall(out, x1, x2, y1, y2, z2, uv);
      }

      if (e) {
         addEastWall(out, x2, y1, y2, z1, z2, uv);
      }

      if (w) {
         addWestWall(out, x1, y1, y2, z1, z2, uv);
      }

      if (up) {
         addUpFace(out, x1, x2, z1, z2, y2, uv[0], uv[1], uv[2], uv[3]);
      }

      if (down) {
         addDownFace(out, x1, x2, z1, z2, y1, uv[0], uv[1], uv[2], uv[3]);
      }
   }

   private static void addNorthWall(List<SlotMachineRenderer.Quad> out, float xLeft, float xRight, float y1, float y2, float z, int[] uv) {
      addNorthWall(out, xLeft, xRight, y1, y2, z, uv[0], uv[1], uv[2], uv[3]);
   }

   private static void addNorthWall(
      List<SlotMachineRenderer.Quad> out, float xLeft, float xRight, float y1, float y2, float z, float u0, float v0, float u1, float v1
   ) {
      out.add(
         new SlotMachineRenderer.Quad(
            new float[][]{
               {xLeft * 0.0625F, y2 * 0.0625F, z * 0.0625F},
               {xLeft * 0.0625F, y1 * 0.0625F, z * 0.0625F},
               {xRight * 0.0625F, y1 * 0.0625F, z * 0.0625F},
               {xRight * 0.0625F, y2 * 0.0625F, z * 0.0625F}
            },
            wallUv(u0, v0, u1, v1),
            new float[]{0.0F, 0.0F, -1.0F}
         )
      );
   }

   private static void addSouthWall(List<SlotMachineRenderer.Quad> out, float xLeft, float xRight, float y1, float y2, float z, int[] uv) {
      addSouthWall(out, xLeft, xRight, y1, y2, z, uv[0], uv[1], uv[2], uv[3]);
   }

   private static void addSouthWall(
      List<SlotMachineRenderer.Quad> out, float xLeft, float xRight, float y1, float y2, float z, float u0, float v0, float u1, float v1
   ) {
      out.add(
         new SlotMachineRenderer.Quad(
            new float[][]{
               {xLeft * 0.0625F, y2 * 0.0625F, z * 0.0625F},
               {xLeft * 0.0625F, y1 * 0.0625F, z * 0.0625F},
               {xRight * 0.0625F, y1 * 0.0625F, z * 0.0625F},
               {xRight * 0.0625F, y2 * 0.0625F, z * 0.0625F}
            },
            wallUv(u0, v0, u1, v1),
            new float[]{0.0F, 0.0F, 1.0F}
         )
      );
   }

   private static void addEastWall(List<SlotMachineRenderer.Quad> out, float x, float y1, float y2, float zFront, float zBack, int[] uv) {
      addEastWall(out, x, y1, y2, zFront, zBack, uv[0], uv[1], uv[2], uv[3]);
   }

   private static void addEastWall(
      List<SlotMachineRenderer.Quad> out, float x, float y1, float y2, float zFront, float zBack, float u0, float v0, float u1, float v1
   ) {
      out.add(
         new SlotMachineRenderer.Quad(
            new float[][]{
               {x * 0.0625F, y2 * 0.0625F, zBack * 0.0625F},
               {x * 0.0625F, y1 * 0.0625F, zBack * 0.0625F},
               {x * 0.0625F, y1 * 0.0625F, zFront * 0.0625F},
               {x * 0.0625F, y2 * 0.0625F, zFront * 0.0625F}
            },
            wallUv(u0, v0, u1, v1),
            new float[]{1.0F, 0.0F, 0.0F}
         )
      );
   }

   private static void addWestWall(List<SlotMachineRenderer.Quad> out, float x, float y1, float y2, float zFront, float zBack, int[] uv) {
      addWestWall(out, x, y1, y2, zFront, zBack, uv[0], uv[1], uv[2], uv[3]);
   }

   private static void addWestWall(
      List<SlotMachineRenderer.Quad> out, float x, float y1, float y2, float zFront, float zBack, float u0, float v0, float u1, float v1
   ) {
      out.add(
         new SlotMachineRenderer.Quad(
            new float[][]{
               {x * 0.0625F, y2 * 0.0625F, zFront * 0.0625F},
               {x * 0.0625F, y1 * 0.0625F, zFront * 0.0625F},
               {x * 0.0625F, y1 * 0.0625F, zBack * 0.0625F},
               {x * 0.0625F, y2 * 0.0625F, zBack * 0.0625F}
            },
            wallUv(u0, v0, u1, v1),
            new float[]{-1.0F, 0.0F, 0.0F}
         )
      );
   }

   private static void addUpFace(List<SlotMachineRenderer.Quad> out, float x1, float x2, float z1, float z2, float y, float u0, float v0, float u1, float v1) {
      out.add(
         new SlotMachineRenderer.Quad(
            new float[][]{
               {x1 * 0.0625F, y * 0.0625F, z2 * 0.0625F},
               {x2 * 0.0625F, y * 0.0625F, z2 * 0.0625F},
               {x2 * 0.0625F, y * 0.0625F, z1 * 0.0625F},
               {x1 * 0.0625F, y * 0.0625F, z1 * 0.0625F}
            },
            topUv(u0, v0, u1, v1),
            new float[]{0.0F, 1.0F, 0.0F}
         )
      );
   }

   private static void addDownFace(List<SlotMachineRenderer.Quad> out, float x1, float x2, float z1, float z2, float y, float u0, float v0, float u1, float v1) {
      out.add(
         new SlotMachineRenderer.Quad(
            new float[][]{
               {x1 * 0.0625F, y * 0.0625F, z1 * 0.0625F},
               {x2 * 0.0625F, y * 0.0625F, z1 * 0.0625F},
               {x2 * 0.0625F, y * 0.0625F, z2 * 0.0625F},
               {x1 * 0.0625F, y * 0.0625F, z2 * 0.0625F}
            },
            topUv(u0, v0, u1, v1),
            new float[]{0.0F, -1.0F, 0.0F}
         )
      );
   }

   private static void addSlantedQuad(List<SlotMachineRenderer.Quad> out, float[] p0, float[] p1, float[] p2, float[] p3, float[] dir, int[] uv) {
      out.add(new SlotMachineRenderer.Quad(pts(p0, p1, p2, p3), wallUv(uv[0], uv[1], uv[2], uv[3]), norm(dir[0], dir[1], dir[2])));
   }

   private static void addTriangleQuad(List<SlotMachineRenderer.Quad> out, float[] p0, float[] p1, float[] p2, float[] dir, int[] uv) {
      out.add(new SlotMachineRenderer.Quad(pts(p0, p1, p2, p2), wallUv(uv[0], uv[1], uv[2], uv[3]), norm(dir[0], dir[1], dir[2])));
   }

   private static float[][] pts(float[] p0, float[] p1, float[] p2, float[] p3) {
      return new float[][]{
         {p0[0] * 0.0625F, p0[1] * 0.0625F, p0[2] * 0.0625F},
         {p1[0] * 0.0625F, p1[1] * 0.0625F, p1[2] * 0.0625F},
         {p2[0] * 0.0625F, p2[1] * 0.0625F, p2[2] * 0.0625F},
         {p3[0] * 0.0625F, p3[1] * 0.0625F, p3[2] * 0.0625F}
      };
   }

   private static float[][] wallUv(float u0, float v0, float u1, float v1) {
      float a = u0 / 256.0F;
      float b = v0 / 256.0F;
      float c = u1 / 256.0F;
      float d = v1 / 256.0F;
      return new float[][]{{a, b}, {a, d}, {c, d}, {c, b}};
   }

   private static float[][] uvs(float u0, float v0, float u1, float v1, float u2, float v2, float u3, float v3) {
      return new float[][]{{u0 / 256.0F, v0 / 256.0F}, {u1 / 256.0F, v1 / 256.0F}, {u2 / 256.0F, v2 / 256.0F}, {u3 / 256.0F, v3 / 256.0F}};
   }

   private static float[][] topUv(float u0, float v0, float u1, float v1) {
      float a = u0 / 256.0F;
      float b = v0 / 256.0F;
      float c = u1 / 256.0F;
      float d = v1 / 256.0F;
      return new float[][]{{a, d}, {c, d}, {c, b}, {a, b}};
   }

   private static float[] norm(float x, float y, float z) {
      float len = (float)Math.sqrt(x * x + y * y + z * z);
      return new float[]{x / len, y / len, z / len};
   }

   static {
      ArrayList<SlotMachineRenderer.Quad> cab = new ArrayList(110);
      ArrayList<SlotMachineRenderer.Quad> ems = new ArrayList(12);
      addBoxFaces(cab, -13.5F, 0.0F, -14.0F, 13.5F, 1.2F, 8.0F, UV_BLACK, true, true, true, true, false, true);
      addNorthWall(cab, 13.5F, 7.5F, 1.2F, 15.2F, -14.0F, 0.0F, 0.0F, 12.0F, 28.0F);
      addNorthWall(cab, -7.5F, -13.5F, 1.2F, 15.2F, -14.0F, 42.0F, 0.0F, 54.0F, 28.0F);
      addNorthWall(cab, 7.5F, -7.5F, 11.2F, 15.2F, -14.0F, 12.0F, 0.0F, 42.0F, 8.0F);
      addNorthWall(cab, 7.5F, -7.5F, 1.2F, 3.7F, -14.0F, 12.0F, 23.0F, 42.0F, 28.0F);
      addBox(cab, -7.5F, 3.7F, -14.0F, 7.5F, 11.2F, -10.5F, UV_BLACK, true, true);
      addBoxFaces(cab, -7.55F, 11.0F, -14.4F, 7.55F, 11.7F, -13.95F, UV_STEEL, true, false, true, true, true, true);
      addBoxFaces(cab, -7.55F, 3.2F, -14.4F, 7.55F, 3.9F, -13.95F, UV_STEEL, true, false, true, true, true, true);
      addBoxFaces(cab, 7.0F, 3.9F, -14.4F, 7.55F, 11.0F, -13.95F, UV_STEEL, true, false, true, true, false, false);
      addBoxFaces(cab, -7.55F, 3.9F, -14.4F, -7.0F, 11.0F, -13.95F, UV_STEEL, true, false, true, true, false, false);
      addNorthWall(ems, 9.0F, 7.5F, 3.7F, 11.7F, -14.03F, 9.0F, 7.0F, 12.0F, 23.0F);
      addNorthWall(ems, -7.5F, -9.0F, 3.7F, 11.7F, -14.03F, 42.0F, 7.0F, 45.0F, 23.0F);
      addEastWall(cab, 13.5F, 1.2F, 15.2F, -14.0F, 8.0F, UV_SIDE_BUTTONS[0], UV_SIDE_BUTTONS[1], UV_SIDE_BUTTONS[2], UV_SIDE_BUTTONS[3]);
      addWestWall(cab, -13.5F, 1.2F, 15.2F, -14.0F, 8.0F, UV_SIDE_BUTTONS[2], UV_SIDE_BUTTONS[1], UV_SIDE_BUTTONS[0], UV_SIDE_BUTTONS[3]);
      addEastWall(ems, 13.53F, 1.2F, 15.2F, -14.0F, 8.0F, UV_SIDE_BUTTONS[0], UV_SIDE_BUTTONS[1], UV_SIDE_BUTTONS[2], UV_SIDE_BUTTONS[3]);
      addWestWall(ems, -13.53F, 1.2F, 15.2F, -14.0F, 8.0F, UV_SIDE_BUTTONS[2], UV_SIDE_BUTTONS[1], UV_SIDE_BUTTONS[0], UV_SIDE_BUTTONS[3]);
      addSouthWall(cab, -13.5F, 13.5F, 1.2F, 15.2F, 8.0F, UV_BACK_VENT[0], UV_BACK_VENT[1], UV_BACK_VENT[2], UV_BACK_VENT[3]);
      addBoxFaces(cab, -13.5F, 15.2F, -14.0F, 13.5F, 15.8F, 8.0F, UV_WHITE_SOLID, true, true, true, true, false, false);
      addUpFace(cab, -12.7F, 12.7F, -13.3F, -8.5F, 15.82F, UV_DECK[0], UV_DECK[1], UV_DECK[2], UV_DECK[3]);
      addNorthWall(cab, 13.5F, 11.5F, 15.8F, 32.0F, -8.5F, UV_WHITE_SOLID);
      addNorthWall(cab, -11.5F, -13.5F, 15.8F, 32.0F, -8.5F, UV_WHITE_SOLID);
      addNorthWall(cab, 11.5F, -11.5F, 30.9F, 32.0F, -8.5F, UV_WHITE_SOLID);
      addNorthWall(cab, 11.5F, -11.5F, 15.8F, 16.9F, -8.5F, UV_WHITE_SOLID);
      addBoxFaces(cab, -12.1F, 30.5F, -9.0F, 12.1F, 31.2F, -8.45F, UV_STEEL, true, false, true, true, true, true);
      addBoxFaces(cab, -12.1F, 16.6F, -9.0F, 12.1F, 17.3F, -8.45F, UV_STEEL, true, false, true, true, true, true);
      addBoxFaces(cab, 11.2F, 17.3F, -9.0F, 12.1F, 30.5F, -8.45F, UV_STEEL, true, false, true, true, false, false);
      addBoxFaces(cab, -12.1F, 17.3F, -9.0F, -11.2F, 30.5F, -8.45F, UV_STEEL, true, false, true, true, false, false);
      addBox(cab, -11.2F, 17.3F, -8.5F, 11.2F, 30.5F, 6.2F, UV_BLACK, true, true);
      addEastWall(cab, 13.5F, 15.8F, 32.0F, -8.5F, 8.0F, UV_SIDE_WHEEL[0], UV_SIDE_WHEEL[1], UV_SIDE_WHEEL[2], UV_SIDE_WHEEL[3]);
      addWestWall(cab, -13.5F, 15.8F, 32.0F, -8.5F, 8.0F, UV_SIDE_WHEEL[2], UV_SIDE_WHEEL[1], UV_SIDE_WHEEL[0], UV_SIDE_WHEEL[3]);
      addEastWall(ems, 13.53F, 15.8F, 32.0F, -8.5F, 8.0F, UV_SIDE_WHEEL[0], UV_SIDE_WHEEL[1], UV_SIDE_WHEEL[2], UV_SIDE_WHEEL[3]);
      addWestWall(ems, -13.53F, 15.8F, 32.0F, -8.5F, 8.0F, UV_SIDE_WHEEL[2], UV_SIDE_WHEEL[1], UV_SIDE_WHEEL[0], UV_SIDE_WHEEL[3]);
      addSouthWall(cab, -13.5F, 13.5F, 15.8F, 32.0F, 8.0F, UV_BACK_VENT[0], UV_BACK_VENT[1], UV_BACK_VENT[2], UV_BACK_VENT[3]);
      addNorthWall(cab, 13.5F, -13.5F, 34.0F, 41.0F, -14.0F, UV_TOP_FRONT);
      addNorthWall(ems, 13.5F, -13.5F, 34.0F, 41.0F, -14.03F, UV_TOP_FRONT);
      addSlantedQuad(
         cab,
         new float[]{13.5F, 34.0F, -14.0F},
         new float[]{13.5F, 32.0F, -8.5F},
         new float[]{-13.5F, 32.0F, -8.5F},
         new float[]{-13.5F, 34.0F, -14.0F},
         new float[]{0.0F, -5.5F, -2.0F},
         UV_VISOR_SLOPE
      );
      addUpFace(cab, -13.5F, 13.5F, -14.0F, 1.0F, 41.0F, UV_WHITE_PANEL[0], UV_WHITE_PANEL[1], UV_WHITE_PANEL[2], UV_WHITE_PANEL[3]);
      addSlantedQuad(
         cab,
         new float[]{-13.5F, 41.0F, 1.0F},
         new float[]{-13.5F, 34.0F, 8.0F},
         new float[]{13.5F, 34.0F, 8.0F},
         new float[]{13.5F, 41.0F, 1.0F},
         new float[]{0.0F, 7.0F, 7.0F},
         UV_WHITE_PANEL
      );
      addSouthWall(cab, -13.5F, 13.5F, 32.0F, 34.0F, 8.0F, UV_WHITE_SOLID);
      addEastWall(cab, 13.5F, 32.0F, 34.0F, -8.5F, 8.0F, UV_WHITE_SOLID);
      addWestWall(cab, -13.5F, 32.0F, 34.0F, -8.5F, 8.0F, UV_WHITE_SOLID);
      addTriangleQuad(
         cab,
         new float[]{13.5F, 34.0F, -8.5F},
         new float[]{13.5F, 32.0F, -8.5F},
         new float[]{13.5F, 34.0F, -14.0F},
         new float[]{1.0F, 0.0F, 0.0F},
         UV_WHITE_SOLID
      );
      addTriangleQuad(
         cab,
         new float[]{-13.5F, 34.0F, -14.0F},
         new float[]{-13.5F, 32.0F, -8.5F},
         new float[]{-13.5F, 34.0F, -8.5F},
         new float[]{-1.0F, 0.0F, 0.0F},
         UV_WHITE_SOLID
      );
      addEastWall(cab, 13.5F, 34.0F, 41.0F, -14.0F, 1.0F, UV_TOP_SIDE_RECT);
      addWestWall(cab, -13.5F, 34.0F, 41.0F, -14.0F, 1.0F, UV_TOP_SIDE_RECT[2], UV_TOP_SIDE_RECT[1], UV_TOP_SIDE_RECT[0], UV_TOP_SIDE_RECT[3]);
      addEastWall(ems, 13.53F, 34.0F, 41.0F, -14.0F, 1.0F, UV_TOP_SIDE_RECT);
      addWestWall(ems, -13.53F, 34.0F, 41.0F, -14.0F, 1.0F, UV_TOP_SIDE_RECT[2], UV_TOP_SIDE_RECT[1], UV_TOP_SIDE_RECT[0], UV_TOP_SIDE_RECT[3]);
      cab.add(
         new SlotMachineRenderer.Quad(
            pts(new float[]{13.5F, 41.0F, 1.0F}, new float[]{13.5F, 34.0F, 8.0F}, new float[]{13.5F, 34.0F, 1.0F}, new float[]{13.5F, 41.0F, 1.0F}),
            uvs(164.0F, 18.0F, 150.0F, 32.0F, 164.0F, 32.0F, 164.0F, 18.0F),
            norm(1.0F, 0.0F, 0.0F)
         )
      );
      cab.add(
         new SlotMachineRenderer.Quad(
            pts(new float[]{-13.5F, 41.0F, 1.0F}, new float[]{-13.5F, 34.0F, 1.0F}, new float[]{-13.5F, 34.0F, 8.0F}, new float[]{-13.5F, 41.0F, 1.0F}),
            uvs(164.0F, 18.0F, 164.0F, 32.0F, 150.0F, 32.0F, 164.0F, 18.0F),
            norm(-1.0F, 0.0F, 0.0F)
         )
      );
      addBoxFaces(cab, 13.5F, 13.4F, -6.5F, 15.2F, 19.2F, -0.7F, UV_LEVER_BOX, true, true, true, false, true, true);
      CABINET_QUADS = List.copyOf(cab);
      EMISSIVE_QUADS = List.copyOf(ems);
      ArrayList<SlotMachineRenderer.Quad> arm = new ArrayList(10);
      addBoxFaces(arm, -0.65F, 0.0F, -0.65F, 0.65F, 8.2F, 0.65F, UV_STEEL, true, true, true, true, false, false);
      addBox(arm, -1.2F, 7.6F, -1.2F, 1.2F, 10.6F, 1.2F, UV_RED, false, true);
      LEVER_ARM_QUADS = List.copyOf(arm);
      ArrayList<SlotMachineRenderer.Quad> btn = new ArrayList(5);
      addBoxFaces(btn, -10.8F, 15.8F, -12.2F, -7.2F, 17.1F, -9.6F, UV_RED, true, true, true, true, true, false);
      BUTTON_QUADS = List.copyOf(btn);
      ArrayList<SlotMachineRenderer.Quad> idleBody = new ArrayList(CABINET_QUADS.size() + BUTTON_QUADS.size() + LEVER_ARM_QUADS.size());
      idleBody.addAll(CABINET_QUADS);
      idleBody.addAll(BUTTON_QUADS);
      idleBody.addAll(transformQuads(LEVER_ARM_QUADS, -0.44F, 0.896875F, 1.01875F, -0.225F));
      IDLE_BODY_QUADS = List.copyOf(idleBody);
      List<SlotMachineRenderer.Quad> idleDrum = buildReelDrum(2.95F, 5.9F, true);
      ArrayList<SlotMachineRenderer.Quad> idleReels = new ArrayList(idleDrum.size() * 3);

      for (int reel = 0; reel < 3; reel++) {
         idleReels.addAll(transformQuads(idleDrum, 0.0F, (7.15F - reel * 7.15F) * 0.0625F, 1.49375F, -0.0875F));
      }

      IDLE_REELS_QUADS = List.copyOf(idleReels);
   }

   private record Quad(float[][] xyz, float[][] uv, float[] normal) {
   }

   public static final class State extends BlockEntityRenderState {
      Direction facing;
      float ticks;
      int roomLight;
      boolean idle;
      double distSq;
      AABB cullBox;
      final int[] symbols = new int[3];
      final int[] finalItems = new int[3];
   }
}
