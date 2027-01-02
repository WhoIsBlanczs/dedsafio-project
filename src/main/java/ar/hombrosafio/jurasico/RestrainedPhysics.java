package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Input;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

public final class RestrainedPhysics {
   public static void step(ServerPlayer p, Vec3 pull) {
      P.setLastClientInput(p, Input.EMPTY);
      p.setJumping(false);
      Vec3 before = p.position();
      Vec3 incoming = p.getDeltaMovement();
      p.travel(Vec3.ZERO);
      Vec3 moved = p.position().subtract(before);
      if (!P.isLocalInstanceAuthoritative(p)) {
         p.doCheckFallDamage(moved.x, moved.y, moved.z, p.onGround());
      }

      Vec3 velocity = p.getDeltaMovement();
      if (p.verticalCollision) {
         velocity = new Vec3(velocity.x, 0.0, velocity.z);
      }

      if (p.horizontalCollision) {
         velocity = new Vec3(Math.abs(moved.x - incoming.x) > 0.001 ? 0.0 : velocity.x, velocity.y, Math.abs(moved.z - incoming.z) > 0.001 ? 0.0 : velocity.z);
      }

      p.setDeltaMovement(velocity);
      if (pull.lengthSqr() > 0.0) {
         p.move(MoverType.SELF, pull);
      }

      Vec3 motion = p.getDeltaMovement();
      if (p.position().distanceToSqr(before) > 1.0E-6) {
         p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
         p.setDeltaMovement(motion);
         p.connection.send(new ClientboundSetEntityMotionPacket(p));
      }
   }
}
