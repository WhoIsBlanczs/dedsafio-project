package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class LimboReaper extends PathfinderMob {
   private int lifetime;

   public LimboReaper(EntityType<? extends LimboReaper> type, Level level) {
      super(type, level);
      this.xpReward = 0;
   }

   public void hunt(ServerPlayer p) {
      this.setPersistenceRequired();
      this.setTarget(p);
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new LimboReaper.HuntGoal());
   }

   private boolean isQuarry(Entity e) {
      return e instanceof ServerPlayer p && p.level() == this.level() && Limbo.eligible(p);
   }

   protected @Nullable LivingEntity asValidTarget(@Nullable LivingEntity target) {
      return this.isQuarry(target) ? target : null;
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel l) {
         if (++this.lifetime > 2400 || Limbo.is(l)) {
            this.discard();
            return;
         }

         if (this.tickCount % 4 == 0) {
            l.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.7, this.getZ(), 2, 0.22, 0.4, 0.22, 0.008);
         }

         if (!this.isQuarry(P.getTargetUnchecked(this)) || this.tickCount % 20 == 0) {
            double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
            ServerPlayer p = (ServerPlayer)l.players()
               .stream()
               .filter(this::isQuarry)
               .filter(o -> this.distanceToSqr(o) < range * range)
               .min(Comparator.comparingDouble(this::distanceToSqr))
               .orElse(null);
            if (p != P.getTargetUnchecked(this)) {
               this.setTarget(p);
            }
         }
      }
   }

   public boolean doHurtTarget(Entity target) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
      if (this.isRemoved()
         || !this.isAlive()
         || !(this.isQuarry(target) && target instanceof ServerPlayer p)
         || !this.isWithinMeleeAttackRange(p)
         || !this.getSensing().hasLineOfSight(p)) {
         return false;
      } else if (Limbo.enter(p)) {
         this.playSound(LimboSounds.of("attack"), 0.6F, 0.65F);
         this.discard();
         return true;
      } else {
         return false;
      }
   }

   protected SoundEvent getAmbientSound() {
      return LimboSounds.of("idle");
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return LimboSounds.of("hurt");
   }

   protected SoundEvent getDeathSound() {
      return LimboSounds.of("death");
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out$) {
      ValueOutput out = new ValueOutput(out$, this.registryAccess());
      super.addAdditionalSaveData(out$);
      out.putInt("LimboLifetime", this.lifetime);
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
      super.readAdditionalSaveData(in$);
      this.lifetime = Math.clamp(in.getIntOr("LimboLifetime", 0), 0, 2400);
   }

   private final class HuntGoal extends Goal {
      private int repath;
      private int cooldown;

      HuntGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         return LimboReaper.this.getTarget() != null;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.repath = 0;
         this.cooldown = 10;
      }

      public void stop() {
         LimboReaper.this.getNavigation().stop();
      }

      public void tick() {
         LivingEntity p = LimboReaper.this.getTarget();
         if (p != null) {
            LimboReaper.this.getLookControl().setLookAt(p, 30.0F, 30.0F);
            if (--this.repath <= 0) {
               this.repath = LimboReaper.this.getSensing().hasLineOfSight(p) ? 4 : 10;
               LimboReaper.this.getNavigation().moveTo(p, 1.15);
            }

            if (this.cooldown > 0) {
               this.cooldown--;
            } else if (LimboReaper.this.isWithinMeleeAttackRange(p) && LimboReaper.this.level() instanceof ServerLevel l) {
               P.doHurtTarget(LimboReaper.this, l, p);
               this.cooldown = 20;
            }
         }
      }
   }
}
