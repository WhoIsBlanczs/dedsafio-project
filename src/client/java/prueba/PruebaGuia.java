package prueba;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.lang.reflect.Method;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;

/** Abre la Guía (M) del mod de la Ruleta y saca fotos de la pantalla de inicio y de la de Misiones. */
public class PruebaGuia implements ClientModInitializer {
   private static final String MISIONES = "["
      + "{\"numero\":1,\"titulo\":\"Misión Principal - Día 1\",\"objetivos\":[{\"item\":\"minecraft:crafting_table\",\"cantidad\":1,\"tiene\":1,\"crea\":true},{\"item\":\"minecraft:oak_log\",\"cantidad\":16,\"tiene\":9}],\"premio_item\":\"hombrosafio:daily_mission_token\",\"premio_cantidad\":3},"
      + "{\"numero\":2,\"titulo\":\"Misión Principal - Día 2\",\"objetivos\":[{\"item\":\"minecraft:iron_ingot\",\"cantidad\":24,\"tiene\":10},{\"item\":\"minecraft:furnace\",\"cantidad\":1,\"tiene\":0,\"crea\":true}],\"premio_item\":\"minecraft:diamond\",\"premio_cantidad\":2},"
      + "{\"numero\":3,\"titulo\":\"Cazador de hongos\",\"secundaria\":true,\"objetivos\":[{\"item\":\"minecraft:red_mushroom\",\"cantidad\":10,\"tiene\":4}],\"premio_item\":\"minecraft:emerald\",\"premio_cantidad\":5},"
      + "{\"numero\":4,\"titulo\":\"Pescador\",\"secundaria\":true,\"objetivos\":[{\"item\":\"minecraft:cod\",\"cantidad\":8,\"tiene\":8}],\"premio_item\":\"minecraft:gold_ingot\",\"premio_cantidad\":4},"
      + "{\"numero\":5,\"titulo\":\"Misión Principal - Día 3\",\"objetivos\":[{\"item\":\"minecraft:obsidian\",\"cantidad\":10,\"tiene\":0}],\"premio_item\":\"minecraft:netherite_scrap\",\"premio_cantidad\":1}"
      + "]";
   private static int paso = -1;
   private static int enMundo;
   private static boolean hecho;
   private static int t;
   private static Screen guia;

   @Override
   public void onInitializeClient() {
      ClientReceiveMessageEvents.GAME.register((m, overlay) -> {
         if (m.getString().contains("ABRIR_GUIA") && !hecho) {
            paso = 0;
            t = 0;
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         // por si el aviso del chat no llega: se abre sola a los 40 s de estar en el mundo
         if (mc.player != null && mc.level != null && ++enMundo == 800 && paso < 0 && !hecho) {
            paso = 0;
            t = 0;
         }

         if (paso < 0) {
            return;
         }

         hecho = true;

         t++;
         try {
            Class<?> pg = Class.forName("net.ruleta.client.PantallaGuia");
            switch (paso) {
               case 0 -> {
                  guia = (Screen)pg.getConstructor().newInstance();
                  mc.gui.setScreen(guia);
                  paso = 1;
                  t = 0;
               }
               case 1 -> {
                  if (t == 60) {
                     foto(mc, "1 inicio");
                     paso = 2;
                     t = 0;
                  }
               }
               case 2 -> {
                  // como si el servidor mandara las misiones (sin Micosafío manda la lista vacía: se repite)
                  pg.getMethod("recibir", String.class, JsonElement.class).invoke(null, "guia_misiones", JsonParser.parseString(MISIONES));
                  if (t == 10) {
                     Class<?> vista = Class.forName("net.ruleta.client.PantallaGuia$Vista");
                     Object mis = null;
                     for (Object o : vista.getEnumConstants()) {
                        if (o.toString().equals("MISIONES")) {
                           mis = o;
                        }
                     }

                     Method ir = pg.getDeclaredMethod("ir", vista);
                     ir.setAccessible(true);
                     ir.invoke(guia, mis);
                  }

                  if (t == 70) {
                     foto(mc, "2 misiones");
                     paso = 3;
                     t = 0;
                  }
               }
               case 3 -> {
                  pg.getMethod("recibir", String.class, JsonElement.class).invoke(null, "guia_misiones", JsonParser.parseString(MISIONES));
                  if (t == 5) {
                     java.lang.reflect.Field f = pg.getDeclaredField("misionElegida");
                     f.setAccessible(true);
                     f.setInt(guia, 2);
                  }

                  if (t == 40) {
                     foto(mc, "3 secundaria");
                     paso = 4;
                     t = 0;
                  }
               }
               case 4 -> {
                  if (t == 20) {
                     System.out.println("FIN_PRUEBA");
                     paso = -1;
                  }
               }
               default -> {
               }
            }
         } catch (Throwable e) {
            System.out.println("PRUEBA_ERROR " + e);
            e.printStackTrace(System.out);
            paso = -1;
         }
      });
   }

   private static void foto(Minecraft mc, String n) {
      Screenshot.grab(mc, false);
      System.out.println("FOTO " + n);
   }
}
