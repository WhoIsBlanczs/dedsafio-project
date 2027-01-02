package ar.hombrosafio.jurasico;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class JurassicRoot extends Entity implements GeoEntity {
   private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(JurassicRoot.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean poison;
   private int elapsed;

   public JurassicRoot(EntityType<? extends JurassicRoot> t, Level l) {
      super(t, l);
      this.setNoGravity(true);
   }

   public int age() {
      return (Integer)this.entityData.get(AGE);
   }

   public void configure(CarnivorousQueen q, boolean poison) {
      this.poison = poison;
      this.addTag(q.ownerTag());
   }

   protected void defineSynchedData(Builder b) {
      b.define(AGE, 0);
   }

   public boolean hurt(DamageSource d, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel l)) return false;
      return false;
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel l) {
         this.entityData.set(AGE, ++this.elapsed);
         if (this.elapsed <= 40 && this.elapsed % 4 == 0) {
            DustParticleOptions dust = ar.hombrosafio.compat.P.polvo(this.poison ? 11488460 : 10782289, 1.0F);

            for (int i = 0; i < 16; i++) {
               double a = i * Math.PI / 8.0;
               l.sendParticles(dust, this.getX() + Math.cos(a) * 1.9, this.getY() + 0.08, this.getZ() + Math.sin(a) * 1.9, 1, 0.0, 0.0, 0.0, 0.0);
            }

            l.sendParticles(this.poison ? ParticleTypes.WITCH : ParticleTypes.POOF, this.getX(), this.getY() + 0.1, this.getZ(), 4, 0.7, 0.03, 0.7, 0.0);
         }

         if (this.poison && this.elapsed > 40 && this.elapsed % 4 == 0) {
            for (int i = 0; i < 12; i++) {
               double a = i * Math.PI / 6.0;
               l.sendParticles(
                  ar.hombrosafio.compat.P.polvo(10306245, 0.8F),
                  this.getX() + Math.cos(a) * 1.5,
                  this.getY() + 0.08,
                  this.getZ() + Math.sin(a) * 1.5,
                  1,
                  0.0,
                  0.0,
                  0.0,
                  0.0
               );
            }
         }

         if (this.elapsed == 41 || this.poison && this.elapsed > 41 && this.elapsed < 140 && this.elapsed % 20 == 0) {
            if (this.elapsed == 41) {
               this.playSound(QueenSounds.event(this.poison ? "poison_impact" : "root_impact"), 0.85F, 1.0F);
            }

            for (Player p : l.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(0.65, 0.2, 0.65), px -> !px.isCreative() && !px.isSpectator())) {
               p.hurtServer(l, this.damageSources().magic(), this.poison ? 3.0F : 9.0F);
               if (this.poison) {
                  p.addEffect(new MobEffectInstance(JurassicContent.POISON, 100));
               } else {
                  p.push(0.0, 0.35, 0.0);
               }
            }

            l.sendParticles(ar.hombrosafio.compat.P.polvo(10572237, 1.3F), this.getX(), this.getY() + 0.2, this.getZ(), 12, 0.8, 0.3, 0.8, 0.0);
         }

         if (this.elapsed > (this.poison ? 145 : 65)) {
            this.discard();
         }
      }
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag o$) {
      ValueOutput o = new ValueOutput(o$, this.registryAccess());
      o.putInt("Elapsed", this.elapsed);
      o.putBoolean("Poison", this.poison);
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag i$) {
      ValueInput i = new ValueInput(i$, this.registryAccess());
      this.elapsed = i.getIntOr("Elapsed", 0);
      this.poison = i.getBooleanOr("Poison", false);
      this.entityData.set(AGE, this.elapsed);
   }

   public void registerControllers(ControllerRegistrar c) {
      c.add(
         new AnimationController(
            "root", 0, e -> e.setAndContinue(RawAnimation.begin().thenPlay("animation.boss_root." + (this.age() > 58 ? "retract" : "emerge")))
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
