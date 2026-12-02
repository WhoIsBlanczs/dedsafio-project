package net.ruleta.client.bunker;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;

import com.mojang.blaze3d.vertex.VertexSorting;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.GameRenderer;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.ruleta.bunker.BunkerPayload;
import net.ruleta.bunker.Bunkers;
import net.ruleta.client.compat.ClientPlayerNetworkEvent;
import net.ruleta.client.compat.RenderLevelStageEvent;
import net.ruleta.client.compat.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

public final class BunkerMarcador {
   private static final float PX = 1.0F;
   private static final float TEXTO = 0.75F;
   private static final double DIST_DIBUJO = 48.0;
   private static List<Bunkers.Bunker> bunkers = new ArrayList<>();
   private static List<Bunkers.Bunker> todos = new ArrayList<>();

   /** Bunkers que el servidor pidió marcar (durante un Momento Reviil del bunker). */
   public static List<Bunkers.Bunker> marcados() {
      return List.copyOf(bunkers);
   }

   private BunkerMarcador() {
   }

   public static void recibir(BunkerPayload m) {
      if (m.todos()) {
         todos = new ArrayList<>(m.lista());
      } else {
         bunkers = new ArrayList<>(m.lista());
      }
   }

   public static List<Bunkers.Bunker> todos() {
      return todos;
   }

   public static List<Bunkers.Bunker> deAqui() {
      Minecraft mc = Minecraft.getInstance();
      List<Bunkers.Bunker> r = new ArrayList<>();
      if (mc.level == null) {
         return r;
      }

      String dim = mc.level.dimension().identifier().toString();

      for (Bunkers.Bunker b : bunkers) {
         if (b.dimension().equals(dim)) {
            r.add(b);
         }
      }

      return r;
   }

