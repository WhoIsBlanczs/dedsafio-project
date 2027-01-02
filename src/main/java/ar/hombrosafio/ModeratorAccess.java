package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.NameAndId;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.auth.AuthManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;

public final class ModeratorAccess {
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path file;
   private static ModeratorAccess.State state = new ModeratorAccess.State();

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register(ModeratorAccess::load);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         state = new ModeratorAccess.State();
         file = null;
      });
      if (FabricLoader.getInstance().isModLoaded("fabric-permissions-api-v0")) {
         LedgerModeratorPermissions.register();
      }
   }

   private static void load(MinecraftServer server) {
      state = new ModeratorAccess.State();
      file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/moderation.json");

      try {
         if (Files.exists(file, new LinkOption[0])) {
            state = (ModeratorAccess.State)JSON.fromJson(Files.readString(file), ModeratorAccess.State.class);
         }

         if (state != null && state.moderators != null && state.mutes != null) {
            if (state.admins == null) {
               state.admins = new LinkedHashMap();
            }
         } else {
            throw new IllegalStateException("Estado de moderación inválido");
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo cargar moderación", e);
      }
   }

   public static boolean hasAdminRank(UUID id) {
      return state.admins != null && state.admins.containsKey(id.toString());
   }

   public static boolean hasAdminRank(ServerPlayer p) {
      return p != null && hasAdminRank(p.getUUID());
   }

   public static boolean isAdmin(Player player) {
      if (player == null) {
         return false;
      }

      if (player instanceof ServerPlayer sp) {
         if (!AuthManager.getInstance().isAuthenticated(sp)) {
            return false;
         } else {
            return hasAdminRank(sp) ? true : SpawnProtection.isOp(sp);
         }
      } else {
         return P.permissions(player).hasPermission(Permissions.COMMANDS_GAMEMASTER);
      }
   }

   public static boolean admin(CommandSourceStack source) {
      return AuthManager.isConsoleSource(source)
         || source.getEntity() instanceof ServerPlayer p
            && AuthManager.getInstance().isAuthenticated(p)
            && (P.permissions(source).hasPermission(Permissions.COMMANDS_GAMEMASTER) || hasAdminRank(p));
   }

   public static boolean moderator(ServerPlayer p) {
      return state.moderators.containsKey(p.getUUID().toString());
   }

   public static boolean allowed(ServerPlayer p) {
      return AuthManager.getInstance().isAuthenticated(p) && (admin(p.createCommandSourceStack()) || moderator(p));
   }

   public static void grant(CommandSourceStack source, ServerPlayer target, boolean grant) {
      grant(source, target, null, grant);
   }

   public static void grant(CommandSourceStack source, ServerPlayer target, String rank, boolean grant) {
      if (!admin(source)) {
         throw new IllegalStateException("Solo un administrador puede cambiar rangos.");
      }

      if (!AuthManager.getInstance().isAuthenticated(target)) {
         throw new IllegalStateException("El jugador debe iniciar sesión.");
      }

      String id = target.getUUID().toString();
      String name = target.getName().getString();
      if (grant) {
         String r = rank == null ? "admin" : rank.toLowerCase(Locale.ROOT).trim();

         boolean isAdminRank = switch (r) {
            case "admin", "administrador" -> true;
            case "moderador", "mod" -> false;
            default -> throw new IllegalArgumentException("Rango desconocido: " + rank + ". Rangos válidos: admin, moderador");
         };
         String rankLabel = isAdminRank ? "admin" : "moderador";
         Map<String, String> targetMap = isAdminRank ? state.admins : state.moderators;
         Map<String, String> otherMap = isAdminRank ? state.moderators : state.admins;
         String prevTarget = (String)targetMap.get(id);
         String prevOther = (String)otherMap.get(id);
         targetMap.put(id, name);
         otherMap.remove(id);

         try {
            save();
         } catch (RuntimeException e) {
            if (prevTarget == null) {
               targetMap.remove(id);
            } else {
               targetMap.put(id, prevTarget);
            }

            if (prevOther != null) {
               otherMap.put(id, prevOther);
            }

            throw e;
         }

         target.level().getServer().getCommands().sendCommands(target);
         source.sendSuccess(() -> Component.literal("Rango " + rankLabel + " otorgado a " + name), false);
         audit(source, "rango dar " + rankLabel + " " + name);
      } else if (rank != null) {
         String r = rank.toLowerCase(Locale.ROOT).trim();

         boolean isAdminRank = switch (r) {
            case "admin", "administrador" -> true;
            case "moderador", "mod" -> false;
            default -> throw new IllegalArgumentException("Rango desconocido: " + rank + ". Rangos válidos: admin, moderador");
         };
         Map<String, String> map = isAdminRank ? state.admins : state.moderators;
         String rankLabel = isAdminRank ? "admin" : "moderador";
         if (!map.containsKey(id)) {
            source.sendFailure(Component.literal(name + " no tiene el rango " + rankLabel + "."));
         } else {
            String previous = (String)map.remove(id);

            try {
               save();
            } catch (RuntimeException e) {
               if (previous != null) {
                  map.put(id, previous);
               }

               throw e;
            }

            target.level().getServer().getCommands().sendCommands(target);
            source.sendSuccess(() -> Component.literal("Rango " + rankLabel + " retirado de " + name), false);
            audit(source, "rango quitar " + rankLabel + " " + name);
         }
      } else {
         boolean hadAdmin = state.admins.containsKey(id);
         boolean hadMod = state.moderators.containsKey(id);
         if (!hadAdmin && !hadMod) {
            source.sendFailure(Component.literal(name + " no tiene ningún rango asignado."));
         } else {
            if (hadAdmin) {
               state.admins.remove(id);
            }

            if (hadMod) {
               state.moderators.remove(id);
            }

            try {
               save();
            } catch (RuntimeException e) {
               if (hadAdmin) {
                  state.admins.put(id, name);
               }

               if (hadMod) {
                  state.moderators.put(id, name);
               }

               throw e;
            }

            target.level().getServer().getCommands().sendCommands(target);
            String removedLabel = hadAdmin && hadMod ? "admin y moderador" : (hadAdmin ? "admin" : "moderador");
            source.sendSuccess(() -> Component.literal("Rango " + removedLabel + " retirado de " + name), false);
            audit(source, "rango quitar " + removedLabel + " " + name);
         }
      }
   }

   public static String list() {
      List<String> sections = new ArrayList();
      if (!state.admins.isEmpty()) {
         sections.add("Administradores: " + String.join(", ", state.admins.values()));
      }

      if (!state.moderators.isEmpty()) {
         sections.add("Moderadores: " + String.join(", ", state.moderators.values()));
      }

      return sections.isEmpty() ? "No hay moderadores ni administradores." : String.join(" | ", sections);
   }

   public static long duration(String text) {
      Matcher m = Pattern.compile("([1-9][0-9]{0,6})([smhd])").matcher(text.toLowerCase(Locale.ROOT));
      if (!m.matches()) {
         throw new IllegalArgumentException("Usá una duración como 30s, 15m, 2h o 7d.");
      }

      long var10000 = Long.parseLong(m.group(1));

      long seconds = var10000 * switch (m.group(2)) {
         case "m" -> 60L;
         case "h" -> 3600L;
         case "d" -> 86400L;
         default -> 1L;
      };
      if (seconds > 31536000L) {
         throw new IllegalArgumentException("Duración máxima: 365 días.");
      } else {
         return seconds * 1000L;
      }
   }

   public static void protectTarget(CommandSourceStack source, NameAndId target) {
      if (admin(source) || source.getEntity() instanceof ServerPlayer p && allowed(p)) {
         if (!admin(source)
            && (
               source.getServer().getPlayerList().isOp(target)
                  || state.moderators.containsKey(target.id().toString())
                  || state.admins.containsKey(target.id().toString())
            )) {
            throw new IllegalStateException("Un moderador no puede sancionar ni editar a otro moderador o administrador.");
         } else if (source.getEntity() instanceof ServerPlayer p && p.getUUID().equals(target.id())) {
            throw new IllegalStateException("No podés sancionarte a vos mismo.");
         }
      } else {
         throw new IllegalStateException("Sin permiso de moderación.");
      }
   }

   public static void mute(CommandSourceStack source, NameAndId target, String duration, String reason) {
      protectTarget(source, target);
      ModeratorAccess.Mute mute = new ModeratorAccess.Mute(System.currentTimeMillis() + duration(duration), reason, source.getTextName());
      ModeratorAccess.Mute old = (ModeratorAccess.Mute)state.mutes.put(target.id().toString(), mute);

      try {
         save();
      } catch (RuntimeException e) {
         if (old == null) {
            state.mutes.remove(target.id().toString());
         } else {
            state.mutes.put(target.id().toString(), old);
         }

         throw e;
      }

      audit(source, "mute " + target.name() + " " + duration + " " + reason);
      source.sendSuccess(() -> Component.literal(target.name() + " silenciado por " + duration + ". Motivo: " + reason), false);
      ServerPlayer p = source.getServer().getPlayerList().getPlayer(target.id());
      if (p != null) {
         p.sendSystemMessage(Component.literal("Estás silenciado por " + duration + ". Motivo: " + reason));
      }
   }

   public static void unmute(CommandSourceStack source, NameAndId target) {
      protectTarget(source, target);
      ModeratorAccess.Mute old = (ModeratorAccess.Mute)state.mutes.remove(target.id().toString());

      try {
         save();
      } catch (RuntimeException e) {
         if (old != null) {
            state.mutes.put(target.id().toString(), old);
         }

         throw e;
      }

      audit(source, "unmute " + target.name());
      source.sendSuccess(() -> Component.literal("Silencio retirado de " + target.name()), false);
   }

   public static boolean muted(ServerPlayer p) {
      ModeratorAccess.Mute mute = (ModeratorAccess.Mute)state.mutes.get(p.getUUID().toString());
      return mute != null && mute.until > System.currentTimeMillis();
   }

   public static boolean allowChat(ServerPlayer p) {
      if (!muted(p)) {
         return true;
      }

      ModeratorAccess.Mute mute = (ModeratorAccess.Mute)state.mutes.get(p.getUUID().toString());
      P.sendOverlayMessage(p, 
         Component.literal("Chat silenciado · quedan " + Math.max(1L, (mute.until - System.currentTimeMillis() + 999L) / 1000L) + " s · " + mute.reason)
      );
      return false;
   }

   public static boolean allowCommand(ServerPlayer p, String input) {
      if (!muted(p)) {
         return true;
      }

      String root = input.stripLeading().replaceFirst("^/", "").split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
      int colon = root.lastIndexOf(58);
      if (colon >= 0) {
         root = root.substring(colon + 1);
      }
      return switch (root) {
         case "ec", "msg", "tell", "w", "me", "say", "teammsg", "tm", "reply", "r", "whisper" -> allowChat(p);
         default -> true;
      };
   }

   public static void audit(CommandSourceStack source, String action) {
      ModerationAudit.action(source, action);
   }

   private static void save() {
      if (file == null) {
         throw new IllegalStateException("Moderación no está disponible.");
      }

      try {
         Files.createDirectories(file.getParent(), new FileAttribute[0]);
         Path temp = file.resolveSibling("moderation.json.tmp");
         Files.writeString(temp, JSON.toJson(state), new OpenOption[0]);

         try {
            Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudieron guardar los permisos de moderación", e);
      }
   }

   private ModeratorAccess() {
   }

   private record Mute(long until, String reason, String by) {
   }

   private static final class State {
      Map<String, String> admins = new LinkedHashMap();
      Map<String, String> moderators = new LinkedHashMap();
      Map<String, ModeratorAccess.Mute> mutes = new LinkedHashMap();
   }
}
