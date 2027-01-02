package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CubeReactor extends Monster {
   public static final int PULSE_EVERY = 140;
   public static final int PULSE_WARNING = 24;
   public static final int CALL_EVERY = 300;
   public static final int PULSE_RADIUS = 12;
   public static final float PULSE_DAMAGE = 6.0F;
   private int pulse;
   private int call;
   private int calls;

   public CubeReactor(EntityType<? extends CubeReactor> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.setNoAi(true);
      this.setPersistenceRequired();
      this.xpReward = 0;
   }

   protected void registerGoals() {
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public void push(double x, double y, double z) {
   }

   public boolean canBreatheUnderwater() {
      return true;
   }

   public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
      return false;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.RESPAWN_ANCHOR_CHARGE;
   }

   protected SoundEvent getDeathSound() {
      return (SoundEvent)SoundEvents.GENERIC_EXPLODE.value();
   }

   public boolean isInvulnerableTo(DamageSource source) {
      return CubeWorld.sealed(level.getServer()) && !source.is(DamageTypes.GENERIC_KILL) || super.isInvulnerableTo(source);
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      if (this.level() instanceof ServerLevel l && this.isAlive()) {
         if (CubeWorld.sealed(l.getServer())) {
            this.pulse = 0;
         } else {
            ArrayList<ServerPlayer> near = new ArrayList();

            for (ServerPlayer p : l.players()) {
               if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) < 900.0) {
                  near.add(p);
               }
            }

            if (near.isEmpty()) {
               this.pulse = 0;
            } else {
               this.pulse++;
               Vec3 c = this.getBoundingBox().getCenter();
               if (this.pulse >= 116 && this.pulse % 3 == 0) {
                  l.sendParticles(ar.hombrosafio.compat.P.polvo(8126315, 2.0F), c.x, c.y, c.z, 12, 3.0, 3.0, 3.0, 0.0);
               }

               if (this.pulse == 116) {
                  l.playSound(null, this.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.5F, 0.6F);
               }

               if (this.pulse >= 140) {
                  this.pulse = 0;
                  l.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y, c.z, 1, 0.0, 0.0, 0.0, 0.0);
                  l.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 60, 4.0, 4.0, 4.0, 0.4);
                  l.playSound(null, this.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.5F, 1.2F);

                  for (ServerPlayer p : near) {
                     if (p.distanceToSqr(c) < 144.0) {
                        Vec3 away = p.position().subtract(c);
                        away = away.lengthSqr() < 0.01 ? new Vec3(0.0, 1.0, 0.0) : away.normalize();
                        P.hurtServer(p, l, this.damageSources().indirectMagic(this, this), 6.0F);
                        p.setDeltaMovement(away.scale(1.6));
                        p.needsSync = true;
                     }
                  }
               }

               if (++this.call >= 300) {
                  this.call = 0;
                  int defending = l.getEntitiesOfClass(CubeDrone.class, new AABB(c, c).inflate(24.0)).size();
                  if (++this.calls % 2 == 0 && defending < 8) {
                     CubeGunship g = new CubeGunship(Spaceflight.CUBE_GUNSHIP, l);
                     Vec3 dir = new Vec3(this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5).normalize();
                     P.snapTo(g, c.add(dir.scale(8.0)));
                     g.setPersistenceRequired();
                     l.addFreshEntity(g);
                     l.sendParticles(ParticleTypes.PORTAL, g.getX(), g.getY(), g.getZ(), 40, 1.0, 0.5, 1.0, 0.3);
                  } else {
                     for (int i = 0; i < 2 && defending + i < 8; i++) {
                        CubeDrone d = new CubeDrone(Spaceflight.CUBE_DRONE, l);
                        Vec3 dir = new Vec3(this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5).normalize();
                        P.snapTo(d, c.add(dir.scale(6.0)));
                        d.setPersistenceRequired();
                        l.addFreshEntity(d);
                        l.sendParticles(ParticleTypes.PORTAL, d.getX(), d.getY(), d.getZ(), 20, 0.4, 0.4, 0.4, 0.3);
                     }
                  }
               }
            }
         }
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      if (CubeWorld.sealed(level.getServer()) && source.getEntity() instanceof Player p) {
         P.sendOverlayMessage(p, Component.literal("El núcleo está sellado: hacen falta los cuatro generadores.").withColor(16763238));
         return false;
      }

      boolean hurt = super.hurt(source, amount);
      if (hurt) {
         Vec3 c = this.getBoundingBox().getCenter();
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 20, 2.0, 2.0, 2.0, 0.3);
      }

      return hurt;
   }

   public void die(DamageSource source) {
      super.die(source);
      if (this.level() instanceof ServerLevel l) {
         Vec3 var10 = this.getBoundingBox().getCenter();
         RandomSource r = this.random;
         ArrayList loot = new ArrayList(
            List.of(
               new ItemStack(Items.DIAMOND, 8 + r.nextInt(5)),
               new ItemStack(Items.NETHERITE_SCRAP, 3 + r.nextInt(2)),
               new ItemStack(OxygenTanks.ABYSSAL),
               new ItemStack(Items.GOLDEN_APPLE, 4),
               new ItemStack(Items.EXPERIENCE_BOTTLE, 24),
               new ItemStack(Spaceflight.STEEL_PLATE, 24),
               new ItemStack(Items.ENDER_PEARL, 12),
               new ItemStack(Items.EMERALD, 16 + r.nextInt(17))
            )
         );
         if (r.nextInt(10) < 4) {
            loot.add(new ItemStack(switch (r.nextInt(4)) {
               case 0 -> SpaceSuit.HELMET;
               case 1 -> SpaceSuit.CHESTPLATE;
               case 2 -> SpaceSuit.LEGGINGS;
               default -> SpaceSuit.BOOTS;
            }));
         }

         for (ItemStack stack : loot) {
            ItemEntity item = new ItemEntity(l, var10.x, var10.y, var10.z, stack);
            Vec3 dir = new Vec3(r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5).normalize();
            item.setDeltaMovement(dir.scale(0.12));
            item.setPickUpDelay(10);
            item.setUnlimitedLifetime();
            l.addFreshEntity(item);
         }

         ExperienceOrb.award(l, var10, 500);
         l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, var10.x, var10.y, var10.z, 3, 2.0, 2.0, 2.0, 0.0);
         CubeWorld.reactorDestroyed(l.getServer());
      }
   }
}
