package net.ruleta;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.ruleta.agujero.AgujeroPayload;
import net.ruleta.agujero.ComandoAgujero;
import net.ruleta.bunker.Bunkers;
import net.ruleta.compat.EntityTravelToDimensionEvent;
import net.ruleta.compat.SubscribeEvent;
import net.ruleta.meteoritos.MomentoMeteoritos;
import net.ruleta.puerta.PuertaBunkerBloque;
import net.ruleta.tornado.ComandoTornado;
import org.jetbrains.annotations.Nullable;

public final class MomentosBunker {
   private static long encerrados = AjustesJuego.ticks("bunker.cerrado");
   private static final long ESPERA_ECLIPSE = 600L;
   private static final int TOTALIDAD_ECLIPSE = Math.max(5, Math.round(61.0F));
   static final String TEXTO_ECLIPSE_2 = "¡Ha llegado el Eclipse! Deben utilizar linternas para abrirse paso por el mundo. CUIDADO: Herobrine está entre nosotros. NO lo mires a los ojos o te atacará y te hará mucho daño. Puedes apuntarle con la Linterna para que desaparezca.";
   static final String TITULO_ECLIPSE_2 = "Momento Reviil";
   @Nullable
   private static Bunkers.Bunker bunker;
   private static int puerta = -1;
   @Nullable
   private static String activo;
   private static long cierra = -1L;
   /** Cuándo empezó el contador del búnker (para saber cuánto falta). */
   private static long cuentaDesde = -1L;
   private static long abre = -1L;
   private static boolean cerrada;
   private static boolean netherFuera;
   private static long eclipseEn = -1L;
   private static long cierreFinal = -1L;
   @Nullable
   private static Bunkers.Bunker bunkerFinal;
   private static int puertaFinal = -1;
   @Nullable
   private static Boolean puertaPedida;
   private static String eclipseQuien = "";
   private static long tick;
   public static final String SEP = "\u001f";
   private static int pasoEclipse;
   private static boolean eclipseElegido;
   private static boolean eclipseHastaBunker;

   private MomentosBunker() {
   }

   private static boolean esDelBunker(String id) {
      return Momentos.delBunker(id);
   }

   private static boolean bunkerDePhora;

   /**
    * Momento Phora: pone el búnker (el refugio de Micosafío si está, si no el de la Ruleta) y lo marca en el HUD
    * para que todos sepan dónde estar a salvo de los misiles. Devuelve las coordenadas, o null si no se pudo.
    */
   @Nullable
   public static String prepararPhora(MinecraftServer server, @Nullable ServerPlayer admin) {
      if (net.ruleta.bunker.RefugioHS.disponible()) {
         // Con Micosafío el búnker del Phora es su refugio
         Bunkers.Bunker refugio = refugioMicosafio(admin);
         if (refugio != null) {
            bunker = refugio;
            puerta = 0;
         }
      } else if (bunker == null && admin != null) {
         bunker = Bunkers.elegirOConstruir(admin);
         puerta = 0;
      }

      if (bunker == null) {
         return null;
      }

      bunkerDePhora = true;
      Bunkers.mostrarMarcador(server, bunker);
      return "X: " + (int)Math.floor(bunker.mx()) + " // Z: " + (int)Math.floor(bunker.mz());
   }

   /** El refugio de Micosafío como búnker: lo construye si no hay (con el admin o con cualquiera que esté en el Overworld). */
   @Nullable
   private static Bunkers.Bunker refugioMicosafio(@Nullable ServerPlayer admin) {
      Bunkers.Bunker r = net.ruleta.bunker.RefugioHS.comoBunker();
      if (r != null) {
         return r;
      }

      List<ServerPlayer> candidatos = new ArrayList<>();
      if (admin != null) {
         candidatos.add(admin);
         candidatos.addAll(admin.level().getServer().getPlayerList().getPlayers());
      }

      for (ServerPlayer p : candidatos) {
         if (net.ruleta.bunker.RefugioHS.asegurar(p)) {
            r = net.ruleta.bunker.RefugioHS.comoBunker();
            if (r != null) {
               return r;
            }
         }
      }

      return null;
   }

