package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import net.minecraft.world.level.GameRules;
import ar.hombrosafio.gulag.Gulag.Arena;
import ar.hombrosafio.gulag.GulagData.Entrant;
import ar.hombrosafio.gulag.GulagPillarsRound.Elimination;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ColiseoGulag {
   public static final String NOMBRE = "Todos contra todos en el coliseo";
   public static final String MAPA = "coliseo";
   static final int X = 10496;
   static final int Z = 8192;
   static final int SUELO = 100;
   static final int PUESTOS = 30;
   static final int MIRAR = 6000;
   static final int PONER = 1200;
   static final double RX = 24.0;
   static final double RZ = 19.0;
   private static final Arena ARENA = new Arena("Todos contra todos en el coliseo", 10496.5, 115.0, 8192.5, 60, "Una vida · ganan los últimos en pie");
   private static ServerLevel dueno;
   private static boolean lista;
   private static boolean obra;
   private static int cursor;
   private static int chunk;
   private static int ultimoAviso;
   private static Boolean regenAntes;
   private static ServerLevel regenNivel;
   private static int ancho;
   private static int alto;
   private static int largo;
   private static int cx;
   private static int cy;
   private static int cz;
   private static byte[] celdas;
   private static BlockState[] paleta;
   private static boolean[] conecta;
   private static int[][] puestos;

   private ColiseoGulag() {
   }

   public static boolean activo() {
      GulagData var0 = Gulag.data();
      return var0 != null && var0.pillars && "coliseo".equals(var0.pillarsMap);
   }

   public static boolean enJuego() {
      GulagData var0 = Gulag.data();
      return var0 != null && var0.active && var0.pillarsRunning && activo();
   }

   static String preparar(boolean var0) {
      Gulag.newPillars(var0);
      GulagData var1 = Gulag.data();
      var1.pillarsMap = "coliseo";
      var1.pillarsKillPoints = 0;
      var1.pillarsWinPoints = 0;
      lista = false;
      obra = false;
      Gulag.save();
      return "Todos contra todos en el coliseo: preparado para " + (var0 ? "todos" : "los muertos") + ". Ahora abrilo para construirlo.";
   }

   static String iniciar(int var0, int var1) {
      if (!activo()) {
         throw new IllegalArgumentException("Primero prepará el coliseo y abrilo.");
      }

      try {
         Gulag.startPillars(1, var0, var1);
      } catch (IllegalArgumentException var4) {
         String var3 = String.valueOf(var4.getMessage());
         throw new IllegalArgumentException(
            var3.contains("/gulag pilares nuevo") ? "Primero prepará el coliseo y abrilo; esperá a que termine de construirse." : var3
         );
      }

      return "Combate iniciado: " + (var0 == 1 ? "gana el último en pie." : "ganan los últimos " + var0 + " en pie.");
   }

   private static void lee() {
      if (celdas == null) {
         try {
            InputStream var0 = ColiseoGulag.class.getResourceAsStream("/gulag/coliseo.bin");

            try {
               DataInputStream var1 = new DataInputStream(new ByteArrayInputStream(new GZIPInputStream(var0).readAllBytes()));
               ancho = var1.readShort();
               alto = var1.readShort();
               largo = var1.readShort();
               cx = var1.readShort();
               cy = var1.readShort();
               cz = var1.readShort();
               int var2 = var1.readUnsignedByte();
               BlockState[] var3 = new BlockState[var2];
               boolean[] var4 = new boolean[var2];

               for (int var5 = 0; var5 < var2; var5++) {
                  String var6 = var1.readUTF();
                  var3[var5] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), var6, false).blockState();
                  var4[var5] = var6.contains("iron_bars") || var6.contains("_wall[");
               }

               byte[] var11 = var1.readNBytes(ancho * alto * largo);
               int[][] var12 = new int[var1.readUnsignedByte()][];

               for (int var7 = 0; var7 < var12.length; var7++) {
                  var12[var7] = new int[]{var1.readByte(), var1.readByte()};
               }

               paleta = var3;
               conecta = var4;
               puestos = var12;
               celdas = var11;
            } catch (Throwable var9) {
               if (var0 != null) {
                  try {
                     var0.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (var0 != null) {
               var0.close();
            }
         } catch (Exception var10) {
            throw new IllegalStateException("No se pudo leer el mapa del coliseo", var10);
         }
      }
   }

   static Arena arena(Arena var0) {
      return activo() ? ARENA : var0;
   }

   static boolean ready(ServerLevel var0) {
      if (dueno != var0) {
         dueno = var0;
         lista = false;
         obra = false;
      }

      return lista;
   }

   static void invalidate() {
      lista = false;
      obra = false;
      cursor = 0;
      chunk = 0;
   }

   static void prepare(ServerLevel var0) {
      if (!ready(var0) && !obra) {
         lee();
         cursor = 0;
         chunk = 0;
         obra = true;
      }
   }

   static int progress() {
      return lista ? 100 : (celdas == null ? 0 : Math.min(99, cursor * 100 / celdas.length));
   }

   static void buildTick(ServerLevel var0) {
      if (!ready(var0) && obra) {
         int var1 = 10496 - cx;
         int var2 = 8192 - cz;
         int var3 = var1 >> 4;
         int var4 = var2 >> 4;
         int var5 = (var1 + ancho - 1 >> 4) - var3 + 1;
         int var6 = (var2 + largo - 1 >> 4) - var4 + 1;
         if (chunk < var5 * var6) {
            var0.getChunk(var3 + chunk % var5, var4 + chunk / var5);
            chunk++;
         } else {
            int var7 = 6000;
            int var8 = 1200;

            while (cursor < celdas.length && var7-- > 0 && var8 > 0) {
               int var9 = cursor++;
               int var10 = celdas[var9] & 255;
               BlockPos var11 = new BlockPos(var1 + var9 % ancho, 100 - cy + var9 / (ancho * largo), var2 + var9 / ancho % largo);
               BlockState var12 = var0.getBlockState(var11);
               BlockState var13 = paleta[var10];
               if (!var12.equals(var13) && (!conecta[var10] || var12.getBlock() != var13.getBlock())) {
                  var0.setBlock(var11, var13, 2);
                  var8--;
               }
            }

            if (cursor >= celdas.length) {
               lista = true;
               obra = false;
            }
         }
      }
   }

   static List<Vec3> spawns() {
      lee();
      ArrayList var0 = new ArrayList();
      int var1 = Gulag.data().pillarsRoster.size() <= 30 ? 30 : puestos.length;

      for (int var2 = 0; var2 < var1; var2++) {
         var0.add(new Vec3(10496 + puestos[var2][0] + 0.5, 101.0, 8192 + puestos[var2][1] + 0.5));
      }

      return var0;
   }

   static Vec3 observer() {
      return new Vec3(10496.5, 115.0, 8192.5);
   }

   private static boolean dentro(double var0, double var2, double var4) {
      double var6 = var0 / (24.0 + var4);
      double var8 = var2 / (19.0 + var4);
      return var6 * var6 + var8 * var8 <= 1.0;
   }

   static boolean outside(Vec3 var0) {
      return !dentro(var0.x - 10496.0 - 0.5, var0.z - 8192.0 - 0.5, 3.0) || var0.y < 99.0 || var0.y > 116.0;
   }

   static boolean editable(BlockPos var0) {
      return dentro(var0.getX() - 10496, var0.getZ() - 8192, 0.0) && var0.getY() > 100 && var0.getY() <= 108;
   }

   static boolean romper(BlockPos var0) {
      return ColiseoRomper.si(dueno, var0);
   }

   static void cleanup(ServerLevel var0) {
      AABB var1 = new AABB(10446.0, 90.0, 8146.0, 10547.0, 160.0, 8239.0);

      for (Entity var3 : new ArrayList<>(var0.getEntities((Entity)null, var1, var0x -> !(var0x instanceof Player)))) {
         var3.discard();
      }
   }

   static int tope() {
      return activo() ? Math.max(1, Gulag.data().pillarsWinners) : 1;
   }

   static long cuenta(long var0) {
      ultimoAviso = 0;
      return activo() ? 3000000000L : var0;
   }

   static void kit(Inventory var0, int var1, ItemStack var2) {
      if (activo() && var0.player instanceof ServerPlayer var3) {
         var3.setItemSlot(EquipmentSlot.HEAD, pila("iron_helmet", 1));
         var3.setItemSlot(EquipmentSlot.CHEST, pila("iron_chestplate", 1));
         var3.setItemSlot(EquipmentSlot.LEGS, pila("iron_leggings", 1));
         var3.setItemSlot(EquipmentSlot.FEET, pila("iron_boots", 1));
         var0.setItem(0, pila("iron_sword", 1));
         var0.setItem(1, pila("iron_axe", 1));
         var0.setItem(2, pila("fishing_rod", 1));
         var0.setItem(3, pila("golden_apple", 8));
         var0.setItem(4, pila("lava_bucket", 1));
         var0.setItem(5, pila("water_bucket", 1));
         var0.setItem(6, pila("cobweb", 8));
         P.setSelectedSlot(var0, 0);
         var3.getFoodData().setFoodLevel(20);
         var3.getFoodData().setSaturation(5.0F);
         regeneracion((ServerLevel)var3.level());
      } else {
         var0.setItem(var1, var2);
      }
   }

   private static ItemStack pila(String var0, int var1) {
      return new ItemStack((Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.parse("minecraft:" + var0)), var1);
   }

   private static void regeneracion(ServerLevel var0) {
      if (regenAntes == null) {
         regenAntes = var0.getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
         regenNivel = var0;
         if (!regenAntes) {
            var0.getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(true, var0.getServer());
         }
      }
   }

   static void cerrar(MinecraftServer var0) {
      if (regenAntes != null) {
         if (!regenAntes && var0 != null && regenNivel.getServer() == var0) {
            regenNivel.getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, var0);
         }

         regenAntes = null;
         regenNivel = null;
      }
   }

   static int segundos(GulagPillarsRound var0, long var1) {
      int var3 = var0.segundosNormal(var1);
      if (activo()) {
         int var4 = var0.started(var1) ? -1 : var3;
         if (var4 != ultimoAviso) {
            ultimoAviso = var4;

            for (UUID var6 : var0.alive) {
               ServerPlayer var7 = jugador(var6);
               if (var7 != null) {
                  titulo(var7, var4 < 0 ? "§c§l¡PELEA!" : "§6§l" + var4, var4 < 0 ? "§fUna sola vida" : "§fPreparate");
                  var7.level()
                     .playSound(
                        null, var7.blockPosition(), var4 < 0 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.0F
                     );
               }
            }
         }
      }

      return var3;
   }

   static Elimination eliminar(GulagPillarsRound var0, UUID var1, long var2) {
      Elimination var4 = var0.eliminarNormal(var1, var2);
      if (activo() && var4.removed()) {
         GulagData var5 = Gulag.data();

         for (UUID var7 : var0.alive) {
            Entrant var8 = (Entrant)var5.entrants.get(var7.toString());
            if (var8 != null) {
               var8.points++;
            }
         }

         Entrant var10 = (Entrant)var5.entrants.get(var1.toString());
         Entrant var11 = var4.killer() == null ? null : (Entrant)var5.entrants.get(var4.killer().toString());
         String var12 = var10 == null ? "Alguien" : var10.name;
         int var9 = var0.alive.size();
         di(
            (var11 == null ? var12 + " quedó eliminado" : var11.name + " eliminó a " + var12)
               + ". "
               + (var9 == 1 ? "Queda 1 en pie." : "Quedan " + var9 + " en pie.")
         );
      }

      return var4;
   }

   static void fin(GulagPillarsRound var0) {
      if (activo() && var0 != null && var0.alive.size() <= tope()) {
         for (UUID var2 : var0.alive) {
            ServerPlayer var3 = jugador(var2);
            if (var3 != null) {
               titulo(var3, "§6§l¡SOBREVIVISTE!", "§fGanaste en el coliseo");
            }
         }
      }
   }

   private static MinecraftServer servidor() {
      return dueno == null ? null : dueno.getServer();
   }

   private static ServerPlayer jugador(UUID var0) {
      MinecraftServer var1 = servidor();
      return var1 == null ? null : var1.getPlayerList().getPlayer(var0);
   }

   private static void titulo(ServerPlayer var0, String var1, String var2) {
      var0.connection.send(new ClientboundSetTitlesAnimationPacket(0, 25, 10));
      var0.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(var2)));
      var0.connection.send(new ClientboundSetTitleTextPacket(Component.literal(var1)));
   }

   private static void di(String var0) {
      MinecraftServer var1 = servidor();
      if (var1 != null) {
         var1.getPlayerList().broadcastSystemMessage(Component.literal("§6[Coliseo] §f" + var0), false);
      }
   }

   static String prefijo(String var0) {
      return activo() ? "§6[Coliseo] §f" : var0;
   }

   static String texto(String var0) {
      if (!activo() || var0 == null) {
         return var0;
      } else if (var0.startsWith("Preparando Pilares")) {
         return "Construyendo el coliseo. Entrarán todos cuando esté listo.";
      } else if (var0.startsWith("Pilares · ronda")) {
         int var1 = tope();
         return "¡Todos contra todos en el coliseo! Una sola vida: "
            + (var1 == 1 ? "gana el último en pie." : "ganan los últimos " + var1 + " en pie.")
            + " Empieza en 3 segundos.";
      } else {
         return !var0.contains(" eliminó a ") && !var0.contains(" ganó la ronda") && !var0.startsWith("Ronda terminada")
            ? var0.replace("Ganadores de Pilares: ", "Últimos en pie del coliseo: ")
            : null;
      }
   }

   static String sobre(String var0) {
      if (!activo() || var0 == null) {
         return var0;
      } else {
         return var0.startsWith("Inscripto:")
            ? "El coliseo ya empezó: esta la mirás como espectador."
            : var0.replace("Volvés a jugar en la siguiente ronda.", "Quedás de espectador hasta el final.");
      }
   }

   static String etiqueta() {
      GulagData var0 = Gulag.data();
      return "Coliseo · " + (tope() == 1 ? "gana 1" : "ganan " + tope());
   }

   static String estado(String var0) {
      return activo() ? var0.replace("Pilares · coliseo", "Todos contra todos en el coliseo") : var0;
   }
}
