package ar.hombrosafio;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import net.fabricmc.loader.api.FabricLoader;

public final class HombrosafioClientConfig {
   public static final String DEFAULT_SERVER_IP = "158.23.58.93";
   private static final String FILE_NAME = "hombrosafio-client.json";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static String cachedServerIp = null;

   private HombrosafioClientConfig() {
   }

   private static Path getConfigPath() {
      try {
         return FabricLoader.getInstance().getConfigDir().resolve("hombrosafio-client.json");
      } catch (Throwable t) {
         return Path.of("config", new String[]{"hombrosafio-client.json"});
      }
   }

   public static synchronized String getServerIp() {
      if (cachedServerIp != null) {
         return cachedServerIp;
      }

      Path path = getConfigPath();

      try {
         if (!Files.exists(path, new LinkOption[0])) {
            setServerIp("158.23.58.93");
            return "158.23.58.93";
         }

         String content = Files.readString(path);
         JsonObject obj = JsonParser.parseString(content).getAsJsonObject();
         if (obj.has("server_ip")) {
            String ip = obj.get("server_ip").getAsString().trim();
            if (!ip.isEmpty()) {
               cachedServerIp = ip;
               return ip;
            }
         }
      } catch (Exception var4) {
      }

      cachedServerIp = "158.23.58.93";
      return cachedServerIp;
   }

   public static synchronized void setServerIp(String newIp) {
      if (newIp == null || newIp.isBlank()) {
         newIp = "158.23.58.93";
      }

      newIp = newIp.trim();
      cachedServerIp = newIp;
      Path path = getConfigPath();

      try {
         if (path.getParent() != null) {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
         }

         JsonObject obj = new JsonObject();
         if (Files.exists(path, new LinkOption[0])) {
            try {
               obj = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            } catch (Exception ignored) {
               obj = new JsonObject();
            }
         }

         obj.addProperty("server_ip", newIp);
         Files.writeString(path, GSON.toJson(obj), new OpenOption[0]);
      } catch (Exception var5) {
      }
   }

   public static String getModVersion() {
      try {
         return (String)FabricLoader.getInstance().getModContainer("hombrosafio").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("0.31.4");
      } catch (Throwable t) {
         return "0.31.4";
      }
   }
}
