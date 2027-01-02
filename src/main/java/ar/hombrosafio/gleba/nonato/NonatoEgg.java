package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.gleba.GlebaMobs;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class NonatoEgg extends Entity {
   public static final int FLIGHT = 26;
   public static final int HATCH = 146;
   public static final int YOUNG = 2;
   public static final float HEALTH = 30.0F;
   private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(NonatoEgg.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Vector3fc> ORIGIN = SynchedEntityData.defineId(NonatoEgg.class, EntityDataSerializers.VECTOR3);
   private NonatoBoss boss;
   private float health = 30.0F;

   public NonatoEgg(EntityType<? extends NonatoEgg> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   public static NonatoEgg spawn(ServerLevel l, NonatoBoss boss, Vec3 pos, Vec3 mouth) {
      NonatoEgg e = (NonatoEgg)ar.hombrosafio.compat.P.create(Nonato.EGG, l, EntitySpawnReason.EVENT);
      if (e == null) {
         return null;
      }

      e.boss = boss;
      e.setPos(pos);
      e.entityData.set(ORIGIN, mouth.toVector3f());
      e.entityData.set(START, (int)l.getGameTime());
      e.addTag(boss.ownerTag());
      e.addTag("nonato_mob");
      l.addFreshEntity(e);
      return e;
   }

   public float age(float partial) {
      return (int)this.level().getGameTime() - (Integer)this.entityData.get(START) + partial;
   }

   public Vec3 origin() {
      Vector3fc p = (Vector3fc)this.entityData.get(ORIGIN);
      return new Vec3(p.x(), p.y(), p.z());
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel l) {
         if (this.boss != null && this.boss.isAlive()) {
            float age = this.age(0.0F);
            if (age == 26.0F) {
               l.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_BLOCK_FALL, SoundSource.HOSTILE, 3.0F, 0.6F);
            }

            if (age > 26.0F && age % 20.0F == 0.0F) {
               l.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TURTLE_EGG_CRACK, SoundSource.HOSTILE, 1.6F, 0.5F + age / 146.0F * 0.6F);
            }

            if (age >= 146.0F) {
               this.hatch(l);
            }
         } else {
            this.discard();
         }
      }
   }

   private void hatch(ServerLevel l) {
      List<EntityType<? extends Mob>> pool = List.of(GlebaMobs.WORM, GlebaMobs.TICK, GlebaMobs.HEADCRAB, GlebaMobs.FLYING_PARASITE);

      for (int n = 0; n < 2; n++) {
         Mob mob = (Mob)P.create(((EntityType)pool.get(this.getRandom().nextInt(pool.size()))), l, EntitySpawnReason.EVENT);
         if (mob != null) {
            mob.setPos(this.getX() + this.getRandom().nextDouble() * 2.0 - 1.0, this.getY() + 0.2, this.getZ() + this.getRandom().nextDouble() * 2.0 - 1.0);
            mob.addTag(this.boss.ownerTag());
            mob.addTag("nonato_mob");
            mob.setPersistenceRequired();
            l.addFreshEntity(mob);
         }
      }

      this.burst(l, 1.0F);
      l.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SNIFFER_EGG_HATCH, SoundSource.HOSTILE, 3.0F, 0.6F);
      this.discard();
   }

   private void burst(ServerLevel l, float pitch) {
      l.sendParticles(ParticleTypes.ITEM_SLIME, this.getX(), this.getY() + 1.0, this.getZ(), 36, 0.7, 0.8, 0.7, 0.16);
      l.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 1.0, this.getZ(), 30, 0.8, 0.6, 0.8, 0.3);
      l.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_DEATH, SoundSource.HOSTILE, 3.0F, pitch);
   }

   public boolean isPickable() {
      return this.age(0.0F) >= 26.0F;
   }

   public boolean canBeHitByProjectile() {
      return this.isPickable();
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      if (this.isPickable() && !this.isRemoved() && source.getEntity() instanceof Player) {
         this.health -= amount;
         level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_BLOCK_HIT, SoundSource.HOSTILE, 2.0F, 1.2F);
         if (this.health <= 0.0F) {
            this.burst(level, 0.8F);
            this.discard();
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 25600.0;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   protected void defineSynchedData(Builder b) {
      b.define(START, 0);
      b.define(ORIGIN, new Vector3f());
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
   }
}
