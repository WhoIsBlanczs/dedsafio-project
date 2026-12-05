package net.ruleta.agujero;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.ruleta.Ruleta;
import net.ruleta.Servidor;

/**
 * Minijuego para escapar de un agujero negro: cuando te atrapa, aparece una tecla en pantalla y hay que
 * pulsarla 15 veces antes de que se acabe el tiempo. Si lo consigues te escupe lejos; si no, te traga.
 */
public final class MinijuegoAgujero {
   public static final int VECES = 15;
   private static final int TIEMPO = 10 * 20;
   private static final int RESPIRO = 7 * 20;
   /** Teclas que no hacen nada por defecto en Minecraft (sin W A S D, E, Q, T, F, L, P...). */
   private static final int[] TECLAS = {'R', 'G', 'H', 'J', 'K', 'Z', 'X', 'C', 'V', 'B', 'N', 'M', 'U', 'Y', 'I', 'O'};
   private static final Map<UUID, Atrapado> ATRAPADOS = new HashMap<>();
   private static final Map<UUID, Long> RESPIROS = new HashMap<>();
   private static long tick;

   private MinijuegoAgujero() {
   }

   private static final class Atrapado {
      final AgujeroNegroEntity agujero;
      final int tecla;
      final long desde;
      final double angulo;
      int veces;

      Atrapado(AgujeroNegroEntity agujero, int tecla, long desde, double angulo) {
         this.agujero = agujero;
         this.tecla = tecla;
         this.desde = desde;
         this.angulo = angulo;
      }
   }

   public static boolean atrapado(ServerPlayer p) {
      return ATRAPADOS.containsKey(p.getUUID());
   }

   /** Recién escapado: el agujero lo deja en paz unos segundos para que pueda huir. */
   public static boolean enRespiro(ServerPlayer p) {
      Long hasta = RESPIROS.get(p.getUUID());
      return hasta != null && hasta > tick;
   }

   static void atrapar(ServerPlayer p, AgujeroNegroEntity agujero) {
      if (atrapado(p) || enRespiro(p)) {
         return;
      }

      int tecla = TECLAS[p.getRandom().nextInt(TECLAS.length)];
      Vec3 rel = p.position().subtract(agujero.position());
      ATRAPADOS.put(p.getUUID(), new Atrapado(agujero, tecla, tick, Math.atan2(rel.z, rel.x)));
      JsonObject j = new JsonObject();
      j.addProperty("estado", "inicio");
      j.addProperty("tecla", tecla);
      j.addProperty("veces", 0);
      j.addProperty("necesita", VECES);
      j.addProperty("ticks", TIEMPO);
      Servidor.enviarA(p, "agujero_qte", j);
      p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.0F, 0.6F);
   }

   /** El cliente avisa de que pulsó una tecla. */
   public static void tecla(ServerPlayer p, String texto) {
      Atrapado a = ATRAPADOS.get(p.getUUID());
      if (a == null) {
         return;
      }

      int t;
      try {
         t = JsonParser.parseString(texto).getAsJsonObject().get("tecla").getAsInt();
      } catch (Exception e) {
         return;
      }

      if (t != a.tecla) {
         return;
      }

      a.veces++;
      if (a.veces >= VECES) {
         escapar(p, a);
         return;
      }

      JsonObject j = new JsonObject();
      j.addProperty("estado", "cuenta");
      j.addProperty("veces", a.veces);
      Servidor.enviarA(p, "agujero_qte", j);
   }

   private static void escapar(ServerPlayer p, Atrapado a) {
      ATRAPADOS.remove(p.getUUID());
      RESPIROS.put(p.getUUID(), tick + RESPIRO);
      Vec3 fuera = p.position().subtract(a.agujero.position());
      fuera = fuera.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : fuera.normalize();
      p.setDeltaMovement(fuera.x * 2.6, 0.9, fuera.z * 2.6);
      net.ruleta.compat.Compat.sync(p);
      p.fallDistance = 0.0F;
      if (p.level() instanceof ServerLevel nivel) {
         nivel.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.6, 0.8, 0.6, 0.3);
      }

      p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.4F);
      fin(p, true);
   }

   private static void fin(ServerPlayer p, boolean ok) {
      JsonObject j = new JsonObject();
      j.addProperty("estado", "fin");
      j.addProperty("ok", ok);
      Servidor.enviarA(p, "agujero_qte", j);
   }

   public static void alTick(MinecraftServer server) {
      tick++;
      if (tick % 200L == 0L) {
         RESPIROS.values().removeIf(v -> v < tick);
      }

      Iterator<Map.Entry<UUID, Atrapado>> it = ATRAPADOS.entrySet().iterator();
      while (it.hasNext()) {
         Map.Entry<UUID, Atrapado> e = it.next();
         Atrapado a = e.getValue();
         ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
         if (p == null || !p.isAlive() || p.isCreative() || p.isSpectator()) {
            it.remove();
            continue;
         }

         if (a.agujero.isRemoved() || p.level() != a.agujero.level()) {
            it.remove();
            fin(p, true);
            continue;
         }

         if (tick - a.desde >= TIEMPO) {
            // no llegó: el agujero se lo traga
            it.remove();
            fin(p, false);
            p.setInvulnerableTime(0);
            p.hurt(Ruleta.fuenteLetalPublica(p, "ruleta.agujero", " fue absorbido por un Agujero Negro de Reviil"), 1000.0F);
            continue;
         }

         // lo mantiene girando pegado al borde del agujero mientras forcejea
         double r = a.agujero.radio() + 2.5;
         double ang = a.angulo + (tick - a.desde) * 0.05;
         double tira = 1.0 - (double)a.veces / VECES;
         double rr = r * (0.75 + 0.25 * (1.0 - tira));
         Vec3 sitio = a.agujero.position().add(Math.cos(ang) * rr, -0.8 + Math.sin((tick - a.desde) * 0.2) * 0.4, Math.sin(ang) * rr);
         Vec3 v = sitio.subtract(p.position()).scale(0.35);
         p.setDeltaMovement(v);
         net.ruleta.compat.Compat.sync(p);
         p.fallDistance = 0.0F;
         if ((tick - a.desde) % 4L == 0L && p.level() instanceof ServerLevel nivel) {
            nivel.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.4, 0.6, 0.4, 0.4);
         }
      }
   }

   public static void alSalir(ServerPlayer p) {
      ATRAPADOS.remove(p.getUUID());
   }
}
