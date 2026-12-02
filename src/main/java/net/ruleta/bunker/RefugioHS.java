package net.ruleta.bunker;

import java.lang.reflect.Method;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * El refugio de Hombrosafío (ar.hombrosafio.RefugeEvent) usado como búnker de los Momentos Reviil: se construye si no hay,
 * su portón hace de puerta y su interior cuenta como "dentro del búnker". Todo por reflexión: sin Hombrosafío no hace nada.
 */
public final class RefugioHS {
   private static final Logger LOG = LoggerFactory.getLogger("ruletafanproject");
   private static Class<?> evento;
   private static boolean buscado;

   private RefugioHS() {
   }

   @Nullable
   private static Class<?> clase() {
      if (!buscado) {
         buscado = true;
         try {
            evento = Class.forName("ar.hombrosafio.RefugeEvent");
         } catch (Throwable e) {
            evento = null;
         }
      }

      return evento;
   }

   public static boolean disponible() {
      return clase() != null;
   }

   private static Object llamar(String nombre, Class<?>[] tipos, Object... args) throws ReflectiveOperationException {
      Method m = clase().getDeclaredMethod(nombre, tipos);
      m.setAccessible(true);
      return m.invoke(null, args);
   }

   /** Esquina de referencia del refugio (o null si todavía no hay). */
   @Nullable
   public static BlockPos origen() {
      if (!disponible()) {
         return null;
      }

      try {
         return (BlockPos)llamar("origin", new Class<?>[0]);
      } catch (ReflectiveOperationException | RuntimeException e) {
         LOG.warn("Refugio de Hombrosafío: no se pudo leer su posición", e);
         return null;
      }
   }

   public static boolean listo() {
      try {
         return disponible() && (Boolean)llamar("ready", new Class<?>[0]);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return false;
      }
   }

   /** Empieza a construir el refugio junto al admin (tiene que estar en el Overworld). true si ya había o se empezó. */
   public static boolean asegurar(ServerPlayer admin) {
      if (!disponible()) {
         return false;
      }

      if (origen() != null) {
         return true;
      }

      if (!admin.level().dimension().equals(Level.OVERWORLD)) {
         return false;
      }

      try {
         CommandSourceStack fuente = admin.createCommandSourceStack();
         llamar("create", new Class<?>[]{CommandSourceStack.class}, fuente);
      } catch (ReflectiveOperationException | RuntimeException e) {
         LOG.warn("Refugio de Hombrosafío: no se pudo construir", e);
      }

      return origen() != null;
   }

   /** El refugio como Bunker de la ruleta, con el marcador (mx, my, mz) justo en la entrada. */
   @Nullable
   public static Bunkers.Bunker comoBunker() {
      BlockPos o = origen();
      if (o == null) {
         return null;
      }

      int x = o.getX();
      int y = o.getY() + 5;
      int z = o.getZ() + 12;
      return new Bunkers.Bunker("Refugio", "minecraft:overworld", x - 48, y - 37, z - 50);
   }

   public static boolean esRefugio(@Nullable Bunkers.Bunker b) {
      Bunkers.Bunker r = b == null ? null : comoBunker();
      return r != null && r.clave().equals(b.clave());
   }

   /** Abre o cierra el portón del refugio (con su animación y sus barreras). */
   public static void puerta(MinecraftServer server, boolean abierta) {
      try {
         llamar("setGate", new Class<?>[]{MinecraftServer.class, boolean.class, boolean.class}, server, !abierta, true);
      } catch (ReflectiveOperationException | RuntimeException e) {
         LOG.warn("Refugio de Hombrosafío: no se pudo mover el portón", e);
      }
   }

   public static boolean dentro(ServerPlayer p) {
      try {
         return disponible() && (Boolean)llamar("isInside", new Class<?>[]{ServerPlayer.class}, p);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return false;
      }
   }
}