   public static void terminarPhora(MinecraftServer server) {
      if (bunkerDePhora && activo == null) {
         Bunkers.mostrarMarcador(server, null);
      }

      bunkerDePhora = false;
   }

   /**
    * Agujeros Negros: cuánto se están tragando el terreno, de 0 (recién empieza el contador) a 1 (se acabó el
    * tiempo y el búnker está cerrado). Sube a medida que queda menos tiempo.
    */
   public static double agujerosFuerza() {
      if (!"bunker_agujeros".equals(activo)) {
         return 0.0;
      }

      if (cerrada) {
         return 1.0;
      }

      if (cuentaDesde < 0L || cierra <= cuentaDesde) {
         return 0.0;
      }

      return Math.max(0.0, Math.min(1.0, (double)(tick - cuentaDesde) / (double)(cierra - cuentaDesde)));
   }

   /** Un jugador (o mob) está a salvo dentro del búnker o del refugio de Micosafío. */
   public static boolean aSalvo(net.minecraft.world.entity.Entity e) {
      if (e instanceof ServerPlayer p && net.ruleta.bunker.RefugioHS.dentro(p)) {
         return true;
      }

      return e.level() instanceof net.minecraft.server.level.ServerLevel nivel
         && (Bunkers.interiorDe(nivel, e.blockPosition()) != null || Bunkers.interiorDe(nivel, BlockPos.containing(e.getEyePosition())) != null);
   }

   /** Agujeros Negros: se acabó el contador y el búnker está cerrado, los agujeros empiezan a tragarse todo. */
   public static boolean agujerosDevorando() {
      return "bunker_agujeros".equals(activo) && cerrada;
   }

   /** ¿Está el punto dentro del búnker del momento (o del refugio de Micosafío)? Lo que esté ahí no se lo traga nada. */
   public static boolean enBunkerProtegido(Level nivel, BlockPos p, int margen) {
      for (Bunkers.Bunker b : new Bunkers.Bunker[]{bunker, net.ruleta.bunker.RefugioHS.comoBunker()}) {
         if (b != null && nivel.dimension().identifier().toString().equals(b.dimension())
            && p.getX() >= b.ex() - margen && p.getX() <= b.ex() + Bunkers.SX + margen
            && p.getY() >= b.ey() - margen && p.getY() <= b.ey() + Bunkers.SY + margen
            && p.getZ() >= b.ez() - margen && p.getZ() <= b.ez() + Bunkers.SZ + margen) {
            return true;
         }
      }

      return false;
   }

   @Nullable
   public static double[] centro() {
      return bunker == null ? null : new double[]{bunker.mx(), bunker.mz()};
   }

   private static boolean usaBunker(String id) {
      return esDelBunker(id) || "eclipse".equals(id);
   }

   private static String base(String extra) {
      int i = extra.indexOf("\u001f");
      return i < 0 ? extra : extra.substring(0, i);
   }

   static String mensajeEclipse(int i) {
      String[] p = MomentosReviil.extra("eclipse").split("\u001f", -1);
      return i + 1 < p.length && !p[i + 1].isBlank() ? p[i + 1].trim() : Momentos.ECLIPSE_TEXTOS[i];
   }

   private static String bunkerElegido(String id) {
      String e = base(MomentosReviil.extra(id));
      if ("eclipse".equals(id)) {
         String[] p = e.split(";", -1);
         return p.length >= 6 ? p[5] : "";
      } else {
         return e;
      }
   }

