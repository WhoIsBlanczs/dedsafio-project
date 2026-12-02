package net.ruleta.client;

import com.supernova.client.ScreenEffectHandler;
import com.supernova.client.SupernovaGhosts;
import com.supernova.client.SupernovaRenderHandler;
import com.supernova.client.SupernovaSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.ruleta.client.agujero.AgujeroCliente;
import net.ruleta.client.burbuja.BurbujaCliente;
import net.ruleta.client.compat.Bus;
import net.ruleta.client.compat.RenderLevelStageEvent;
import net.ruleta.client.fx.RS;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import net.ruleta.client.compat.ClientPlayerNetworkEvent;
import net.ruleta.client.compat.RenderGuiEvent;
import net.ruleta.client.compat.TickEvent;
import net.ruleta.client.linterna.LinternaCliente;
import net.ruleta.client.meteoritos.MeteoritosCliente;
import net.ruleta.client.phora.PhoraCliente;
import net.ruleta.creeperrojo.client.PantallaAzul;
import net.ruleta.nuclear.client.RadiationSoundHandler;

/** Conecta los eventos de Fabric 26.3 con el bus de eventos del mod. */
public final class ClientEnganches {
   private static boolean hecho;

   private ClientEnganches() {
   }

   /** Lo que en 1.21.1 era RenderLevelStageEvent AFTER_LEVEL: los efectos con shader propio (net.ruleta.client.fx). */
   private static void efectosMundo(LevelRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }

      if (RS.PROYECCION_NIVEL.properties() == 0 || (RS.PROYECCION_NIVEL.properties() & Matrix4fc.PROPERTY_IDENTITY) != 0) {
         RS.PROYECCION_NIVEL.set(ctx.levelState().cameraRenderState.projectionMatrix);
      }

      RS.reiniciar();
      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      try {
         Bus.post(new RenderLevelStageEvent(
            RenderLevelStageEvent.Stage.AFTER_LEVEL, new PoseStack(), new Matrix4f(ctx.levelState().cameraRenderState.viewRotationMatrix),
            new Matrix4f(RS.PROYECCION_NIVEL), mc.gameRenderer.mainCamera(), pt
         ));
      } finally {
         RS.reiniciar();
      }
   }

   public static void registrar() {
      if (hecho) {
         return;
      }
      hecho = true;
      Bus.registrar(
         ScreenEffectHandler.class,
         SupernovaGhosts.class,
         SupernovaRenderHandler.class,
         SupernovaSounds.class,
         AgujeroCliente.class,
         BurbujaCliente.Teclas.class,
         LinternaCliente.class,
         MeteoritosCliente.class,
         net.ruleta.client.tornado.TornadoCliente.class,
         net.ruleta.client.bunker.BunkerMarcador.class,
         PhoraCliente.class,
         net.ruleta.client.reviil.EventosReviil.class,
         net.ruleta.client.eclipse.EclipseCliente.class,
         PantallaAzul.Control.class,
         RadiationSoundHandler.class
      );
      ClientTickEvents.START_CLIENT_TICK.register(mc -> Bus.post(new TickEvent.ClientTickEvent(TickEvent.Phase.START)));
      ClientTickEvents.END_CLIENT_TICK.register(mc -> Bus.post(new TickEvent.ClientTickEvent(TickEvent.Phase.END)));
      LevelRenderEvents.END_MAIN.register(ClientEnganches::efectosMundo);
      ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> Bus.post(new ClientPlayerNetworkEvent.LoggingOut()));
      HudElementRegistry.addLast(
         Identifier.fromNamespaceAndPath("ruletafanproject", "efectos"),
         (grafico, tiempo) -> Bus.post(new RenderGuiEvent.Post(grafico, tiempo.getGameTimeDeltaPartialTick(false)))
      );
   }
}
