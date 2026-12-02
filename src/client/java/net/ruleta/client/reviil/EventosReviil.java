package net.ruleta.client.reviil;

import net.minecraft.resources.Identifier;

import net.ruleta.client.fx.RS;
import net.ruleta.client.fx.Fx;
import net.ruleta.client.fx.FxShader;
import net.ruleta.client.fx.FxTarget;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import net.ruleta.client.agujero.AgujeroCliente;
import net.ruleta.client.compat.ClientPlayerNetworkEvent;
import net.ruleta.client.compat.RenderLevelStageEvent;
import net.ruleta.client.compat.SubscribeEvent;
import net.ruleta.client.compat.TickEvent;
import net.ruleta.client.compat.ViewportEvent;
import org.joml.Matrix4f;

public final class EventosReviil {
   private EventosReviil() {
   }

   @SubscribeEvent
   public static void alDibujarMundo(RenderLevelStageEvent e) {
      if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && CieloReviil.visible() && !AgujeroCliente.tapaCielo()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.level.dimensionType().hasSkyLight()) {
            FogType dentro = e.getCamera().getFluidInCamera();
            if (dentro != FogType.LAVA && dentro != FogType.POWDER_SNOW) {
               Camera camara = e.getCamera();
               Matrix4f vista = new Matrix4f()
                  .rotateX(camara.xRot() * (float) (Math.PI / 180.0))
                  .rotateY((camara.yRot() + 180.0F) * (float) (Math.PI / 180.0));
               Matrix4f proyeccion = new Matrix4f(e.getProjectionMatrix());
               float lejos = mc.options.getEffectiveRenderDistance() * 16.0F * 4.0F;
               Matrix4f proyeccionAntes = new Matrix4f(RS.getProjectionMatrix());
               Object ordenAntes = null;
               RS.bindWrite(null);
               RS.setProjectionMatrix(proyeccion, null);
               RS.depthFunc(515);

               try {
                  CieloReviil.dibujar(vista, lejos);
               } finally {
                  RS.depthMask(true);
                  RS.enableDepthTest();
                  RS.enableCull();
                  RS.disableBlend();
                  RS.defaultBlendFunc();
                  RS.setProjectionMatrix(proyeccionAntes, ordenAntes);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void alColorearNiebla(ViewportEvent.ComputeFogColor e) {
      float[] c = CieloReviil.niebla(e.getRed(), e.getGreen(), e.getBlue());
      if (c != null) {
         e.setRed(c[0]);
         e.setGreen(c[1]);
         e.setBlue(c[2]);
      }
   }

   @SubscribeEvent
   public static void alTick(TickEvent.ClientTickEvent e) {
      if (e.phase == TickEvent.Phase.END) {
         CieloReviil.tick();
      }
   }

   @SubscribeEvent
   public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) {
      CieloReviil.limpiar();
      net.ruleta.client.NubesReviil.poner(false);
   }
}
