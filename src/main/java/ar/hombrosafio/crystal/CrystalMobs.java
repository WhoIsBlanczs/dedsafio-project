package ar.hombrosafio.crystal;

import ar.hombrosafio.ClimbingNavigation;
import ar.hombrosafio.gleba.BloodNautilus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class CrystalMobs {
   private CrystalMobs() {
   }

   public interface CrystalMob {
      int color();

      void setColor(int var1);

      int crystal();

      void setCrystal(int var1);
   }

   public static final class Geode extends Creeper implements CrystalMobs.CrystalMob {
      private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CrystalMobs.Geode.class, EntityDataSerializers.INT);
      private int crystal = -1;

      public Geode(EntityType<? extends Creeper> type, Level level) {
         super(type, level);
      }

      protected SoundEvent getHurtSound(DamageSource source) {
         return CrystalSounds.GEODE_HURT;
      }

      protected SoundEvent getDeathSound() {
         return CrystalSounds.GEODE_DEATH;
      }

      protected void playStepSound(BlockPos pos, BlockState state) {
         this.playSound(CrystalSounds.GEODE_STEP, 0.5F, 1.0F);
      }

      public void playSound(SoundEvent sound, float volume, float pitch) {
         if (sound == SoundEvents.CREEPER_PRIMED) {
            super.playSound(CrystalSounds.GEODE_FUSE, volume, 1.0F);
         } else {
            super.playSound(sound, volume, pitch);
         }
      }

      protected void defineSynchedData(Builder b) {
         super.defineSynchedData(b);
         b.define(COLOR, 0);
      }

      @Override
      public int color() {
         return (Integer)this.entityData.get(COLOR);
      }

      @Override
      public void setColor(int ordinal) {
         this.entityData.set(COLOR, ordinal);
      }

      @Override
      public int crystal() {
         return this.crystal;
      }

      @Override
      public void setCrystal(int id) {
         this.crystal = id;
      }

      protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
      }

      public void tick() {
         super.tick();
         if (!this.level().isClientSide() && this.tickCount % 20 == 0 && !CrystalEvent.guarding(this)) {
            this.discard();
         }
      }
   }

   public static final class Golem extends Zombie implements CrystalMobs.CrystalMob {
      private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CrystalMobs.Golem.class, EntityDataSerializers.INT);
      private int crystal = -1;

      public Golem(EntityType<? extends Zombie> type, Level level) {
         super(type, level);
         this.setCanPickUpLoot(false);
      }

      protected void defineSynchedData(Builder b) {
         super.defineSynchedData(b);
         b.define(COLOR, 0);
      }

      protected PathNavigation createNavigation(Level level) {
         return new ClimbingNavigation(this, level);
      }

      public boolean onClimbable() {
         return this.horizontalCollision || this.getNavigation() instanceof ClimbingNavigation nav && nav.gripping() || super.onClimbable();
      }

      @Override
      public int color() {
         return (Integer)this.entityData.get(COLOR);
      }

      @Override
      public void setColor(int ordinal) {
         this.entityData.set(COLOR, ordinal);
      }

      @Override
      public int crystal() {
         return this.crystal;
      }

      @Override
      public void setCrystal(int id) {
         this.crystal = id;
      }

      protected boolean isSunSensitive() {
         return false;
      }

      protected boolean convertsInWater() {
         return false;
      }

      protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
      }

      public void tick() {
         super.tick();
         if (!this.level().isClientSide()) {
            ClimbingNavigation.pressOn(this);
            if (this.tickCount % 20 == 0 && !CrystalEvent.guarding(this)) {
               this.discard();
            }
         }
      }

      public void die(DamageSource source) {
         super.die(source);
         if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            CrystalEvent.golemBlast(level, this);
         }
      }

      protected SoundEvent getAmbientSound() {
         return CrystalSounds.GOLEM_AMBIENT;
      }

      protected SoundEvent getHurtSound(DamageSource source) {
         return CrystalSounds.GOLEM_HURT;
      }

      protected SoundEvent getDeathSound() {
         return CrystalSounds.GOLEM_DEATH;
      }

      protected SoundEvent getStepSound() {
         return CrystalSounds.GOLEM_STEP;
      }

      public boolean doHurtTarget(Entity target) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
         boolean hit = super.doHurtTarget(target);
         if (hit) {
            this.playSound(CrystalSounds.GOLEM_ATTACK, 1.0F, 0.9F + this.getRandom().nextFloat() * 0.2F);
         }

         return hit;
      }
   }

   public static final class Nautilus extends BloodNautilus implements CrystalMobs.CrystalMob {
      private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CrystalMobs.Nautilus.class, EntityDataSerializers.INT);
      private int crystal = -1;

      public Nautilus(EntityType<? extends BloodNautilus> type, Level level) {
         super(type, level);
      }

      protected void defineSynchedData(Builder b) {
         super.defineSynchedData(b);
         b.define(COLOR, 0);
      }

      @Override
      public int color() {
         return (Integer)this.entityData.get(COLOR);
      }

      @Override
      public void setColor(int ordinal) {
         this.entityData.set(COLOR, ordinal);
      }

      @Override
      public int crystal() {
         return this.crystal;
      }

      @Override
      public void setCrystal(int id) {
         this.crystal = id;
      }

      protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
      }

      public void tick() {
         super.tick();
         if (!this.level().isClientSide() && this.tickCount % 20 == 0 && !CrystalEvent.guarding(this)) {
            this.discard();
         }
      }

      protected SoundEvent getAmbientSound() {
         return CrystalSounds.NAUTILUS_AMBIENT;
      }

      protected SoundEvent getHurtSound(DamageSource source) {
         return CrystalSounds.NAUTILUS_HURT;
      }

      protected SoundEvent getDeathSound() {
         return CrystalSounds.NAUTILUS_DEATH;
      }

      protected void playAttackSound() {
         this.playSound(CrystalSounds.NAUTILUS_ATTACK, 0.8F, this.getVoicePitch());
      }

      protected void playStepSound(BlockPos pos, BlockState state) {
         this.playSound(CrystalSounds.NAUTILUS_SWIM, 0.3F, this.getVoicePitch());
      }
   }

   public static final class Wisp extends Vex implements CrystalMobs.CrystalMob {
      private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CrystalMobs.Wisp.class, EntityDataSerializers.INT);
      private int crystal = -1;

      public Wisp(EntityType<? extends Vex> type, Level level) {
         super(type, level);
      }

      protected SoundEvent getAmbientSound() {
         return CrystalSounds.WISP_AMBIENT;
      }

      protected SoundEvent getHurtSound(DamageSource source) {
         return CrystalSounds.WISP_HURT;
      }

      protected SoundEvent getDeathSound() {
         return CrystalSounds.WISP_DEATH;
      }

      public void playSound(SoundEvent sound, float volume, float pitch) {
         super.playSound(sound == SoundEvents.VEX_CHARGE ? CrystalSounds.WISP_CHARGE : sound, volume, pitch);
      }

      protected void defineSynchedData(Builder b) {
         super.defineSynchedData(b);
         b.define(COLOR, 0);
      }

      @Override
      public int color() {
         return (Integer)this.entityData.get(COLOR);
      }

      @Override
      public void setColor(int ordinal) {
         this.entityData.set(COLOR, ordinal);
      }

      @Override
      public int crystal() {
         return this.crystal;
      }

      @Override
      public void setCrystal(int id) {
         this.crystal = id;
      }

      protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
      }

      public void tick() {
         super.tick();
         if (!this.level().isClientSide() && this.tickCount % 20 == 0 && !CrystalEvent.guarding(this)) {
            this.discard();
         }
      }
   }
}
