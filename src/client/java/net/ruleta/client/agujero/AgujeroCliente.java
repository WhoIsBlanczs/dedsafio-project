package net.ruleta.client.agujero;

import net.ruleta.client.fx.Fx;
import net.ruleta.client.fx.FxShader;
import net.ruleta.client.fx.FxTarget;
import net.ruleta.client.fx.RS;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import com.mojang.blaze3d.vertex.VertexSorting;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.ruleta.agujero.AgujeroNegro;
import net.ruleta.agujero.AgujeroPayload;


import net.ruleta.client.compat.ClientPlayerNetworkEvent;
import net.ruleta.client.compat.EventPriority;
import net.ruleta.client.compat.RenderLevelStageEvent;
import net.ruleta.client.compat.SubscribeEvent;
import net.ruleta.client.compat.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

public final class AgujeroCliente {
   private static FxShader shader = FxShader.de("agujero_cielo");
   private static FxShader shaderObjeto = FxShader.de("agujero_objeto");
   private static final Identifier TINTE = Identifier.fromNamespaceAndPath("ruletafanproject", "shaders/post/agujero_tinte.json");

   private static final float FUNDIDO = 2.0F;


   private static boolean activo;
   private static final List<AgujeroPayload.Agujero> AGUJEROS = new ArrayList<>();
   private static float nivel;
   private static long ultimo = -1L;
   private static final double SOMBRA = 2.598;
   private static final double MEDIO_CUADRADO = 9.0;
   private static FxTarget copia;
   private static boolean profundidadGuardada;

   private AgujeroCliente() {
   }

   public static void shaderObjeto(FxShader s) {
      shaderObjeto = s;
   }

   public static void shader(FxShader s) {
      shader = s;
   }

   public static void recibir(AgujeroPayload p) {
      activo = p.activo();
      AGUJEROS.clear();
      AGUJEROS.addAll(p.agujeros());
   }

   public static boolean activo() {
      return activo;
   }

   public static java.util.List<AgujeroPayload.Agujero> agujeros() {
      return java.util.List.copyOf(AGUJEROS);
   }

   public static float nivel() {
      return nivel;
   }

   public static boolean tapaCielo() {
      Minecraft mc = Minecraft.getInstance();
      return nivel >= 0.999F && mc.level != null && mc.level.dimension() == Level.OVERWORLD;
   }

   private static void avanzar(boolean listo) {
      long ahora = System.nanoTime();
      float dt = ultimo < 0L ? 0.0F : Math.min(0.25F, (float)(ahora - ultimo) / 1.0E9F);
      ultimo = ahora;
      float paso = activo ? (listo ? dt : 0.0F) : -dt;
      nivel = Mth.clamp(nivel + paso / 2.0F, 0.0F, 1.0F);
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void alDibujarMundo(RenderLevelStageEvent e) {
      if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
         Minecraft mc = Minecraft.getInstance();
         boolean overworld = mc.level != null && mc.level.dimension() == Level.OVERWORLD;
         boolean listo = true;
         if (activo && overworld) {
            listo = CieloBake.avanzar() && !CieloBake.fallo();
         }

         avanzar(listo);
         if (!(nivel <= 0.0F) && overworld) {
            FogType dentro = e.getCamera().getFluidInCamera();
            if (shader != null && CieloBake.listo() && dentro != FogType.LAVA && dentro != FogType.POWDER_SNOW && dentro != FogType.WATER
               )
             {
               cielo(e, mc);
            }

            asegurarCopia(mc);
            tinte(e, mc);
            profundidadGuardada = true;
            dibujarAgujeros(e, mc);
            profundidadGuardada = false;
         } else {
            if (nivel <= 0.0F && !activo) {
               CieloBake.liberar();
            }

            dibujarAgujeros(e, mc);
         }
      }
   }

   /** El post-proceso agujero_tinte (mundo gris oscuro con neblina, sin tocar el cielo) como un cuadrado a pantalla completa. */
   private static void tinte(RenderLevelStageEvent e, Minecraft mc) {
      copia.copiarColorDePantalla();
      copia.copiarProfDePantalla();
      FxShader t = FxShader.de("agujero_tinte");
      t.setSampler("DiffuseSampler", new FxShader.Textura(copia.colorView(), FxShader.cercano()));
      t.setSampler("DepthSampler", copia.texturaProf());
      t.safeGetUniform("Fuerza").set(nivel);
      float[] nb = colorNeblina();
      Matrix4f pr = e.getProjectionMatrix();
      t.safeGetUniform("Neblina").set(nb[0], nb[1], nb[2], 1.0F);
      t.safeGetUniform("Rango").set(pr.m22(), pr.m32(), mc.options.getEffectiveRenderDistance() * 16.0F, 0.0F);
      RS.disableBlend();
      RS.disableDepthTest();
      RS.depthMask(false);
      RS.disableCull();
      RS.setShader(t);
      Fx.pantalla();
      RS.enableDepthTest();
      RS.depthMask(true);
      RS.enableCull();
   }

