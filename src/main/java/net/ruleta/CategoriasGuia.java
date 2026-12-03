package net.ruleta;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.CommandNode;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Categorías de la vista «Objetos» de la Guía (tecla M): Selva Ancestral, Industria, Espacio, Thalassa, Gleba, Limbo,
 * Magia y Otros. Por defecto no sale ninguna; cada una aparece para todos cuando un admin la activa con
 * /micosafio admin config categoria <nombre> activar (y se quita con desactivar). Queda guardado en el mundo.
 * Mientras está apagada, sus objetos no salen en la Guía ni muestran receta.
 */
public final class CategoriasGuia {
   /** id del comando, clave de la sección del handbook, nombre, icono y funciones que la abren. */
   public record Categoria(String id, String clave, String nombre, String icono, List<String> funciones, List<String> respaldo) {
   }

   public static final List<Categoria> CATEGORIAS = List.of(
      new Categoria("ancestral", "jungle", "Selva Ancestral", "jungle_chestplate", List.of("crafteo_selva"),
         List.of("primitive_fiber", "primitive_cloth", "primitive_glue", "reinforced_rope", "large_scale", "calcium", "bone_necklace",
            "preservation_fruit", "primitive_bag", "colossus_shield", "compressed_crystal", "ancestral_upgrade_template", "fang_sword",
            "jungle_helmet", "jungle_chestplate", "jungle_leggings", "jungle_boots")),
      new Categoria("industria", "industry", "Industria", "compressor", List.of("crafteo_industria"),
         List.of("compressor", "steel_ingot", "steel_plate", "oil_extractor", "distillation_tower", "empty_fuel_canister")),
      new Categoria("espacio", "space", "Espacio", "spaceship", List.of("crafteo_espacio"),
         List.of("spaceship_engine", "spaceship_cabin", "spaceship_windshield", "spaceship_control_panel", "spaceship_wing", "spaceship_tail",
            "spaceship", "launch_pad", "space_suit_helmet", "space_suit_chestplate", "space_suit_leggings", "space_suit_boots", "phora_pistol",
            "phora_blaster", "phora_sniper")),
      new Categoria("thalassa", "thalassa", "Thalassa", "oxygen_tank_medium", List.of("thalassa"),
         List.of("oxygen_tank_small", "oxygen_tank_medium", "oxygen_tank_large", "oxygen_tank_abyssal", "oxygen_station")),
      new Categoria("gleba", "gleba", "Gleba", "glebanoid_chestplate", List.of("crafteo_gleba"),
         List.of("glebanoid_fiber", "glebanoid_rope", "greased_leather", "gleba_lung_membrane", "glebanoid_meat", "glebanoid_heart",
            "glebanoid_lungs", "dilithium_torch", "glebanoid_bag", "glebanoid_bow", "glebanoid_sword", "glebanoid_upgrade_template",
            "glebanoid_helmet", "glebanoid_chestplate", "glebanoid_leggings", "glebanoid_boots")),
      new Categoria("limbo", "limbo", "Limbo", "limbo_chestplate", List.of("crafteo_limbo"),
         List.of("polvo_rojo", "polvo_negro", "polvo_blanco", "polvo_amarillo", "polvo_fantasmal", "lingote_espectral", "limbo_soul_collector",
            "limbo_trident_handle", "limbo_trident_head", "limbo_trident", "limbo_upgrade_template", "limbo_helmet", "limbo_chestplate",
            "limbo_leggings", "limbo_boots")),
      new Categoria("magia", "magic", "Magia", "magic_chestplate", List.of("crafteo_magia"),
         List.of("cristal_magia", "cristal_magia_azul", "cristal_magia_naranja", "cristal_magia_verde", "cristal_magia_amarillo",
            "magic_upgrade_template", "magic_helmet", "magic_chestplate", "magic_leggings", "magic_boots", "magic_sword", "magic_bow")),
      new Categoria("otros", "other", "Otros", "netherite_hammer",
         List.of("crafteo_martillo", "crafteo_arco_warden", "crafteo_kit_cofres", "crafteo_cuchara", "crafteo_pildora", "crafteo_escudo_coloso"),
         List.of("netherite_hammer", "warden_bow", "corazon_dorado", "chest_protection_kit", "cuchara", "pildora_zombificacion"))
   );

