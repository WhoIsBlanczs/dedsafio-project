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
            if (Boolean.getBoolean("ruleta.capturas") && this.tickCount % 40 == 0) System.out.println("AGDBG agujero " + this.position() + " r=" + this.radio() + " jugadores=" + mundo.players().size());
            for (ServerPlayer jugador : mundo.players()) {
               if (!jugador.isSpectator() && !jugador.isCreative() && jugador.isAlive() && !net.ruleta.MomentosBunker.aSalvo(jugador)) {
                  this.atraer(jugador);
               }
            }

            double fuerza = net.ruleta.MomentosBunker.agujerosFuerza();
            if (fuerza > 0.01) {
               this.devorar(mundo, fuerza);
            } else {
               this.comido = -1.0;
            }

            this.moverVolando(mundo);
         }
      }
   }

   /** Radio hasta donde ya se está tragando el terreno (-1 = todavía no empezó). */
   private double comido = -1.0;
   /** Cuánto hay del agujero al suelo de debajo (-1 = sin medir). */
   private double suelo = -1.0;
   /** Bloques que se despegaron del suelo y van volando hacia el agujero. */
   private final java.util.List<Volando> volando = new java.util.ArrayList<>();

   private static final class Volando {
      final net.minecraft.world.entity.item.FallingBlockEntity e;
      final double ang0;
      int edad;

      Volando(net.minecraft.world.entity.item.FallingBlockEntity e, double ang0) {
         this.e = e;
         this.ang0 = ang0;
      }
   }

   /**
    * El agujero se traga lo que tiene alrededor (bloques, mobs y objetos). Empieza flojo con el contador y se va
    * tragando más y más a medida que queda menos tiempo; cuando se acaba, va a tope y agranda la zona poco a poco.
    * El búnker (y el refugio de Micosafío) no se toca.
    */
   private void devorar(ServerLevel mundo, double fuerza) {
      double r0 = this.radio();
      // 0..1: poco al principio del contador, mucho al final
      double f = Math.pow(Math.max(0.0, fuerza), 1.2);
      boolean tope = fuerza >= 1.0;
      // los agujeros flotan alto: el alcance siempre llega al suelo que tienen debajo
      if (this.tickCount % 20 == 0 || this.suelo < 0.0) {
         net.minecraft.core.BlockPos aqui = this.blockPosition();
         if (mundo.isLoaded(aqui)) {
            int h = mundo.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, aqui.getX(), aqui.getZ());
            this.suelo = Math.max(0.0, this.getY() - h);
         }
      }

      double h = Math.max(0.0, this.suelo);

      // this.comido = radio de la mancha de suelo que se come; R = alcance desde el agujero hasta el borde de esa mancha
      if (tope) {
         if (this.comido < r0 * 3.0) {
            this.comido = r0 * 3.0;
         }

         this.comido = Math.min(r0 * 3.0 + 160.0, this.comido + 0.06);
      } else {
         // con el contador la mancha se va agrandando hasta 3 veces el radio cuando se acaba el tiempo
         this.comido = r0 * (0.3 + 2.7 * f);
      }

      double R = Math.sqrt(h * h + this.comido * this.comido) + 2.0;
      double mancha = this.comido + 2.0;
      int presupuesto = tope ? 700 : (int)Math.round(30 + 420 * f);
      int vuelan = tope ? 12 : (int)Math.round(4 + 8 * f);
      net.minecraft.util.RandomSource rnd = this.getRandom();
      net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
      net.minecraft.world.level.block.state.BlockState aire = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
      int comidos = 0;

      for (int i = 0; i < presupuesto * 3 && comidos < presupuesto; i++) {
         if (rnd.nextInt(10) < 7) {
            // la superficie que queda debajo y alrededor: se va pelando el suelo de arriba hacia abajo
            double a = rnd.nextDouble() * Math.PI * 2.0;
            double d = mancha * Math.sqrt(rnd.nextDouble());
            int bx = net.minecraft.util.Mth.floor(this.getX() + Math.cos(a) * d);
            int bz = net.minecraft.util.Mth.floor(this.getZ() + Math.sin(a) * d);
            p.set(bx, this.getY(), bz);
            if (!mundo.isLoaded(p)) {
               continue;
            }

            int top = mundo.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) - 1;
            p.setY(Math.min(top, (int)Math.floor(this.getY())));
            double dy = p.getY() - this.getY();
            if (d * d + dy * dy > R * R) {
               continue;
            }
         } else {
            // punto al azar dentro de la esfera de radio R (más denso cerca del borde que avanza)
            double u = Math.cbrt(0.35 + 0.65 * rnd.nextDouble());
            double th = rnd.nextDouble() * Math.PI * 2.0;
            double cz = rnd.nextDouble() * 2.0 - 1.0;
            double sq = Math.sqrt(1.0 - cz * cz);
            double d = R * u;
            p.set(this.getX() + d * sq * Math.cos(th), this.getY() + d * cz, this.getZ() + d * sq * Math.sin(th));
         }

         if (p.getY() < mundo.getMinY() + 1 || p.getY() >= mundo.getMaxY() || !mundo.isLoaded(p)) {
            continue;
         }

         net.minecraft.world.level.block.state.BlockState st = mundo.getBlockState(p);

         if (st.isAir() || !st.getFluidState().isEmpty() || st.getDestroySpeed(mundo, p) < 0.0F || net.ruleta.bunker.Bunkers.protegido(mundo, p, st)
            || net.ruleta.MomentosBunker.enBunkerProtegido(mundo, p, 3)) {
            continue;
         }

         // los que están a la vista se despegan del suelo y salen volando hacia el agujero
         if (vuelan > 0 && this.volando.size() < 160 && mundo.getBlockState(p.above()).isAir() && (st.isSolidRender() || st.is(net.minecraft.tags.BlockTags.LEAVES))) {
            net.minecraft.world.entity.item.FallingBlockEntity fb = net.minecraft.world.entity.item.FallingBlockEntity.fall(mundo, p.immutable(), st);
            fb.noPhysics = true;
            fb.setNoGravity(true);
            fb.disableDrop();
            fb.dropItem = false;
            fb.setDeltaMovement((rnd.nextDouble() - 0.5) * 0.04, 0.12 + rnd.nextDouble() * 0.08, (rnd.nextDouble() - 0.5) * 0.04);
            fb.needsSync = true;
            this.volando.add(new Volando(fb, rnd.nextDouble() * Math.PI * 2.0));
            mundo.levelEvent(2001, p, net.minecraft.world.level.block.Block.getId(st));
            vuelan--;
            comidos++;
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
         // succiona mobs, animales, objetos y demás entidades de todo su alcance
         net.minecraft.world.phys.AABB caja = this.getBoundingBox().inflate(Math.max(R * 1.3, this.alcance() * 0.7));

         for (Entity e : mundo.getEntities(this, caja, x -> !(x instanceof ServerPlayer) && !(x instanceof AgujeroNegroEntity)
            && !(x instanceof net.minecraft.world.entity.item.FallingBlockEntity) && !(x instanceof net.minecraft.world.entity.Marker)
            && !(x instanceof net.minecraft.world.entity.Display))) {
            if (net.ruleta.MomentosBunker.enBunkerProtegido(mundo, e.blockPosition(), 0) || net.ruleta.MomentosBunker.aSalvo(e)) {
               continue;
            }

            Vec3 hacia = this.position().subtract(e.position());
            double dist = hacia.length();

            if (dist < this.dentro()) {
               e.discard();
            } else {
               double k = tope ? 1.0 : 0.5 + 0.5 * f;
               Vec3 dir = hacia.scale(1.0 / dist);
               Vec3 lado = new Vec3(-dir.z, 0.0, dir.x);
               double fuerzaTiron = k * (0.18 + 1.2 * Math.max(0.0, 1.0 - dist / this.alcance()));
               Vec3 nv = e.getDeltaMovement().scale(0.85).add(dir.scale(fuerzaTiron)).add(lado.scale(fuerzaTiron * 0.35)).add(0.0, 0.04, 0.0);
               if (nv.length() > 2.2) {
                  nv = nv.normalize().scale(2.2);
               }

               e.setDeltaMovement(nv);
               e.fallDistance = 0.0F;
               e.needsSync = true;
            }
         }
      }
   }

   /**
    * Animación de los bloques arrancados: primero se despegan del suelo temblando, luego giran en espiral hacia
    * el agujero cada vez más rápido y desaparecen al llegar al centro.
    */
   private void moverVolando(ServerLevel mundo) {
      java.util.Iterator<Volando> it = this.volando.iterator();

      while (it.hasNext()) {
         Volando v = it.next();
         net.minecraft.world.entity.item.FallingBlockEntity e = v.e;
         v.edad++;

         if (e.isRemoved() || v.edad > 400) {
            e.discard();
            it.remove();
            continue;
         }

         e.time = 1; // que no se borre solo ni intente posarse
         Vec3 hacia = this.position().subtract(e.position());
         double d = hacia.length();

         if (d < Math.max(1.5, this.radio() * 0.25)) {
            if (v.edad % 1 == 0) {
               mundo.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY() + 0.5, e.getZ(), 6, 0.3, 0.3, 0.3, 0.05);
            }

            e.discard();
            it.remove();
            continue;
         }

         Vec3 vel;
         if (v.edad < 14) {
            // se despega: sube despacio y tiembla
            double temblor = 0.06 * Math.sin(v.edad * 2.3 + v.ang0 * 5.0);
            vel = new Vec3(temblor, 0.1 + 0.012 * v.edad, -temblor);
            if (v.edad == 1) {
               mundo.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, e.getX(), e.getY(), e.getZ(), 3, 0.3, 0.05, 0.3, 0.01);
            }
         } else {
            // espiral hacia el centro, cada vez más rápido
            Vec3 dir = hacia.scale(1.0 / d);
            Vec3 lado = new Vec3(-dir.z, 0.0, dir.x);
            double rapidez = Math.min(2.2, 0.25 + (v.edad - 14) * 0.03 + 6.0 / Math.max(4.0, d));
            vel = dir.scale(rapidez).add(lado.scale(rapidez * 0.55)).add(0.0, 0.05 * Math.sin(v.edad * 0.3), 0.0);
         }

         e.setDeltaMovement(vel);
         e.needsSync = true;

         if (v.edad % 4 == 0) {
            mundo.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, e.getX(), e.getY() + 0.5, e.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
         }
      }
   }

   @Override
   public void remove(Entity.RemovalReason razon) {
      for (Volando v : this.volando) {
         v.e.discard();
      }

      this.volando.clear();
      super.remove(razon);
   }

   private void atraer(ServerPlayer jugador) {
      if (MinijuegoAgujero.atrapado(jugador) || MinijuegoAgujero.enRespiro(jugador)) {
         return;
      }

      Vec3 hacia = this.position().subtract(jugador.position().add(0.0, jugador.getBbHeight() * 0.5, 0.0));
      double d = hacia.length();
      double alcance = this.alcance();
      if (!(d > alcance) && !(d < 0.001)) {
         Vec3 dir = hacia.scale(1.0 / d);
         Vec3 v = jugador.getDeltaMovement();
         if (d < this.dentro() + 3.0) {
            // llegó al borde: lo atrapa y empieza el minijuego para escapar
            MinijuegoAgujero.atrapar(jugador, this);
            return;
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
         if (Boolean.getBoolean("ruleta.capturas") && this.tickCount % 20 == 0) System.out.println("AGDBG d=" + d + " v=" + v + " vmax=" + vmax + " pos=" + jugador.position());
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
