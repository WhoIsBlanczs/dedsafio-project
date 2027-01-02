package ar.hombrosafio.jurasico.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.jurasico.QueenArena;
import ar.hombrosafio.jurasico.QueenArenaInfo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import ar.hombrosafio.compat.cliente.FogData;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

public final class QueenArenaAtmosphere {
   private static QueenArenaInfo info;

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(QueenArenaInfo.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
         info = payload;
         QueenArena.clientInfo(payload);
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         info = null;
         QueenArena.clientInfo(null);
      });
   }

   public static void apply(FogData fog, Camera camera, ClientLevel level, int chunks) {
      if (info != null && info.ready() && level.dimension().location().equals(info.dimension()) && camera.getFluidInCamera() == FogType.NONE) {
         if (!(C.entity(camera) instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS)))) {
            Vec3 p = C.position(camera);
            double distance = Math.hypot(p.x - info.center().getX(), p.z - info.center().getZ());
            double amount = Math.clamp((96.0 - distance) / 20.0, 0.0, 1.0)
               * Math.clamp((QueenArena.maxY(info.center()) + 8 - p.y) / 14.0, 0.0, 1.0)
               * Math.clamp((p.y - QueenArena.minY(info.center())) / 12.0, 0.0, 1.0);
            float a = (float)(amount * amount * (3.0 - 2.0 * amount));
            if (!(a <= 0.0F)) {
               fog.color.x = fog.color.x + (0.2F - fog.color.x) * a;
               fog.color.y = fog.color.y + (0.235F - fog.color.y) * a;
               fog.color.z = fog.color.z + (0.105F - fog.color.z) * a;
               float end = Math.min(240, Math.max(48, chunks * 16 - 12));
               fog.environmentalStart = fog.environmentalStart + (end * 0.58F - fog.environmentalStart) * a;
               fog.environmentalEnd = fog.environmentalEnd + (end - fog.environmentalEnd) * a;
            }
         }
      }
   }

   private QueenArenaAtmosphere() {
   }
}
