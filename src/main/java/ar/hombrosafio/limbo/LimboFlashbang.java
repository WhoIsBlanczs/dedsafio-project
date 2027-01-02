package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import java.util.Comparator;
import java.util.EnumSet;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class LimboFlashbang extends Monster {
   public static final double TRIGGER = 2.2;
   public static final double FLASH_RANGE = 7.0;
   public static final double DAMAGE_RANGE = 3.5;
   public static final float DAMAGE = 49.0F;
   public static final double SCALE = 1.33;
   public static final int MAX_FLASH_TICKS = 50;
   public static EntityType<LimboFlashbang> TYPE;
   public static SoundEvent RINGING;
   public static SoundEvent BANG;
   private boolean popped;

   public LimboFlashbang(EntityType<? extends LimboFlashbang> type, Level level) {
      super(type, level);
      this.xpReward = 1;
      this.refreshDimensions();
   }

   public static void register() {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Limbo.id("limbo_flashbang"));
      TYPE = (EntityType<LimboFlashbang>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(Builder.of(LimboFlashbang::new, MobCategory.MONSTER).sized(0.75F, 2.0F).eyeHeight(1.72F).clientTrackingRange(10), key)
      );
      FabricDefaultAttributeRegistry.register(
         TYPE,
         Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 1.0)
            .add(Attributes.MOVEMENT_SPEED, 0.31)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.SCALE, 1.33)
      );
      ResourceLocation ringing = Limbo.id("limbo.flashbang.ringing");
      RINGING = (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, ringing, SoundEvent.createVariableRangeEvent(ringing));
      ResourceLocation bang = Limbo.id("limbo.flashbang.bang");
      BANG = (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, bang, SoundEvent.createVariableRangeEvent(bang));
      PayloadTypeRegistry.playS2C().register(LimboFlashbang.Flash.TYPE, LimboFlashbang.Flash.CODEC);
   }

   private boolean prey(@Nullable Entity e) {
      return e instanceof ServerPlayer p && !p.isCreative() && p.level() == this.level() && Limbo.eligible(p);
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new LimboFlashbang.ApproachGoal());
      this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.6));
      this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
   }

   protected @Nullable LivingEntity asValidTarget(@Nullable LivingEntity target) {
      return this.prey(target) ? target : null;
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel l && !this.popped) {
         if (!this.prey(P.getTargetUnchecked(this)) || this.tickCount % 20 == 0) {
            double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
            ServerPlayer p = (ServerPlayer)l.players()
               .stream()
               .filter(this::prey)
               .filter(o -> this.distanceToSqr(o) < range * range)
               .min(Comparator.comparingDouble(this::distanceToSqr))
               .orElse(null);
            if (p != P.getTargetUnchecked(this)) {
               this.setTarget(p);
            }
         }

         LivingEntity t = this.getTarget();
         if (t != null && this.distanceTo(t) <= 2.2 && this.getSensing().hasLineOfSight(t)) {
            this.pop(l);
         }
      }
   }

   public void pop(ServerLevel l) {
      if (!this.popped) {
         this.popped = true;
         l.playSound(null, this.getX(), this.getY(), this.getZ(), BANG, SoundSource.HOSTILE, 2.5F, 1.0F);
         l.sendParticles(P.create(ParticleTypes.FLASH, -1), this.getX(), this.getY() + 1.2, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
         l.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.0, this.getZ(), 2, 0.3, 0.4, 0.3, 0.0);
         l.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.2, this.getZ(), 40, 0.2, 0.3, 0.2, 0.35);
         Vec3 eye = this.position().add(0.0, 1.5, 0.0);

         for (ServerPlayer p : l.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(7.0), this::prey)) {
            double d = p.getEyePosition().distanceTo(eye);
            if (!(d > 7.0)) {
               if (d <= 3.5) {
                  P.hurtServer(p, l, this.damageSources().explosion(this, this), 49.0F * falloff(d));
               }

               int ticks = (int)Math.round(50.0 * Math.clamp(1.15 - d / 7.0, 0.35, 1.0));
               if (ServerPlayNetworking.canSend(p, LimboFlashbang.Flash.TYPE)) {
                  ServerPlayNetworking.send(p, new LimboFlashbang.Flash(ticks));
               }
            }
         }

         this.discard();
      }
   }

   public static float falloff(double distance) {
      return (float)(1.0 - 0.42 * Math.min(distance, 3.5) / 3.5);
   }

   public boolean popped() {
      return this.popped;
   }

   protected SoundEvent getAmbientSound() {
      return SoundEvents.SKELETON_AMBIENT;
   }

   public float getVoicePitch() {
      return 1.7F;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.SKELETON_HURT;
   }

   protected SoundEvent getDeathSound() {
      return SoundEvents.SKELETON_DEATH;
   }

   public static boolean trySpawn(ServerPlayer p) {
      ServerLevel l = ((net.minecraft.server.level.ServerLevel)p.level());
      if (Limbo.is(l)
         && Limbo.eligible(p)
         && LimboAccess.allowed(p)
         && LimboLayout.maze(LimboLayout.logicalX(p.blockPosition().getX()), p.blockPosition().getZ())) {
         if (l.getEntitiesOfClass(LimboFlashbang.class, p.getBoundingBox().inflate(48.0)).size() >= 2) {
            return false;
         }

         int total = 0;

         for (Entity e : l.getAllEntities()) {
            if (e instanceof LimboFlashbang) {
               total++;
            }
         }

         if (total >= 20) {
            return false;
         }

         LimboLayout layout = ((LimboChunkGenerator)l.getChunkSource().getGenerator()).layout(l.getSeed());

         for (int attempt = 0; attempt < 24; attempt++) {
            double angle = l.getRandom().nextDouble() * Math.PI * 2.0;
            double radius = 10 + l.getRandom().nextInt(14);
            int x = (int)Math.floor(p.getX() + Math.cos(angle) * radius);
            int z = (int)Math.floor(p.getZ() + Math.sin(angle) * radius);
            if (layout.walkable(LimboLayout.logicalX(x), z) && l.hasChunkAt(new BlockPos(x, p.blockPosition().getY(), z))) {
               for (int y = p.blockPosition().getY() + 4; y >= p.blockPosition().getY() - 6; y--) {
                  BlockPos pos = new BlockPos(x, y, z);
                  if (l.getBlockState(pos).isAir()
                     && l.getBlockState(pos.above()).isAir()
                     && P.isSolidRender(l.getBlockState(pos.below()))
                     && l.getFluidState(pos.below()).isEmpty()) {
                     LimboFlashbang mob = (LimboFlashbang)ar.hombrosafio.compat.P.create(TYPE, l, EntitySpawnReason.NATURAL);
                     if (mob == null) {
                        return false;
                     }

                     mob.setPos(x + 0.5, y, z + 0.5);
                     if (l.noCollision(mob)) {
                        return l.addFreshEntity(mob);
                     }

                     mob.discard();
                     break;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private final class ApproachGoal extends Goal {
      private int repath;

      ApproachGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         return LimboFlashbang.this.getTarget() != null;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.repath = 0;
      }

      public void stop() {
         LimboFlashbang.this.getNavigation().stop();
      }

      public void tick() {
         LivingEntity p = LimboFlashbang.this.getTarget();
         if (p != null) {
            LimboFlashbang.this.getLookControl().setLookAt(p, 30.0F, 30.0F);
            if (--this.repath <= 0) {
               this.repath = LimboFlashbang.this.getSensing().hasLineOfSight(p) ? 4 : 10;
               LimboFlashbang.this.getNavigation().moveTo(p, 1.2);
            }
         }
      }
   }

   public record Flash(int ticks) implements CustomPacketPayload {
      public static final Type<LimboFlashbang.Flash> TYPE = new Type(Limbo.id("flashbang_flash"));
      public static final StreamCodec<RegistryFriendlyByteBuf, LimboFlashbang.Flash> CODEC = StreamCodec.of(
         (b, p) -> b.writeVarInt(p.ticks), b -> new LimboFlashbang.Flash(b.readVarInt())
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