   private static int[] tiemposEclipse() {
      int[] r = new int[]{
         AjustesJuego.entero("eclipse.espera1"),
         AjustesJuego.entero("eclipse.espera2"),
         AjustesJuego.entero("eclipse.espera3"),
         AjustesJuego.entero("bunker.contador"),
         AjustesJuego.entero("bunker.cerrado")
      };
      String[] p = base(MomentosReviil.extra("eclipse")).split(";", -1);

      for (int i = 0; i < 5 && i < p.length; i++) {
         try {
            int v = Integer.parseInt(p[i].trim());
            if (v > 0) {
               r[i] = Math.min(86400, v);
            }
         } catch (NumberFormatException var4) {
         }
      }

      return r;
   }

   @Nullable
   static String preparar(ServerPlayer admin, Iterable<String> elegidos) {
      eclipseQuien = admin.getGameProfile().name();
      String quien = null;

      for (String id : elegidos) {
         if (usaBunker(id)) {
            quien = id;
         }
      }

      if (quien == null) {
         return null;
      }

      if (net.ruleta.bunker.RefugioHS.disponible()) {
         // Con Micosafío el búnker SIEMPRE es su refugio (nunca el búnker de Eón)
         Bunkers.Bunker refugio = refugioMicosafio(admin);
         if (refugio == null) {
            admin.sendSystemMessage(Component.literal("No se pudo preparar el refugio de Micosafío (hace falta un jugador en el Overworld)."));
            return "?";
         }

         bunker = refugio;
         puerta = 0;
         return "X: " + (int)Math.floor(bunker.mx()) + " // Z: " + (int)Math.floor(bunker.mz());
      }

      if (bunker == null || activo == null) {
         Bunkers.Bunker elegido = Bunkers.porClave(admin.level().getServer(), bunkerElegido(quien));
         if (elegido == null && net.ruleta.bunker.RefugioHS.asegurar(admin)) {
            // Con Micosafío el búnker es su refugio (se construye si no hay)
            bunker = net.ruleta.bunker.RefugioHS.comoBunker();
            puerta = 0;
         } else {
            bunker = elegido != null ? elegido : Bunkers.elegirOConstruir(admin);
            puerta = admin.getRandom().nextInt(Bunkers.PUERTAS.length);
         }
      }

      if (bunker == null) {
         admin.sendSystemMessage(Component.literal("No se pudo preparar el bunker."));
         return "?";
      } else {
         return "X: " + (int)Math.floor(bunker.mx()) + " // Z: " + (int)Math.floor(bunker.mz());
      }
   }

   public static String conCoordenadas(String texto) {
      if (texto != null && texto.contains("{bunker}")) {
         String c = bunker == null ? "?" : "X: " + (int)Math.floor(bunker.mx()) + " // Z: " + (int)Math.floor(bunker.mz());
         return texto.replace("{bunker}", c);
      } else {
         return texto;
      }
   }

   static void empezar(MinecraftServer server, String id, int segundos, int segundosCerrada) {
      if ("eclipse".equals(id)) {
         int[] t = tiemposEclipse();
         pasoEclipse = 2;
         eclipseEn = tick + t[0] * 20L;
      } else if (esDelBunker(id) && bunker != null) {
         activo = id;
         encerrados = segundosCerrada > 0 ? segundosCerrada * 20L : AjustesJuego.ticks("bunker.cerrado");
         cierreFinal = -1L;
         Bunkers.mostrarMarcador(server, bunker);
         cierra = tick + (segundos > 0 ? segundos : AjustesJuego.entero("bunker.contador")) * 20L;
         cuentaDesde = tick;
         abre = -1L;
         cerrada = false;
         ponerPuerta(server, true);
         if ("bunker_agujeros".equals(id)) {
            netherFuera = true;
            ComandoAgujero.cielo(server, true);
            agujeros(server);
         }

         if ("bunker_meteoritos".equals(id)) {
            MomentoMeteoritos.empezarLluvia(server);
         }

         if ("bunker_meteoritos_tornados".equals(id)) {
            ComandoTornado.momentoTornados(server);
            RedJuego.enviarATodos(server, new ReviilPayload("reviil_activo", 3, Component.empty(), Component.empty()));
         }
      }
   }

