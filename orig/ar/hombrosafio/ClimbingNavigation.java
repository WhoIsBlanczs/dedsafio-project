package ar.hombrosafio;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class ClimbingNavigation extends WallClimberNavigation {
   public static final double CLIMB_RANGE = 16.0;
   private boolean pressing;
   private boolean gripping;

   public ClimbingNavigation(Mob mob, Level level) {
      super(mob, level);
   }

   public boolean pressing() {
      return this.pressing;
   }

   public Path createPath(Entity target, int reachRange) {
      return this.pressing ? null : super.createPath(target, reachRange);
   }

   public Path createPath(BlockPos pos, int reachRange) {
      return this.pressing ? null : super.createPath(pos, reachRange);
   }

   public boolean moveTo(Entity target, double speed) {
      return !this.pressing && super.moveTo(target, speed);
   }

   public boolean moveTo(double x, double y, double z, double speed) {
      return !this.pressing && super.moveTo(x, y, z, speed);
   }

   public boolean moveTo(Path path, double speed) {
      return !this.pressing && super.moveTo(path, speed);
   }

   public void tick() {
      if (!this.pressing) {
         super.tick();
      }
   }

   public static void pressOn(Mob mob) {
      if (mob.getNavigation() instanceof ClimbingNavigation nav) {
         LivingEntity target = mob.getTarget();
         Vec3 to = target == null ? Vec3.ZERO : target.position().subtract(mob.position());
         double flat = to.x * to.x + to.z * to.z;
         if (target != null && target.isAlive() && target.level() == mob.level() && !(flat > 256.0)) {
            if (mob.tickCount % 10 == 0) {
               boolean above = to.y > 1.2 && flat > 0.6;
               nav.pressing = false;
               boolean blocked = false;
               if (!above) {
                  Path path = nav.createPath(target, 0);
                  blocked = path == null || !path.canReach();
               }

               nav.pressing = above || blocked && flat > 1.5;
            }

            if (!nav.pressing) {
               nav.gripping = false;
            } else {
               nav.stop();
               mob.getLookControl().setLookAt(target);
               mob.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
               Vec3 dir = new Vec3(to.x, 0.0, to.z).normalize();
               double reach = mob.getBbWidth() / 2.0F + 0.3;
               nav.gripping = solid(mob, dir, reach, 0.1) || solid(mob, dir, reach, mob.getBbHeight() * 0.5);
               Vec3 motion = mob.getDeltaMovement();
               if (nav.gripping && to.y > -0.5) {
                  mob.setDeltaMovement(motion.x * 0.6 + dir.x * 0.04, Math.max(motion.y, 0.2), motion.z * 0.6 + dir.z * 0.04);
               } else if (to.y > -0.5 && motion.y > 0.0 && solid(mob, dir, reach, -0.6)) {
                  mob.setDeltaMovement(motion.x + dir.x * 0.12, motion.y, motion.z + dir.z * 0.12);
               }
            }
         } else {
            nav.pressing = false;
         }
      }
   }

   public boolean gripping() {
      return this.gripping;
   }

   private static boolean solid(Mob mob, Vec3 dir, double reach, double height) {
      BlockPos pos = BlockPos.containing(mob.getX() + dir.x * reach, mob.getY() + height, mob.getZ() + dir.z * reach);
      return !mob.level().getBlockState(pos).getCollisionShape(mob.level(), pos).isEmpty();
   }
}