   @SubscribeEvent
   public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) {
      bunkers = new ArrayList<>();
      todos = new ArrayList<>();
   }

   public static String etiqueta(Bunkers.Bunker b) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return b.nombre();
      }

      double d = Math.sqrt(mc.player.distanceToSqr(b.mx(), b.my(), b.mz()));
      return b.nombre() + " (" + Math.round(d) + "m)";
   }

   private static final Matrix4f PROY = new Matrix4f();
   private static final Matrix4f VISTA = new Matrix4f();
   private static Vec3 camara = Vec3.ZERO;
   private static boolean matrices;

   /** Guarda proyección, vista y cámara del fotograma: el marcador se dibuja después, encima del HUD (como antes: sin profundidad). */
   @SubscribeEvent
   public static void alDibujarMundo(RenderLevelStageEvent e) {
      if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
         PROY.set(e.getProjectionMatrix());
         VISTA.set(e.getModelViewMatrix());
         camara = e.getCamera().position();
         matrices = true;
      }
   }

   /** El pin de cada bunker marcado, del mismo tamaño en pantalla a cualquier distancia, con su nombre y los metros. */
   public static void dibujarHud(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (!matrices || mc.player == null || bunkers.isEmpty()) {
         return;
      }

      int ancho = g.guiWidth();
      int alto = g.guiHeight();

      for (Bunkers.Bunker b : deAqui()) {
         org.joml.Vector4f p = new org.joml.Vector4f((float)(b.mx() - camara.x), (float)(b.my() - camara.y), (float)(b.mz() - camara.z), 1.0F);
         VISTA.transform(p);
         PROY.transform(p);
         if (p.w <= 0.05F) {
            continue;
         }

         float x = (p.x / p.w * 0.5F + 0.5F) * ancho;
         float y = (0.5F - p.y / p.w * 0.5F) * alto;
         if (x < -40.0F || x > ancho + 40.0F || y < -40.0F || y > alto + 40.0F) {
            continue;
         }

         dibujarPin(g, x, y, b);
      }
   }

   private static void dibujar(Matrix4f m, String texto) {
   }

   public static void dibujarPin(GuiGraphicsExtractor g, float x, float y, Bunkers.Bunker b) {
      g.pose().pushMatrix();
      g.pose().translate(Math.round(x), Math.round(y));
      pinPlano(g, 8.2F, -1728053248);
      pinPlano(g, 7.0F, -1);
      int gris = -13749704;
      // casita: tejado, paredes y puerta
      for (int i = 0; i <= 4; i++) {
         g.fill(-i - 1, -19 + i, i + 1, -18 + i, gris);
      }

      g.fill(-4, -15, 4, -10, gris);
      g.fill(-1, -13, 1, -10, -1);
      net.minecraft.client.gui.Font f = Minecraft.getInstance().font;
      String t = etiqueta(b);
      int w = f.width(t);
      g.pose().translate(0.0F, 3.0F);
      g.pose().scale(0.75F, 0.75F);
      g.fill(-w / 2 - 2, -1, w / 2 + 2, 9, 1996488704);
      g.text(f, t, -w / 2, 0, -1, false);
      g.pose().popMatrix();
   }

   /** El pin (círculo con punta hacia abajo) pintado por filas de un píxel. */
   private static void pinPlano(GuiGraphicsExtractor g, float r, int color) {
      float cy = -r * 2.0F;
      int arriba = (int)Math.floor(cy - r);
      for (int fy = arriba; fy < 0; fy++) {
         float yc = fy + 0.5F;
         float media = 0.0F;
         float dy = yc - cy;
         if (Math.abs(dy) <= r) {
            media = (float)Math.sqrt(r * r - dy * dy);
         }

         float yPunta = cy + r * 0.69F;
         if (yc >= yPunta) {
            media = Math.max(media, r * 0.72F * (0.0F - yc) / (0.0F - yPunta));
         }

         if (media > 0.3F) {
            g.fill(Math.round(-media), fy, Math.round(media), fy + 1, color);
         }
      }
   }

   private static void geometria(BufferBuilder bb, Matrix4f m) {
      pin(bb, m, 8.2F, -1728053248);
      pin(bb, m, 7.0F, -1);
      icono(bb, m);
   }

   private static void pin(BufferBuilder b, Matrix4f m, float r, int argb) {
      float cy = -r * 2.0F;
      int seg = 24;

      for (int i = 0; i < seg; i++) {
         float a0 = (float)(i * Math.PI * 2.0 / seg);
         float a1 = (float)((i + 1) * Math.PI * 2.0 / seg);
         v(b, m, 0.0F, cy, argb);
         v(b, m, Mth.cos(a0) * r, cy + Mth.sin(a0) * r, argb);
         v(b, m, Mth.cos(a1) * r, cy + Mth.sin(a1) * r, argb);
      }

      float k = r * 0.72F;
      v(b, m, -k, cy + r * 0.69F, argb);
      v(b, m, k, cy + r * 0.69F, argb);
      v(b, m, 0.0F, 0.0F, argb);
   }

   private static void icono(BufferBuilder b, Matrix4f m) {
      int gris = -13749704;
      float cy = -14.0F;
      v(b, m, -4.5F, cy - 1.0F, gris);
      v(b, m, 4.5F, cy - 1.0F, gris);
      v(b, m, 0.0F, cy - 4.5F, gris);
      rect(b, m, -3.5F, cy - 1.0F, 3.5F, cy + 3.5F, gris);
      rect(b, m, -1.2F, cy + 0.6F, 1.2F, cy + 3.5F, -1);
   }

   private static void rect(BufferBuilder b, Matrix4f m, float x0, float y0, float x1, float y1, int c) {
      v(b, m, x0, y0, c);
      v(b, m, x0, y1, c);
      v(b, m, x1, y1, c);
      v(b, m, x0, y0, c);
      v(b, m, x1, y1, c);
      v(b, m, x1, y0, c);
   }

   private static void v(BufferBuilder b, Matrix4f m, float x, float y, int argb) {
      b.addVertex(m, x, y, 0.0F).setColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
   }
}
