package ar.hombrosafio.auth;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.mixin.PlayerSkinAccessor;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class SkinManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final SkinManager INSTANCE = new SkinManager();
   private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "Hombrosafio-Skin-Fetcher");
      t.setDaemon(true);
      return t;
   });
   private MinecraftServer server;
   private Path savePath;
   private final Map<UUID, Long> skinRequests = new ConcurrentHashMap();
   private final AtomicLong requestSequence = new AtomicLong();
   private final Map<UUID, String> playerSkinNames = new ConcurrentHashMap();
   private final Map<String, SkinManager.SkinProperty> skinCache = new ConcurrentHashMap();

   private SkinManager() {
   }

   public static SkinManager getInstance() {
      return INSTANCE;
   }

   public void init(MinecraftServer server, Path savePath) {
      this.server = server;
      this.savePath = savePath;
      this.playerSkinNames.clear();
      this.skinRequests.clear();
      this.load();
   }

   public synchronized void load() {
      if (this.savePath != null && Files.exists(this.savePath, new LinkOption[0])) {
         try {
            String json = Files.readString(this.savePath);
            SkinManager.StorageData data = (SkinManager.StorageData)GSON.fromJson(json, SkinManager.StorageData.class);
            this.playerSkinNames.clear();
            if (data != null && data.skins != null) {
               for (Entry<String, String> entry : data.skins.entrySet()) {
                  try {
                     this.playerSkinNames.put(UUID.fromString((String)entry.getKey()), (String)entry.getValue());
                  } catch (Exception var6) {
                  }
               }
            }
         } catch (Exception e) {
            System.err.println("[Micosafio Skins] Error al cargar skins: " + e.getMessage());
         }
      }
   }

   public synchronized void save() {
      if (this.savePath != null) {
         try {
            SkinManager.StorageData data = new SkinManager.StorageData();
            Map<String, String> map = new LinkedHashMap();

            for (Entry<UUID, String> entry : this.playerSkinNames.entrySet()) {
               map.put(((UUID)entry.getKey()).toString(), (String)entry.getValue());
            }

            data.skins = map;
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
         } catch (Exception e) {
            System.err.println("[Micosafio Skins] Error al guardar skins: " + e.getMessage());
         }
      }
   }

   public void onPlayerJoin(ServerPlayer player) {
      String targetSkin = (String)this.playerSkinNames.get(player.getUUID());
      if (targetSkin == null || targetSkin.isBlank()) {
         targetSkin = player.getName().getString();
      }

      this.applySkinAsync(player, targetSkin, false);
   }

   public void setPlayerSkin(ServerPlayer player, String skinUsername) {
      this.playerSkinNames.put(player.getUUID(), skinUsername);
      this.save();
      this.applySkinAsync(player, skinUsername, true);
   }

   public void resetPlayerSkin(ServerPlayer player) {
      this.playerSkinNames.remove(player.getUUID());
      this.save();
      this.applySkinAsync(player, player.getName().getString(), true);
   }

   public String getPlayerSkin(UUID uuid) {
      return (String)this.playerSkinNames.get(uuid);
   }

   private void applySkinAsync(ServerPlayer player, String skinUsername, boolean notify) {
      MinecraftServer requestedServer = this.server;
      if (requestedServer != null && player != null) {
         long request = this.requestSequence.incrementAndGet();
         this.skinRequests.put(player.getUUID(), request);
         EXECUTOR.submit(
            () -> {
               try {
                  SkinManager.SkinProperty prop = this.fetchSkin(skinUsername);
                  if (prop != null) {
                     requestedServer.execute(
                        () -> {
                           if (this.isCurrentRequest(requestedServer, player, request)) {
                              try {
                                 Multimap<String, Property> map = ArrayListMultimap.create();

                                 for (Entry<String, Property> entry : P.properties(player.getGameProfile()).entries()) {
                                    if (!"textures".equals(entry.getKey())) {
                                       map.put((String)entry.getKey(), (Property)entry.getValue());
                                    }
                                 }

                                 map.put("textures", new Property("textures", prop.value(), prop.signature()));
                                                                  GameProfile newProfile = new GameProfile(player.getUUID(), player.getName().getString());
                                 newProfile.getProperties().putAll(map);
                                 ((PlayerSkinAccessor)player).hombrosafio$setGameProfile(newProfile);
                                 requestedServer.getPlayerList().broadcastAll(new ClientboundPlayerInfoRemovePacket(List.of(player.getUUID())));
                                 requestedServer.getPlayerList().broadcastAll(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(player)));
                                 if (notify) {
                                    player.sendSystemMessage(
                                       Component.literal("§a[Skins] ¡Tu skin ha sido actualizada a la de ")
                                          .append(Component.literal(skinUsername).withStyle(new ChatFormatting[]{ChatFormatting.YELLOW, ChatFormatting.BOLD}))
                                          .append(Component.literal("!"))
                                    );
                                 }
                              } catch (Exception ex) {
                                 System.err.println("[Micosafio Skins] Error al aplicar skin en juego: " + ex.getMessage());
                                 ex.printStackTrace();
                              }
                           }
                        }
                     );
                  } else if (notify) {
                     requestedServer.execute(() -> {
                        if (this.isCurrentRequest(requestedServer, player, request)) {
                           player.sendSystemMessage(Component.literal("§c[Skins] No se pudo encontrar una skin válida para el usuario: " + skinUsername));
                        }
                     });
                  }
               } catch (Exception e) {
                  if (notify) {
                     requestedServer.execute(() -> {
                        if (this.isCurrentRequest(requestedServer, player, request)) {
                           player.sendSystemMessage(Component.literal("§c[Skins] Error al buscar la skin: " + e.getMessage()));
                        }
                     });
                  }

                  e.printStackTrace();
               }
            }
         );
      }
   }

   private boolean isCurrentRequest(MinecraftServer requestedServer, ServerPlayer player, long request) {
      return this.server == requestedServer
         && !player.hasDisconnected()
         && requestedServer.getPlayerList().getPlayer(player.getUUID()) == player
         && Objects.equals(this.skinRequests.get(player.getUUID()), request);
   }

   private SkinManager.SkinProperty fetchSkin(String username) {
      String key = username.toLowerCase(Locale.ROOT);
      SkinManager.SkinProperty cached = (SkinManager.SkinProperty)this.skinCache.get(key);
      if (cached != null) {
         return cached;
      }

      try {
         URL profileUrl = new URL("https://api.mojang.com/users/profiles/minecraft/" + username);
         HttpURLConnection conn = (HttpURLConnection)profileUrl.openConnection();
         conn.setRequestProperty("User-Agent", "Hombrosafio-SkinRestorer/1.0");
         conn.setConnectTimeout(5000);
         conn.setReadTimeout(5000);
         if (conn.getResponseCode() != 200) {
            return null;
         }

         JsonObject profileObj = JsonParser.parseReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)).getAsJsonObject();
         if (!profileObj.has("id")) {
            return null;
         }

         String mojangUuid = profileObj.get("id").getAsString();
         URL sessionUrl = new URL("https://sessionserver.mojang.com/session/minecraft/profile/" + mojangUuid + "?unsigned=false");
         HttpURLConnection sessConn = (HttpURLConnection)sessionUrl.openConnection();
         sessConn.setRequestProperty("User-Agent", "Hombrosafio-SkinRestorer/1.0");
         sessConn.setConnectTimeout(5000);
         sessConn.setReadTimeout(5000);
         if (sessConn.getResponseCode() != 200) {
            return null;
         }

         JsonObject sessionObj = JsonParser.parseReader(new InputStreamReader(sessConn.getInputStream(), StandardCharsets.UTF_8)).getAsJsonObject();
         if (sessionObj.has("properties")) {
            for (JsonElement el : sessionObj.getAsJsonArray("properties")) {
               JsonObject p = el.getAsJsonObject();
               if ("textures".equals(p.get("name").getAsString())) {
                  String val = p.get("value").getAsString();
                  String sig = p.has("signature") ? p.get("signature").getAsString() : null;
                  SkinManager.SkinProperty res = new SkinManager.SkinProperty(val, sig);
                  this.skinCache.put(key, res);
                  return res;
               }
            }
         }
      } catch (Exception e) {
         System.err.println("[Micosafio Skins] Error al conectar con Mojang API para " + username + ": " + e.getMessage());
      }

      return null;
   }

   public record SkinProperty(String value, String signature) {
   }

   public static class StorageData {
      public Map<String, String> skins = new LinkedHashMap();
   }
}