   private static void dibujarAgujeros(RenderLevelStageEvent e, Minecraft mc) {
      if (shaderObjeto != null && mc.level != null) {
         Camera camara = e.getCamera();
         Vec3 ojo = camara.position();
         Vector3f mira = new Vector3f(camara.forwardVector());
         float parcial = e.getPartialTick();
         String dimension = mc.level.dimension().identifier().toString();
         List<AgujeroPayload.Agujero> visibles = null;

         for (AgujeroPayload.Agujero agujero : AGUJEROS) {
            if (agujero.dimension().equals(dimension)) {
               Vec3 a = agujero.pos().subtract(ojo);
               double dist = a.length();
               double medio = agujero.radio() / 2.598 * 9.0;
               if (dist > medio) {
                  double coseno = (a.x * mira.x() + a.y * mira.y() + a.z * mira.z()) / dist;
                  double rho = Math.atan(medio / dist);
                  if (coseno < Math.cos(Math.min(Math.PI, rho + 1.4))) {
                     continue;
                  }
               }

               if (visibles == null) {
                  visibles = new ArrayList<>();
               }

               visibles.add(agujero);
            }
         }

         if (visibles != null) {
            Matrix4f vista = new Matrix4f()
               .rotateX(camara.xRot() * (float) (Math.PI / 180.0))
               .rotateY((camara.yRot() + 180.0F) * (float) (Math.PI / 180.0));
            Matrix4f vistaMundo = new Matrix4f(vista).transpose();
            float lejos = mc.options.getEffectiveRenderDistance() * 16.0F * 4.0F;
            float maxD = lejos * 0.4F;
            boolean cielo = CieloBake.listo();
            FxShader sh = shaderObjeto;
            sh.safeGetUniform("Tiempo").set((float)(System.nanoTime() / 1.0E9 % 3600.0));
            sh.safeGetUniform("MezclaCielo").set(cielo ? nivel : 0.0F);
            sh.safeGetUniform("Gris").set(0.0F);
            sh.safeGetUniform("VistaMundo").set(vistaMundo);
            sh.setSampler("Escena", copiarEscena(mc));
            sh.setSampler("EscenaProf", copia.texturaProf());
            if (cielo) {
               sh.setSampler("Nebulosa", CieloBake.nebulosa());
               sh.setSampler("Constelaciones", CieloBake.constelaciones());
            }

            Vector3f arriba = new Vector3f(camara.upVector());
            Vector3f izq = new Vector3f(camara.leftVector());
            Matrix4f proyeccionAntes = new Matrix4f(RS.getProjectionMatrix());
            Object ordenAntes = null;
            Matrix4fStack mv = RS.getModelViewStack();
            RS.bindWrite(null);
            RS.setProjectionMatrix(new Matrix4f(e.getProjectionMatrix()), null);
            mv.pushMatrix();
            mv.identity();
            RS.applyModelViewMatrix();
            RS.setShader(() -> sh);
            RS.enableBlend();
            RS.blendFuncSeparate(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA);
            RS.enableDepthTest();
            RS.depthFunc(515);
            RS.depthMask(false);
            RS.disableCull();

            try {
               for (AgujeroPayload.Agujero agujerox : visibles) {
                  Vec3 ax = agujerox.pos().subtract(ojo);
                  double rs = agujerox.radio() / 2.598;
                  double mediox = rs * 9.0;
                  double distx = ax.length();
                  if (distx < 0.001) {
                     ax = new Vec3(0.0, 0.0, 0.001);
                     distx = 0.001;
                  }

                  double nx = ax.x / distx;
                  double ny = ax.y / distx;
                  double nz = ax.z / distx;
                  double dx = arriba.y() * nz - arriba.z() * ny;
                  double dy = arriba.z() * nx - arriba.x() * nz;
                  double dz = arriba.x() * ny - arriba.y() * nx;
                  double ld = Math.sqrt(dx * dx + dy * dy + dz * dz);
                  if (ld < 1.0E-4) {
                     dx = -izq.x();
                     dy = -izq.y();
                     dz = -izq.z();
                     ld = Math.sqrt(dx * dx + dy * dy + dz * dz);
                  }

                  dx /= ld;
                  dy /= ld;
                  dz /= ld;
                  double ux = ny * dz - nz * dy;
                  double uy = nz * dx - nx * dz;
                  double uz = nx * dy - ny * dx;
                  sh.safeGetUniform("CamRel").set((float)(-ax.x / rs), (float)(-ax.y / rs), (float)(-ax.z / rs));
                  sh.safeGetUniform("QDer").set((float)dx, (float)dy, (float)dz);
                  sh.safeGetUniform("QArr").set((float)ux, (float)uy, (float)uz);
                  sh.safeGetUniform("Escala").set((float)rs);
                  Fx.Malla b = Fx.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX);
                  if (distx > mediox * 1.05) {
                     float k = distx > maxD ? (float)(maxD / distx) : 1.0F;
                     double[][] esquinas = new double[][]{{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};

                     for (double[] q : esquinas) {
                        double x = ax.x + (dx * q[0] + ux * q[1]) * mediox;
                        double y = ax.y + (dy * q[0] + uy * q[1]) * mediox;
                        double z = ax.z + (dz * q[0] + uz * q[1]) * mediox;
                        Vector3f v = vista.transformPosition(new Vector3f((float)x * k, (float)y * k, (float)z * k));
                        b.addVertex(v.x(), v.y(), v.z()).setUv((float)(q[0] * 0.5 + 0.5), (float)(q[1] * 0.5 + 0.5));
                     }
                  } else {
                     esferaAgujero(b, vista, (float)Math.max(0.2, distx * 0.95));
                  }

                  Fx.draw(b.buildOrThrow());
               }
            } finally {
               RS.enableCull();
               RS.depthMask(true);
               RS.defaultBlendFunc();
               RS.disableBlend();
               mv.popMatrix();
               RS.applyModelViewMatrix();
               RS.setProjectionMatrix(proyeccionAntes, ordenAntes);
            }
         }
      }
   }

