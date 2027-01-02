package ar.hombrosafio.limbo.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboLayout;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import ar.hombrosafio.compat.cliente.FogData;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;

public final class LimboAtmosphere {
   public static boolean interior(Camera camera) {
      return LimboLayout.logicalX((int)Math.floor(C.position(camera).x)) < 242;
   }

   private static boolean applies(Camera camera, ClientLevel level) {
      return Limbo.is(level)
         && interior(camera)
         && camera.getFluidInCamera() == FogType.NONE
         && !(C.entity(camera) instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS)));
   }

   public static boolean color(Vector4f color, Camera camera, ClientLevel level) {
      if (!applies(camera, level)) {
         return false;
      }

      color.set(0.025F, 0.022F, 0.035F, 1.0F);
      return true;
   }

   public static void apply(FogData fog, Camera camera, ClientLevel level, int chunks) {
      if (applies(camera, level)) {
         float end = Math.min(56, Math.max(24, chunks * 16 - 20));
         fog.color.set(0.025F, 0.022F, 0.035F, 1.0F);
         fog.environmentalStart = end * 0.3F;
         fog.environmentalEnd = end;
      }
   }

   private LimboAtmosphere() {
   }
}