   /** Para el comando /bunker: mueve la puerta del búnker que está en uso. */
   public static boolean puertaManual(MinecraftServer server, boolean abierta) {
      if (bunker == null) {
         return false;
      }

      ponerPuerta(server, abierta);
      return true;
   }

   private static void ponerPuerta(MinecraftServer server, boolean abierta) {
      puertaPedida = abierta;
      intentarPuerta(server, bunker, puerta);
   }

   private static void intentarPuerta(MinecraftServer server, @Nullable Bunkers.Bunker b, int i) {
      if (puertaPedida != null && b != null && net.ruleta.bunker.RefugioHS.esRefugio(b)) {
         net.ruleta.bunker.RefugioHS.puerta(server, puertaPedida);
         puertaPedida = null;
         return;
      }

      if (puertaPedida != null && b != null && i >= 0) {
         ServerLevel nivel = Bunkers.nivel(server, b);
         if (nivel != null && PuertaBunkerBloque.ponerPuerta(nivel, Bunkers.puerta(b, i), puertaPedida)) {
            puertaPedida = null;
         }
      }
   }

   private static void agujeros(MinecraftServer server) {
      ServerLevel mundo = server.overworld();
      List<ServerPlayer> jugadores = new ArrayList<>();

      for (ServerPlayer p : mundo.players()) {
         if (!p.isSpectator()) {
            jugadores.add(p);
         }
      }

      List<Vec3> posiciones = new ArrayList<>();

      for (ServerPlayer p : jugadores) {
         posiciones.add(p.position());
      }

      if (!posiciones.isEmpty()) {
         ComandoAgujero.quitarLejos(server, posiciones, AjustesJuego.entero("agujeros.olvidar"));
      }

      Vec3 centro = bunker == null ? null : new Vec3(bunker.mx(), bunker.ey(), bunker.mz());
      float radioBase = AjustesJuego.decimal("agujeros.radio");
      int maxAg = Math.max(AjustesJuego.entero("agujeros.min"), AjustesJuego.entero("agujeros.max"));
      int cuantos = Math.max(AjustesJuego.entero("agujeros.min"), Math.min(maxAg, jugadores.size() * AjustesJuego.entero("agujeros.por_jugador")));
      double lejos = AjustesJuego.entero("agujeros.lejos_bunker");
      double separacion = AjustesJuego.entero("agujeros.separacion");
      double capaMin = AjustesJuego.entero("agujeros.capa_min");
      int probMed = AjustesJuego.entero("agujeros.prob_mediano");
      int probGig = AjustesJuego.entero("agujeros.prob_gigante");
      List<AgujeroPayload.Agujero> puestos = ComandoAgujero.existentes();
      RandomSource rnd = mundo.getRandom();
      int faltan = cuantos - puestos.size();

      for (int intento = 0; intento < Math.max(1, faltan) * 40 && faltan > 0; intento++) {
         int dado = rnd.nextInt(100);
         float radio = dado < probGig
            ? radioBase * AjustesJuego.decimal("agujeros.gigante")
            : (dado < probGig + probMed ? radioBase * AjustesJuego.decimal("agujeros.mediano") : radioBase);
         radio *= ComandoAgujero.ESCALA;
         Vec3 base;
         if (!jugadores.isEmpty()) {
            ServerPlayer p = jugadores.get(rnd.nextInt(jugadores.size()));
            base = p.position();
         } else {
            base = Vec3.atCenterOf(net.ruleta.compat.Compat.spawnMundo(mundo));
         }

         double ang = rnd.nextDouble() * Math.PI * 2.0;
         double d = 80.0 + rnd.nextDouble() * 320.0;
         double x = base.x + Math.cos(ang) * d;
         double z = base.z + Math.sin(ang) * d;
         if (centro == null || !(Math.hypot(x - centro.x, z - centro.z) < lejos + radio)) {
            boolean junto = false;

            for (AgujeroPayload.Agujero otro : puestos) {
               junto |= Math.hypot(x - otro.pos().x, z - otro.pos().z) < separacion + radio + otro.radio();
            }

            if (!junto) {
               int suelo = superficie(mundo, (int)Math.floor(x), (int)Math.floor(z));
               Vec3 sitio = new Vec3(x, Math.max(suelo + radio * 2.2 + 6.0, capaMin + radio * 2.2), z);
               ComandoAgujero.crearAgujero(mundo, sitio, radio);
               puestos = ComandoAgujero.existentes();
               faltan = cuantos - puestos.size();
            }
         }
      }

      // como mínimo un agujero cerca de cada jugador (los que están en el búnker o el refugio no cuentan)
      for (ServerPlayer p : jugadores) {
         if (p.isCreative() || aSalvo(p)) {
            continue;
         }

         boolean tiene = false;
         for (AgujeroPayload.Agujero otro : ComandoAgujero.existentes()) {
            tiene |= Math.hypot(p.getX() - otro.pos().x, p.getZ() - otro.pos().z) < 90.0 + otro.radio();
         }

         if (tiene) {
            continue;
         }

         float radio = radioBase * ComandoAgujero.ESCALA;
         for (int intento = 0; intento < 24; intento++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double d = radio + 22.0 + rnd.nextDouble() * 25.0;
            double x = p.getX() + Math.cos(ang) * d;
            double z = p.getZ() + Math.sin(ang) * d;
            if (centro != null && Math.hypot(x - centro.x, z - centro.z) < Math.min(lejos, 120.0) + radio) {
               continue;
            }

            int suelo = superficie(mundo, (int)Math.floor(x), (int)Math.floor(z));
            Vec3 sitio = new Vec3(x, Math.max(suelo, (int)p.getY()) + radio * 1.4 + 10.0, z);
            ComandoAgujero.crearAgujero(mundo, sitio, radio);
            break;
         }
      }
   }

