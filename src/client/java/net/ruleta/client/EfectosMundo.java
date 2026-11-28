package net.ruleta.client;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import com.supernova.SupernovaEntity;
import net.ruleta.agujero.AgujeroPayload;
import net.ruleta.bunker.Bunkers;
import net.ruleta.client.agujero.AgujeroCliente;
import net.ruleta.client.bunker.BunkerMarcador;
import net.ruleta.client.tornado.TornadoCliente;
import net.ruleta.meteoritos.MeteoritoEntity;
import net.ruleta.objetos.Linterna;
import net.ruleta.objetos.Objetos;
import net.ruleta.phora.MisilEntity;

/**
 * Efectos en el mundo de los Momentos Reviil, hechos para el dibujo de 26.3: los meteoritos con su estela de fuego,
 * los misiles de los Phora, los agujeros negros con su disco, los tornados, la supernova, el haz de la linterna y la
 * columna que marca el bunker. En 1.21.1 eran shaders propios; aquí son mallas calculadas en Java que se envían al
 * SubmitNodeCollector con tipos de dibujo de Minecraft (aditivo para el fuego y la luz, translúcido para lo oscuro).
 */
public final class EfectosMundo {
   private static final RenderType LUZ = RenderTypes.lightning();
   private static final RenderType SOMBRA = RenderTypes.debugQuads();

   private EfectosMundo() {
   }

   public static void registrar() {
      LevelRenderEvents.COLLECT_SUBMITS.register(EfectosMundo::dibujar);
   }

   /** Vértices en coordenadas relativas a la cámara, agrupados por tipo de dibujo. */
   private static final class Malla {
      final List<float[]> luz = new ArrayList<>();
      final List<float[]> sombra = new ArrayList<>();

      void quad(List<float[]> l, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int ca, int cb, int cc, int cd) {
         l.add(new float[]{a.x, a.y, a.z, ca});
         l.add(new float[]{b.x, b.y, b.z, cb});
         l.add(new float[]{c.x, c.y, c.z, cc});
         l.add(new float[]{d.x, d.y, d.z, cd});
      }
   }

   private static int argb(float a, float r, float g, float b) {
      return (Mth.clamp((int)(a * 255.0F), 0, 255) << 24) | (Mth.clamp((int)(r * 255.0F), 0, 255) << 16)
         | (Mth.clamp((int)(g * 255.0F), 0, 255) << 8) | Mth.clamp((int)(b * 255.0F), 0, 255);
   }

   private static void dibujar(LevelRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel nivel = mc.level;
      if (nivel == null || mc.player == null) {
         return;
      }

      Camera camara = mc.gameRenderer.mainCamera();
      Vec3 cam = camara.position();
      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      float t = (nivel.getGameTime() % 24000L + pt) / 20.0F;
      Malla m = new Malla();
      Vector3f derecha = new Vector3f(camara.leftVector()).negate();
      Vector3f arriba = new Vector3f(camara.upVector());

      for (Entity e : nivel.entitiesForRendering()) {
         Vec3 p = e.getPosition(pt).subtract(cam);
         if (p.lengthSqr() > 512.0 * 512.0) {
            continue;
         }

         if (e instanceof MeteoritoEntity met) {
            Vec3 vel = e.getPosition(pt).subtract(e.getPosition(pt - 1.0F));
            fuego(m, p, vel, Math.max(0.8F, met.tamano()), derecha, arriba, t, 1.0F, 0.55F, 0.12F);
         } else if (e instanceof MisilEntity) {
            Vec3 vel = e.getPosition(pt).subtract(e.getPosition(pt - 1.0F));
            fuego(m, p, vel, 0.6F, derecha, arriba, t, 1.0F, 0.2F, 0.15F);
         } else if (e instanceof SupernovaEntity sn) {
            supernova(m, p, sn, nivel.getGameTime() + pt, derecha, arriba, t);
         } else if (e instanceof Player jug) {
            linterna(m, jug, pt, cam);
         }
      }

      if (AgujeroCliente.activo() || AgujeroCliente.nivel() > 0.0F) {
         String dim = nivel.dimension().identifier().toString();
         for (AgujeroPayload.Agujero a : AgujeroCliente.agujeros()) {
            if (a.dimension() == null || a.dimension().equals(dim)) {
               agujero(m, a.pos().subtract(cam), a.radio(), derecha, arriba, t);
            }
         }
      }

      for (double[] tor : TornadoCliente.tornados(nivel.dimension().identifier().toString())) {
         tornado(m, new Vec3(tor[0], tor[1], tor[2]).subtract(cam), (float)tor[3], (float)tor[4], t);
      }

      for (Bunkers.Bunker b : BunkerMarcador.marcados()) {
         if (b.dimension().equals(nivel.dimension().identifier().toString())) {
            columna(m, new Vec3(b.mx(), b.my(), b.mz()).subtract(cam), t);
         }
      }

      enviar(ctx.submitNodeCollector(), ctx.poseStack(), LUZ, m.luz);
      enviar(ctx.submitNodeCollector(), ctx.poseStack(), SOMBRA, m.sombra);
   }

