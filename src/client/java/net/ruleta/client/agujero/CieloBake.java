package net.ruleta.client.agujero;

import net.ruleta.client.fx.Fx;
import net.ruleta.client.fx.FxShader;
import net.ruleta.client.fx.FxTarget;
import net.ruleta.client.fx.RS;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;


import net.minecraft.client.Minecraft;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CieloBake {
   private static FxShader shader = FxShader.de("agujero_bake");
   private static final Logger LOG = LoggerFactory.getLogger("ruletafanproject");
   private static final int RES_NEBULOSA = 768;
   private static final int RES_CONSTELACIONES = 1024;
   private static final int CARAS = 12;

   private static FxTarget nebulosa;
   private static FxTarget constelaciones;
   private static FxTarget caraNebulosa;
   private static FxTarget caraConstelaciones;
   private static int hechas;
   private static boolean fallo;

   private CieloBake() {
   }

   public static void shader(FxShader s) {
      shader = s;
      fallo = false;
      liberar();
   }

   public static boolean listo() {
      return hechas >= 12 && nebulosa != null && constelaciones != null;
   }

   public static boolean fallo() {
      return fallo;
   }

   public static FxTarget nebulosa() {
      return nebulosa;
   }

   public static FxTarget constelaciones() {
      return constelaciones;
   }

   public static boolean avanzar() {
      if (listo()) {
         return true;
      } else if (shader != null && !fallo) {
         try {
            if (nebulosa == null) {
               nebulosa = crear(2304, 1536);
               constelaciones = crear(3072, 2048);
               hechas = 0;
            }

            boolean esNebulosa = hechas < 6;
            int cara = hechas % 6;
            int res = esNebulosa ? 768 : 1024;
            dibujarCara(esNebulosa ? nebulosa : constelaciones, res, cara, esNebulosa ? 0.0F : 1.0F);
            hechas++;
         } catch (RuntimeException var3) {
            LOG.warn("No se pudo hornear el cielo del agujero negro", var3);
            fallo = true;
            liberar();
         }

         return listo();
      } else {
         return false;
      }
   }

   public static void liberar() {
      if (nebulosa != null) {
         nebulosa.destroyBuffers();
         nebulosa = null;
      }

      if (constelaciones != null) {
         constelaciones.destroyBuffers();
         constelaciones = null;
      }

      if (caraNebulosa != null) {
         caraNebulosa.destroyBuffers();
         caraNebulosa = null;
      }

      if (caraConstelaciones != null) {
         caraConstelaciones.destroyBuffers();
         caraConstelaciones = null;
      }

      hechas = 0;
   }

   private static FxTarget crear(int ancho, int alto) {
      FxTarget t = FxTarget.rgba("ruleta cielo agujero", ancho, alto);
      t.limpiar(0.0F, 0.0F, 0.0F, 0.0F);
      return t;
   }

   /** Hornea una cara (res x res) en su propia textura y la copia a su sitio del atlas 3x2. */
   private static void dibujarCara(FxTarget destino, int res, int cara, float modo) {
      FxShader sh = shader;
      sh.safeGetUniform("Cara").set(cara);
      sh.safeGetUniform("Modo").set(modo);
      boolean esNebulosa = destino == nebulosa;
      FxTarget tmp = esNebulosa ? caraNebulosa : caraConstelaciones;
      if (tmp == null) {
         tmp = crear(res, res);
         if (esNebulosa) {
            caraNebulosa = tmp;
         } else {
            caraConstelaciones = tmp;
         }
      }

      RS.bindWrite(tmp);
      RS.disableBlend();
      RS.disableDepthTest();
      RS.depthMask(false);
      RS.disableCull();
      RS.setShader(sh);

      try {
         Fx.Malla b = Fx.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION);
         b.addVertex(-1.0F, -1.0F, 0.0F);
         b.addVertex(1.0F, -1.0F, 0.0F);
         b.addVertex(1.0F, 1.0F, 0.0F);
         b.addVertex(-1.0F, 1.0F, 0.0F);
         Fx.draw(b.buildOrThrow());
         tmp.copiarColorA(destino, cara % 3 * res, cara / 3 * res);
      } finally {
         RS.bindWrite(null);
         RS.enableCull();
         RS.depthMask(true);
         RS.enableDepthTest();
      }
   }
}