   private static int superficie(ServerLevel mundo, int x, int z) {
      mundo.getChunk(x >> 4, z >> 4);
      MutableBlockPos p = new MutableBlockPos(x, mundo.getMaxY() - 1, z);

      while (p.getY() > mundo.getMinY()) {
         BlockState s = mundo.getBlockState(p);
         if (!s.isAir() && s.isSolid() && !s.is(BlockTags.LEAVES)) {
            return p.getY() + 1;
         }

         p.move(0, -1, 0);
      }

      return mundo.getSeaLevel();
   }

   static void tick(MinecraftServer server) {
      tick++;
      eclipse(server);
      if (puertaPedida != null) {
         if (activo != null) {
            intentarPuerta(server, bunker, puerta);
         } else {
            intentarPuerta(server, bunkerFinal, puertaFinal);
         }
      }

      if (activo == null) {
         despues(server);
      } else {
         if (!cerrada && tick >= cierra) {
            cerrada = true;
            abre = tick + encerrados;
            ponerPuerta(server, false);
         }

         if (cerrada && tick >= abre) {
            terminar(server);
         } else {
            if ("bunker_agujeros".equals(activo) && tick % (Math.max(2, AjustesJuego.entero("agujeros.reponer")) * 20L) == 0L) {
               agujeros(server);
            }

            if ("bunker_meteoritos_tornados".equals(activo) && tick % (Math.max(2, AjustesJuego.entero("tornado.momento_reponer")) * 20L) == 0L) {
               ComandoTornado.momentoTornados(server);
            }

            long cada = Math.max(1, AjustesJuego.entero("dano.bunker_intervalo")) * 20L;
            if (cerrada && tick % cada == 0L) {
               float dano = AjustesJuego.decimal("dano.bunker") * 2.0F;

               for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) {
                  if (p.isAlive() && !p.isCreative() && !p.isSpectator() && !dentro(p)) {
                     p.setInvulnerableTime(0);
                     if ("bunker_rayo".equals(activo)) {
                        p.hurt(Ruleta.fuenteLetal(p, "ruleta.rayo", " murió por el Rayo mortal de Reviil"), dano);
                        if (AjustesJuego.bool("rayo.activo") && p.getRandom().nextInt(100) < AjustesJuego.entero("rayo.prob")) {
                           rayo(p);
                        }
                     } else if ("bunker_meteoritos".equals(activo)) {
                        p.hurt(Ruleta.fuenteLetal(p, "ruleta.meteoritos", " murió por la Lluvia de Meteoritos de Reviil"), dano);
                     } else if ("bunker_meteoritos_tornados".equals(activo)) {
                        p.hurt(Ruleta.fuenteLetal(p, "ruleta.meteoritos_tornados", " murió por los Tornados de Reviil"), dano);
                     } else {
                        p.hurt(Ruleta.fuenteLetal(p, "ruleta.agujero", " fue absorbido por los Agujeros Negros de Reviil"), dano);
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean usa(Bunkers.Bunker b) {
      return b == null
         ? false
         : bunker != null && bunker.clave().equals(b.clave()) || bunkerFinal != null && cierreFinal >= 0L && bunkerFinal.clave().equals(b.clave());
   }

   public static boolean gestionaPuerta(Level nivel, BlockPos origen) {
      Bunkers.Bunker b = null;
      int i = -1;
      if (activo != null && !cerrada) {
         b = bunker;
         i = puerta;
      } else if (activo == null && cierreFinal >= 0L) {
         b = bunkerFinal;
         i = puertaFinal;
      }

      return b != null && i >= 0 && nivel.dimension().identifier().toString().equals(b.dimension()) && Bunkers.puerta(b, i).equals(origen);
   }

   private static boolean dentro(ServerPlayer p) {
      return net.ruleta.bunker.RefugioHS.dentro(p) || Bunkers.interiorDe(p.level(), p.blockPosition()) != null
         || Bunkers.interiorDe(p.level(), BlockPos.containing(p.getEyePosition())) != null;
   }

   private static void rayo(ServerPlayer p) {
      ServerLevel nivel = p.level();
      LightningBolt r = (LightningBolt)net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(nivel, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
      if (r != null) {
         double x = p.getX() + (p.getRandom().nextDouble() - 0.5) * 2.0 * AjustesJuego.entero("rayo.radio");
         double z = p.getZ() + (p.getRandom().nextDouble() - 0.5) * 2.0 * AjustesJuego.entero("rayo.radio");
         int y = nivel.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(x), (int)Math.floor(z));
         r.snapTo(x, y, z);
         r.setVisualOnly(true);
         nivel.addFreshEntity(r);
      }
   }

   static void terminar(MinecraftServer server) {
      String era = activo;
      if (era != null) {
         ponerPuerta(server, true);
      }

      acabarEclipse(server);
      if ("bunker_meteoritos".equals(era)) {
         MomentoMeteoritos.terminar(server);
      }

      if ("bunker_meteoritos_tornados".equals(era)) {
         ComandoTornado.pararTodo(server);
      }

      if ("bunker_agujeros".equals(era)) {
         ComandoAgujero.quitarTodos(server);
         ComandoAgujero.cielo(server, false);
      }

      if (era != null) {
         bunkerFinal = bunker;
         puertaFinal = puerta;
         cierreFinal = tick + AjustesJuego.ticks("bunker.final_abierto");
         Bunkers.mostrarMarcador(server, null);
      }

      activo = null;
      cerrada = false;
      cierra = -1L;
      abre = -1L;
      netherFuera = false;
      bunker = null;
      puerta = -1;
      if (era != null) {
         MomentosReviil.terminarUno(server, era);
         if (!eclipseElegido && MomentosReviil.nadaEnEfecto() && MomentoReviil.enMarcha()) {
            MomentoReviil.terminar(server);
         }
      }

      if (eclipseElegido) {
         eclipseElegido = false;
         MomentosReviil.terminarUno(server, "eclipse");
         MomentoReviil.terminar(server);
      }
   }

   private static void despues(MinecraftServer server) {
      if (cierreFinal >= 0L) {
         if (tick < cierreFinal) {
            return;
         }

         cierreFinal = -1L;
         if (!net.ruleta.bunker.RefugioHS.esRefugio(bunkerFinal)) {
            puertaPedida = false;
            intentarPuerta(server, bunkerFinal, puertaFinal);
         }
      }

      if (tick % 40L == 0L && AjustesJuego.bool("bunker.expulsar")) {
         for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) {
            if (p.isAlive() && !p.isCreative() && !p.isSpectator()) {
               Bunkers.Bunker b = Bunkers.interiorDe(p.level(), p.blockPosition());
               if (b != null) {
                  Bunkers.sacar(p, b);
               }
            }
         }
      }
   }

   private static void acabarEclipse(MinecraftServer server) {
      if (eclipseHastaBunker) {
         eclipseHastaBunker = false;
         ComandoEclipse.terminarMomento(server);
      }
   }

   private static void avisarSiguiente(MinecraftServer server, int segundos) {
      RedJuego.enviarATodos(server, new ReviilPayload("temporizador", segundos, Component.empty(), Component.empty()));
   }

   private static void eclipse(MinecraftServer server) {
      if (eclipseEn >= 0L && tick >= eclipseEn && !Mensajes.ocupado()) {
         eclipseEn = -1L;
         int paso = pasoEclipse;
         int[] t = tiemposEclipse();
         String quien = eclipseQuien;
         String titulo = "Momento Reviil";
         String texto = mensajeEclipse(paso - 1);
         Runnable alSalir;
         if (paso == 2) {
            alSalir = () -> {
               pasoEclipse = 3;
               eclipseEn = tick + t[1] * 20L;
            };
         } else if (paso == 3) {
            alSalir = () -> {
               ComandoEclipse.empezarMomento(server, 86400);
               eclipseHastaBunker = true;
               pasoEclipse = 4;
               eclipseEn = tick + t[2] * 20L;
            };
         } else {
            texto = conCoordenadas(texto);
            alSalir = () -> {
               pasoEclipse = 0;
               if (bunker != null) {
                  activo = "bunker_rayo";
                  encerrados = t[4] * 20L;
                  cierreFinal = -1L;
                  Bunkers.mostrarMarcador(server, bunker);
                  cierra = tick + t[3] * 20L;
                  abre = -1L;
                  cerrada = false;
                  ponerPuerta(server, true);
                  avisarSiguiente(server, t[3]);
                  eclipseElegido = true;
               } else {
                  acabarEclipse(server);
                  MomentosReviil.terminarUno(server, "eclipse");
                  MomentoReviil.terminar(server);
               }
            };
         }

         Ruleta.girar(server, RuletaColor.ROJO, quien, false);
         Mensajes.programar(RuletaColor.ROJO, quien, titulo, texto, -1, null, null, alSalir, false);
      }
   }

   static void alTerminarReviil(MinecraftServer server) {
      eclipseEn = -1L;
      pasoEclipse = 0;
      eclipseElegido = false;
      acabarEclipse(server);
      if (activo != null) {
         terminar(server);
      }
   }

   @SubscribeEvent
   public static void alViajar(EntityTravelToDimensionEvent e) {
      if (netherFuera && e.getDimension() == Level.NETHER) {
         e.setCanceled(true);
         if (e.getEntity() instanceof ServerPlayer p) {
            net.ruleta.compat.Compat.mensaje(p, Component.literal("El Nether ha sido desactivado."), true);
         }
      }
   }

   public static void alApagar(MinecraftServer servidor) {
      bunkerFinal = null;
      puertaFinal = -1;
      cierreFinal = -1L;
      puertaPedida = null;
      bunker = null;
      puerta = -1;
      activo = null;
      cerrada = false;
      netherFuera = false;
      eclipseEn = -1L;
      pasoEclipse = 0;
      eclipseHastaBunker = false;
      eclipseElegido = false;
   }
}