   private static void enviar(SubmitNodeCollector col, PoseStack pila, RenderType tipo, List<float[]> v) {
      if (v.isEmpty()) {
         return;
      }

      List<float[]> copia = List.copyOf(v);
      col.submitCustomGeometry(pila, tipo, (pose, vc) -> {
         for (float[] q : copia) {
            int c = (int)q[3];
            vc.addVertex(pose, q[0], q[1], q[2]).setColor(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, c >>> 24);
         }
      });
   }

   /** Cartel que mira a la cámara: centro c, medio ancho r, color en el centro y en los bordes. */
   private static void cartel(Malla m, List<float[]> l, Vector3f c, float r, Vector3f der, Vector3f arr, int color) {
      Vector3f dx = new Vector3f(der).mul(r);
      Vector3f dy = new Vector3f(arr).mul(r);
      m.quad(l, new Vector3f(c).sub(dx).sub(dy), new Vector3f(c).add(dx).sub(dy), new Vector3f(c).add(dx).add(dy), new Vector3f(c).sub(dx).add(dy), color, color, color, color);
   }

   /** Disco suave: anillos concéntricos de cuadros, más brillante en el centro. */
   private static void resplandor(Malla m, List<float[]> l, Vector3f c, float r, Vector3f der, Vector3f arr, float a, float cr, float cg, float cb) {
      int n = 20;
      for (int anillo = 0; anillo < 3; anillo++) {
         float r0 = r * anillo / 3.0F;
         float r1 = r * (anillo + 1) / 3.0F;
         float a0 = a * (1.0F - anillo / 3.0F);
         float a1 = a * (1.0F - (anillo + 1) / 3.0F);
         for (int i = 0; i < n; i++) {
            double t0 = Math.PI * 2 * i / n;
            double t1 = Math.PI * 2 * (i + 1) / n;
            Vector3f p00 = punto(c, der, arr, r0, t0);
            Vector3f p01 = punto(c, der, arr, r0, t1);
            Vector3f p11 = punto(c, der, arr, r1, t1);
            Vector3f p10 = punto(c, der, arr, r1, t0);
            m.quad(l, p00, p10, p11, p01, argb(a0, cr, cg, cb), argb(a1, cr, cg, cb), argb(a1, cr, cg, cb), argb(a0, cr, cg, cb));
         }
      }
   }

   private static Vector3f punto(Vector3f c, Vector3f der, Vector3f arr, float r, double ang) {
      return new Vector3f(c).add(new Vector3f(der).mul((float)(Math.cos(ang) * r))).add(new Vector3f(arr).mul((float)(Math.sin(ang) * r)));
   }

