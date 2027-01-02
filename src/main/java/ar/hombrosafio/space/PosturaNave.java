package ar.hombrosafio.space;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Postura de quien va sentado en la nave o flota con el traje. */
public final class PosturaNave {
   private static float inclina(LivingEntity who, float partial) {
      if (who instanceof Player player && SpaceSuit.floating(player) && SpaceSuit.flying(player)) {
         double speed = new Vec3(who.getX() - who.xo, who.getY() - who.yo, who.getZ() - who.zo).length();
         float amount = (float)Math.clamp(speed / 0.35, 0.0, 1.0);
         amount = amount * amount * (3.0F - 2.0F * amount);
         return amount * (-90.0F - who.getViewXRot(partial));
      } else {
         return 0.0F;
      }
   }

   public static float cuerpo(LivingEntity who, float partial, float body) {
      if (who.getVehicle() instanceof Spaceship ship) {
         return Mth.rotLerp(partial, ship.yRotO, ship.getYRot()) + 180.0F;
      } else {
         return who instanceof Player player && SpaceSuit.floating(player) && SpaceSuit.flying(player) ? Mth.rotLerp(partial, who.yHeadRotO, who.yHeadRot) : body;
      }
   }

   /** Devuelve velocidad de piernas, giro y altura de la cabeza. */
   public static float[] cabeza(LivingEntity who, float partial, float walk, float yaw, float pitch) {
      if (who instanceof Player player && SpaceSuit.floating(player)) {
         walk = 0.0F;
         if (SpaceSuit.flying(player)) {
            yaw = 0.0F;
            pitch = Math.clamp(who.getViewXRot(partial) + inclina(who, partial), -80.0F, 80.0F);
         }
      }

      if (who.getVehicle() instanceof Spaceship ship) {
         float tilt = ship.tilt(partial);
         float p = who.getViewXRot(partial) + (ship.phase() == 15 ? 0.0F : tilt);
         Vec3 look = Vec3.directionFromRotation(p, Mth.rotLerp(partial, who.yHeadRotO, who.yHeadRot));
         Vec3 cabin = look.yRot((float)Math.toRadians(Mth.rotLerp(partial, ship.yRotO, ship.getYRot()))).xRot((float)Math.toRadians(tilt));
         yaw = Math.clamp((float)Math.toDegrees(Math.atan2(-cabin.x, cabin.y)), -75.0F, 75.0F);
         pitch = Math.clamp((float)(-Math.toDegrees(Math.asin(Math.clamp(-cabin.z, -1.0, 1.0)))), -60.0F, 60.0F);
      }

      return new float[]{walk, yaw, pitch};
   }

   public static void acuesta(LivingEntity who, float partial, PoseStack pose) {
      float lean = inclina(who, partial);
      if (lean != 0.0F) {
         pose.translate(0.0F, 0.9F, 0.0F);
         pose.mulPose(Axis.XP.rotationDegrees(lean));
         pose.translate(0.0F, -0.9F, 0.0F);
      }

      if (who.getVehicle() instanceof Spaceship ship) {
         pose.mulPose(Axis.XP.rotationDegrees(ship.tilt(partial)));
         pose.mulPose(Axis.YP.rotationDegrees(180.0F));
         pose.translate(0.0F, 0.99F, -0.273F);
         pose.mulPose(Axis.XP.rotationDegrees(90.0F));
         pose.translate(0.0F, -0.703F, 0.0F);
      }
   }

   private PosturaNave() {
   }
}
