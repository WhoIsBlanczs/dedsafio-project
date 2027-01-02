package ar.hombrosafio.gleba;

import ar.hombrosafio.space.Spaceflight;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class GlebaCombat {
   public static final ResourceKey<DamageType> ATTACK = ResourceKey.create(Registries.DAMAGE_TYPE, Spaceflight.id("gleba_attack"));
   public static final ResourceKey<DamageType> BLAST = ResourceKey.create(Registries.DAMAGE_TYPE, Spaceflight.id("gleba_fluid_explosion"));

   public static GlebaCombat.Profile profile(Entity entity) {
      EntityType<?> type = entity.getType();
      if (type == GlebaMobs.NAUTILUS) {
         return GlebaCombat.Profile.NAUTILUS;
      } else if (type == GlebaMobs.CREEPER) {
         return GlebaCombat.Profile.FLUID_CREEPER;
      } else if (type == GlebaMobs.HEADCRAB) {
         return GlebaCombat.Profile.YELLOW_BRAIN;
      } else if (type == GlebaMobs.RED_BRAIN) {
         return GlebaCombat.Profile.RED_BRAIN;
      } else if (type == GlebaMobs.WORM) {
         return GlebaCombat.Profile.WORM;
      } else if (type == GlebaMobs.FLYING_PARASITE) {
         return GlebaCombat.Profile.FLYER;
      } else if (type == GlebaMobs.TICK) {
         return GlebaCombat.Profile.TICK;
      } else {
         return type == GlebaMobs.WATER_PARASITE ? GlebaCombat.Profile.OCTOPUS : null;
      }
   }

   public static float rawForAncestral(float damage) {
      return damage <= 2.5920002F ? damage / 0.072000004F : (float)((6.0 + Math.sqrt(36.0 + 600.0F * damage / 0.36)) / 2.0);
   }

   public static DamageSource source(LivingEntity mob, boolean explosion) {
      return mob.damageSources().source(explosion ? BLAST : ATTACK, mob, mob);
   }

   public static void upgradeLegacy(Mob mob) {
      GlebaCombat.Profile profile = profile(mob);
      if (profile != null) {
         AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
         if (health != null
            && (
               Math.abs(health.getBaseValue() - profile.oldHealth) < 0.001
                  || mob.getType() == GlebaMobs.CREEPER && Math.abs(health.getBaseValue() - 60.0) < 0.001
                  || mob.getType() == GlebaMobs.TICK && Math.abs(health.getBaseValue() - 36.0) < 0.001
                  || mob.getType() == GlebaMobs.WORM && Math.abs(health.getBaseValue() - 48.0) < 0.001
                  || mob.getType() == GlebaMobs.HEADCRAB && Math.abs(health.getBaseValue() - 60.0) < 0.001
                  || mob.getType() == GlebaMobs.RED_BRAIN && Math.abs(health.getBaseValue() - 84.0) < 0.001
            )) {
            float fraction = mob.getHealth() / mob.getMaxHealth();
            health.setBaseValue(profile.health);
            mob.setHealth(mob.getMaxHealth() * fraction);
         }

         AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
         if (damage != null && profile.oldDamage > 0.0F && Math.abs(damage.getBaseValue() - profile.oldDamage) < 0.001) {
            damage.setBaseValue(profile.rawDamage());
         }

         if (damage != null
            && (
               mob.getType() == GlebaMobs.HEADCRAB && Math.abs(damage.getBaseValue() - rawForAncestral(4.0F)) < 0.001
                  || mob.getType() == GlebaMobs.RED_BRAIN && Math.abs(damage.getBaseValue() - rawForAncestral(6.0F)) < 0.001
            )) {
            damage.setBaseValue(profile.rawDamage());
         }

         if (mob.getType() == GlebaMobs.NAUTILUS) {
            if (damage != null
               && (
                  Math.abs(damage.getBaseValue() - rawForAncestral(7.0F)) < 0.001
                     || Math.abs(damage.getBaseValue() - rawForAncestral(6.0F)) < 0.001
                     || Math.abs(damage.getBaseValue() - rawForAncestral(3.0F)) < 0.001
               )) {
               damage.setBaseValue(profile.rawDamage());
            }

            AttributeInstance speed = mob.getAttribute(Attributes.FLYING_SPEED);
            if (speed != null
               && (
                  Math.abs(speed.getBaseValue() - 0.22) < 0.001 || Math.abs(speed.getBaseValue() - 0.3) < 0.001 || Math.abs(speed.getBaseValue() - 0.4) < 0.001
               )) {
               speed.setBaseValue(0.48);
            }

            AttributeInstance scale = mob.getAttribute(Attributes.SCALE);
            if (scale != null) {
               double previous = scale.getBaseValue();
               if (Math.abs(previous - 0.8) < 0.001 || Math.abs(previous - 1.0) < 0.001 || Math.abs(previous - 0.6) < 0.001) {
                  scale.setBaseValue(0.52);
               } else if (Math.abs(previous - 1.25) < 0.001 || Math.abs(previous - 0.95) < 0.001) {
                  scale.setBaseValue(0.82);
               }

               mob.refreshDimensions();
            }
         } else if (mob.getType() == GlebaMobs.CREEPER) {
            AttributeInstance scale = mob.getAttribute(Attributes.SCALE);
            if (scale != null && (Math.abs(scale.getBaseValue() - 0.76) < 0.001 || Math.abs(scale.getBaseValue() - 0.84) < 0.001)) {
               scale.setBaseValue(0.92);
               mob.refreshDimensions();
            }

            AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && Math.abs(speed.getBaseValue() - 0.4) < 0.001) {
               speed.setBaseValue(0.34);
            }
         }
      }
   }

   private GlebaCombat() {
   }

   public enum Profile {
      TICK(15.0F, 3.0F, 6.0F, 2.0F),
      FLYER(36.0F, 3.0F, 8.0F, 2.0F),
      WORM(15.0F, 4.0F, 10.0F, 3.0F),
      YELLOW_BRAIN(16.0F, 2.0F, 12.0F, 2.0F),
      RED_BRAIN(16.0F, 2.0F, 18.0F, 3.0F),
      NAUTILUS(96.0F, 2.0F, 30.0F, 4.0F),
      OCTOPUS(120.0F, 8.0F, 20.0F, 4.0F),
      FLUID_CREEPER(12.0F, 8.0F, 20.0F, 0.0F);

      public final float health;
      public final float protectedDamage;
      public final float oldHealth;
      public final float oldDamage;

      Profile(float health, float protectedDamage, float oldHealth, float oldDamage) {
         this.health = health;
         this.protectedDamage = protectedDamage;
         this.oldHealth = oldHealth;
         this.oldDamage = oldDamage;
      }

      public float rawDamage() {
         return GlebaCombat.rawForAncestral(this.protectedDamage);
      }
   }
}