   /** Bola de fuego con estela (meteorito o misil). */
   private static void fuego(Malla m, Vec3 p, Vec3 vel, float tam, Vector3f der, Vector3f arr, float t, float cr, float cg, float cb) {
      Vector3f c = new Vector3f((float)p.x, (float)p.y, (float)p.z);
      Vector3f dir = vel.lengthSqr() < 1.0E-4 ? new Vector3f(0, -1, 0) : new Vector3f((float)vel.x, (float)vel.y, (float)vel.z).normalize();
      float parpadeo = 0.85F + 0.15F * Mth.sin(t * 31.0F + c.x);
      resplandor(m, m.luz, c, tam * 2.6F, der, arr, 0.55F * parpadeo, cr, cg, cb);
      resplandor(m, m.luz, c, tam * 1.1F, der, arr, 0.95F, 1.0F, 0.95F, 0.75F);
      // Estela: cinta que mira a la cámara, del núcleo hacia atrás.
      Vector3f haciaCam = new Vector3f(c).negate().normalize();
      Vector3f lado = new Vector3f(dir).cross(haciaCam);
      if (lado.lengthSquared() < 1.0E-6F) {
         lado.set(der);
      }
      lado.normalize();
      float largo = tam * 16.0F;
      int tramos = 10;
      for (int i = 0; i < tramos; i++) {
         float f0 = (float)i / tramos;
         float f1 = (float)(i + 1) / tramos;
         Vector3f a0 = new Vector3f(c).sub(new Vector3f(dir).mul(largo * f0));
         Vector3f a1 = new Vector3f(c).sub(new Vector3f(dir).mul(largo * f1));
         float w0 = tam * 1.3F * (1.0F - f0 * 0.8F);
         float w1 = tam * 1.3F * (1.0F - f1 * 0.8F);
         float al0 = 0.8F * (1.0F - f0);
         float al1 = 0.8F * (1.0F - f1);
         int k0 = argb(al0, cr, cg * (1.0F - f0 * 0.6F), cb);
         int k1 = argb(al1, cr, cg * (1.0F - f1 * 0.6F), cb);
         m.quad(m.luz, new Vector3f(a0).sub(new Vector3f(lado).mul(w0)), new Vector3f(a0).add(new Vector3f(lado).mul(w0)),
            new Vector3f(a1).add(new Vector3f(lado).mul(w1)), new Vector3f(a1).sub(new Vector3f(lado).mul(w1)), k0, k0, k1, k1);
      }
   }

   /** Agujero negro: disco negro que tapa lo de detrás, borde brillante y disco de acreción girando. */
   private static void agujero(Malla m, Vec3 p, float radio, Vector3f der, Vector3f arr, float t) {
      Vector3f c = new Vector3f((float)p.x, (float)p.y, (float)p.z);
      int n = 32;
      for (int i = 0; i < n; i++) {
         double t0 = Math.PI * 2 * i / n;
         double t1 = Math.PI * 2 * (i + 1) / n;
         Vector3f a = punto(c, der, arr, radio, t0);
         Vector3f b = punto(c, der, arr, radio, t1);
         m.quad(m.sombra, c, a, b, c, 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000);
      }
      // Anillo de fotones alrededor del borde.
      for (int i = 0; i < n; i++) {
         double t0 = Math.PI * 2 * i / n;
         double t1 = Math.PI * 2 * (i + 1) / n;
         Vector3f a0 = punto(c, der, arr, radio, t0);
         Vector3f a1 = punto(c, der, arr, radio, t1);
         Vector3f b1 = punto(c, der, arr, radio * 1.35F, t1);
         Vector3f b0 = punto(c, der, arr, radio * 1.35F, t0);
         int fuerte = argb(0.9F, 1.0F, 0.55F, 0.25F);
         int nada = argb(0.0F, 1.0F, 0.3F, 0.1F);
         m.quad(m.luz, a0, a1, b1, b0, fuerte, fuerte, nada, nada);
      }
      // Disco de acreción inclinado que gira.
      float giro = t * 0.8F;
      Vector3f ex = new Vector3f(Mth.cos(giro), 0.18F, Mth.sin(giro)).normalize();
      Vector3f ez = new Vector3f(-Mth.sin(giro), 0.0F, Mth.cos(giro)).normalize();
      for (int i = 0; i < 48; i++) {
         double t0 = Math.PI * 2 * i / 48;
         double t1 = Math.PI * 2 * (i + 1) / 48;
         Vector3f a0 = punto(c, ex, ez, radio * 1.4F, t0);
         Vector3f a1 = punto(c, ex, ez, radio * 1.4F, t1);
         Vector3f b1 = punto(c, ex, ez, radio * 3.2F, t1);
         Vector3f b0 = punto(c, ex, ez, radio * 3.2F, t0);
         float br = 0.6F + 0.4F * Mth.sin((float)t0 * 3.0F + t * 2.0F);
         int dentro = argb(0.75F * br, 1.0F, 0.6F, 0.3F);
         int fuera = argb(0.0F, 0.6F, 0.2F, 0.9F);
         m.quad(m.luz, a0, a1, b1, b0, dentro, dentro, fuera, fuera);
         m.quad(m.luz, a0, b0, b1, a1, dentro, fuera, fuera, dentro);
      }
   }

