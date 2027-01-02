package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class JurassicProjectile extends ThrowableItemProjectile implements GeoEntity {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public JurassicProjectile(EntityType<? extends JurassicProjectile> t, Level l) {
      super(t, l);
   }

   protected Item getDefaultItem() {
      return JurassicContent.item(JurassicEntities.name(this));
   }

   protected void onHitEntity(EntityHitResult hit) {
      super.onHitEntity(hit);
      if (this.level() instanceof ServerLevel l && hit.getEntity() instanceof LivingEntity victim) {
         P.hurtServer(victim, l, this.damageSources().thrown(this, this.getOwner()), this.isSpike() ? 24.0F : 22.0F);
         victim.addEffect(new MobEffectInstance(JurassicContent.POISON, 140));
      }
   }

   public boolean isSpike() {
      return this.getType() == JurassicEntities.DART;
   }

   protected void onHit(HitResult hit) {
      super.onHit(hit);
      if (this.level() instanceof ServerLevel l) {
         l.sendParticles(
            ar.hombrosafio.compat.P.polvo(this.isSpike() ? 14592860 : 11487706, 0.65F),
            this.getX(),
            this.getY(),
            this.getZ(),
            this.isSpike() ? 8 : 18,
            0.16,
            0.16,
            0.16,
            0.04
         );
         this.discard();
      }
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide() && this.tickCount % 2 == 0) {
         Vec3 v = this.getDeltaMovement();
         this.level()
            .addParticle(
               ar.hombrosafio.compat.P.polvo(this.isSpike() ? 14592860 : 12143586, 0.4F),
               this.getX() - v.x * 0.4,
               this.getY() - v.y * 0.4,
               this.getZ() - v.z * 0.4,
               0.0,
               0.0,
               0.0
            );
      }

      if (this.tickCount > 120) {
         this.discard();
      }
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(this, "flight", 0, test -> test.setAndContinue(RawAnimation.begin().thenLoop("animation." + JurassicEntities.name(this) + ".fly")))
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