   /** Nombres alternativos que también acepta el comando. */
   private static final Map<String, String> ALIAS = Map.of("selva", "ancestral", "magic", "magia", "space", "espacio", "industry", "industria",
      "other", "otros", "jungle", "ancestral");

   /** En «Otros» cada objeto tiene su propia función. */
   private static final Map<String, String> FUNCION_OBJETO = Map.of(
      "netherite_hammer", "crafteo_martillo",
      "warden_bow", "crafteo_arco_warden",
      "corazon_dorado", "crafteo_limbo",
      "chest_protection_kit", "crafteo_kit_cofres",
      "cuchara", "crafteo_cuchara",
      "pildora_zombificacion", "crafteo_pildora"
   );

   /** Objetos de la Ruleta que van dentro de una categoría de Micosafío (el candado siempre está). */
   private static final Map<String, String> RULETA = Map.of(
      "ruletafanproject:bateria", "industria",
      "ruletafanproject:linterna", "industria",
      "ruletafanproject:candado", "otros"
   );

   private static boolean escuchando;

   private CategoriasGuia() {
   }

   // ---------------------------------------------------------------- Micosafío por reflexión

   private static Class<?> feature() throws ClassNotFoundException {
      return Class.forName("ar.hombrosafio.config.Feature");
   }

   public static boolean hayHombrosafio() {
      try {
         feature();
         return true;
      } catch (ClassNotFoundException | LinkageError e) {
         return false;
      }
   }

