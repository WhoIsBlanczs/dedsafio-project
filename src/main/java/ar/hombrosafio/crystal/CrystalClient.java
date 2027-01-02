package ar.hombrosafio.crystal;

import ar.hombrosafio.crystal.CrystalEvent.Listed;
import ar.hombrosafio.crystal.CrystalEvent.Sky;
import ar.hombrosafio.crystal.CrystalMobs.CrystalMob;
import ar.hombrosafio.crystal.CrystalMobs.Geode;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

public final class CrystalClient {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/entity/crystal_creature.png");
   private static int target = -1;
   private static int shown = -1;
   private static float amount;
   private static long last;
   private static int listColor = -1;
   private static List<BlockPos> listed = List.of();
   private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/cristal_bar_frame.png");
   private static final ResourceLocation BACK = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/cristal_bar_back.png");
   private static final String KEY = "boss.hombrosafio.cristal.";
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/entity/crystal_creature_glow.png");
   private static final int CRYSTAL = 0;
   private static final int ROCK = 1;
   private static final int GLOWING = 2;
   private static final int DEEP = 3;

   private CrystalClient() {
   }

   public static void register() {
      EntityRendererRegistry.register(CrystalEvent.WISP, c -> new CrystalClient.Renderer(c, new CrystalClient.WispModel(), 0.3F, 15));
      EntityRendererRegistry.register(CrystalEvent.GEODE, c -> new CrystalClient.Renderer(c, new CrystalClient.GeodeModel(), 0.5F, 11));
      EntityRendererRegistry.register(CrystalEvent.GIANT, CrystalGiantRenderer::new);
      EntityRendererRegistry.register(CrystalEvent.NAUTILUS, c -> new CrystalClient.Renderer(c, new CrystalClient.NautilusModel(), 0.5F, 12));
      EntityRendererRegistry.register(CrystalEvent.GOLEM, c -> new CrystalClient.Renderer(c, new CrystalClient.GolemModel(), 0.6F, 10));
      ClientPlayNetworking.registerGlobalReceiver(Sky.TYPE, (p, c) -> c.client().execute(() -> {
         target = p.rgb();
         if (target != -1) {
            shown = target;
         }
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         target = -1;
         shown = -1;
         amount = 0.0F;
         listed = List.of();
      });
      ClientPlayNetworking.registerGlobalReceiver(Listed.TYPE, (p, c) -> c.client().execute(() -> {
         listColor = p.color();
         listed = p.crystals();
      }));
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "crystal_list"), (g, t) -> drawList(g));
   }

   private static void drawList(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (!listed.isEmpty() && listColor >= 0 && mc.player != null) {
         CrystalColor color = CrystalColor.byOrdinal(listColor);
         ResourceLocation icon = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/" + color.crystalItem + ".png");
         int edge = 0xFF000000 | color.rgb;
         int height = 22;
         int gap = 3;
         int widest = 0;

         for (BlockPos p : listed) {
            widest = Math.max(widest, mc.font.width(coords(p)));
         }

         float scale = 0.7F;
         int screenW = (int)(g.guiWidth() / scale);
         int screenH = (int)(g.guiHeight() / scale);
         int width = widest + 30;
         int x = screenW - width - 4;
         int y = Math.max(4, screenH / 2 - (listed.size() * (height + gap) - gap) / 2);
         g.pose().pushMatrix();

         try {
            g.pose().scale(scale, scale);

            for (BlockPos p : listed) {
               g.fill(x, y, x + width, y + height, -1072689128);
               g.fill(x, y, x + 2, y + height, edge);
               g.outline(x, y, width, height, -2147483648 | color.rgb & 16777215);
               g.blit(RenderPipelines.GUI_TEXTURED, icon, x + 5, y + 3, 0.0F, 0.0F, 16, 16, 16, 16);
               g.text(mc.font, coords(p), x + 25, y + 7, -1, true);
               y += height + gap;
            }
         } finally {
            g.pose().popMatrix();
         }
      }
   }

   private static String coords(BlockPos p) {
      return p.getX() + ", " + p.getY() + ", " + p.getZ();
   }

   private static float amount() {
      long now = System.currentTimeMillis();
      float step = Math.min(0.25F, (float)(now - last) / 4000.0F);
      last = now;
      amount = Mth.clamp(amount + (target != -1 ? step : -step), 0.0F, 1.0F);
      return shown == -1 ? 0.0F : amount;
   }

   private static boolean overworld(ClientLevel level) {
      return level != null && level.dimension().equals(Level.OVERWORLD);
   }

   public static void sky(ClientLevel level, SkyRenderState state) {
      float a = amount();
      if (!(a <= 0.0F) && overworld(level) && state.skyColor != null) {
         Vector3fc c = state.skyColor;
         float k = 0.8F * a;
         float r = (shown >> 16 & 0xFF) / 255.0F;
         float g = (shown >> 8 & 0xFF) / 255.0F;
         float b = (shown & 0xFF) / 255.0F;
         float light = Math.max(0.35F, (c.x() + c.y() + c.z()) / 3.0F);
         state.skyColor = new Vector3f(Mth.lerp(k, c.x(), r * light * 1.3F), Mth.lerp(k, c.y(), g * light * 1.3F), Mth.lerp(k, c.z(), b * light * 1.3F));
      }
   }

   public static void fog(ClientLevel level, Vector4f dest) {
      float a = amount();
      if (!(a <= 0.0F) && overworld(level)) {
         float k = 0.65F * a;
         float r = (shown >> 16 & 0xFF) / 255.0F;
         float g = (shown >> 8 & 0xFF) / 255.0F;
         float b = (shown & 0xFF) / 255.0F;
         float light = Math.max(0.3F, (dest.x + dest.y + dest.z) / 3.0F);
         dest.set(Mth.lerp(k, dest.x, r * light * 1.2F), Mth.lerp(k, dest.y, g * light * 1.2F), Mth.lerp(k, dest.z, b * light * 1.2F), dest.w);
      }
   }

   public static void light(LightmapRenderState state) {
      Minecraft mc = Minecraft.getInstance();
      float a = shown == -1 ? 0.0F : amount;
      if (!(a <= 0.0F) && overworld(mc.level)) {
         float r = (shown >> 16 & 0xFF) / 255.0F;
         float g = (shown >> 8 & 0xFF) / 255.0F;
         float b = (shown & 0xFF) / 255.0F;
         float max = Math.max(r, Math.max(g, b));
         r /= max;
         g /= max;
         b /= max;
         state.skyLightColor = tint(state.skyLightColor, r, g, b, 0.7F * a);
         state.ambientColor = tint(state.ambientColor, r, g, b, 0.35F * a);
      }
   }

   private static Vector3f tint(Vector3fc c, float r, float g, float b, float k) {
      return new Vector3f(Mth.lerp(k, c.x(), c.x() * r), Mth.lerp(k, c.y(), c.y() * g), Mth.lerp(k, c.z(), c.z() * b));
   }

   public static boolean isBar(BossEvent event) {
      return event.getName().getContents() instanceof TranslatableContents text && text.getKey().startsWith("boss.hombrosafio.cristal.");
   }

   public static int drawBar(GuiGraphicsExtractor g, Font font, BossEvent event, int y) {
      String color = ((TranslatableContents)event.getName().getContents()).getKey().substring("boss.hombrosafio.cristal.".length());
      ResourceLocation fill = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/cristal_bar_fill_" + color + ".png");
      CrystalColor c = CrystalColor.byId(color);
      int text = c == null ? -1 : 0xFF000000 | c.rgb;
      float scale = Math.min(1.0F, Math.max(0.25F, (g.guiWidth() - 16) / 204.0F));
      float x = (g.guiWidth() - 204.0F * scale) / 2.0F;
      float progress = Math.clamp(event.getProgress(), 0.0F, 1.0F);
      g.text(font, event.getName(), g.guiWidth() / 2 - font.width(event.getName()) / 2, y, text);
      g.pose().pushMatrix();

      try {
         g.pose().translate(x, y + 10);
         g.pose().scale(scale, scale);
         g.blit(RenderPipelines.GUI_TEXTURED, BACK, 4, 3, 0.0F, 0.0F, 196, 10, 196, 10);
         int width = Math.clamp((int)Math.ceil(progress * 196.0F), 0, 196);
         if (width > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, fill, 4, 3, 0.0F, 0.0F, width, 10, 196, 10);
         }

         g.blit(RenderPipelines.GUI_TEXTURED, FRAME, 0, 0, 0.0F, 0.0F, 204, 16, 204, 16);
      } finally {
         g.pose().popMatrix();
      }

      return 10 + (int)Math.ceil(16.0F * scale);
   }

   private static CubeListBuilder box(int tile, float x, float y, float z, float w, float h, float d) {
      float s = Math.max(1.0F, Math.max(2.0F * (w + d) / 32.0F, (h + d) / 32.0F));
      return CubeListBuilder.create().texOffs(tile % 2 * 32, tile / 2 * 32).addBox(x, y, z, w, h, d, CubeDeformation.NONE, s, s);
   }

   private static LayerDefinition sheet(MeshDefinition mesh) {
      return LayerDefinition.create(mesh, 64, 64);
   }

   private static PartDefinition shard(
      PartDefinition parent, String name, int tile, float x, float y, float z, float w, float h, float pitch, float yaw, float roll
   ) {
      PartDefinition p = parent.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offsetAndRotation(x, y, z, pitch, yaw, roll));
      PartDefinition turned = p.addOrReplaceChild(
         "body", box(tile, -w / 2.0F, -h * 0.7F, -w / 2.0F, w, h * 0.7F, w), PartPose.rotation(0.0F, (float) (Math.PI / 4), 0.0F)
      );
      turned.addOrReplaceChild("neck", box(tile, -w * 0.32F, -h * 0.9F, -w * 0.32F, w * 0.64F, h * 0.2F + 0.01F, w * 0.64F), PartPose.ZERO);
      turned.addOrReplaceChild("tip", box(2, -w * 0.14F, -h, -w * 0.14F, w * 0.28F, h * 0.1F + 0.01F, w * 0.28F), PartPose.ZERO);
      return p;
   }

   static final class GeodeModel extends EntityModel<CrystalClient.State> {
      GeodeModel() {
         super(layer().bakeRoot(), RenderTypes::entityCutout);
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition r = mesh.getRoot();
         PartDefinition body = r.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 19.0F, 0.0F));
         body.addOrReplaceChild("bowl", CrystalClient.box(1, -5.5F, -6.0F, -5.0F, 11.0F, 6.0F, 10.0F), PartPose.ZERO);
         body.addOrReplaceChild("belly", CrystalClient.box(1, -4.5F, -1.0F, -4.0F, 9.0F, 1.5F, 8.0F), PartPose.ZERO);
         body.addOrReplaceChild("wall_front", CrystalClient.box(1, -5.5F, -9.0F, -5.0F, 11.0F, 3.0F, 1.6F), PartPose.ZERO);
         body.addOrReplaceChild("wall_back", CrystalClient.box(1, -5.5F, -11.0F, 3.4F, 11.0F, 5.0F, 1.6F), PartPose.ZERO);
         body.addOrReplaceChild("wall_left", CrystalClient.box(1, -5.5F, -10.0F, -3.4F, 1.6F, 4.0F, 6.8F), PartPose.ZERO);
         body.addOrReplaceChild("wall_right", CrystalClient.box(1, 3.9F, -8.5F, -3.4F, 1.6F, 2.5F, 6.8F), PartPose.ZERO);
         body.addOrReplaceChild("chip0", CrystalClient.box(1, -5.5F, -12.0F, 4.0F, 3.0F, 1.5F, 1.0F), PartPose.ZERO);
         body.addOrReplaceChild("chip1", CrystalClient.box(1, 2.0F, -12.5F, 4.0F, 2.5F, 2.0F, 1.0F), PartPose.ZERO);
         body.addOrReplaceChild("bed", CrystalClient.box(3, -4.0F, -7.5F, -3.5F, 8.0F, 1.5F, 7.0F), PartPose.ZERO);
         body.addOrReplaceChild("heart", CrystalClient.box(2, -1.6F, -9.0F, -1.6F, 3.2F, 2.0F, 3.2F), PartPose.rotation(0.0F, (float) (Math.PI / 4), 0.0F));
         float[][] cluster = new float[][]{
            {0.0F, -7.5F, 0.5F, 2.8F, 10.0F, 0.0F, 0.0F},
            {-2.4F, -7.5F, -1.2F, 2.0F, 7.0F, -0.25F, -0.35F},
            {2.3F, -7.5F, 1.2F, 2.2F, 8.0F, 0.25F, 0.3F},
            {-1.5F, -7.5F, 2.2F, 1.6F, 6.0F, 0.45F, -0.15F},
            {2.0F, -7.5F, -2.0F, 1.5F, 5.0F, -0.5F, 0.2F},
            {0.5F, -7.5F, -2.6F, 1.3F, 4.5F, -0.6F, 0.0F},
            {-3.0F, -7.5F, 1.4F, 1.2F, 4.0F, 0.3F, -0.7F}
         };

         for (int i = 0; i < cluster.length; i++) {
            float[] c = cluster[i];
            CrystalClient.shard(body, "shard" + i, i % 3 == 2 ? 3 : 0, c[0], c[1], c[2], c[3], c[4], c[5], i * 0.7F, c[6]);
         }

         CrystalClient.shard(body, "flank0", 0, -5.5F, -3.0F, 1.0F, 1.4F, 4.0F, 0.0F, 0.0F, -1.1F);
         CrystalClient.shard(body, "flank1", 3, 5.5F, -4.0F, -1.5F, 1.2F, 3.5F, 0.0F, 0.0F, 1.2F);
         CrystalClient.shard(body, "flank2", 0, 1.5F, -2.5F, 5.0F, 1.2F, 3.5F, 1.2F, 0.0F, 0.0F);
         body.addOrReplaceChild("crack", CrystalClient.box(3, -4.0F, -5.2F, -5.4F, 8.0F, 2.0F, 0.5F), PartPose.ZERO);
         body.addOrReplaceChild("eye0", CrystalClient.box(2, -3.2F, -4.9F, -5.7F, 2.0F, 1.3F, 0.5F), PartPose.ZERO);
         body.addOrReplaceChild("eye1", CrystalClient.box(2, 1.2F, -4.9F, -5.7F, 2.0F, 1.3F, 0.5F), PartPose.ZERO);
         int i = 0;

         for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
               PartDefinition leg = r.addOrReplaceChild(
                  "leg" + i++, CrystalClient.box(1, -2.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(sx * 3.4F, 19.5F, sz * 3)
               );
               leg.addOrReplaceChild("claw", CrystalClient.box(3, -2.2F, 3.0F, -2.6F, 4.4F, 1.5F, 4.6F), PartPose.ZERO);
               leg.addOrReplaceChild("talon", CrystalClient.box(0, -0.6F, 3.4F, -3.4F, 1.2F, 1.0F, 1.2F), PartPose.ZERO);
            }
         }

         return CrystalClient.sheet(mesh);
      }

      public void setupAnim(CrystalClient.State s) {
         super.setupAnim(s);
         float walk = s.walkAnimationPos * 0.6662F;
         float speed = Math.min(1.0F, s.walkAnimationSpeed);

         for (int i = 0; i < 4; i++) {
            this.root().getChild("leg" + i).xRot = Mth.cos(walk + (i != 0 && i != 3 ? (float) Math.PI : 0.0F)) * 1.4F * speed;
         }

         ModelPart body = this.root().getChild("body");
         body.yRot = Mth.clamp(s.yRot * (float) (Math.PI / 180.0), -0.6F, 0.6F) * 0.4F;
         body.y = body.y + Math.abs(Mth.cos(walk)) * speed * 0.6F;
         float beat = 1.0F + Mth.sin(s.ageInTicks * (0.15F + s.swelling * 0.6F)) * (0.06F + s.swelling * 0.2F);
         ModelPart heart = body.getChild("heart");
         heart.xScale = heart.yScale = heart.zScale = beat;
      }
   }

   private static final class GlowLayer extends RenderLayer<CrystalClient.State, EntityModel<CrystalClient.State>> {
      GlowLayer(RenderLayerParent<CrystalClient.State, EntityModel<CrystalClient.State>> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector n, int light, CrystalClient.State s, float yRot, float xRot) {
         n.order(1)
            .submitModel(this.getParentModel(), s, pose, RenderTypes.eyes(CrystalClient.GLOW), light, OverlayTexture.NO_OVERLAY, s.tint, null, s.outlineColor);
      }
   }

   static final class GolemModel extends EntityModel<CrystalClient.State> {
      GolemModel() {
         super(layer().bakeRoot(), RenderTypes::entityCutout);
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition r = mesh.getRoot();
         PartDefinition body = r.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.18F, 0.0F, 0.0F));
         body.addOrReplaceChild("pelvis", CrystalClient.box(1, -5.0F, -3.0F, -3.0F, 10.0F, 3.5F, 6.0F), PartPose.ZERO);
         body.addOrReplaceChild("waist", CrystalClient.box(3, -4.5F, -6.0F, -2.6F, 9.0F, 3.2F, 5.2F), PartPose.ZERO);
         body.addOrReplaceChild("chest", CrystalClient.box(0, -6.5F, -15.0F, -3.8F, 13.0F, 9.5F, 7.6F), PartPose.ZERO);

         for (int side : new int[]{-1, 1}) {
            body.addOrReplaceChild("plate" + side, CrystalClient.box(1, side < 0 ? -6.9F : 1.6F, -15.3F, -4.3F, 5.3F, 5.5F, 1.2F), PartPose.ZERO);
         }

         body.addOrReplaceChild("heart_socket", CrystalClient.box(1, -2.4F, -10.6F, -4.6F, 4.8F, 4.4F, 0.8F), PartPose.ZERO);
         body.addOrReplaceChild("heart", CrystalClient.box(2, -1.6F, -9.8F, -5.0F, 3.2F, 2.8F, 0.8F), PartPose.ZERO);
         float[][] back = new float[][]{
            {0.0F, -14.0F, 3.6F, 2.6F, 8.0F, -0.5F, 0.0F},
            {-3.0F, -13.0F, 3.4F, 2.0F, 6.0F, -0.6F, -0.3F},
            {3.0F, -12.5F, 3.4F, 2.0F, 6.5F, -0.55F, 0.3F},
            {-1.2F, -9.0F, 3.6F, 1.6F, 5.0F, -0.8F, -0.1F},
            {1.8F, -7.0F, 3.4F, 1.4F, 4.0F, -0.9F, 0.2F}
         };

         for (int i = 0; i < back.length; i++) {
            float[] b = back[i];
            CrystalClient.shard(body, "back" + i, i % 2 == 0 ? 0 : 3, b[0], b[1], b[2], b[3], b[4], b[5], i * 0.5F, b[6]);
         }

         PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, -15.0F, -1.5F));
         head.addOrReplaceChild("skull", CrystalClient.box(1, -4.0F, -7.0F, -4.0F, 8.0F, 7.0F, 8.0F), PartPose.ZERO);
         head.addOrReplaceChild("brow", CrystalClient.box(3, -4.4F, -6.0F, -4.6F, 8.8F, 1.8F, 1.2F), PartPose.ZERO);
         head.addOrReplaceChild("visor", CrystalClient.box(2, -3.2F, -4.3F, -4.4F, 6.4F, 1.1F, 0.6F), PartPose.ZERO);
         head.addOrReplaceChild("jaw", CrystalClient.box(1, -3.4F, -2.2F, -4.7F, 6.8F, 2.4F, 1.4F), PartPose.ZERO);
         CrystalClient.shard(head, "crown0", 0, 0.0F, -7.0F, 0.0F, 2.2F, 7.0F, -0.1F, 0.0F, 0.0F);
         CrystalClient.shard(head, "crown1", 3, -2.6F, -7.0F, 0.6F, 1.6F, 5.0F, -0.15F, 0.0F, 0.45F);
         CrystalClient.shard(head, "crown2", 3, 2.6F, -7.0F, 0.6F, 1.6F, 5.0F, -0.15F, 0.0F, -0.45F);

         for (int side : new int[]{-1, 1}) {
            PartDefinition arm = body.addOrReplaceChild("arm" + side, CubeListBuilder.create(), PartPose.offset(side * 8, -13.0F, 0.0F));
            arm.addOrReplaceChild("shoulder", CrystalClient.box(1, -3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F), PartPose.ZERO);
            arm.addOrReplaceChild("upper", CrystalClient.box(0, -2.2F, 2.0F, -2.2F, 4.4F, 6.0F, 4.4F), PartPose.ZERO);
            arm.addOrReplaceChild("forearm", CrystalClient.box(1, -3.0F, 7.5F, -3.0F, 6.0F, 7.0F, 6.0F), PartPose.ZERO);
            arm.addOrReplaceChild("knuckles", CrystalClient.box(3, -3.3F, 14.0F, -3.3F, 6.6F, 3.0F, 6.6F), PartPose.ZERO);

            for (int k = 0; k < 3; k++) {
               arm.addOrReplaceChild("knuckle" + k, CrystalClient.box(2, -2.4F + k * 1.9F, 16.6F, -3.6F, 1.0F, 1.0F, 1.0F), PartPose.ZERO);
            }

            CrystalClient.shard(arm, "pauldron0", 0, side * 1.5F, -2.5F, 0.0F, 2.0F, 6.0F, 0.0F, 0.0F, side * 0.6F);
            CrystalClient.shard(arm, "pauldron1", 3, side * 2.6F, -1.5F, 1.6F, 1.5F, 4.5F, 0.4F, 0.0F, side * 0.9F);
            CrystalClient.shard(arm, "spur", 0, side * 3, 10.0F, 1.5F, 1.2F, 4.0F, 0.6F, 0.0F, side * 1.2F);
            PartDefinition leg = r.addOrReplaceChild("leg" + side, CubeListBuilder.create(), PartPose.offset(side * 2.9F, 12.0F, 0.0F));
            leg.addOrReplaceChild("thigh", CrystalClient.box(1, -2.6F, 0.0F, -2.6F, 5.2F, 6.5F, 5.2F), PartPose.ZERO);
            leg.addOrReplaceChild("shin", CrystalClient.box(3, -2.8F, 6.0F, -2.8F, 5.6F, 4.6F, 5.6F), PartPose.ZERO);
            leg.addOrReplaceChild("foot", CrystalClient.box(1, -3.1F, 10.3F, -3.8F, 6.2F, 1.7F, 6.8F), PartPose.ZERO);
            CrystalClient.shard(leg, "knee", 0, 0.0F, 6.5F, -2.6F, 1.4F, 3.5F, -1.1F, 0.0F, 0.0F);
         }

         return CrystalClient.sheet(mesh);
      }

      public void setupAnim(CrystalClient.State s) {
         super.setupAnim(s);
         float walk = s.walkAnimationPos * 0.6662F;
         float speed = Math.min(1.0F, s.walkAnimationSpeed);
         ModelPart body = this.root().getChild("body");
         body.y = body.y + Math.abs(Mth.cos(walk)) * speed * 0.8F;
         ModelPart head = body.getChild("head");
         head.yRot = s.yRot * (float) (Math.PI / 180.0);
         head.xRot = s.xRot * (float) (Math.PI / 180.0) - 0.18F;

         for (int side : new int[]{-1, 1}) {
            this.root().getChild("leg" + side).xRot = Mth.cos(walk + (side < 0 ? 0.0F : (float) Math.PI)) * 1.1F * speed;
            ModelPart arm = body.getChild("arm" + side);
            arm.xRot = -1.6507964F + Mth.sin(s.ageInTicks * 0.067F + side) * 0.05F + Mth.cos(walk + (side < 0 ? (float) Math.PI : 0.0F)) * 0.25F * speed;
            arm.zRot = -side * (0.06F + Mth.cos(s.ageInTicks * 0.09F) * 0.04F);
         }

         ModelPart heart = body.getChild("heart");
         float beat = 1.0F + Mth.sin(s.ageInTicks * 0.2F) * 0.08F;
         heart.xScale = heart.yScale = beat;
      }
   }

   static final class NautilusModel extends EntityModel<CrystalClient.State> {
      NautilusModel() {
         super(layer().bakeRoot(), RenderTypes::entityCutout);
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 16.0F, 0.0F));
         body.addOrReplaceChild("segment0", CrystalClient.box(0, -3.9F, -3.0F, -12.0F, 7.8F, 7.2F, 6.0F), PartPose.ZERO);
         body.addOrReplaceChild("segment1", CrystalClient.box(0, -5.1F, -5.4F, -6.0F, 10.2F, 9.6F, 7.8F), PartPose.ZERO);
         body.addOrReplaceChild("segment2", CrystalClient.box(3, -6.0F, -6.6F, 1.8F, 12.0F, 10.8F, 9.0F), PartPose.ZERO);
         body.addOrReplaceChild("band0", CrystalClient.box(1, -4.3F, -3.4F, -6.6F, 8.6F, 8.0F, 0.8F), PartPose.ZERO);
         body.addOrReplaceChild("band1", CrystalClient.box(1, -5.5F, -5.8F, 1.2F, 11.0F, 10.4F, 0.8F), PartPose.ZERO);
         body.addOrReplaceChild("seam", CrystalClient.box(2, -0.5F, -6.9F, -11.0F, 1.0F, 0.4F, 21.0F), PartPose.ZERO);
         PartDefinition coil = body.addOrReplaceChild("coil", CubeListBuilder.create(), PartPose.offset(0.0F, -6.6F, 9.0F));
         float[][] chambers = new float[][]{
            {6.0F, 0.0F, 0.0F, 0.0F}, {5.0F, -3.5F, -2.5F, -0.6F}, {4.0F, -5.6F, -6.0F, -1.3F}, {3.0F, -5.6F, -9.5F, -2.0F}, {2.0F, -4.0F, -11.5F, -2.7F}
         };

         for (int i = 0; i < chambers.length; i++) {
            float[] c = chambers[i];
            float w = c[0];
            coil.addOrReplaceChild(
               "chamber" + i,
               CrystalClient.box(i % 2 == 0 ? 0 : 3, -w * 0.75F, -w * 0.5F, -w * 0.5F, w * 1.5F, w, w),
               PartPose.offsetAndRotation(0.0F, c[1], c[2], c[3], 0.0F, 0.0F)
            );
         }

         float[][] ridge = new float[][]{{-3.0F, -11.0F}, {-4.6F, -5.5F}, {-6.4F, 0.5F}};

         for (int i = 0; i < ridge.length; i++) {
            CrystalClient.shard(body, "ridge" + i, i == 1 ? 3 : 0, 0.0F, ridge[i][0], ridge[i][1], 1.6F, 4 + i, -0.35F, 0.0F, 0.0F);
         }

         for (int side : new int[]{-1, 1}) {
            body.addOrReplaceChild("eye" + side, CrystalClient.box(2, side < 0 ? -4.2F : 3.6F, -1.0F, -11.5F, 0.6F, 1.6F, 2.4F), PartPose.ZERO);
            CrystalClient.shard(body, "fin" + side, 0, side * 5.5F, -1.0F, -2.0F, 1.3F, 4.0F, 0.0F, 0.0F, side * 1.3F);
         }

         body.addOrReplaceChild("tail_base", CrystalClient.box(1, -3.0F, -2.4F, 10.5F, 6.0F, 4.8F, 3.0F), PartPose.ZERO);

         for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            int pair = i / 2;
            float pitch = 0.55F - pair * 0.34F;
            PartDefinition arm = body.addOrReplaceChild(
               "arm" + i,
               CrystalClient.box(1, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 5.4F),
               PartPose.offsetAndRotation(side * (1.2F + pair * 0.8F), -3.0F + pair * 1.9F, 12.5F, pitch, side * (0.18F + pair * 0.11F), 0.0F)
            );
            PartDefinition tip = arm.addOrReplaceChild(
               "tip",
               CrystalClient.box(3, -0.8F, -0.6F, 0.0F, 1.6F, 1.2F, 4.2F),
               PartPose.offsetAndRotation(0.0F, 0.0F, 5.1F, pitch > 0.0F ? 0.55F : -0.55F, side * 0.23F, 0.0F)
            );
            tip.addOrReplaceChild(
               "curl",
               CrystalClient.box(2, -0.4F, -0.4F, 0.0F, 0.8F, 0.8F, 2.7F),
               PartPose.offsetAndRotation(0.0F, 0.0F, 3.9F, pitch > 0.0F ? 0.65F : -0.65F, side * 0.15F, 0.0F)
            );
         }

         return CrystalClient.sheet(mesh);
      }

      public void setupAnim(CrystalClient.State s) {
         super.setupAnim(s);
         ModelPart body = this.root().getChild("body");
         body.y = body.y + (float)Math.sin(s.ageInTicks * 0.09) * 1.1F;
         body.xRot = body.xRot + (float)Math.sin(s.ageInTicks * 0.055) * 0.045F;

         for (int i = 0; i < 8; i++) {
            ModelPart arm = body.getChild("arm" + i);
            arm.xRot = arm.xRot + (float)Math.sin(s.ageInTicks * 0.16 + i * 0.8) * 0.18F;
            arm.yRot = arm.yRot + (float)Math.cos(s.ageInTicks * 0.11 + i) * 0.12F;
            ModelPart var10000 = arm.getChild("tip");
            var10000.xRot = var10000.xRot + (float)Math.sin(s.ageInTicks * 0.16 + i * 0.8 - 0.8) * 0.23F;
         }
      }
   }

   private static final class Renderer<E extends Mob & CrystalMob> extends MobRenderer<E, CrystalClient.State, EntityModel<CrystalClient.State>> {
      private final int light;

      Renderer(Context c, EntityModel<CrystalClient.State> model, float shadow, int light) {
         super(c, model, shadow);
         this.light = light;
         this.addLayer(new CrystalClient.GlowLayer(this));
      }

      public CrystalClient.State createRenderState() {
         return new CrystalClient.State();
      }

      public void extractRenderState(E e, CrystalClient.State s, float partial) {
         super.extractRenderState(e, s, partial);
         s.tint = 0xFF000000 | CrystalColor.byOrdinal(e.color()).rgb;
         s.swelling = e instanceof Geode geode ? geode.getSwelling(partial) : 0.0F;
      }

      protected int getBlockLightLevel(E e, BlockPos pos) {
         return Math.max(this.light, super.getBlockLightLevel(e, pos));
      }

      public ResourceLocation getTextureLocation(CrystalClient.State s) {
         return CrystalClient.TEXTURE;
      }

      protected int getModelTint(CrystalClient.State s) {
         return s.tint;
      }

      protected void scale(CrystalClient.State s, PoseStack pose) {
         float g = s.swelling;
         if (!(g <= 0.0F)) {
            float wobble = 1.0F + Mth.sin(g * 100.0F) * g * 0.01F;
            g = Mth.clamp(g, 0.0F, 1.0F);
            g *= g;
            g *= g;
            float xz = (1.0F + g * 0.4F) * wobble;
            float y = (1.0F + g * 0.1F) / wobble;
            pose.scale(xz, y, xz);
         }
      }

      protected float getWhiteOverlayProgress(CrystalClient.State s) {
         return s.swelling <= 0.0F ? 0.0F : ((int)(s.swelling * 10.0F) % 2 == 0 ? 0.0F : Mth.clamp(s.swelling, 0.5F, 1.0F));
      }
   }

   static final class State extends LivingEntityRenderState {
      int tint = -1;
      float swelling;
   }

   static final class WispModel extends EntityModel<CrystalClient.State> {
      WispModel() {
         super(layer().bakeRoot(), RenderTypes::entityCutout);
      }

      static LayerDefinition layer() {
         MeshDefinition mesh = new MeshDefinition();
         PartDefinition r = mesh.getRoot();
         PartDefinition core = r.addOrReplaceChild(
            "core", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.0F, (float) (Math.PI / 4), 0.0F)
         );
         core.addOrReplaceChild("top", CrystalClient.box(0, -1.0F, -8.5F, -1.0F, 2.0F, 2.5F, 2.0F), PartPose.ZERO);
         core.addOrReplaceChild("crown", CrystalClient.box(0, -2.2F, -6.0F, -2.2F, 4.4F, 3.0F, 4.4F), PartPose.ZERO);
         core.addOrReplaceChild("table", CrystalClient.box(3, -3.2F, -3.0F, -3.2F, 6.4F, 2.5F, 6.4F), PartPose.ZERO);
         core.addOrReplaceChild("belt", CrystalClient.box(2, -3.6F, -0.5F, -3.6F, 7.2F, 1.0F, 7.2F), PartPose.ZERO);
         core.addOrReplaceChild("pavilion", CrystalClient.box(3, -3.0F, 0.5F, -3.0F, 6.0F, 2.5F, 6.0F), PartPose.ZERO);
         core.addOrReplaceChild("lower", CrystalClient.box(0, -2.0F, 3.0F, -2.0F, 4.0F, 2.5F, 4.0F), PartPose.ZERO);
         core.addOrReplaceChild("bottom", CrystalClient.box(0, -1.0F, 5.5F, -1.0F, 2.0F, 2.5F, 2.0F), PartPose.ZERO);
         PartDefinition face = r.addOrReplaceChild("face", CubeListBuilder.create(), PartPose.offset(0.0F, 11.0F, 0.0F));
         face.addOrReplaceChild("eye0", CrystalClient.box(2, -2.4F, -4.2F, -4.6F, 1.6F, 0.8F, 0.4F), PartPose.ZERO);
         face.addOrReplaceChild("eye1", CrystalClient.box(2, 0.8F, -4.2F, -4.6F, 1.6F, 0.8F, 0.4F), PartPose.ZERO);
         PartDefinition ring = r.addOrReplaceChild("ring", CubeListBuilder.create(), PartPose.offset(0.0F, 11.0F, 0.0F));

         for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2.0;
            CrystalClient.shard(
               ring,
               "shard" + i,
               i % 2 == 0 ? 0 : 3,
               (float)Math.cos(a) * 7.0F,
               -1.0F,
               (float)Math.sin(a) * 7.0F,
               1.4F,
               5.0F,
               (float)Math.sin(a) * 0.5F,
               0.0F,
               -((float)Math.cos(a)) * 0.5F
            );
         }

         PartDefinition tail = r.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offset(0.0F, 19.0F, 0.0F));

         for (int i = 0; i < 3; i++) {
            tail.addOrReplaceChild(
               "splinter" + i,
               CrystalClient.box(i == 1 ? 2 : 0, -0.5F + (i - 1) * 0.9F, i * 1.6F, -0.5F, 1.0F - i * 0.2F, 1.4F - i * 0.3F, 1.0F - i * 0.2F),
               PartPose.rotation(0.0F, (float) (Math.PI / 4), 0.0F)
            );
         }

         return CrystalClient.sheet(mesh);
      }

      public void setupAnim(CrystalClient.State s) {
         super.setupAnim(s);
         float bob = Mth.sin(s.ageInTicks * 0.12F) * 1.2F;

         for (String name : new String[]{"core", "face", "ring", "tail"}) {
            this.root().getChild(name).y += bob;
         }

         ModelPart var9 = this.root().getChild("core");
         var9.yRot = var9.yRot + s.ageInTicks * 0.05F;
         this.root().getChild("ring").yRot = -s.ageInTicks * 0.09F;
         ModelPart face = this.root().getChild("face");
         face.yRot = s.yRot * (float) (Math.PI / 180.0);
         ModelPart tail = this.root().getChild("tail");
         tail.y = tail.y + Mth.sin(s.ageInTicks * 0.12F - 0.8F) * 0.6F;
         tail.zRot = Mth.sin(s.ageInTicks * 0.09F) * 0.2F;
      }
   }
}
