package ar.hombrosafio.limbo.leviatan;

import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class LeviatanCanoe extends Boat {
   public static final int SEATS = 6;
   public static final double[] SEAT = new double[]{-3.1, -1.9, -0.7, 0.5, 1.7, 2.9};

   public LeviatanCanoe(EntityType<? extends Boat> type, Level level) {
      super(type, level);
   }

   public net.minecraft.world.item.Item getDropItem() {
      return Leviatan.CANOE_ITEM;
   }

   protected int getMaxPassengers() {
      return 6;
   }

   protected boolean canAddPassenger(Entity passenger) {
      return passenger instanceof Player && super.canAddPassenger(passenger);
   }

   protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
      int index = Math.clamp(this.getPassengers().indexOf(passenger), 0, 5);
      return new Vec3(0.0, dimensions.height() / 3.0F, SEAT[index]).yRot(-this.getYRot() * (float) (Math.PI / 180.0));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      return source.getEntity() instanceof Player p && p.isCreative() && super.hurt(source, amount);
   }
}
