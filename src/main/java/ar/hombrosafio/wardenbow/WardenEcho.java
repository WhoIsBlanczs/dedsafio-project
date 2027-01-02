package ar.hombrosafio.wardenbow;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class WardenEcho extends ThrowableItemProjectile implements GeoEntity {
   public static final int MAX_LIFETIME = 100;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private float shotDamage = 17.0F;
   private int lifetime;

   public WardenEcho(EntityType<? extends WardenEcho> type, Level level) {
      super(type, level);
   }

   protected Item getDefaultItem() {
      return WardenBows.BOW;
   }

   protected double getDefaultGravity() {
      return 0.01;
   }

   public void setShotDamage(float damage) {
      this.shotDamage = Math.clamp(damage, 0.0F, 1024.0F);
   }

   public float shotDamage() {
      return this.shotDamage;
   }

   public int lifetime() {
      return this.lifetime;
   }

   public DamageSource echoDamageSource() {
      return new DamageSource(this.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(WardenBows.ECHO_DAMAGE), this, this.getOwner());
   }

   protected void onHitEntity(EntityHitResult hit) {
      if (!(hit.getEntity() instanceof Player)) {
         super.onHitEntity(hit);
         if (this.level() instanceof ServerLevel server && hit.getEntity() instanceof LivingEntity victim) {
            P.hurtServer(victim, server, this.echoDamageSource(), this.shotDamage);
         }
      }
   }

   protected void onHit(HitResult hit) {
      super.onHit(hit);
      if (this.level() instanceof ServerLevel server) {
         server.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY(), this.getZ(), 2, 0.035, 0.035, 0.035, 0.01);
         server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 0.45F, 1.1F);
         this.discard();
      }
   }

   public void tick() {
      super.tick();
      this.lifetime++;
      if (this.lifetime >= 100) {
         this.discard();
      }
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
      super.addAdditionalSaveData(output$);
      output.putFloat("EchoDamage", this.shotDamage);
      output.putInt("EchoAge", this.lifetime);
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
      super.readAdditionalSaveData(input$);
      this.setShotDamage(input.getFloatOr("EchoDamage", 17.0F));
      this.lifetime = Math.clamp(input.getIntOr("EchoAge", 0), 0, 100);
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
