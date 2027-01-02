package ar.hombrosafio.jurasico;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class QueenRegenerator extends PathfinderMob implements GeoEntity {
   public static final int BULBS = 6;
   public static final int SPAWN_INTERVAL = 160;
   public static final int CHANNEL_TICKS = 40;
   public static final float HEAL_FRACTION = 0.005F;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private UUID owner;
   private int age;
   private int spawnTimer = 160;
   private int channel;

   public QueenRegenerator(EntityType<? extends QueenRegenerator> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
      this.setNoAi(!this.healer());
      this.xpReward = this.healer() ? 2 : 5;
   }

   public boolean healer() {
      return this.getType() == JurassicEntities.QUEEN_HEALER;
   }

   public UUID owner() {
      return this.owner;
   }

   public void bind(CarnivorousQueen queen) {
      this.owner = queen.getUUID();
      this.addTag(queen.ownerTag());
   }

   public static int ring(CarnivorousQueen queen) {
      if (!(queen.level() instanceof ServerLevel level)) {
         return 0;
      } else {
         int var18 = 0;
         double start = queen.getRandom().nextDouble() * Math.PI * 2.0;

         for (int i = 0; i < 6; i++) {
            for (int attempt = 0; attempt < 8; attempt++) {
               double angle = start + i * Math.PI * 2.0 / 6.0 + attempt / 2 * 0.055 * (attempt % 2 == 0 ? 1 : -1);
               double radius = 65 + (attempt % 3 - 1) * 3;
               double x = queen.getX() + Math.cos(angle) * radius;
               double z = queen.getZ() + Math.sin(angle) * radius;
               double y = QueenHazard.ground(level, x, queen.getY(), z) - 0.035;
               QueenRegenerator bulb = (QueenRegenerator)JurassicEntities.QUEEN_BULB.create(level, EntitySpawnReason.EVENT);
               if (bulb != null) {
                  bulb.bind(queen);
                  bulb.setPos(x, y, z);
                  bulb.setYRot((float)Math.toDegrees(-angle));
                  if (level.noCollision(bulb)) {
                     if (level.addFreshEntity(bulb)) {
                        bulb.playSound(SoundEvents.ROOTS_PLACE, 1.2F, 0.7F);
                        bulb.playSound(QueenSounds.event("roots"), 0.65F, 1.15F);
                        var18++;
                     }
                     break;
                  }

                  bulb.discard();
               }
            }
         }

         return var18;
      }
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel level && this.isAlive()) {
         this.age++;
         if (this.owner == null || !(level.getEntity(this.owner) instanceof CarnivorousQueen queen && queen.isAlive())) {
            this.discard();
         } else if (!this.healer()) {
            this.setDeltaMovement(new Vec3(0.0, this.getDeltaMovement().y, 0.0));
            if (--this.spawnTimer <= 0) {
               this.spawnTimer = 160;
               this.spawnHealer(level, queen);
            }

            if (this.age % 20 == 0) {
               this.green(level, 3);
            }
         } else if (this.age > 1800) {
            this.discard();
         } else {
            double distance = this.position().subtract(queen.position()).horizontalDistance();
            if (distance <= 4.0 && Math.abs(this.getY() - queen.getY()) < 5.0) {
               this.getNavigation().stop();
               this.setDeltaMovement(this.getDeltaMovement().multiply(0.0, 1.0, 0.0));
               if (this.channel++ == 0) {
                  this.playSound(SoundEvents.AZALEA_LEAVES_PLACE, 0.8F, 1.3F);
               }

               if (this.channel % 5 == 0) {
                  this.green(level, 5);
               }

               if (this.channel >= 40) {
                  queen.heal(queen.getMaxHealth() * 0.005F);
                  this.green(level, 20);
                  level.sendParticles(ParticleTypes.HAPPY_VILLAGER, queen.getX(), queen.getY() + 3.0, queen.getZ(), 25, 3.0, 2.0, 3.0, 0.02);
                  this.playSound(QueenSounds.event("root_impact"), 0.7F, 1.5F);
                  this.discard();
               }
            } else {
               this.channel = 0;
               if (this.age % 20 == 1) {
                  this.getNavigation().moveTo(queen.getX(), queen.getY(), queen.getZ(), 1.0);
               }

               this.getLookControl().setLookAt(queen, 20.0F, 20.0F);
               if (this.age % 10 == 0) {
                  this.green(level, 2);
               }
            }
         }
      }
   }

   private void spawnHealer(ServerLevel level, CarnivorousQueen queen) {
      for (int attempt = 0; attempt < 8; attempt++) {
         double angle = attempt * Math.PI / 4.0;
         double x = this.getX() + Math.cos(angle) * 2.2;
         double z = this.getZ() + Math.sin(angle) * 2.2;
         QueenRegenerator sprout = (QueenRegenerator)JurassicEntities.QUEEN_HEALER.create(level, EntitySpawnReason.EVENT);
         if (sprout == null) {
            return;
         }

         sprout.bind(queen);
         sprout.setPos(x, QueenHazard.ground(level, x, this.getY(), z) - 0.035, z);
         if (level.noCollision(sprout)) {
            if (level.addFreshEntity(sprout)) {
               this.green(level, 16);
               this.playSound(SoundEvents.ROOTS_PLACE, 1.0F, 0.85F);
               this.playSound(QueenSounds.event("summon"), 0.7F, 1.3F);
            }

            return;
         }

         sprout.discard();
      }
   }

   private void green(ServerLevel level, int count) {
      level.sendParticles(
         ar.hombrosafio.compat.P.polvo(6743669, 1.3F), this.getX(), this.getY() + this.getBbHeight() * 0.65, this.getZ(), count, 0.5, 0.6, 0.5, 0.025
      );
   }

   protected SoundEvent getAmbientSound() {
      return this.healer() ? SoundEvents.AZALEA_LEAVES_HIT : SoundEvents.ROOTS_HIT;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.ROOTS_BREAK;
   }

   protected SoundEvent getDeathSound() {
      return SoundEvents.AZALEA_LEAVES_BREAK;
   }

   public int getAmbientSoundInterval() {
      return 160;
   }

   protected float getSoundVolume() {
      return 0.8F;
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
      super.addAdditionalSaveData(output$);
      if (this.owner != null) {
         output.putString("QueenOwner", this.owner.toString());
      }

      output.putInt("SproutAge", this.age);
      output.putInt("SpawnTimer", this.spawnTimer);
      output.putInt("HealChannel", this.channel);
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
      super.readAdditionalSaveData(input$);

      try {
         this.owner = UUID.fromString(input.getStringOr("QueenOwner", ""));
      } catch (IllegalArgumentException var3) {
      }

      this.age = input.getIntOr("SproutAge", 0);
      this.spawnTimer = input.getIntOr("SpawnTimer", 160);
      this.channel = input.getIntOr("HealChannel", 0);
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            "movement",
            3,
            event -> event.setAndContinue(
               RawAnimation.begin()
                  .thenLoop("animation." + (this.healer() ? "queen_healer" : "queen_bulb") + "." + (this.healer() && event.isMoving() ? "walk" : "idle"))
            )
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
