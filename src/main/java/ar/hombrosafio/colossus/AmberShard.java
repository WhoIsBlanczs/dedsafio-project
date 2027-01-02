package ar.hombrosafio.colossus;

import ar.hombrosafio.jurasico.JurassicContent;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class AmberShard extends ThrowableItemProjectile {
   public AmberShard(EntityType<? extends AmberShard> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   protected Item getDefaultItem() {
      return JurassicContent.item("amber");
   }

   protected double getDefaultGravity() {
      return 0.0;
   }

   protected boolean canHitEntity(Entity entity) {
      return !(entity instanceof AmberColossus) && super.canHitEntity(entity);
   }

   protected void onHitEntity(EntityHitResult result) {
      super.onHitEntity(result);
      if (this.level() instanceof ServerLevel level
         && this.getOwner() instanceof AmberColossus owner
         && result.getEntity() instanceof LivingEntity victim
         && owner.valid(victim)
         && AmberColossus.damage(level, victim, this.damageSources().thrown(this, owner), 26.0F)) {
         victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
      }
   }

   protected void onHitBlock(BlockHitResult result) {
   }

   protected void onHit(HitResult result) {
      if (result.getType() != Type.BLOCK) {
         super.onHit(result);
         if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ar.hombrosafio.compat.P.polvo(15576105, 0.65F), this.getX(), this.getY(), this.getZ(), 7, 0.12, 0.12, 0.12, 0.02);
            this.playSound(AmberColossi.sound("impact"), 0.3F, 1.6F);
            this.discard();
         }
      }
   }

   public void tick() {
      if (this.level().isClientSide() || this.owner == null || this.getOwner() != null && this.getOwner().isAlive()) {
         this.checkLeftOwner();
         this.baseTick();
         Vec3 movement = this.getDeltaMovement();
         Vec3 from = this.position();
         Vec3 to = from.add(movement);
         EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
            this.level(), this, from, to, this.getBoundingBox().expandTowards(movement).inflate(1.0), this::canHitEntity
         );
         if (entityHit != null && this.isAlive()) {
            this.setPos(entityHit.getLocation());
            this.onHit(entityHit);
         } else {
            this.setPos(to);
            this.updateRotation();
            if (this.level().isClientSide() && this.tickCount % 2 == 0) {
               this.level().addParticle(ar.hombrosafio.compat.P.polvo(16098602, 0.5F), this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            }

            if (this.tickCount > 80 || this.getOwner() != null && !this.getOwner().isAlive()) {
               this.discard();
            }
         }
      } else {
         this.discard();
      }
   }
}
