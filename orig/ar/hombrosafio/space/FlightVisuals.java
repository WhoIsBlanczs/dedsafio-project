package ar.hombrosafio.space;

import net.minecraft.world.phys.Vec3;

public final class FlightVisuals {
   public static final double GLEBA_CLOUD_OFFSET = 110.0;
   public static final Vec3 DESTINATION = new Vec3(0.0, 0.225, 1.0).normalize();
   public static final Vec3 THALASSA = new Vec3(1.0, 0.3, -0.35).normalize();
   public static final int AIM_NONE = 0;
   public static final int AIM_JUMP = 1;
   public static final int AIM_LAND = 2;
   public static final int AIM_THALASSA = 3;
   public static final double JUMP_CONE = Math.cos(Math.toRadians(12.0));
   public static final double LAND_DOWN = -Math.sin(Math.toRadians(55.0));

   public static double atmosphereY(double actual, boolean gleba) {
      return actual + (gleba ? 110.0 : 0.0);
   }

   public static boolean destinationRed(int phase, boolean currentRed) {
      if (phase == 7) {
         return true;
      } else {
         return phase == 9 ? false : !currentRed;
      }
   }

   public static int aim(Vec3 nose) {
      return aim(nose, true);
   }

   public static int aim(Vec3 nose, boolean home) {
      if (nose.dot(DESTINATION) >= JUMP_CONE) {
         return 1;
      } else if (home && nose.dot(THALASSA) >= JUMP_CONE) {
         return 3;
      } else {
         return nose.y <= LAND_DOWN ? 2 : 0;
      }
   }

   private FlightVisuals() {
   }

   public static float warpFov(float jump) {
      float pull = smooth(jump / 0.12F) * (1.0F - smooth((jump - 0.12F) / 0.05F));
      float burst = smooth((jump - 0.13F) / 0.05F) * (1.0F - smooth((jump - 0.8F) / 0.12F));
      float settle = (float)Math.sin(Math.clamp((jump - 0.86F) / 0.14F, 0.0F, 1.0F) * Math.PI) * 0.06F;
      return 1.0F - 0.1F * pull + 0.38F * burst - 0.06F * smooth((jump - 0.17F) / 0.2F) * (1.0F - smooth((jump - 0.8F) / 0.12F)) + settle;
   }

   private static float smooth(float x) {
      float t = Math.clamp(x, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }
}