   private static void asegurarCopia(Minecraft mc) {
      if (copia == null) {
         copia = FxTarget.comoPantalla("ruleta agujero copia", true);
      } else {
         copia.igualarPantalla();
      }
   }

   private static FxTarget copiarEscena(Minecraft mc) {
      asegurarCopia(mc);
      copia.copiarColorDePantalla();
      if (!profundidadGuardada) {
         copia.copiarProfDePantalla();
      }

      return copia;
   }

   private static void esferaAgujero(Fx.Malla b, Matrix4f vista, float r) {
      int lat = 24;
      int lon = 48;

      for (int i = 0; i < 24; i++) {
         float a0 = (float) Math.PI * i / 24.0F;
         float a1 = (float) Math.PI * (i + 1) / 24.0F;

         for (int j = 0; j < 48; j++) {
            float b0 = (float) (Math.PI * 2) * j / 48.0F;
            float b1 = (float) (Math.PI * 2) * (j + 1) / 48.0F;
            puntoEsfera(b, vista, r, a0, b0);
            puntoEsfera(b, vista, r, a1, b0);
            puntoEsfera(b, vista, r, a1, b1);
            puntoEsfera(b, vista, r, a0, b1);
         }
      }
   }

   private static void puntoEsfera(Fx.Malla b, Matrix4f vista, float r, float a, float c) {
      float x = r * Mth.sin(a) * Mth.cos(c);
      float y = r * Mth.cos(a);
      float z = r * Mth.sin(a) * Mth.sin(c);
      Vector3f v = vista.transformPosition(new Vector3f(x, y, z));
      b.addVertex(v.x(), v.y(), v.z()).setUv(0.0F, 0.0F);
   }

   private static void cuboAgujero(Fx.Malla b, Matrix4f vista, float s) {
      float[][] caras = new float[][]{
         {-s, s, -s, s, s, -s, s, s, s, -s, s, s},
         {-s, -s, -s, -s, -s, s, s, -s, s, s, -s, -s},
         {-s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s},
         {s, -s, s, -s, -s, s, -s, s, s, s, s, s},
         {-s, -s, s, -s, -s, -s, -s, s, -s, -s, s, s},
         {s, -s, -s, s, -s, s, s, s, s, s, s, -s}
      };

      for (float[] c : caras) {
         for (int k = 0; k < 12; k += 3) {
            Vector3f v = vista.transformPosition(new Vector3f(c[k], c[k + 1], c[k + 2]));
            b.addVertex(v.x(), v.y(), v.z()).setUv(0.0F, 0.0F);
         }
      }
   }

