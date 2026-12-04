package dev.qumara.ofidia;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class OfidiaConfig {
   public static double SOLO_HEALTH = 24000.0;
   public static double HEALTH_SCALING_EXPONENT = 1.0;
   public static int PLAYER_SCALING_CAP = 100;
   public static double HIT_CAP_FRACTION = 0.0025;
   public static double INCOMING_DAMAGE_MULTIPLIER = 1.0;
   public static double PLAYER_DAMAGE_MULTIPLIER = 1.0;

   public static void load() {
      Path file = FabricLoader.getInstance().getConfigDir().resolve("ofidia.properties");
      Properties p = new Properties();
      if (Files.exists(file)) {
         try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
         } catch (IOException var10) {
            throw new IllegalStateException("Could not read config/ofidia.properties", var10);
         }
      }

      SOLO_HEALTH = decimal(p, "solo_health", SOLO_HEALTH, 1000.0, 1.0E7);
      HEALTH_SCALING_EXPONENT = decimal(p, "health_scaling_exponent", HEALTH_SCALING_EXPONENT, 0.5, 1.5);
      PLAYER_SCALING_CAP = (int)decimal(p, "player_scaling_cap", PLAYER_SCALING_CAP, 1.0, 1000.0);
      HIT_CAP_FRACTION = decimal(p, "hit_cap_fraction", HIT_CAP_FRACTION, 1.0E-4, 0.02);
      INCOMING_DAMAGE_MULTIPLIER = decimal(p, "incoming_damage_multiplier", INCOMING_DAMAGE_MULTIPLIER, 0.1, 5.0);
      PLAYER_DAMAGE_MULTIPLIER = decimal(p, "player_damage_multiplier", PLAYER_DAMAGE_MULTIPLIER, 0.1, 5.0);
      p.setProperty("solo_health", Double.toString(SOLO_HEALTH));
      p.setProperty("health_scaling_exponent", Double.toString(HEALTH_SCALING_EXPONENT));
      p.setProperty("player_scaling_cap", Integer.toString(PLAYER_SCALING_CAP));
      p.setProperty("hit_cap_fraction", Double.toString(HIT_CAP_FRACTION));
      p.setProperty("incoming_damage_multiplier", Double.toString(INCOMING_DAMAGE_MULTIPLIER));
      p.setProperty("player_damage_multiplier", Double.toString(PLAYER_DAMAGE_MULTIPLIER));

      try {
         Files.createDirectories(file.getParent());

         try (OutputStream out = Files.newOutputStream(file)) {
            p.store(out, "Ofidia balance settings");
         }
      } catch (IOException var8) {
         throw new IllegalStateException("Could not write config/ofidia.properties", var8);
      }
   }

   private static double decimal(Properties p, String key, double fallback, double min, double max) {
      try {
         return Math.max(min, Math.min(max, Double.parseDouble(p.getProperty(key, Double.toString(fallback)))));
      } catch (NumberFormatException var9) {
         return fallback;
      }
   }

   private OfidiaConfig() {
   }
}