   private static Object funcion(String id) {
      try {
         Object op = feature().getMethod("byId", String.class).invoke(null, id);
         return ((java.util.Optional<?>) op).orElse(null);
      } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
         return null;
      }
   }

   private static boolean encendida(String id) {
      Object f = funcion(id);

      if (f == null) {
         return false;
      }

      try {
         return (Boolean) f.getClass().getMethod("on").invoke(f);
      } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
         return false;
      }
   }

   /** Objetos de una sección del handbook de Micosafío (o la lista guardada si no se puede leer). */
   private static List<String> objetosSeccion(Categoria c) {
      try {
         Class<?> cat = Class.forName("ar.hombrosafio.handbook.HandbookCatalog");
         List<?> secciones = (List<?>) cat.getField("SECTIONS").get(null);

         for (Object s : secciones) {
            Method clave = s.getClass().getMethod("key");

            if (c.clave().equals(clave.invoke(s))) {
               @SuppressWarnings("unchecked")
               List<String> l = (List<String>) s.getClass().getMethod("items").invoke(s);
               return l;
            }
         }
      } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
         // se usa la lista guardada
      }

      return c.respaldo();
   }

   private static String idCompleto(String ruta) {
      return ruta.contains(":") ? ruta : "hombrosafio:" + ruta;
   }

   private static boolean existe(String id) {
      Identifier k = Identifier.tryParse(id);
      return k != null && BuiltInRegistries.ITEM.containsKey(k) && BuiltInRegistries.ITEM.getValue(k) != Items.AIR;
   }

   // ---------------------------------------------------------------- estado

   /**
    * Categorías que un admin abrió para todos con el comando. Por defecto no hay ninguna: la vista de recetas sale vacía
    * hasta que se activa algo, aunque Micosafío ya tenga encendidas sus recetas. Se guarda en el mundo.
    */
   private static final Set<String> ACTIVAS = new LinkedHashSet<>();
   private static java.nio.file.Path archivo;

   public static boolean abierta(Categoria c) {
      return ACTIVAS.contains(c.id());
   }

   private static void cargar(net.minecraft.server.MinecraftServer server) {
      ACTIVAS.clear();
      archivo = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("ruleta_categorias_guia.txt");

      try {
         if (java.nio.file.Files.exists(archivo)) {
            for (String l : java.nio.file.Files.readAllLines(archivo)) {
               if (!l.isBlank()) {
                  ACTIVAS.add(l.strip());
               }
            }
         }
      } catch (java.io.IOException e) {
         RuletaMod.LOGGER.warn("No se pudieron leer las categorías de la Guía: {}", e.toString());
      }
   }

   private static void guardar() {
      if (archivo == null) {
         return;
      }

      try {
         java.nio.file.Files.write(archivo, ACTIVAS);
      } catch (java.io.IOException e) {
         RuletaMod.LOGGER.warn("No se pudieron guardar las categorías de la Guía: {}", e.toString());
      }
   }

   /** Objetos visibles de una categoría (vacío si está cerrada). */
   private static List<String> visibles(Categoria c) {
      List<String> r = new ArrayList<>();

      if (!abierta(c)) {
         return r;
      }

      for (String ruta : objetosSeccion(c)) {
         String id = idCompleto(ruta);

         if (existe(id)) {
            r.add(id);
         }
      }

      RULETA.forEach((id, cat) -> {
         if (cat.equals(c.id()) && existe(id) && (!r.isEmpty() || id.endsWith("candado"))) {
            r.add(id);
         }
      });

      return r;
   }

   /** Lo que manda el servidor a la Guía: solo las categorías abiertas, con sus objetos. */
   public static JsonArray json() {
      JsonArray r = new JsonArray();

      for (Categoria c : CATEGORIAS) {
         List<String> v = visibles(c);

         if (v.isEmpty()) {
            continue;
         }

         JsonObject o = new JsonObject();
         o.addProperty("id", c.id());
         o.addProperty("nombre", c.nombre());
         String icono = idCompleto(c.icono());
         o.addProperty("icono", existe(icono) ? icono : v.get(0));
         JsonArray items = new JsonArray();
         v.forEach(items::add);
         o.add("items", items);
         r.add(o);
      }

      return r;
   }

   /** Objetos de categorías cerradas: no salen en la Guía y no enseñan su receta. */
   public static Set<String> ocultos() {
      Set<String> r = new LinkedHashSet<>();

      for (Categoria c : CATEGORIAS) {
         List<String> v = visibles(c);

         for (String ruta : objetosSeccion(c)) {
            String id = idCompleto(ruta);

            if (!v.contains(id)) {
               r.add(id);
            }
         }

         RULETA.forEach((id, cat) -> {
            if (cat.equals(c.id()) && !v.contains(id)) {
               r.add(id);
            }
         });
      }

      return r;
   }

   // ---------------------------------------------------------------- comando

   /** Se registra después que Micosafío para colgarse de su /micosafio admin config. */
   public static void registrar() {
      Identifier fase = RuletaMod.id("despues_de_hombrosafio");
      CommandRegistrationCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, fase);
      CommandRegistrationCallback.EVENT.register(fase, (dispatcher, registros, entorno) -> colgar(dispatcher));
      // si un admin usa directamente /micosafio admin config activar crafteo_espacio, la Guía también se entera
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(CategoriasGuia::cargar);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> {
         if (escuchando) {
            return;
         }

         escuchando = true;

         try {
            java.util.function.Consumer<net.minecraft.server.MinecraftServer> aviso = srv -> Servidor.enviarCategoriasATodos();
            Class.forName("ar.hombrosafio.config.SeasonConfig").getMethod("onAnyChange", java.util.function.Consumer.class).invoke(null, aviso);
         } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            // sin Micosafío
         }
      });
   }

   private static void colgar(CommandDispatcher<CommandSourceStack> dispatcher) {
      CommandNode<CommandSourceStack> raiz = dispatcher.getRoot().getChild("micosafio");

      if (raiz == null) {
         raiz = dispatcher.getRoot().getChild("hombrosafio"); // Micosafío original, sin renombrar
      }
      CommandNode<CommandSourceStack> admin = raiz == null ? null : raiz.getChild("admin");
      CommandNode<CommandSourceStack> config = admin == null ? null : admin.getChild("config");

      if (config == null) {
         return;
      }

      config.addChild(
         Commands.literal("categoria")
            .requires(s -> net.ruleta.compat.Compat.permiso(s, 2))
            .executes(c -> lista(c.getSource()))
            .then(
               Commands.argument("nombre", StringArgumentType.word())
                  .suggests((c, b) -> SharedSuggestionProvider.suggest(CATEGORIAS.stream().map(Categoria::id), b))
                  .executes(c -> lista(c.getSource()))
                  .then(Commands.literal("activar").executes(c -> cambiar(c, true)))
                  .then(Commands.literal("desactivar").executes(c -> cambiar(c, false)))
            )
            .build()
      );
   }

   private static int lista(CommandSourceStack s) {
      MutableComponent t = Component.literal("Categorías de la Guía (M)").withStyle(ChatFormatting.GOLD);

      for (Categoria c : CATEGORIAS) {
         boolean on = abierta(c);
         t.append(Component.literal("\n " + (on ? "● " : "○ ") + c.id()).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY))
            .append(Component.literal("  " + c.nombre()).withStyle(ChatFormatting.DARK_GRAY));
      }

      t.append(Component.literal("\n/micosafio admin config categoria <nombre> activar|desactivar").withStyle(ChatFormatting.YELLOW));
      s.sendSuccess(() -> t, false);
      return 1;
   }

   private static Categoria buscar(String nombre) {
      String n = nombre.toLowerCase(Locale.ROOT);
      n = ALIAS.getOrDefault(n, n);

      for (Categoria c : CATEGORIAS) {
         if (c.id().equals(n)) {
            return c;
         }
      }

      return null;
   }

   private static int cambiar(CommandContext<CommandSourceStack> ctx, boolean on) {
      CommandSourceStack s = ctx.getSource();
      Categoria c = buscar(StringArgumentType.getString(ctx, "nombre"));

      if (c == null) {
         s.sendFailure(Component.literal("No existe esa categoría. Usa: ancestral, industria, espacio, thalassa, gleba, limbo, magia u otros."));
         return 0;
      }

      List<Object> cambiar = new ArrayList<>();

      for (String id : c.funciones()) {
         Object f = funcion(id);

         if (f != null) {
            cambiar.add(f);

            if (on) {
               agregarRequisitos(f, cambiar);
            }
         }
      }

      // al activarla también se encienden sus recetas en Micosafío (para poder fabricarlas); al desactivarla solo se oculta
      if (on && !cambiar.isEmpty()) try {
         Class<?> config = Class.forName("ar.hombrosafio.config.SeasonConfig");
         Method set = config.getMethod("set", CommandSourceStack.class, feature(), boolean.class);

         for (Object f : cambiar) {
            set.invoke(null, s, f, true);
         }
      } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
         s.sendFailure(Component.literal("No se pudieron encender las recetas en Micosafío: " + e));
      }

      if (on) {
         ACTIVAS.add(c.id());
      } else {
         ACTIVAS.remove(c.id());
      }

      guardar();
      s.sendSuccess(() -> Component.literal("Categoría " + c.nombre() + (on ? " activada para todos." : " desactivada para todos."))
         .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED), true);
      Servidor.enviarCategoriasATodos();
      return 1;
   }

   private static void agregarRequisitos(Object f, List<Object> lista) {
      try {
         List<?> req = (List<?>) f.getClass().getMethod("requires").invoke(f);

         for (Object r : req) {
            if (!lista.contains(r)) {
               lista.add(0, r);
               agregarRequisitos(r, lista);
            }
         }
      } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
         // sin requisitos
      }
   }
}
