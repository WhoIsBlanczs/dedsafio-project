package net.ruleta.compat;

import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Ayudantes para métodos de 1.21.1 que ya no existen o cambiaron de forma en 26.3. */
public final class Compat {
   private Compat() {
   }

   public static Permission nivel(int n) {
      return switch (n) {
         case 0, 1 -> Permissions.COMMANDS_MODERATOR;
         case 2 -> Permissions.COMMANDS_GAMEMASTER;
         case 3 -> Permissions.COMMANDS_ADMIN;
         default -> Permissions.COMMANDS_OWNER;
      };
   }

   public static boolean permiso(CommandSourceStack s, int n) {
      return n <= 0 || s.permissions().hasPermission(nivel(n));
   }

   public static boolean permiso(Entity e, int n) {
      if (n <= 0) return true;
      if (e instanceof ServerPlayer sp) return sp.permissions().hasPermission(nivel(n));
      return e instanceof Player p && p.permissions().hasPermission(nivel(n));
   }

   public static void mensaje(Player p, Component c, boolean barra) {
      if (barra) {
         p.sendOverlayMessage(c);
      } else {
         p.sendSystemMessage(c);
      }
   }

   public static BlockPos respawnPos(ServerPlayer p) {
      ServerPlayer.RespawnConfig c = p.getRespawnConfig();
      return c == null ? null : c.respawnData().pos();
   }

   public static ResourceKey<Level> respawnDim(ServerPlayer p) {
      ServerPlayer.RespawnConfig c = p.getRespawnConfig();
      return c == null ? Level.OVERWORLD : c.respawnData().dimension();
   }

   public static float respawnAngulo(ServerPlayer p) {
      ServerPlayer.RespawnConfig c = p.getRespawnConfig();
      return c == null ? 0.0F : c.respawnData().yaw();
   }

   public static boolean respawnForzado(ServerPlayer p) {
      ServerPlayer.RespawnConfig c = p.getRespawnConfig();
      return c != null && c.forced();
   }

   public static BlockPos spawnMundo(ServerLevel l) {
      return l.getRespawnData().pos();
   }

   public static float anguloSpawnMundo(ServerLevel l) {
      return l.getRespawnData().yaw();
   }

   public static net.minecraft.server.permissions.PermissionSet permisos(int n) {
      return switch (n) {
         case 0 -> net.minecraft.server.permissions.LevelBasedPermissionSet.ALL;
         case 1 -> net.minecraft.server.permissions.LevelBasedPermissionSet.MODERATOR;
         case 2 -> net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER;
         case 3 -> net.minecraft.server.permissions.LevelBasedPermissionSet.ADMIN;
         default -> net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER;
      };
   }

   /** El constructor viejo de 9 argumentos de CommandSourceStack. */
   public static CommandSourceStack fuente(net.minecraft.commands.CommandSource src, net.minecraft.world.phys.Vec3 pos, net.minecraft.world.phys.Vec2 rot,
         ServerLevel nivel, int permiso, String nombre, Component mostrado, net.minecraft.server.MinecraftServer servidor, Entity entidad) {
      return new CommandSourceStack(src, pos, rot, nivel, permisos(permiso), servidor, entidad);
   }


   public static java.util.List<net.minecraft.world.item.ItemStack> armadura(net.minecraft.world.entity.LivingEntity e) {
      java.util.List<net.minecraft.world.item.ItemStack> l = new java.util.ArrayList<>();
      for (net.minecraft.world.entity.EquipmentSlot s : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.FEET, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.HEAD}) {
         l.add(e.getItemBySlot(s));
      }
      return l;
   }

   public static boolean teleport(Entity e, ServerLevel l, double x, double y, double z, float yaw, float pitch) {
      return e.teleportTo(l, x, y, z, Set.of(), yaw, pitch, true);
   }

   /** Creeper cargado (en 1.21.1 se hacía con el NBT "powered"). */
   public static void cargarCreeper(net.minecraft.world.entity.monster.Creeper c) {
      try {
         java.lang.reflect.Field f = net.minecraft.world.entity.monster.Creeper.class.getDeclaredField("DATA_IS_POWERED");
         f.setAccessible(true);
         @SuppressWarnings("unchecked")
         net.minecraft.network.syncher.EntityDataAccessor<Boolean> a = (net.minecraft.network.syncher.EntityDataAccessor<Boolean>)f.get(null);
         c.getEntityData().set(a, true);
      } catch (ReflectiveOperationException e) {
         net.ruleta.Ruleta.LOG.warn("No se pudo cargar el creeper", e);
      }
   }

   public static float horaDelDia(net.minecraft.server.level.ServerLevel l) {
      double d = net.minecraft.util.Mth.frac(Reloj.hora(l.getServer()) / 24000.0 - 0.25);
      double e = 0.5 - Math.cos(d * Math.PI) / 2.0;
      return (float)(d * 2.0 + e) / 3.0F;
   }

   public static void clima(net.minecraft.server.level.ServerLevel l, int despejado, int lluvia, boolean lloviendo, boolean tormenta) {
      net.minecraft.world.level.saveddata.WeatherData c = l.getWeatherData();
      c.setClearWeatherTime(despejado);
      c.setRainTime(lluvia);
      c.setThunderTime(lluvia);
      c.setRaining(lloviendo);
      c.setThundering(tormenta);
   }

   /** Manda al cliente la velocidad nueva (a los jugadores hay que mandársela con un paquete). */
   public static void sync(net.minecraft.world.entity.Entity e) {
      e.needsSync = true;
      e.syncVelocity = true;
      if (e instanceof net.minecraft.server.level.ServerPlayer p && p.connection != null) {
         p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
      }
   }
}