   /** Tornado: embudo de anillos grises que gira y se ensancha hacia arriba. */
   private static void tornado(Malla m, Vec3 base, float radio, float alto, float t) {
      Vector3f c = new Vector3f((float)base.x, (float)base.y, (float)base.z);
      int pisos = 24;
      int lados = 20;
      float altura = Math.max(20.0F, alto);
      for (int j = 0; j < pisos; j++) {
         float f0 = (float)j / pisos;
         float f1 = (float)(j + 1) / pisos;
         float r0 = radio * (0.18F + f0 * f0 * 1.6F);
         float r1 = radio * (0.18F + f1 * f1 * 1.6F);
         float y0 = f0 * altura;
         float y1 = f1 * altura;
         float bamb0 = Mth.sin(t * 1.3F + f0 * 6.0F) * radio * 0.25F * f0;
         float bamb1 = Mth.sin(t * 1.3F + f1 * 6.0F) * radio * 0.25F * f1;
         for (int i = 0; i < lados; i++) {
            float g0 = (float)(Math.PI * 2 * i / lados) + t * 2.5F - f0 * 3.0F;
            float g1 = (float)(Math.PI * 2 * (i + 1) / lados) + t * 2.5F - f0 * 3.0F;
            float g2 = (float)(Math.PI * 2 * (i + 1) / lados) + t * 2.5F - f1 * 3.0F;
            float g3 = (float)(Math.PI * 2 * i / lados) + t * 2.5F - f1 * 3.0F;
            Vector3f a = new Vector3f(c.x + bamb0 + Mth.cos(g0) * r0, c.y + y0, c.z + Mth.sin(g0) * r0);
            Vector3f b = new Vector3f(c.x + bamb0 + Mth.cos(g1) * r0, c.y + y0, c.z + Mth.sin(g1) * r0);
            Vector3f d = new Vector3f(c.x + bamb1 + Mth.cos(g2) * r1, c.y + y1, c.z + Mth.sin(g2) * r1);
            Vector3f e = new Vector3f(c.x + bamb1 + Mth.cos(g3) * r1, c.y + y1, c.z + Mth.sin(g3) * r1);
            float gris = 0.32F + 0.12F * ((i + j) % 3) / 2.0F;
            int k = argb(0.42F, gris, gris, gris * 1.05F);
            m.quad(m.sombra, a, b, d, e, k, k, k, k);
            m.quad(m.sombra, a, e, d, b, k, k, k, k);
         }
      }
   }

   /** Supernova: estrella que crece y late; al detonar, onda esférica que se expande y se apaga. */
   private static void supernova(Malla m, Vec3 p, SupernovaEntity sn, float ahora, Vector3f der, Vector3f arr, float t) {
      Vector3f c = new Vector3f((float)p.x, (float)p.y, (float)p.z);
      float max = Math.max(4.0F, sn.getMaxRadius());
      int det = sn.detonatedTick();
      if (det < 0) {
         float edad = Math.max(0.0F, ahora - sn.bornTick());
         float crecer = Mth.clamp(edad / 200.0F, 0.05F, 1.0F);
         float late = 0.8F + 0.2F * Mth.sin(t * 6.0F);
         resplandor(m, m.luz, c, max * 0.06F * crecer * 6.0F, der, arr, 0.5F * late, 0.6F, 0.75F, 1.0F);
         resplandor(m, m.luz, c, max * 0.06F * crecer * 2.0F, der, arr, 1.0F, 1.0F, 1.0F, 1.0F);
      } else {
         float edad = Math.max(0.0F, ahora - det);
         float f = Mth.clamp(edad / 120.0F, 0.0F, 1.0F);
         float r = max * (0.1F + 0.9F * f);
         float a = (1.0F - f) * 0.7F;
         resplandor(m, m.luz, c, r, der, arr, a, 1.0F, 0.85F, 0.6F);
         resplandor(m, m.luz, c, max * 0.15F, der, arr, Math.max(0.0F, 1.0F - f * 2.0F), 1.0F, 1.0F, 1.0F);
      }
   }

