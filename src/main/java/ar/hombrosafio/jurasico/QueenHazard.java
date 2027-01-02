package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.compat.EntitySpawnReason;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class QueenHazard extends Entity {
   public static final int SEED = 0;
   public static final int WAVE = 1;
   public static final int VINES = 2;
   public static final int MARK_TICK = 0;
   public static final int IMPACT_TICK = 24;
   public static final int CLOUD_END = 124;
   public static final int WAVE_END = 82;
   public static final double SEED_RADIUS = 4.0;
   public static final double WAVE_RADIUS = 72.0;
   public static final float SEED_DAMAGE = ancestralDamage(13.0F);
   public static final float WAVE_DAMAGE = ancestralDamage(16.0F);
   public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, JurassicContent.id("queen_blast"));
   private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(QueenHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(QueenHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Vector3fc> ORIGIN = SynchedEntityData.defineId(QueenHazard.class, EntityDataSerializers.VECTOR3);
   private UUID target;
   private UUID owner;
   private int elapsed;
   private final Set<UUID> hit = new HashSet();

   public QueenHazard(EntityType<? extends QueenHazard> t, Level l) {
      super(t, l);
      this.setNoGravity(true);
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 25600.0;
   }

   public static float ancestralDamage(float finalDamage) {
      return (float)((6.0 + Math.sqrt(36.0 + 600.0F * finalDamage / 0.36)) / 2.0);
   }

   protected void defineSynchedData(Builder b) {
      b.define(KIND, 0);
      b.define(AGE, 0);
      b.define(ORIGIN, new Vector3f());
   }

   public int kind() {
      return (Integer)this.entityData.get(KIND);
   }

   public int age() {
      return (Integer)this.entityData.get(AGE);
   }

   public Vec3 origin() {
      Vector3fc p = (Vector3fc)this.entityData.get(ORIGIN);
      return new Vec3(p.x(), p.y(), p.z());
   }

   public static void seed(CarnivorousQueen q, ServerPlayer p) {
      ServerLevel l = (ServerLevel)q.level();
      double a = q.getRandom().nextDouble() * Math.PI * 2.0;
      double r = Math.sqrt(q.getRandom().nextDouble()) * 1.5;
      Vec3 pos = new Vec3(p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r);
      create(q, 0, new Vec3(pos.x, ground(l, pos.x, pos.y, pos.z), pos.z));
   }

   public static void vines(CarnivorousQueen q, ServerPlayer p) {
      if (!VineTrapManager.isTrapped(p)) {
         VineTrapManager.trap(p, q.getUUID());
         if (VineTrapManager.isTrapped(p)) {
            QueenHazard e = create(q, 2, p.position());
            if (e != null) {
               e.target = p.getUUID();
            }
         }
      }
   }

   public static void wave(CarnivorousQueen q) {
      create(q, 1, q.position());
   }

   private static QueenHazard create(CarnivorousQueen q, int kind, Vec3 pos) {
      ServerLevel l = (ServerLevel)q.level();
      QueenHazard e = (QueenHazard)ar.hombrosafio.compat.P.create(JurassicEntities.QUEEN_HAZARD, l, EntitySpawnReason.EVENT);
      if (e == null) {
         return null;
      }

      e.owner = q.getUUID();
      e.setPos(pos);
      e.entityData.set(KIND, kind);
      e.entityData.set(ORIGIN, q.position().add(0.0, 28.0, 0.0).toVector3f());
      e.addTag(q.ownerTag());
      l.addFreshEntity(e);
      return e;
   }

   public static double ground(Level l, double x, double y, double z) {
      for (int dy = 2; dy >= -6; dy--) {
         BlockPos p = BlockPos.containing(x, y + dy, z);
         VoxelShape shape = l.getBlockState(p).getCollisionShape(l, p);
         if (!shape.isEmpty()) {
            return p.getY() + shape.max(Axis.Y) + 0.035;
         }
      }

      return y + 0.035;
   }

   public DamageSource source(ServerLevel l) {
      return new DamageSource(
         l.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE),
         this.owner == null ? null : l.getEntity(this.owner),
         this.owner == null ? null : l.getEntity(this.owner)
      );
   }

   public boolean hurt(DamageSource d, float f) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel l)) return false;
      return false;
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel l) {
         if (this.owner == null || !(l.getEntity(this.owner) instanceof CarnivorousQueen q && q.isAlive())) {
            this.discard();
         } else if (this.kind() == 1 && this.elapsed > 82) {
            this.discard();
         } else {
            this.elapsed++;
            if (this.kind() != 2 && (this.kind() == 1 || this.elapsed <= 24 || this.elapsed % 10 == 0)) {
               this.entityData.set(AGE, this.elapsed);
            }

            if (this.kind() == 2) {
               ServerPlayer p = this.target == null ? null : l.getServer().getPlayerList().getPlayer(this.target);
               if (p != null && p.level() == l && VineTrapManager.isTrapped(p)) {
                  this.setPos(p.position());
               } else {
                  this.discard();
               }
            } else {
               if (this.kind() == 0) {
                  if (this.elapsed == 24) {
                     this.explosion(l, 1.25F);

                     for (ServerPlayer p : this.targets(l, 4.0)) {
                        P.hurtServer(p, l, this.source(l), SEED_DAMAGE);
                     }
                  }

                  if (this.elapsed >= 24 && this.elapsed < 124 && (this.elapsed - 24) % 10 == 0) {
                     for (ServerPlayer p : this.targets(l, 4.0)) {
                        p.addEffect(new MobEffectInstance(JurassicContent.POISON, 60));
                     }
                  }

                  if (this.elapsed > 124) {
                     this.discard();
                  }
               } else {
                  if (this.elapsed == 1) {
                     this.explosion(l, 2.5F);
                  }

                  double radius = Math.min(72.0, this.elapsed);

                  for (ServerPlayer p : this.targets(l, radius)) {
                     if (this.hit.add(p.getUUID())) {
                        P.hurtServer(p, l, this.source(l), WAVE_DAMAGE);
                        Vec3 d = p.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
                        if (d.lengthSqr() < 0.001) {
                           d = new Vec3(1.0, 0.0, 0.0);
                        }

                        p.push(d.normalize().scale(3.75).add(0.0, 1.0, 0.0));
                        p.connection.send(new ClientboundSetEntityMotionPacket(p));
                     }
                  }

                  if (this.elapsed > 82) {
                     this.discard();
                  }
               }
            }
         }
      }
   }

   private List<ServerPlayer> targets(ServerLevel l, double radius) {
      return l.players()
         .stream()
         .filter(
            p -> p.isAlive()
               && !p.isCreative()
               && !p.isSpectator()
               && Math.abs(p.getY() - this.getY()) < (this.kind() == 1 ? 8.0 : 4.5)
               && Math.pow(p.getX() - this.getX(), 2.0) + Math.pow(p.getZ() - this.getZ(), 2.0) <= radius * radius
         )
         .toList();
   }

   private void explosion(ServerLevel l, float volume) {
      l.playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, volume, 0.85F);
      l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 0.5, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag o$) {
      ValueOutput o = new ValueOutput(o$, this.registryAccess());
      if (this.target != null) {
         o.putString("Target", this.target.toString());
      }

      o.putInt("Kind", this.kind());
      o.putInt("Age", this.elapsed);
      if (this.owner != null) {
         o.putString("Owner", this.owner.toString());
      }

      Vec3 v = this.origin();
      o.putDouble("OX", v.x);
      o.putDouble("OY", v.y);
      o.putDouble("OZ", v.z);
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag i$) {
      ValueInput i = new ValueInput(i$, this.registryAccess());
      try {
         this.target = UUID.fromString(i.getStringOr("Target", ""));
      } catch (IllegalArgumentException var4) {
      }

      this.entityData.set(KIND, i.getIntOr("Kind", 0));
      this.elapsed = i.getIntOr("Age", 0);
      this.entityData.set(AGE, this.elapsed);

      try {
         this.owner = UUID.fromString(i.getStringOr("Owner", ""));
      } catch (IllegalArgumentException var3) {
      }

      this.entityData
         .set(ORIGIN, new Vector3f((float)i.getDoubleOr("OX", this.getX()), (float)i.getDoubleOr("OY", this.getY()), (float)i.getDoubleOr("OZ", this.getZ())));
      if (this.kind() == 1 && this.elapsed > 0) {
         this.elapsed = 83;
      }
   }
}
