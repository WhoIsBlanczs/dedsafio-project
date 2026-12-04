package dev.qumara.client;

import dev.qumara.cinematic.QumaraCameraEntity;
import dev.qumara.client.fx.CameraFx;
import dev.qumara.client.fx.ClientDangerZones;
import dev.qumara.client.fx.DangerZoneRenderer;
import dev.qumara.client.hud.QumaraBossBarHud;
import dev.qumara.client.render.OfidiaCameraRenderer;
import dev.qumara.client.render.OfidiaRenderer;
import dev.qumara.client.render.OfidiaTextures;
import dev.qumara.client.render.QumaraCameraRenderer;
import dev.qumara.client.render.QumaraRenderer;
import dev.qumara.net.DangerZonePayload;
import dev.qumara.net.DangerZoneRemovePayload;
import dev.qumara.net.ShakePayload;
import dev.qumara.registry.ModEntities;
import dev.qumara.registry.ModSounds;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

public class QumaraClient implements ClientModInitializer {
   private static SimpleSoundInstance qumara$musicInstance;
   private static long qumara$lastMusicAttempt = Long.MIN_VALUE;
   private static int qumara$roarCameraEntityId = -1;
   private static boolean qumara$roarPlayedForCamera;

   public void onInitializeClient() {
      CapturasPrueba.init();
      EntityRendererRegistry.register(ModEntities.QUMARA, QumaraRenderer::new);
      EntityRendererRegistry.register(ModEntities.QUMARA_CAMERA, QumaraCameraRenderer::new);
      EntityRendererRegistry.register(ModEntities.OFIDIA, OfidiaRenderer::new);
      EntityRendererRegistry.register(ModEntities.OFIDIA_CAMERA, OfidiaCameraRenderer::new);
      ClientPlayNetworking.registerGlobalReceiver(DangerZonePayload.ID, (payload, ctx) -> ctx.client().execute(() -> ClientDangerZones.put(payload)));
      ClientPlayNetworking.registerGlobalReceiver(
         DangerZoneRemovePayload.ID, (payload, ctx) -> ctx.client().execute(() -> ClientDangerZones.remove(payload.id()))
      );
      ClientPlayNetworking.registerGlobalReceiver(ShakePayload.ID, (payload, ctx) -> ctx.client().execute(() -> CameraFx.start(payload)));
      LevelRenderEvents.COLLECT_SUBMITS.register(DangerZoneRenderer::render);
      LevelRenderEvents.COLLECT_SUBMITS.register(dev.qumara.client.fx.NubesVeneno::render);
      ClientPlayNetworking.registerGlobalReceiver(dev.qumara.net.NubePayload.ID, (payload, ctx) -> ctx.client().execute(() -> dev.qumara.client.fx.NubesVeneno.agregar(payload)));
      net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addFirst(net.minecraft.resources.Identifier.fromNamespaceAndPath("qumara", "nube_veneno"), dev.qumara.client.fx.NubesVeneno::hud);
      net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("mod", "hud_65525_2586"), QumaraBossBarHud::render);
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         OfidiaTextures.register();
         CameraFx.tick(client);
         ClientDangerZones.tick(client);
         dev.qumara.client.fx.NubesVeneno.tick(client);
         qumara$cinematicMusic(client);
         qumara$cinematicRoar(client);
      });
   }

   private static void qumara$cinematicRoar(Minecraft client) {
      QumaraCameraEntity camera = client.level != null && client.getCameraEntity() instanceof QumaraCameraEntity active ? active : null;
      if (camera == null) {
         qumara$roarCameraEntityId = -1;
         qumara$roarPlayedForCamera = false;
      } else {
         if (qumara$roarCameraEntityId != camera.getId()) {
            qumara$roarCameraEntityId = camera.getId();
            qumara$roarPlayedForCamera = false;
         }

         if (!qumara$roarPlayedForCamera && camera.tickCount >= 300 && camera.tickCount < 400) {
            qumara$roarPlayedForCamera = true;
            client.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.CINEMATIC_ROAR, 1.8F));
            client.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.CINEMATIC_PHASE, 1.08F));
         }
      }
   }

   private static void qumara$cinematicMusic(Minecraft client) {
      QumaraCameraEntity camera = client.level != null && client.getCameraEntity() instanceof QumaraCameraEntity active ? active : null;
      if (camera != null) {
         long worldTick = client.level.getGameTime();
         boolean missingPlayback = qumara$musicInstance == null
            || !client.getSoundManager().isActive(qumara$musicInstance) && camera.tickCount < 392 && worldTick - qumara$lastMusicAttempt >= 20L;
         if (missingPlayback) {
            if (qumara$musicInstance != null) {
               client.getSoundManager().stop(qumara$musicInstance);
            }

            qumara$musicInstance = SimpleSoundInstance.forMusic(ModSounds.TENSION_THEME);
            client.getSoundManager().play(qumara$musicInstance);
            qumara$lastMusicAttempt = worldTick;
         }
      } else {
         if (qumara$musicInstance != null) {
            client.getSoundManager().stop(qumara$musicInstance);
         }

         client.getSoundManager().stop(ModSounds.TENSION_THEME.location(), SoundSource.MUSIC);
         qumara$musicInstance = null;
         qumara$lastMusicAttempt = Long.MIN_VALUE;
      }
   }
}
