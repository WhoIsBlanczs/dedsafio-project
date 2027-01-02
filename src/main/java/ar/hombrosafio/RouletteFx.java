package ar.hombrosafio;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import ar.hombrosafio.compat.cliente.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

final class RouletteFx {
   static final RenderPipeline ADDITIVE = additive();
   private static final Field GUI_STATE = guiState();

   private static RenderPipeline additive() {
      try {
         Field f = RenderPipelines.class.getDeclaredField("GUI_TEXTURED_SNIPPET");
         f.setAccessible(true);
         return RenderPipeline.builder(new Snippet[]{(Snippet)f.get(null)})
            .withLocation(ResourceLocation.fromNamespaceAndPath("hombrosafio", "pipeline/roulette_additive"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .build();
      } catch (ReflectiveOperationException | RuntimeException e) {
         return RenderPipelines.GUI_TEXTURED;
      }
   }

   private static Field guiState() {
      try {
         Field f = GuiGraphicsExtractor.class.getDeclaredField("guiRenderState");
         f.setAccessible(true);
         return f;
      } catch (ReflectiveOperationException e) {
         return null;
      }
   }

   static ResourceLocation tex(String name) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/roulette/" + name + ".png");
   }

   static int argb(float alpha, int rgb) {
      return (int)(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 16777215;
   }

   static int white(float alpha) {
      return argb(alpha, 16777215);
   }

   static int mix(int a, int b, float t) {
      t = Math.clamp(t, 0.0F, 1.0F);
      int r = (int)((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
      int g = (int)((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
      int bl = (int)((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return r << 16 | g << 8 | bl;
   }

   static int scale(int rgb, float k) {
      int r = Math.clamp((int)((rgb >> 16 & 0xFF) * k), 0, 255);
      int g = Math.clamp((int)((rgb >> 8 & 0xFF) * k), 0, 255);
      int b = Math.clamp((int)((rgb & 0xFF) * k), 0, 255);
      return r << 16 | g << 8 | b;
   }

   static float clamp01(float t) {
      return Math.clamp(t, 0.0F, 1.0F);
   }

   static float smooth(float t) {
      t = clamp01(t);
      return t * t * (3.0F - 2.0F * t);
   }

   static float outCubic(float t) {
      t = 1.0F - clamp01(t);
      return 1.0F - t * t * t;
   }

   static float inCubic(float t) {
      t = clamp01(t);
      return t * t * t;
   }

   static float inOutCubic(float t) {
      t = clamp01(t);
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
   }

   static float outExpo(float t) {
      t = clamp01(t);
      return t >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0F * t);
   }

   static float outBack(float t, float s) {
      t = clamp01(t) - 1.0F;
      return 1.0F + (s + 1.0F) * t * t * t + s * t * t;
   }

   static float rnd(long seed, int i, int salt) {
      long h = seed * -7046029254386353131L + i * -4417276706812531889L + salt * 1609587929392839161L;
      h ^= h >>> 31;
      h *= -4658895280553007687L;
      h ^= h >>> 29;
      h *= -7723592293110705685L;
      h ^= h >>> 32;
      return (float)(h >>> 40) / 1.6777216E7F;
   }

   static void sprite(GuiGraphicsExtractor g, String name, int texW, int texH, float cx, float cy, float w, float h, float rot, int argb, boolean add) {
      sprite(g, tex(name), texW, texH, cx, cy, w, h, rot, argb, add);
   }

   static void sprite(GuiGraphicsExtractor g, ResourceLocation texture, int texW, int texH, float cx, float cy, float w, float h, float rot, int argb, boolean add) {
      if (argb >>> 24 != 0 && !(w <= 0.01F) && !(h <= 0.01F)) {
         g.pose().pushMatrix();
         g.pose().translate(cx, cy);
         if (rot != 0.0F) {
            g.pose().rotate(rot);
         }

         g.pose().scale(w / texW, h / texH);
         g.pose().translate(-texW / 2.0F, -texH / 2.0F);
         g.blit(add ? ADDITIVE : RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0.0F, 0.0F, texW, texH, texW, texH, argb);
         g.pose().popMatrix();
      }
   }

   static void glow(GuiGraphicsExtractor g, float cx, float cy, float size, int argb) {
      sprite(g, "fx/glow", 128, 128, cx, cy, size, size, 0.0F, argb, true);
   }

   private RouletteFx() {
   }

   private record Element(
      RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2fc pose, float[] xy, float[] uv, int[] col, int count, ScreenRectangle bounds
   ) implements GuiElementRenderState {
      public void buildVertices(VertexConsumer c) {
         for (int i = 0; i < this.count; i++) {
            VertexConsumer v = c.addVertexWith2DPose(this.pose, this.xy[i * 2], this.xy[i * 2 + 1]);
            if (this.uv != null) {
               v.setUv(this.uv[i * 2], this.uv[i * 2 + 1]);
            }

            v.setColor(this.col[i]);
         }
      }

      public ScreenRectangle scissorArea() {
         return null;
      }
   }

   static final class Mesh {
      private float[] xy = new float[1024];
      private float[] uv = new float[1024];
      private int[] col = new int[512];
      private int n;
      private float minX;
      private float minY;
      private float maxX;
      private float maxY;

      void clear() {
         this.n = 0;
         this.minX = this.minY = Float.MAX_VALUE;
         this.maxX = this.maxY = -Float.MAX_VALUE;
      }

      Mesh() {
         this.clear();
      }

      private void vertex(float x, float y, float u, float v, int c) {
         if (this.n == this.col.length) {
            this.xy = Arrays.copyOf(this.xy, this.xy.length * 2);
            this.uv = Arrays.copyOf(this.uv, this.uv.length * 2);
            this.col = Arrays.copyOf(this.col, this.col.length * 2);
         }

         this.xy[this.n * 2] = x;
         this.xy[this.n * 2 + 1] = y;
         this.uv[this.n * 2] = u;
         this.uv[this.n * 2 + 1] = v;
         this.col[this.n] = c;
         this.n++;
         this.minX = Math.min(this.minX, x);
         this.minY = Math.min(this.minY, y);
         this.maxX = Math.max(this.maxX, x);
         this.maxY = Math.max(this.maxY, y);
      }

      void quad(
         float x0,
         float y0,
         float u0,
         float v0,
         int c0,
         float x1,
         float y1,
         float u1,
         float v1,
         int c1,
         float x2,
         float y2,
         float u2,
         float v2,
         int c2,
         float x3,
         float y3,
         float u3,
         float v3,
         int c3
      ) {
         float area = x0 * y1 - x1 * y0 + (x1 * y2 - x2 * y1) + (x2 * y3 - x3 * y2) + (x3 * y0 - x0 * y3);
         if (area <= 0.0F) {
            this.vertex(x0, y0, u0, v0, c0);
            this.vertex(x1, y1, u1, v1, c1);
            this.vertex(x2, y2, u2, v2, c2);
            this.vertex(x3, y3, u3, v3, c3);
         } else {
            this.vertex(x0, y0, u0, v0, c0);
            this.vertex(x3, y3, u3, v3, c3);
            this.vertex(x2, y2, u2, v2, c2);
            this.vertex(x1, y1, u1, v1, c1);
         }
      }

      boolean isEmpty() {
         return this.n == 0;
      }

      void submit(GuiGraphicsExtractor g, ResourceLocation texture, boolean add) {
         if (this.n != 0 && RouletteFx.GUI_STATE != null) {
            int x0 = (int)Math.floor(this.minX);
            int y0 = (int)Math.floor(this.minY);
            int w = (int)Math.ceil(this.maxX) - x0;
            int h = (int)Math.ceil(this.maxY) - y0;
            if (w > 0 && h > 0) {
               RenderPipeline pipeline;
               TextureSetup setup;
               if (texture == null) {
                  pipeline = RenderPipelines.GUI;
                  setup = TextureSetup.noTexture();
               } else {
                  AbstractTexture t = Minecraft.getInstance().getTextureManager().getTexture(texture);
                  pipeline = add ? RouletteFx.ADDITIVE : RenderPipelines.GUI_TEXTURED;
                  setup = TextureSetup.singleTexture(t.getTextureView(), t.getSampler());
               }

               try {
                  ((GuiRenderState)RouletteFx.GUI_STATE.get(g))
                     .addGuiElement(
                        new RouletteFx.Element(
                           pipeline,
                           setup,
                           new Matrix3x2f(g.pose()),
                           Arrays.copyOf(this.xy, this.n * 2),
                           texture == null ? null : Arrays.copyOf(this.uv, this.n * 2),
                           Arrays.copyOf(this.col, this.n),
                           this.n,
                           new ScreenRectangle(x0, y0, w, h).transformMaxBounds(g.pose())
                        )
                     );
               } catch (IllegalAccessException e) {
                  throw new IllegalStateException(e);
               }
            }
         }
      }
   }

   static final class Profile {
      private static final int N = 2048;
      final float from;
      final float to;
      private final double[] p = new double[2049];
      private final double total;

      Profile(float from, float to, DoubleUnaryOperator velocity) {
         this.from = from;
         this.to = to;
         double sum = 0.0;
         double prev = velocity.applyAsDouble(0.0);

         for (int i = 1; i <= 2048; i++) {
            double v = velocity.applyAsDouble(i / 2048.0);
            sum += (prev + v) / 2.0;
            prev = v;
            this.p[i] = sum;
         }

         this.total = sum;

         for (int i = 0; i <= 2048; i++) {
            this.p[i] = this.p[i] / sum;
         }
      }

      double at(double t) {
         if (t <= this.from) {
            return 0.0;
         }

         if (t >= this.to) {
            return 1.0;
         }

         double x = (t - this.from) / (this.to - this.from) * 2048.0;
         int i = Math.min(2047, (int)x);
         return this.p[i] + (this.p[i + 1] - this.p[i]) * (x - i);
      }

      double rate(double t) {
         return (this.at(t + 0.05) - this.at(t - 0.05)) / 0.1;
      }
   }
}