   private static void cielo(RenderLevelStageEvent e, Minecraft mc) {
      Camera camara = e.getCamera();
      Vec3 ojo = camara.position();
      FxShader sh = shader;
      sh.safeGetUniform("Tiempo").set((float)(System.nanoTime() / 1.0E9 % 3600.0));
      sh.safeGetUniform("Alfa").set(nivel);
      sh.setSampler("Nebulosa", CieloBake.nebulosa());
      sh.setSampler("Constelaciones", CieloBake.constelaciones());
      Matrix4f vista = new Matrix4f()
         .rotateX(camara.xRot() * (float) (Math.PI / 180.0))
         .rotateY((camara.yRot() + 180.0F) * (float) (Math.PI / 180.0));
      float lejos = mc.options.getEffectiveRenderDistance() * 16.0F * 4.0F;
      Matrix4f proyeccionAntes = new Matrix4f(RS.getProjectionMatrix());
      Object ordenAntes = null;
      Matrix4fStack mv = RS.getModelViewStack();
      RS.bindWrite(null);
      RS.setProjectionMatrix(new Matrix4f(e.getProjectionMatrix()), null);
      mv.pushMatrix();
      mv.identity();
      mv.mul(vista);
      RS.applyModelViewMatrix();
      RS.setShader(() -> sh);
      RS.enableBlend();
      RS.defaultBlendFunc();
      RS.depthMask(false);
      RS.enableDepthTest();
      RS.depthFunc(515);
      RS.disableCull();

      try {
         cubo(lejos * 0.4F);
      } finally {
         RS.enableCull();
         RS.depthMask(true);
         RS.disableBlend();
         RS.defaultBlendFunc();
         mv.popMatrix();
         RS.applyModelViewMatrix();
         RS.setProjectionMatrix(proyeccionAntes, ordenAntes);
      }
   }

   private static float faseRoja() {
      float tiempo = (float)(System.nanoTime() / 1.0E9 % 3600.0);
      float s = 0.5F + 0.5F * Mth.sin(tiempo * (float) (Math.PI * 2) / 90.0F - 1.2F);
      float x = Mth.clamp((s - 0.55F) / 0.3F, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float[] colorNeblina() {
      float r = faseRoja();
      return new float[]{0.2F, 0.21F, 0.25F};
   }

   @SubscribeEvent
   public static void alColorearNiebla(ViewportEvent.ComputeFogColor e) {
      Minecraft mc = Minecraft.getInstance();
      if (!(nivel <= 0.0F) && mc.level != null && mc.level.dimension() == Level.OVERWORLD) {
         float[] c = colorNeblina();
         e.setRed(Mth.lerp(nivel, e.getRed(), c[0] * 0.55F));
         e.setGreen(Mth.lerp(nivel, e.getGreen(), c[1] * 0.55F));
         e.setBlue(Mth.lerp(nivel, e.getBlue(), c[2] * 0.55F));
      }
   }

   @SubscribeEvent
   public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) {
      activo = false;
      AGUJEROS.clear();
      nivel = 0.0F;
      ultimo = -1L;
      CieloBake.liberar();
      if (copia != null) {
         copia.destroyBuffers();
         copia = null;
      }
   }

   private static void cubo(float s) {
      float[][] caras = new float[][]{
         {-s, s, -s, s, s, -s, s, s, s, -s, s, s},
         {-s, -s, -s, -s, -s, s, s, -s, s, s, -s, -s},
         {-s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s},
         {s, -s, s, -s, -s, s, -s, s, s, s, s, s},
         {-s, -s, s, -s, -s, -s, -s, s, -s, -s, s, s},
         {s, -s, -s, s, -s, s, s, s, s, s, s, -s}
      };
      Fx.Malla b = Fx.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION);

      for (float[] c : caras) {
         for (int k = 0; k < 12; k += 3) {
            b.addVertex(c[k], c[k + 1], c[k + 2]);
         }
      }

      Fx.draw(b.buildOrThrow());
   }

   public static final class Registro {
      private Registro() {
      }

      public static void registrar() {
         EntityRendererRegistry.register(AgujeroNegro.TIPO.get(), NoopRenderer::new);
      }
   }
}
