package net.ruleta.client.fx;

import java.util.function.Supplier;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import com.mojang.renderpearl.api.pipeline.BlendFactor;

/**
 * Estado de dibujo al estilo del RenderSystem de 1.21.1 (mezcla, profundidad, caras, shader, matrices y destino), para
 * que el código de los efectos se pueda dejar casi como era. Fx.draw lo convierte en un pipeline de 26.3.
 */
public final class RS {
   static boolean mezcla;
   static BlendFactor src = BlendFactor.SRC_ALPHA;
   static BlendFactor dst = BlendFactor.ONE_MINUS_SRC_ALPHA;
   static BlendFactor srcA = BlendFactor.ONE;
   static BlendFactor dstA = BlendFactor.ONE_MINUS_SRC_ALPHA;
   static boolean profundidad = true;
   static boolean escribirProf = true;
   static boolean caras = true;
   static int mascara = com.mojang.renderpearl.api.pipeline.ColorTargetState.WRITE_ALL;
   static FxShader shader;
   static FxTarget destino;
   private static final Matrix4f PROYECCION = new Matrix4f();
   private static final Matrix4fStack MODELVIEW = new Matrix4fStack(16);
   /** La proyección del mundo de este fotograma (con el balanceo de la cámara), guardada por GameRendererProyeccionMixin. */
   public static final Matrix4f PROYECCION_NIVEL = new Matrix4f();

   private RS() {
   }

   /** Estado al empezar a dibujar los efectos del mundo. */
   public static void reiniciar() {
      mezcla = false;
      defaultBlendFunc();
      profundidad = true;
      escribirProf = true;
      caras = true;
      mascara = com.mojang.renderpearl.api.pipeline.ColorTargetState.WRITE_ALL;
      shader = null;
      destino = null;
      PROYECCION.set(PROYECCION_NIVEL);
      MODELVIEW.clear();
      MODELVIEW.identity();
   }

   public static void enableBlend() {
      mezcla = true;
   }

   public static void disableBlend() {
      mezcla = false;
   }

   public static void blendFunc(BlendFactor s, BlendFactor d) {
      src = s;
      dst = d;
      srcA = s;
      dstA = d;
   }

   public static void blendFuncSeparate(BlendFactor s, BlendFactor d, BlendFactor sa, BlendFactor da) {
      src = s;
      dst = d;
      srcA = sa;
      dstA = da;
   }

   public static void defaultBlendFunc() {
      blendFuncSeparate(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO);
   }

   public static void enableDepthTest() {
      profundidad = true;
   }

   public static void disableDepthTest() {
      profundidad = false;
   }

   /** En 26.3 la profundidad va al revés: siempre se usa "más cerca o igual" (como el 515 de antes). */
   public static void depthFunc(int f) {
   }

   public static void depthMask(boolean m) {
      escribirProf = m;
   }

   public static void enableCull() {
      caras = true;
   }

   public static void disableCull() {
      caras = false;
   }

   public static void colorMask(boolean r, boolean g, boolean b, boolean a) {
      mascara = (r ? com.mojang.renderpearl.api.pipeline.ColorTargetState.WRITE_RED : 0)
         | (g ? com.mojang.renderpearl.api.pipeline.ColorTargetState.WRITE_GREEN : 0)
         | (b ? com.mojang.renderpearl.api.pipeline.ColorTargetState.WRITE_BLUE : 0)
         | (a ? com.mojang.renderpearl.api.pipeline.ColorTargetState.WRITE_ALPHA : 0);
   }

   /** Textura del shader "textura" (lo que antes era setShaderTexture(0, id) con position_tex_color). */
   public static void setShaderTexture(int i, Object textura) {
      FxShader.de("textura").setSampler("Sampler0", textura);
   }

   public static Matrix4f getModelViewMatrix() {
      return MODELVIEW;
   }

   public static void setShader(FxShader s) {
      shader = s;
   }

   public static void setShader(Supplier<FxShader> s) {
      shader = s == null ? null : s.get();
   }

   public static FxShader getShader() {
      return shader;
   }

   public static void setProjectionMatrix(Matrix4f m, Object orden) {
      PROYECCION.set(m);
   }

   public static Matrix4f getProjectionMatrix() {
      return PROYECCION;
   }

   public static Matrix4fStack getModelViewStack() {
      return MODELVIEW;
   }

   public static void applyModelViewMatrix() {
   }

   /** null = la pantalla principal. */
   public static void bindWrite(FxTarget t) {
      destino = t;
   }

   public static FxTarget destino() {
      return destino;
   }
}
