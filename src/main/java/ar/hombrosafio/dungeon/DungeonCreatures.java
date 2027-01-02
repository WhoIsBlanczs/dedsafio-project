package ar.hombrosafio.dungeon;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.spider.CaveSpider;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

public final class DungeonCreatures {
   public static EntityType<DungeonCreatures.Reptile> GUARD;
   public static EntityType<DungeonCreatures.Reptile> CANTOR;
   public static EntityType<DungeonCreatures.Archer> ARCHER;
   public static EntityType<DungeonCreatures.Roach> ROACH;
   public static EntityType<CryptAcidProjectile> ACID;

   private DungeonCreatures() {
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static void register() {
      DungeonItems.register();
      DungeonSounds.register();
      GUARD = register("crypt_guard", Builder.of(DungeonCreatures.Reptile::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.74F));
      CANTOR = register("crypt_cantor", Builder.of(DungeonCreatures.Reptile::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.74F));
      ARCHER = register("crypt_archer", Builder.of(DungeonCreatures.Archer::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.74F));
      ROACH = register("crypt_roach", Builder.of(DungeonCreatures.Roach::new, MobCategory.MONSTER).sized(1.6F, 0.75F).eyeHeight(0.4F));
      FabricDefaultAttributeRegistry.register(GUARD, Zombie.createAttributes());
      FabricDefaultAttributeRegistry.register(CANTOR, Zombie.createAttributes());
      FabricDefaultAttributeRegistry.register(ARCHER, Pillager.createAttributes());
      FabricDefaultAttributeRegistry.register(ROACH, CaveSpider.createCaveSpider());
      ResourceKey<EntityType<?>> acidKey = ResourceKey.create(Registries.ENTITY_TYPE, id("crypt_acid"));
      ACID = (EntityType<CryptAcidProjectile>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         acidKey,
         Builder.of(CryptAcidProjectile::new, MobCategory.MISC).sized(0.2F, 0.2F).clientTrackingRange(6).updateInterval(2).build(acidKey)
      );
   }

   private static <T extends Mob> EntityType<T> register(String name, Builder<T> builder) {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
      return (EntityType<T>)Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.clientTrackingRange(10).build(key));
   }

   public static final class Archer extends Pillager {
      public Archer(EntityType<? extends Pillager> type, Level level) {
         super(type, level);
      }

      protected SoundEvent getAmbientSound() {
         return DungeonSounds.event("archer.idle");
      }

      protected SoundEvent getHurtSound(DamageSource source) {
         return DungeonSounds.event("archer.hurt");
      }

      protected SoundEvent getDeathSound() {
         return DungeonSounds.event("archer.death");
      }

      protected void playStepSound(BlockPos pos, BlockState state) {
         this.playSound(DungeonSounds.event("archer.step"), 0.12F, 1.0F);
      }

      protected float getSoundVolume() {
         return 0.4F;
      }

      public int getAmbientSoundInterval() {
         return 280;
      }

      public void performRangedAttack(LivingEntity target, float power) {
         super.performRangedAttack(target, power);
         this.playSound(DungeonSounds.event("archer.attack"), 0.45F, 1.0F);
      }
   }

   public static final class Reptile extends Husk {
      public Reptile(EntityType<? extends Husk> type, Level level) {
         super(type, level);
      }

      private String voice() {
         return this.getType() == DungeonCreatures.CANTOR ? "cantor" : "guard";
      }

      protected SoundEvent getAmbientSound() {
         return DungeonSounds.event(this.voice() + ".idle");
      }

      protected SoundEvent getHurtSound(DamageSource source) {
         return DungeonSounds.event(this.voice() + ".hurt");
      }

      protected SoundEvent getDeathSound() {
         return DungeonSounds.event(this.voice() + ".death");
      }

      protected SoundEvent getStepSound() {
         return DungeonSounds.event(this.voice() + ".step");
      }

      protected float getSoundVolume() {
         return 0.45F;
      }

      public int getAmbientSoundInterval() {
         return 260;
      }

      public boolean doHurtTarget(Entity target) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
         boolean hit = super.doHurtTarget(target);
         if (hit) {
            this.playSound(DungeonSounds.event(this.voice() + ".attack"), 0.45F, 1.0F);
         }

         return hit;
      }
   }

   public static final class Roach extends CaveSpider {
      private long nextSpit;

      public Roach(EntityType<? extends CaveSpider> type, Level level) {
         super(type, level);
      }

      protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
         super.readAdditionalSaveData(input$);
         this.refreshDimensions();
      }

      protected SoundEvent getAmbientSound() {
         return DungeonSounds.event("roach.idle");
      }

      protected SoundEvent getHurtSound(DamageSource source) {
         return DungeonSounds.event("roach.hurt");
      }

      protected SoundEvent getDeathSound() {
         return DungeonSounds.event("roach.death");
      }

      protected void playStepSound(BlockPos pos, BlockState state) {
         this.playSound(DungeonSounds.event("roach.step"), 0.08F, 1.0F);
      }

      protected float getSoundVolume() {
         return 0.35F;
      }

      public int getAmbientSoundInterval() {
         return 300;
      }

      public boolean doHurtTarget(Entity target) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
         boolean hit = super.doHurtTarget(target);
         if (hit) {
            this.playSound(DungeonSounds.event("roach.attack"), 0.4F, 1.0F);
         }

         return hit;
      }

      protected void customServerAiStep() {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
         super.customServerAiStep();
         LivingEntity target = this.getTarget();
         if (target != null
            && target.isAlive()
            && level.getGameTime() >= this.nextSpit
            && !(this.distanceToSqr(target) < 16.0)
            && !(this.distanceToSqr(target) > 144.0)
            && this.hasLineOfSight(target)) {
            CryptAcidProjectile shot = new CryptAcidProjectile(DungeonCreatures.ACID, level);
            shot.setOwner(this);
            shot.setPos(this.getX(), this.getEyeY(), this.getZ());
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            double dy = target.getY() + target.getBbHeight() * 0.45 - shot.getY();
            shot.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.12, dz, 0.9F, 2.0F);
            if (level.addFreshEntity(shot)) {
               this.playSound(DungeonSounds.event("spit"), 0.45F, 1.0F);
            }

            this.nextSpit = level.getGameTime() + 100L + this.getRandom().nextInt(40);
         }
      }
   }
}
