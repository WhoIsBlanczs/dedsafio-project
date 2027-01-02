package ar.hombrosafio.auth;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.NameAndId;
import ar.hombrosafio.RedRouletteAccess;
import ar.hombrosafio.mixin.CommandSourceStackAccessor;
import ar.hombrosafio.mixin.EntityAirAccessor;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.rcon.RconConsoleSource;
import net.minecraft.world.phys.Vec3;

public final class AuthManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final SecureRandom RANDOM = new SecureRandom();
   private static final AuthManager INSTANCE = new AuthManager();
   public static final int LOGIN_TIMEOUT_TICKS = 1200;
   public static final int MAX_FAILED_ATTEMPTS = 3;
   private volatile MinecraftServer server;
   private Path savePath;
   private final Map<String, AuthAccount> accounts = new LinkedHashMap();
   private final Map<UUID, ServerPlayer> authenticatedPlayers = new ConcurrentHashMap();
   private final Map<UUID, ServerPlayer> activeConnections = new ConcurrentHashMap();
   private final Map<UUID, Integer> unauthenticatedTicks = new ConcurrentHashMap();
   private final Map<UUID, Integer> failedAttempts = new ConcurrentHashMap();
   private final Map<UUID, AuthManager.FrozenSpot> spawnPositions = new ConcurrentHashMap();
   private ServerPlayer restoring;

   private AuthManager() {
   }

   public static AuthManager getInstance() {
      return INSTANCE;
   }

   public synchronized Optional<UUID> registeredIdentity(String username) {
      AuthAccount account = (AuthAccount)this.accounts.get(username.toLowerCase(Locale.ROOT));
      return account == null ? Optional.empty() : Optional.of(UUID.fromString(account.uuid));
   }

   public void init(MinecraftServer server, Path savePath) {
      this.server = server;
      this.savePath = savePath;
      this.accounts.clear();
      this.authenticatedPlayers.clear();
      this.activeConnections.clear();
      this.unauthenticatedTicks.clear();
      this.failedAttempts.clear();
      this.spawnPositions.clear();
      this.load();
   }

   public synchronized void load() {
      if (this.savePath != null && Files.exists(this.savePath, new LinkOption[0])) {
         try {
            String json = Files.readString(this.savePath);
            AuthManager.StorageData data = (AuthManager.StorageData)GSON.fromJson(json, AuthManager.StorageData.class);
            this.accounts.clear();
            if (data != null && data.accounts != null) {
               for (Entry<String, AuthAccount> entry : data.accounts.entrySet()) {
                  this.accounts.put(((String)entry.getKey()).toLowerCase(Locale.ROOT), (AuthAccount)entry.getValue());
               }
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudieron cargar las cuentas; se preservó el archivo y se detuvo la carga de acceso", e);
         }
      }
   }

   public synchronized void save() {
      if (this.savePath != null) {
         try {
            AuthManager.StorageData data = new AuthManager.StorageData();
            data.accounts = new LinkedHashMap(this.accounts);
            if (this.savePath.getParent() != null) {
               Files.createDirectories(this.savePath.getParent(), new FileAttribute[0]);
            }

            Path temp = this.savePath.resolveSibling(this.savePath.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(data), new OpenOption[0]);

            try {
               Files.move(temp, this.savePath, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, this.savePath, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (IOException e) {
            System.err.println("[Micosafio Auth] Error al guardar cuentas: " + e.getMessage());
         }
      }
   }

   public boolean isAuthActive() {
      return requiresAuthentication(this.server);
   }

   public static boolean requiresAuthentication(MinecraftServer candidate) {
      return candidate instanceof DedicatedServer && !candidate.usesAuthentication();
   }

   public boolean isAuthenticated(UUID uuid) {
      if (!this.isAuthActive()) {
         return true;
      }

      ServerPlayer connection = (ServerPlayer)this.authenticatedPlayers.get(uuid);
      return connection != null && this.activeConnections.get(uuid) == connection && this.server.getPlayerList().getPlayer(uuid) == connection;
   }

   public boolean isAuthenticated(ServerPlayer player) {
      return !requiresAuthentication(player.level().getServer())
         ? true
         : this.activeConnections.get(player.getUUID()) == player && this.authenticatedPlayers.get(player.getUUID()) == player;
   }

   public void beginConnection(ServerPlayer player) {
      if (requiresAuthentication(player.level().getServer())) {
         UUID uuid = player.getUUID();
         this.activeConnections.put(uuid, player);
         this.authenticatedPlayers.remove(uuid);
         this.unauthenticatedTicks.put(uuid, 0);
         this.failedAttempts.remove(uuid);
         this.spawnPositions.remove(uuid);
      }
   }

   public boolean restoring(ServerPlayer player) {
      return this.restoring == player;
   }

   public synchronized void transferConnection(ServerPlayer previous, ServerPlayer current) {
      UUID uuid = previous.getUUID();
      if (this.activeConnections.get(uuid) == previous) {
         this.activeConnections.put(uuid, current);
         if (this.authenticatedPlayers.get(uuid) == previous) {
            this.authenticatedPlayers.put(uuid, current);
         }
      }
   }

   public static boolean isEntryCommand(String input) {
      String command = input.strip();
      if (command.startsWith("/")) {
         command = command.substring(1).stripLeading();
      }

      int end = 0;

      while (end < command.length() && !Character.isWhitespace(command.charAt(end))) {
         end++;
      }

      String root = command.substring(0, end);
      return root.equals("login") || root.equals("register");
   }

   public boolean mayRunCommand(ServerPlayer player, String input) {
      return this.isAuthenticated(player) || isEntryCommand(input);
   }

   public void prompt(ServerPlayer player) {
      P.sendOverlayMessage(player, Component.literal("Iniciá sesión con /login o /register antes de jugar.").withStyle(ChatFormatting.RED));
   }

   private boolean protectedOperatorName(ServerPlayer player) {
      MinecraftServer srv = player.level().getServer();
      return srv.getPlayerList().isOp(P.nameAndId(player))
         || srv.getPlayerList()
            .getOps()
            .getEntries()
            .stream()
            .anyMatch(entry -> entry.getUser() != null && ((NameAndId)entry.getUser()).name().equalsIgnoreCase(player.getName().getString()));
   }

   private void authenticated(ServerPlayer player) {
      UUID uuid = player.getUUID();
      this.authenticatedPlayers.put(uuid, player);
      this.unauthenticatedTicks.remove(uuid);
      this.failedAttempts.remove(uuid);
      player.setAirSupply(player.getMaxAirSupply());
      showFullAir(player);
      this.syncClientPermissions(player);
      RedRouletteAccess.authenticated(player);
   }

   public static boolean isConsoleSource(CommandSourceStack source) {
      CommandSource origin = ((CommandSourceStackAccessor)source).hs$source();
      return source.getEntity() == null && (origin == source.getServer() || origin instanceof RconConsoleSource);
   }

   private void requireCurrentConnection(ServerPlayer player) {
      if (this.activeConnections.get(player.getUUID()) != player || player.level().getServer().getPlayerList().getPlayer(player.getUUID()) != player) {
         throw new IllegalStateException("Esta conexión ya no está activa.");
      }
   }

   private void syncClientPermissions(ServerPlayer player) {
      MinecraftServer srv = player.level().getServer();
      PermissionLevel level = this.isAuthenticated(player) ? srv.getProfilePermissions(P.nameAndId(player)).level() : PermissionLevel.ALL;

      byte event = switch (level) {
         case ALL -> 24;
         case MODERATORS -> 25;
         case GAMEMASTERS -> 26;
         case ADMINS -> 27;
         case OWNERS -> 28;
         default -> throw new MatchException(null, null);
      };
      player.connection.send(new ClientboundEntityEventPacket(player, event));
      srv.getCommands().sendCommands(player);
   }

   public boolean isRegistered(String username) {
      return username == null ? false : this.accounts.containsKey(username.toLowerCase(Locale.ROOT));
   }

   public void onPlayerJoin(ServerPlayer player) {
      if (this.isAuthActive()) {
         UUID uuid = player.getUUID();
         String username = player.getName().getString();
         if (this.activeConnections.get(uuid) != player) {
            this.beginConnection(player);
         }

         this.spawnPositions.put(uuid, AuthManager.FrozenSpot.of(player));
         AuthAccount account = (AuthAccount)this.accounts.get(username.toLowerCase(Locale.ROOT));
         this.unauthenticatedTicks.put(uuid, 0);
         this.failedAttempts.put(uuid, 0);
         this.syncClientPermissions(player);
         if (account == null && this.protectedOperatorName(player)) {
            player.sendSystemMessage(
               Component.literal("Esta cuenta de operador necesita acceso preparado desde la consola del servidor.").withStyle(ChatFormatting.RED)
            );
         } else if (account != null) {
            player.sendSystemMessage(
               Component.literal(
                  "\n§6━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n§e[Seguridad] Este servidor es No-Premium.\n§fPor favor iniciá sesión con:\n§a/login <contraseña>\n§6━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
               )
            );
         } else {
            player.sendSystemMessage(
               Component.literal(
                  "\n§6━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n§e[Seguridad] Este servidor es No-Premium.\n§fPor favor registrate con:\n§a/register <contraseña> <repetir_contraseña>\n§6━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
               )
            );
         }
      }
   }

   public void onPlayerLeave(ServerPlayer player) {
      UUID uuid = player.getUUID();
      this.authenticatedPlayers.remove(uuid, player);
      if (this.activeConnections.remove(uuid, player)) {
         this.unauthenticatedTicks.remove(uuid);
         this.failedAttempts.remove(uuid);
         this.spawnPositions.remove(uuid);
      }
   }

   public static void showFullAir(ServerPlayer player) {
      player.connection
         .send(new ClientboundSetEntityDataPacket(player.getId(), List.of(DataValue.create(EntityAirAccessor.hs$airSupplyId(), player.getMaxAirSupply()))));
   }

   public void tick(MinecraftServer server) {
      if (this.isAuthActive() && !this.unauthenticatedTicks.isEmpty()) {
         for (Entry<UUID, Integer> entry : new HashMap(this.unauthenticatedTicks).entrySet()) {
            UUID uuid = (UUID)entry.getKey();
            int ticks = (Integer)entry.getValue() + 1;
            this.unauthenticatedTicks.put(uuid, ticks);
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
               this.unauthenticatedTicks.remove(uuid);
            } else {
               AuthManager.FrozenSpot spot = (AuthManager.FrozenSpot)this.spawnPositions.get(uuid);
               if (spot != null && ticks > 5) {
                  double dx = player.getX() - spot.pos().x;
                  double dz = player.getZ() - spot.pos().z;
                  if (player.level() != spot.level() || dx * dx + dz * dz > 0.1) {
                     this.restoring = player;

                     try {
                        P.teleportTo(player, spot.level(), spot.pos().x, spot.pos().y, spot.pos().z, Set.of(), spot.yaw(), spot.pitch(), true);
                     } finally {
                        this.restoring = null;
                     }

                     player.fallDistance = (float)(0.0);
                  }
               }

               if (ticks % 10 == 0) {
                  showFullAir(player);
               }

               if (ticks % 100 == 0) {
                  boolean reg = this.isRegistered(player.getName().getString());
                  if (reg) {
                     P.sendOverlayMessage(player, Component.literal("Iniciá sesión con /login <contraseña>.").withStyle(ChatFormatting.YELLOW));
                  } else {
                     P.sendOverlayMessage(player, Component.literal("Registrate con /register <contraseña> <repetir>.").withStyle(ChatFormatting.YELLOW));
                  }
               }

               if (ticks >= 1200) {
                  player.connection.disconnect(Component.literal("§c[Seguridad] Tiempo de inicio de sesión expirado."));
                  this.unauthenticatedTicks.remove(uuid);
               }
            }
         }
      }
   }

   public synchronized void register(ServerPlayer player, String pass1, String pass2) {
      this.requireCurrentConnection(player);
      UUID uuid = player.getUUID();
      if (this.isAuthenticated(player)) {
         throw new IllegalStateException("Ya has iniciado sesión.");
      }

      String username = player.getName().getString().toLowerCase(Locale.ROOT);
      if (this.protectedOperatorName(player)) {
         throw new IllegalStateException("Una cuenta de operador no puede registrarse desde el juego. Usá la consola del servidor para preparar su acceso.");
      }

      if (this.accounts.containsKey(username)) {
         throw new IllegalStateException("Esta cuenta ya está registrada. Usá /login <contraseña>.");
      }

      if (!pass1.equals(pass2)) {
         throw new IllegalArgumentException("Las contraseñas no coinciden.");
      }

      if (pass1.length() >= 4 && pass1.length() <= 32) {
         String salt = generateSalt();
         String hash = hashPassword(pass1, salt);
         String ip = player.getIpAddress();
         AuthAccount account = new AuthAccount(username, uuid.toString(), salt, hash, ip);
         this.accounts.put(username, account);
         this.save();
         this.authenticated(player);
         P.sendOverlayMessage(player, Component.literal("Cuenta registrada. Ya podés jugar.").withStyle(ChatFormatting.GREEN));
      } else {
         throw new IllegalArgumentException("La contraseña debe tener entre 4 y 32 caracteres.");
      }
   }

   public synchronized void login(ServerPlayer player, String password) {
      this.requireCurrentConnection(player);
      UUID uuid = player.getUUID();
      if (this.isAuthenticated(player)) {
         throw new IllegalStateException("Ya has iniciado sesión.");
      }

      String username = player.getName().getString().toLowerCase(Locale.ROOT);
      AuthAccount account = (AuthAccount)this.accounts.get(username);
      if (account == null) {
         throw new IllegalStateException("No estás registrado. Usá /register <contraseña> <repetir>.");
      }

      if (!player.getUUID().toString().equals(account.uuid)) {
         throw new IllegalStateException("La identidad de esta cuenta no coincide. Contactá al administrador del servidor.");
      }

      String hash = hashPassword(password, account.salt);
      if (MessageDigest.isEqual(hash.getBytes(StandardCharsets.US_ASCII), account.passwordHash.getBytes(StandardCharsets.US_ASCII))) {
         account.lastIp = player.getIpAddress();
         account.lastLogin = System.currentTimeMillis();
         this.save();
         this.authenticated(player);
         P.sendOverlayMessage(player, Component.literal("Sesión iniciada.").withStyle(ChatFormatting.GREEN));
      } else {
         int attempts = (Integer)this.failedAttempts.merge(uuid, 1, Integer::sum);
         if (attempts < 3) {
            int left = 3 - attempts;
            throw new IllegalArgumentException("Contraseña incorrecta. Intentos restantes: " + left);
         }

         player.connection.disconnect(Component.literal("§c[Seguridad] Demasiados intentos fallidos de contraseña."));
      }
   }

   public synchronized void changePassword(ServerPlayer player, String oldPass, String newPass) {
      UUID uuid = player.getUUID();
      if (!this.isAuthenticated(player)) {
         throw new IllegalStateException("Debés iniciar sesión primero.");
      }

      String username = player.getName().getString().toLowerCase(Locale.ROOT);
      AuthAccount account = (AuthAccount)this.accounts.get(username);
      if (account == null) {
         throw new IllegalStateException("No se encontró la cuenta.");
      }

      String oldHash = hashPassword(oldPass, account.salt);
      if (!oldHash.equals(account.passwordHash)) {
         throw new IllegalArgumentException("La contraseña actual es incorrecta.");
      }

      if (newPass.length() >= 4 && newPass.length() <= 32) {
         account.salt = generateSalt();
         account.passwordHash = hashPassword(newPass, account.salt);
         this.save();
         P.sendOverlayMessage(player, Component.literal("Contraseña actualizada.").withStyle(ChatFormatting.GREEN));
      } else {
         throw new IllegalArgumentException("La nueva contraseña debe tener entre 4 y 32 caracteres.");
      }
   }

   public synchronized void resetAccount(String username) {
      String key = username.toLowerCase(Locale.ROOT);
      if (this.accounts.remove(key) != null) {
         this.invalidateName(username);
         this.save();
      } else {
         throw new IllegalArgumentException("No se encontró ninguna cuenta registrada con el nombre " + username);
      }
   }

   public synchronized void setPasswordFromConsole(String username, String password) {
      if (username.matches("[A-Za-z0-9_]{1,16}") && password.length() >= 4 && password.length() <= 32) {
         Optional<NameAndId> privileged = this.server
            .getPlayerList()
            .getOps()
            .getEntries()
            .stream()
            .map(entry -> (NameAndId)entry.getUser())
            .filter(user -> user != null && P.name(user).equalsIgnoreCase(username))
            .findFirst();
         ServerPlayer online = this.server.getPlayerList().getPlayerByName(username);
         String key = username.toLowerCase(Locale.ROOT);
         AuthAccount previous = (AuthAccount)this.accounts.get(key);
         String uuid = (String)privileged.map(user -> user.id().toString())
            .orElseGet(
               () -> previous != null ? previous.uuid : (online != null ? online.getUUID().toString() : UUIDUtil.createOfflinePlayerUUID(username).toString())
            );
         String salt = generateSalt();
         this.accounts.put(key, new AuthAccount(key, uuid, salt, hashPassword(password, salt), ""));
         this.save();
         this.invalidateName(username);
      } else {
         throw new IllegalArgumentException("Nombre inválido o contraseña fuera de 4–32 caracteres.");
      }
   }

   private void invalidateName(String username) {
      for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
         if (player.getName().getString().equalsIgnoreCase(username)) {
            player.closeContainer();
            this.beginConnection(player);
            this.spawnPositions.put(player.getUUID(), AuthManager.FrozenSpot.of(player));
            this.syncClientPermissions(player);
            this.prompt(player);
         }
      }
   }

   private static String generateSalt() {
      byte[] bytes = new byte[16];
      RANDOM.nextBytes(bytes);
      StringBuilder sb = new StringBuilder();

      for (byte b : bytes) {
         sb.append(String.format("%02x", new Object[]{b}));
      }

      return sb.toString();
   }

   private static String hashPassword(String password, String salt) {
      try {
         MessageDigest digest = MessageDigest.getInstance("SHA-256");
         digest.update(salt.getBytes(StandardCharsets.UTF_8));
         byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
         StringBuilder sb = new StringBuilder();

         for (byte b : hash) {
            sb.append(String.format("%02x", new Object[]{b}));
         }

         return sb.toString();
      } catch (Exception e) {
         throw new RuntimeException("Error al hashear contraseña", e);
      }
   }

   private record FrozenSpot(ServerLevel level, Vec3 pos, float yaw, float pitch) {
      static AuthManager.FrozenSpot of(ServerPlayer player) {
         return new AuthManager.FrozenSpot(player.level(), player.position(), player.getYRot(), player.getXRot());
      }
   }

   public static class StorageData {
      public Map<String, AuthAccount> accounts = new LinkedHashMap();
   }
}
