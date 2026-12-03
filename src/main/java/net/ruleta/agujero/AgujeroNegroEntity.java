package net.ruleta.agujero;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.ruleta.AjustesJuego;
import net.ruleta.Ruleta;

public class AgujeroNegroEntity extends Entity {
   public static final float RADIO_DEFECTO = 15.0F;
   public static final float RADIO_MIN = 1.0F;
   public static final float RADIO_MAX = 64.0F;
   private static final EntityDataAccessor<Float> RADIO = SynchedEntityData.defineId(AgujeroNegroEntity.class, EntityDataSerializers.FLOAT);
   private static final double VELOCIDAD_MAX = 1.4;
   private static final float DANO = 5.0F;

   public AgujeroNegroEntity(EntityType<?> tipo, Level nivel) {
      super(tipo, nivel);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData(Builder builder) {
      builder.define(RADIO, 15.0F);
   }

   public double radio() {
      return ((Float)this.entityData.get(RADIO)).floatValue();
   }

   public void fijarRadio(float r) {
      this.entityData.set(RADIO, Mth.clamp(r, 1.0F, 400.0F));
   }

   private double dentro() {
      return this.radio() + 1.5;
   }

   private double alcance() {
      // el alcance crece con el agujero (100 bloques para el tamaño 15 de antes)
      return 100.0 * Math.max(1.0, this.radio() / 15.0);
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      if (this.level() instanceof ServerLevel mundo) {
         if (!ComandoAgujero.vivo(this.getUUID())) {
            this.discard();
         } else {
            for (ServerPlayer jugador : mundo.players()) {
               if (!jugador.isSpectator() && !jugador.isCreative() && jugador.isAlive()) {
                  this.atraer(jugador);
               }
            }

            if (net.ruleta.MomentosBunker.agujerosDevorando()) {
               this.devorar(mundo);
            } else {
               this.comido = -1.0;
            }
         }
      }
   }

   /** Radio hasta donde ya se está tragando el terreno (-1 = todavía no empezó). */
   private double comido = -1.0;

   /**
    * Se acabó el tiempo del Momento: el agujero se traga lo que tiene alrededor (bloques, mobs y objetos) y
    * va agrandando la zona poco a poco. El búnker (y el refugio de Micosafío) no se toca.
    */
   private void devorar(ServerLevel mundo) {
      double r0 = this.radio();

      if (this.comido < 0.0) {
         this.comido = r0 * 0.6;
      }

      double tope = Math.min(r0 * 3.0, r0 + 160.0);
      this.comido = Math.min(tope, this.comido + 0.06);
      double R = this.comido;
      net.minecraft.util.RandomSource rnd = this.getRandom();
      net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
      net.minecraft.world.level.block.state.BlockState aire = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
      int comidos = 0;

      for (int i = 0; i < 900 && comidos < 450; i++) {
         // punto al azar dentro de la esfera de radio R (más denso cerca del borde que avanza)
         double u = Math.cbrt(0.35 + 0.65 * rnd.nextDouble());
         double th = rnd.nextDouble() * Math.PI * 2.0;
         double cz = rnd.nextDouble() * 2.0 - 1.0;
         double sq = Math.sqrt(1.0 - cz * cz);
         double d = R * u;
         p.set(this.getX() + d * sq * Math.cos(th), this.getY() + d * cz, this.getZ() + d * sq * Math.sin(th));

         if (p.getY() < mundo.getMinY() + 1 || p.getY() >= mundo.getMaxY() || !mundo.isLoaded(p)) {
            continue;
         }

         net.minecraft.world.level.block.state.BlockState st = mundo.getBlockState(p);

         if (st.isAir() || st.getDestroySpeed(mundo, p) < 0.0F || net.ruleta.bunker.Bunkers.protegido(mundo, p, st)
            || net.ruleta.MomentosBunker.enBunkerProtegido(mundo, p, 3)) {
            continue;
         }

         if (comidos % 25 == 0) {
            mundo.levelEvent(2001, p, net.minecraft.world.level.block.Block.getId(st));
         }

         mundo.setBlock(p, aire, 2);
         comidos++;
      }

      // mobs, objetos y demás entidades (los jugadores ya los atrae arriba)
      if (this.tickCount % 2 == 0) {
         net.minecraft.world.phys.AABB caja = this.getBoundingBox().inflate(R * 1.3);

         for (Entity e : mundo.getEntities(this, caja, x -> !(x instanceof ServerPlayer) && !(x instanceof AgujeroNegroEntity))) {
            if (net.ruleta.MomentosBunker.enBunkerProtegido(mundo, e.blockPosition(), 0)) {
               continue;
            }

            Vec3 hacia = this.position().subtract(e.position());
            double dist = hacia.length();

            if (dist < this.dentro()) {
               e.discard();
            } else {
               e.setDeltaMovement(e.getDeltaMovement().scale(0.8).add(hacia.scale(Math.min(1.2, 6.0 / dist) / dist)));
               e.needsSync = true;
            }
         }
      }
   }

   private void atraer(ServerPlayer jugador) {
      Vec3 hacia = this.position().subtract(jugador.position().add(0.0, jugador.getBbHeight() * 0.5, 0.0));
      double d = hacia.length();
      double alcance = this.alcance();
      if (!(d > alcance) && !(d < 0.001)) {
         Vec3 dir = hacia.scale(1.0 / d);
         Vec3 v = jugador.getDeltaMovement();
         if (d < this.dentro()) {
            v = v.scale(0.6).add(dir.scale(0.08));
            if (this.tickCount % (20 * Math.max(1, AjustesJuego.entero("agujeros.intervalo"))) == 0) {
               jugador.setInvulnerableTime(0);
               jugador.hurt(
                  Ruleta.fuenteLetalPublica(jugador, "ruleta.agujero", " fue absorbido por un Agujero Negro de Reviil"),
                  AjustesJuego.decimal("agujeros.dano") * 2.0F
               );
            }
         } else {
            double k = 1.0 - d / alcance;
            v = v.add(dir.scale(0.03 + 0.17 * Math.pow(k, 1.3)));
         }

         double vmax = AjustesJuego.valor("agujeros.velocidad");
         if (v.length() > vmax) {
            v = v.normalize().scale(vmax);
         }

         jugador.setDeltaMovement(v);
         jugador.needsSync = true;
         jugador.fallDistance = 0.0F;
      }
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource fuente, float cantidad) {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double distancia) {
      return true;
   }

   protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
      if (!Float.isNaN(tag.getFloatOr("Radio", Float.NaN))) {
         this.fijarRadio(tag.getFloatOr("Radio", 0.0F));
      }
   }

   protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
      tag.putFloat("Radio", (float)this.radio());
   }
}
