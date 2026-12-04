package dev.qumara.client.fx;

import dev.qumara.net.ShakePayload;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class CameraFx {
   private static final Random RNG = new Random();
   private static int shakeLeft;
   private static int shakeTotal;
   private static int lookLeft;
   private static int lookTotal;
   private static int lookId = -1;
   private static float intensity;

   public static void start(ShakePayload p) {
      if (p.durationTicks() > 0 && p.intensity() >= intensity * ((float)shakeLeft / Math.max(1, shakeTotal))) {
         shakeLeft = shakeTotal = p.durationTicks();
         intensity = p.intensity();
      }

      if (p.lookAtEntityId() >= 0 && p.lookTicks() > 0) {
         lookId = p.lookAtEntityId();
         lookLeft = lookTotal = p.lookTicks();
      }
   }

   public static void tick(Minecraft mc) {
      LocalPlayer pl = mc.player;
      if (pl != null && mc.level != null) {
         if (lookLeft > 0) {
            lookLeft--;
            Entity e = mc.level.getEntity(lookId);
            if (e != null) {
               double dx = e.getX() - pl.getX();
               double dz = e.getZ() - pl.getZ();
               double dy = e.getY() + 14.218749478459358 - pl.getEyeY();
               float yaw = (float)(Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
               float pitch = (float)(-(Math.atan2(dy, Math.hypot(dx, dz)) * (180.0 / Math.PI)));
               float fadeIn = Math.min(1.0F, (lookTotal - lookLeft) / 20.0F);
               float fadeOut = Math.min(1.0F, lookLeft / 15.0F);
               float k = 0.07F * Math.min(fadeIn, fadeOut);
               pl.setYRot(Mth.rotLerp(k, pl.getYRot(), yaw));
               pl.setXRot(Mth.lerp(k, pl.getXRot(), Mth.clamp(pitch, -35.0F, 35.0F)));
            }
         }

         if (shakeLeft > 0) {
            float f = (float)shakeLeft / shakeTotal;
            float a = intensity * f * 1.6F;
            pl.setYRot(pl.getYRot() + (RNG.nextFloat() - 0.5F) * a);
            pl.setXRot(Mth.clamp(pl.getXRot() + (RNG.nextFloat() - 0.5F) * a, -90.0F, 90.0F));
            if (--shakeLeft == 0) {
               intensity = 0.0F;
            }
         }
      } else {
         lookLeft = 0;
         shakeLeft = 0;
      }
   }

   private CameraFx() {
   }
}