   /** Haz de luz de la Linterna: cono suave desde los ojos en la dirección de la mirada. */
   private static void linterna(Malla m, Player j, float pt, Vec3 cam) {
      ItemStack s = j.getMainHandItem().is(Objetos.LINTERNA.get()) ? j.getMainHandItem()
         : j.getOffhandItem().is(Objetos.LINTERNA.get()) ? j.getOffhandItem() : ItemStack.EMPTY;
      float k = s.isEmpty() ? 0.0F : Linterna.intensidad(s);
      if (k <= 0.0F) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      boolean yo = j == mc.player && mc.options.getCameraType().isFirstPerson();
      Vec3 ojos = j.getEyePosition(pt).subtract(cam);
      Vec3 mira = j.getViewVector(pt);
      Vector3f o = new Vector3f((float)ojos.x, (float)ojos.y, (float)ojos.z).add(new Vector3f((float)mira.x, (float)mira.y, (float)mira.z).mul(yo ? 0.6F : 0.3F));
      Vector3f d = new Vector3f((float)mira.x, (float)mira.y, (float)mira.z).normalize();
      Vector3f u = Math.abs(d.y) > 0.95F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
      Vector3f ex = new Vector3f(d).cross(u).normalize();
      Vector3f ey = new Vector3f(ex).cross(d).normalize();
      float largo = 14.0F;
      float abre = 3.2F;
      int lados = 16;
      int ini = argb(0.32F * k, 1.0F, 0.95F, 0.75F);
      int fin = argb(0.0F, 1.0F, 0.9F, 0.6F);
      Vector3f punta = new Vector3f(o).add(new Vector3f(d).mul(largo));
      for (int i = 0; i < lados; i++) {
         double t0 = Math.PI * 2 * i / lados;
         double t1 = Math.PI * 2 * (i + 1) / lados;
         Vector3f a0 = new Vector3f(o).add(new Vector3f(ex).mul((float)Math.cos(t0) * 0.08F)).add(new Vector3f(ey).mul((float)Math.sin(t0) * 0.08F));
         Vector3f a1 = new Vector3f(o).add(new Vector3f(ex).mul((float)Math.cos(t1) * 0.08F)).add(new Vector3f(ey).mul((float)Math.sin(t1) * 0.08F));
         Vector3f b1 = new Vector3f(punta).add(new Vector3f(ex).mul((float)Math.cos(t1) * abre)).add(new Vector3f(ey).mul((float)Math.sin(t1) * abre));
         Vector3f b0 = new Vector3f(punta).add(new Vector3f(ex).mul((float)Math.cos(t0) * abre)).add(new Vector3f(ey).mul((float)Math.sin(t0) * abre));
         m.quad(m.luz, a0, a1, b1, b0, ini, ini, fin, fin);
      }
   }

   /** Columna de luz que marca un bunker desde lejos. */
   private static void columna(Malla m, Vec3 p, float t) {
      Vector3f c = new Vector3f((float)p.x, (float)p.y, (float)p.z);
      float r = 0.9F + 0.15F * Mth.sin(t * 3.0F);
      int lados = 12;
      int abajo = argb(0.55F, 0.35F, 1.0F, 0.55F);
      int arriba = argb(0.0F, 0.35F, 1.0F, 0.55F);
      for (int i = 0; i < lados; i++) {
         double t0 = Math.PI * 2 * i / lados;
         double t1 = Math.PI * 2 * (i + 1) / lados;
         Vector3f a0 = new Vector3f(c.x + (float)Math.cos(t0) * r, c.y, c.z + (float)Math.sin(t0) * r);
         Vector3f a1 = new Vector3f(c.x + (float)Math.cos(t1) * r, c.y, c.z + (float)Math.sin(t1) * r);
         Vector3f b1 = new Vector3f(a1.x, c.y + 160.0F, a1.z);
         Vector3f b0 = new Vector3f(a0.x, c.y + 160.0F, a0.z);
         m.quad(m.luz, a0, a1, b1, b0, abajo, abajo, arriba, arriba);
         m.quad(m.luz, a0, b0, b1, a1, abajo, arriba, arriba, abajo);
      }
   }
}
