package ar.hombrosafio.config;

import ar.hombrosafio.ModerationAudit;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public final class SeasonConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
   private static final int HISTORY = 200;
   private static volatile boolean[] flags = defaultsFlags(SeasonConfig.Origin.ANTERIOR);
   private static volatile double[] values = defaultValues();
   private static SeasonConfig.Origin origin = SeasonConfig.Origin.ANTERIOR;
   private static List<SeasonConfig.Change> history = new ArrayList();
   private static Path file;
   private static MinecraftServer server;
   private static final Map<Feature, List<BiConsumer<MinecraftServer, Boolean>>> FEATURE_LISTENERS = new EnumMap(Feature.class);
   private static final List<Consumer<MinecraftServer>> CHANGE_LISTENERS = new ArrayList();
   private static int batching;

   private SeasonConfig() {
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTING.register(SeasonConfig::load);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> unload());
   }

   public static boolean on(Feature feature) {
      return flags[feature.ordinal()];
   }

   public static double value(Setting setting) {
      return values[setting.index];
   }

   public static SeasonConfig.Origin origin() {
      return origin;
   }

   public static List<SeasonConfig.Change> history() {
      return List.copyOf(history);
   }

   public static boolean loaded() {
      return server != null;
   }

   public static boolean previousSeason(Feature feature) {
      return true;
   }

   public static boolean defaultFor(Feature feature, SeasonConfig.Origin o) {
      return o == SeasonConfig.Origin.ANTERIOR ? previousSeason(feature) : feature.defaultNewWorld;
   }

   public static void applyRemote(Map<String, Boolean> remote, Map<String, Double> remoteValues) {
      if (server == null) {
         boolean[] f = defaultsFlags(SeasonConfig.Origin.ANTERIOR);

         for (Feature feature : Feature.values()) {
            Boolean v = (Boolean)remote.get(feature.id);
            if (v != null) {
               f[feature.ordinal()] = v;
            }
         }

         double[] n = defaultValues();

         for (Setting setting : Settings.all()) {
            Double v = (Double)remoteValues.get(setting.key);
            if (v != null) {
               n[setting.index] = setting.clamp(v);
            }
         }

         flags = f;
         values = n;
      }
   }

   public static void clearRemote() {
      if (server == null) {
         flags = defaultsFlags(SeasonConfig.Origin.ANTERIOR);
         values = defaultValues();
      }
   }

   public static void onChange(Feature feature, BiConsumer<MinecraftServer, Boolean> listener) {
      ((List)FEATURE_LISTENERS.computeIfAbsent(feature, f -> new ArrayList())).add(listener);
   }

   public static void onAnyChange(Consumer<MinecraftServer> listener) {
      CHANGE_LISTENERS.add(listener);
   }

   static void load(MinecraftServer s) {
      server = s;
      Path dir = s.getWorldPath(LevelResource.ROOT).resolve("hombrosafio");
      file = dir.resolve("config.json");
      boolean save = false;

      SeasonConfig.Data data;
      try {
         if (Files.exists(file, new LinkOption[0])) {
            data = (SeasonConfig.Data)GSON.fromJson(Files.readString(file), SeasonConfig.Data.class);
            if (data == null) {
               throw new IllegalStateException("config.json vacío");
            }
         } else {
            data = new SeasonConfig.Data();
            data.origin = detectOrigin(dir).name();
            save = true;
         }
      } catch (Exception e) {
         server = null;
         throw new IllegalStateException("No se pudo leer la configuración de la temporada; se preservó el archivo", e);
      }

      SeasonConfig.Origin o;
      try {
         o = SeasonConfig.Origin.valueOf(data.origin);
      } catch (Exception e) {
         o = SeasonConfig.Origin.ANTERIOR;
         save = true;
      }

      boolean[] f = new boolean[Feature.values().length];

      for (Feature feature : Feature.values()) {
         Boolean v = data.features == null ? null : (Boolean)data.features.get(feature.id);
         if (v == null) {
            v = defaultFor(feature, o);
            save = true;
         }

         f[feature.ordinal()] = v;
      }

      List<Setting> all = Settings.all();
      double[] n = new double[all.size()];

      for (Setting setting : all) {
         Double v = data.settings == null ? null : (Double)data.settings.get(setting.key);
         double clamped = v == null ? setting.defaultValue : setting.clamp(v);
         if (v == null || clamped != v) {
            save = true;
         }

         n[setting.index] = clamped;
      }

      origin = o;
      flags = f;
      values = n;
      history = data.history == null ? new ArrayList() : new ArrayList(data.history);
      if (save) {
         try {
            save();
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar la configuración de la temporada", e);
         }
      }
   }

   static SeasonConfig.Origin detectOrigin(Path dir) {
      return detectOrigin(dir, System.getProperty("hombrosafio.season.defaults", ""));
   }

   public static SeasonConfig.Origin detectOrigin(Path dir, String forced) {
      if (forced.equals("anterior")) {
         return SeasonConfig.Origin.ANTERIOR;
      } else if (forced.equals("nueva")) {
         return SeasonConfig.Origin.NUEVA;
      } else {
         return Files.exists(dir.resolve("state.json"), new LinkOption[0]) ? SeasonConfig.Origin.ANTERIOR : SeasonConfig.Origin.NUEVA;
      }
   }

   static void unload() {
      server = null;
      file = null;
      origin = SeasonConfig.Origin.ANTERIOR;
      flags = defaultsFlags(SeasonConfig.Origin.ANTERIOR);
      values = defaultValues();
      history = new ArrayList();
   }

   private static void save() throws Exception {
      if (file != null) {
         SeasonConfig.Data data = new SeasonConfig.Data();
         data.origin = origin.name();

         for (Feature feature : Feature.values()) {
            data.features.put(feature.id, flags[feature.ordinal()]);
         }

         for (Setting setting : Settings.all()) {
            data.settings.put(setting.key, values[setting.index]);
         }

         data.history = history;
         JsonFiles.writeAtomic(file, GSON.toJson(data));
      }
   }

   private static boolean[] defaultsFlags(SeasonConfig.Origin o) {
      boolean[] f = new boolean[Feature.values().length];

      for (Feature feature : Feature.values()) {
         f[feature.ordinal()] = defaultFor(feature, o);
      }

      return f;
   }

   private static double[] defaultValues() {
      List<Setting> all = Settings.all();
      double[] n = new double[all.size()];

      for (Setting setting : all) {
         n[setting.index] = setting.defaultValue;
      }

      return n;
   }

   private static void requireServerThread() {
      if (server == null) {
         throw new IllegalStateException("No hay un mundo cargado.");
      }

      if (!server.isSameThread()) {
         throw new IllegalStateException("Los cambios se hacen en el hilo del servidor.");
      }
   }

   public static synchronized boolean set(CommandSourceStack source, Feature feature, boolean on) {
      requireServerThread();
      if (flags[feature.ordinal()] == on) {
         return false;
      }

      boolean[] previousFlags = flags;
      List<SeasonConfig.Change> previousHistory = history;
      boolean[] next = (boolean[])flags.clone();
      next[feature.ordinal()] = on;
      flags = next;
      String detail = "Temporada: " + feature.title + (on ? " ACTIVADO" : " DESACTIVADO");
      history = withChange(source, detail);

      try {
         save();
      } catch (Exception e) {
         flags = previousFlags;
         history = previousHistory;
         throw new IllegalStateException("No se pudo guardar: " + e.getMessage(), e);
      }

      ModerationAudit.action(source, detail);

      for (BiConsumer<MinecraftServer, Boolean> listener : (List<BiConsumer<MinecraftServer, Boolean>>)(List)FEATURE_LISTENERS.getOrDefault(feature, List.of())) {
         listener.accept(server, on);
      }

      changed();
      return true;
   }

   public static synchronized double set(CommandSourceStack source, Setting setting, double value) {
      requireServerThread();
      double clamped = setting.clamp(value);
      if (values[setting.index] == clamped) {
         return clamped;
      }

      double[] previousValues = values;
      List<SeasonConfig.Change> previousHistory = history;
      double[] next = (double[])values.clone();
      String detail = "Temporada: " + setting.title + " " + setting.format(values[setting.index]) + " → " + setting.format(clamped);
      next[setting.index] = clamped;
      values = next;
      history = withChange(source, detail);

      try {
         save();
      } catch (Exception e) {
         values = previousValues;
         history = previousHistory;
         throw new IllegalStateException("No se pudo guardar: " + e.getMessage(), e);
      }

      ModerationAudit.action(source, detail);
      changed();
      return clamped;
   }

   public static synchronized void preset(CommandSourceStack source, SeasonConfig.Origin preset) {
      requireServerThread();
      batching++;

      try {
         for (Feature feature : Feature.values()) {
            set(source, feature, defaultFor(feature, preset));
         }

         for (Setting setting : Settings.all()) {
            set(source, setting, setting.defaultValue);
         }
      } finally {
         batching--;
      }

      changed();
   }

   private static void changed() {
      if (batching == 0) {
         CHANGE_LISTENERS.forEach(l -> l.accept(server));
      }
   }

   private static List<SeasonConfig.Change> withChange(CommandSourceStack source, String detail) {
      ArrayList<SeasonConfig.Change> list = new ArrayList(history);
      list.add(new SeasonConfig.Change(ZonedDateTime.now(ZONE).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), source.getTextName(), detail));

      while (list.size() > 200) {
         list.removeFirst();
      }

      return list;
   }

   public record Change(String date, String actor, String detail) {
   }

   private static final class Data {
      int version = 1;
      String origin;
      Map<String, Boolean> features = new LinkedHashMap();
      Map<String, Double> settings = new LinkedHashMap();
      List<SeasonConfig.Change> history = new ArrayList();
   }

   public enum Origin {
      NUEVA,
      ANTERIOR;
   }
}
