package net.ruleta.client;

import com.supernova.client.ClientSetup;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.ruleta.ReviilPayload;
import net.ruleta.agujero.AgujeroPayload;
import net.ruleta.burbuja.Burbujas;
import net.ruleta.candado.CodigoAbrirPayload;
import net.ruleta.candado.CodigoRespuestaPayload;
import net.ruleta.client.agujero.AgujeroCliente;
import net.ruleta.client.burbuja.BurbujaCliente;
import net.ruleta.client.burbuja.BurbujaRenderer;
import net.ruleta.client.codigo.PantallaCodigo;
import net.ruleta.client.meteoritos.MeteoritosCliente;
import net.ruleta.client.mobs.BombaWardenRenderer;
import net.ruleta.client.phora.PhoraCliente;
import net.ruleta.creeperes.client.RegistroClienteCreeperes;
import net.ruleta.creeperrojo.client.RegistroClienteCreeperRojo;
import net.ruleta.estatua.client.EstatuaNutriaCliente;
import net.ruleta.herobrine.client.RegistroClienteHerobrine;
import net.ruleta.meteoritos.MeteoritosMod;
import net.ruleta.mobs.MobsNuevos;
import net.ruleta.nuclear.client.ClientEvents;
import net.ruleta.phora.PhoraMod;
import net.ruleta.puerta.client.PuertaBunkerCliente;
import net.ruleta.tragamonedas.client.TragamonedasCliente;

/**
 * Cliente del catálogo de DEDsafio 4 Ruleta Fan Project (c) 2026 DarkPlayer y colaboradores, CC BY-NC-SA 4.0.
 * Solo dibujos y efectos de mobs, entidades, ítems y bloques: sin el menú de la ruleta ni las misiones.
 */
public final class ClienteJuego implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(ReviilPayload.TYPE, (m, ctx) -> recibir(m));
      ClientPlayNetworking.registerGlobalReceiver(AgujeroPayload.TYPE, (m, ctx) -> AgujeroCliente.recibir(m));
      ClientPlayNetworking.registerGlobalReceiver(com.supernova.SupernovaNet.SyncMessage.TYPE, (m, ctx) -> com.supernova.client.SupernovaGhosts.apply(m));
      ClientPlayNetworking.registerGlobalReceiver(CodigoAbrirPayload.TYPE, (m, ctx) -> PantallaCodigo.abrir(m.modo(), m.pos()));
      ClientPlayNetworking.registerGlobalReceiver(CodigoRespuestaPayload.TYPE, (m, ctx) -> PantallaCodigo.respuesta(m.ok()));
      ClientPlayNetworking.registerGlobalReceiver(net.ruleta.nuclear.network.TotemActivatePacket.TYPE, (m, ctx) -> net.ruleta.nuclear.client.ClientTotemHooks.showActivation(m.stack()));
      net.ruleta.cajero.client.CajeroCliente.registrar();
      ClientPlayNetworking.registerGlobalReceiver(net.ruleta.ZonaAvisoPayload.TYPE, (m, ctx) -> MensajeZona.mostrar(m.texto(), m.milisegundos()));
      ClientPlayNetworking.registerGlobalReceiver(net.ruleta.tornado.TornadoPayload.TYPE, (m, ctx) -> net.ruleta.client.tornado.TornadoCliente.recibir(m));
      ClientPlayNetworking.registerGlobalReceiver(net.ruleta.bunker.BunkerPayload.TYPE, (m, ctx) -> net.ruleta.client.bunker.BunkerMarcador.recibir(m));
      net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("ruletafanproject", "temporizador"), (g, delta) -> {
         net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         TemporizadorHud.render(g, mc.font);
         MensajeZona.dibujar(g, g.guiWidth(), g.guiHeight());
      });
      registrarDibujos();
      EfectosMundo.registrar();
      BurbujaCliente.registrar();
      ClientSetup.registrar();
      ClientEnganches.registrar();
   }

   private static void registrarDibujos() {
      EntityRendererRegistry.register(PhoraMod.MISIL.get(), NoopRenderer::new);
      EntityRendererRegistry.register(MeteoritosMod.METEORITO.get(), NoopRenderer::new);
      EntityRendererRegistry.register(MobsNuevos.BOMBA_WARDEN.get(), BombaWardenRenderer::new);
      EntityRendererRegistry.register(Burbujas.BURBUJA.get(), BurbujaRenderer::new);
      AgujeroCliente.Registro.registrar();
      RegistroClienteCreeperes.registrar();
      RegistroClienteHerobrine.registrar();
      RegistroClienteCreeperRojo.registrar();
      PuertaBunkerCliente.registrar();
      TragamonedasCliente.registrar();
      EstatuaNutriaCliente.registrar();
      ClientEvents.registrar();
   }

   /** Las piezas de ReviilPayload que mandan los palos de Phora y de meteoritos. */
   private static void recibir(ReviilPayload p) {
      switch (p.pieza()) {
         case "phora" -> PhoraCliente.recibir(p.valor());
         case "phora_voz" -> PhoraCliente.voz();
         case "meteoritos" -> MeteoritosCliente.recibir(p.valor());
         case "meteorito_impacto" -> MeteoritosCliente.impacto(p.valor(), p.titulo().getString());
         case "impacto" -> PhoraCliente.impacto(p.valor(), p.titulo().getString());
         case "temporizador" -> TemporizadorHud.poner(p.valor());
         case "cielo" -> net.ruleta.client.reviil.CieloReviil.recibir(p.valor());
         case "cabezazo" -> net.ruleta.client.reviil.CieloReviil.cabezazo();
         case "cielo_pieza" -> net.ruleta.client.reviil.CieloReviil.piezaCielo(p.valor());
         case "grieta_pieza" -> net.ruleta.client.reviil.CieloReviil.piezaGrieta(p.valor());
         case "musica_reviil" -> net.ruleta.client.reviil.CieloReviil.musicaSinCielo();
         case "tema_momento" -> net.ruleta.client.reviil.CieloReviil.temaMomento(true);
         case "reviil_activo" -> {
            NubesReviil.poner(p.valor() != 0);
            if (p.valor() == 0) {
               net.ruleta.client.reviil.CieloReviil.recibir(-1);
            }
         }
         case "eclipse" -> net.ruleta.client.eclipse.EclipseCliente.recibir(p.valor(), p.titulo().getString());
         default -> {
         }
      }
   }
}
