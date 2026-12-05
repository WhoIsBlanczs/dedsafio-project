package net.ruleta.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/** Solo para las pruebas automáticas (-Druleta.capturas=true): hace una captura del juego cuando el chat dice VISTAn. */
public final class CapturasPrueba {
   private static int espera = -1;
   private static int abrirCajero = -1;
   private static int pasoCajero = -1;
   private static com.google.gson.JsonArray misionesPrueba;
   private static int abrirMisiones = -1;
   private static String guia;
   private static final String MISIONES_GUIA = "[{\"numero\":1,\"titulo\":\"Misión Principal - Día 1\",\"estado\":\"activa\",\"premios\":true,\"evento\":false,\"objetivos\":[{\"item\":\"minecraft:crafting_table\",\"cantidad\":1,\"tiene\":0}]},"
      + "{\"numero\":2,\"titulo\":\"Misión Guía\",\"estado\":\"activa\",\"premios\":true,\"evento\":false,\"premio_item\":\"ruletafanproject:dedita_azul\",\"premio_cantidad\":3,\"objetivos\":[{\"item\":\"minecraft:diamond_chestplate\",\"cantidad\":1,\"tiene\":0}]},"
      + "{\"numero\":3,\"titulo\":\"Misión Guía\",\"estado\":\"activa\",\"premios\":true,\"evento\":false,\"premio_item\":\"ruletafanproject:dedita_azul\",\"premio_cantidad\":2,\"objetivos\":[{\"item\":\"minecraft:iron_ingot\",\"cantidad\":16,\"tiene\":5}]},"
      + "{\"numero\":4,\"titulo\":\"Misión Guía\",\"estado\":\"activa\",\"premios\":true,\"evento\":false,\"premio_item\":\"ruletafanproject:dedita_azul\",\"premio_cantidad\":5,\"objetivos\":[{\"item\":\"minecraft:diamond\",\"cantidad\":32,\"tiene\":0}]}]";
   /** Clics del cajero en coordenadas locales (176x176): Ingresar Dinero, 3 verdes, 4 azules, Ingresar, salir. */
   private static final int[][] CLICS = {{52, 140}, {87, 61}, {87, 61}, {87, 61}, {124, 61}, {124, 61}, {124, 61}, {124, 61}, {87, 148}};

   private CapturasPrueba() {
   }

   /** Un clic izquierdo de verdad (por MouseHandler) en el punto local (x, y) de la pantalla del cajero. */
   private static void clic(net.minecraft.client.Minecraft mc, int x, int y) {
      com.mojang.blaze3d.platform.Window v = mc.getWindow();
      int k = Math.max(1, Math.min((int)Math.floor(0.8 * v.getHeight() / 176.0), (int)Math.floor(0.9 * v.getWidth() / 176.0)));
      double px = (v.getWidth() - 176 * k) / 2.0 + (x + 0.5) * k;
      double py = (v.getHeight() - 176 * k) / 2.0 + (y + 0.5) * k;
      // posición del ratón en píxeles de la ventana (la pantalla es 1:1 con el framebuffer en la prueba)
      try {
         for (String n : new String[]{"xpos", "ypos"}) {
            java.lang.reflect.Field f = net.minecraft.client.MouseHandler.class.getDeclaredField(n);
            f.setAccessible(true);
            f.setDouble(mc.mouseHandler, n.equals("xpos") ? px * v.getScreenWidth() / v.getWidth() : py * v.getScreenHeight() / v.getHeight());
         }

         System.out.println("CAJERO_CLIC_PRUEBA " + x + "," + y + " -> " + (int)px + "," + (int)py);
         mc.mouseHandler.onButton(v.handle(), new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0), 1);
         mc.mouseHandler.onButton(v.handle(), new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0), 0);
      } catch (ReflectiveOperationException e) {
         System.out.println("CAJERO_CLIC_FALLO " + e);
      }
   }

   private static int qte;
   private static int qteTick;
   private static int qteFin;

   public static void instalar() {
      if (!Boolean.getBoolean("ruleta.capturas")) {
         return;
      }

      System.out.println("CAPTURAS_ACTIVAS");
      ClientReceiveMessageEvents.CHAT.register((mensaje, firmado, quien, tipo, cuando) -> {
         if (mensaje.getString().contains("MARCADOR_PRUEBA")) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            net.minecraft.core.BlockPos c = mc.player.blockPosition();
            net.ruleta.client.bunker.BunkerMarcador.recibir(new net.ruleta.bunker.BunkerPayload(new java.util.ArrayList<>(java.util.List.of(
               new net.ruleta.bunker.Bunkers.Bunker("Refugio", mc.level.dimension().identifier().toString(), c.getX() - 48 + 6, c.getY() - 37, c.getZ() - 50 + 70)
            )), false));
            System.out.println("MARCADOR_PUESTO");
         }

         if (mensaje.getString().contains("CERRAR_PANTALLA")) {
            net.minecraft.client.Minecraft.getInstance().gui.setScreen(null);
         }

         if (mensaje.getString().contains("GUIA_MISIONES")) {
            guia = "misiones";
         }

         if (mensaje.getString().contains("GUIA_RECETA")) {
            guia = "receta";
         }

         if (mensaje.getString().contains("MISIONES_ABRIR")) {
            ClienteEstado.admin = true;
            misionesPrueba = com.google.gson.JsonParser.parseString(
               "[{\"numero\":2,\"titulo\":\"Minero\",\"estado\":\"borrador\",\"premios\":false,\"evento\":false,\"objetivos\":[{\"item\":\"minecraft:iron_ingot\",\"cantidad\":16},{\"item\":\"minecraft:diamond\",\"cantidad\":3}]},{\"numero\":3,\"titulo\":\"Leñador\",\"estado\":\"activa\",\"premios\":true,\"evento\":false,\"objetivos\":[{\"item\":\"minecraft:oak_log\",\"cantidad\":64}]}]"
            ).getAsJsonArray();
            abrirMisiones = 2;
         }

         if (mensaje.getString().contains("PHORA_HONGO")) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            net.minecraft.world.phys.Vec3 v = mc.player.getLookAngle().multiply(1, 0, 1).normalize();
            int x = (int) (mc.player.getX() + v.x * 70), z = (int) (mc.player.getZ() + v.z * 70);
            int y = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            net.ruleta.client.phora.PhoraCliente.impacto(60, x + " " + y + " " + z);
            System.out.println("PHORA_HONGO_PUESTO " + x + " " + y + " " + z);
         }

         if (mensaje.getString().contains("RULETA_G")) {
            ClienteEstado.admin = true;
            net.minecraft.client.Minecraft.getInstance().gui.setScreen(new PantallaRuleta());
         }

         if (mensaje.getString().contains("QTE_PULSAR")) {
            qte = 15;
         }

         if (mensaje.getString().contains("CAJERO_ABRIR")) {
            abrirCajero = 40;
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (abrirCajero > 0 && --abrirCajero == 0 && mc.player != null) {
            net.minecraft.core.BlockPos c = mc.player.blockPosition();
            for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(c.offset(-6, -3, -6), c.offset(6, 3, 6))) {
               if (mc.level.getBlockState(p).getBlock() instanceof net.ruleta.cajero.CajeroBloque) {
                  net.ruleta.cajero.client.CajeroCliente.abrir(p.immutable(), net.ruleta.cajero.client.CajeroCliente.saldo);
                  System.out.println("CAJERO_ABIERTO " + p);
                  pasoCajero = 0;
                  break;
               }
            }
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (guia != null) {
            String que = guia;
            guia = null;
            try {
               PantallaGuia p = new PantallaGuia();
               mc.gui.setScreen(p);
               if (que.equals("misiones")) {
                  java.lang.reflect.Field v = PantallaGuia.class.getDeclaredField("vista");
                  v.setAccessible(true);
                  // prueba de la vista Objetos (categorías) con el ratón encima de la espada
                  for (Object o : v.getType().getEnumConstants()) {
                     if (o.toString().equals("RECETAS")) {
                        v.set(p, o);
                     }
                  }
                  com.mojang.blaze3d.platform.Window w = mc.getWindow();
                  double k = Math.min(w.getWidth() / 1280.0, w.getHeight() / 720.0);
                  double ox = (w.getWidth() - 1280 * k) / 2, oy = (w.getHeight() - 720 * k) / 2;
                  for (String n : new String[]{"xpos", "ypos"}) {
                     java.lang.reflect.Field f = net.minecraft.client.MouseHandler.class.getDeclaredField(n);
                     f.setAccessible(true);
                     f.setDouble(mc.mouseHandler, n.equals("xpos") ? (ox + 130 * k) * w.getScreenWidth() / w.getWidth() : (oy + 270 * k) * w.getScreenHeight() / w.getHeight());
                  }
               } else {
                  java.lang.reflect.Method m = PantallaGuia.class.getDeclaredMethod("verReceta", String.class);
                  m.setAccessible(true);
                  m.invoke(p, "minecraft:crafting_table");
               }
               System.out.println("GUIA_ABIERTA " + que);
            } catch (ReflectiveOperationException e) {
               System.out.println("GUIA_FALLO " + e);
            }
         }

         if (mc.gui.screen() instanceof PantallaGuia) {
            PantallaGuia.datosMisiones = com.google.gson.JsonParser.parseString(MISIONES_GUIA).getAsJsonArray();
         }

         if (abrirMisiones > 0 && --abrirMisiones == 0) {
            mc.gui.setScreen(new PantallaMisiones(null));
            System.out.println("MISIONES_ABIERTAS " + mc.gui.screen());
         }

         if (misionesPrueba != null && mc.gui.screen() instanceof PantallaMisiones) {
            ClienteEstado.admin = true;
            ClienteEstado.misiones = misionesPrueba;
         } else if (misionesPrueba != null && abrirMisiones == 0) {
            System.out.println("MISIONES_CERRADA " + mc.gui.screen());
            abrirMisiones = -1;
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (pasoCajero < 0 || mc.gui.screen() == null) {
            return;
         }

         pasoCajero++;
         int i = pasoCajero / 10 - 2;
         if (pasoCajero % 10 == 0 && i >= 0 && i <= CLICS.length) {
            if (i == CLICS.length) {
               Screenshot.grab(mc, false);
               System.out.println("CAJERO_FIN saldo=" + net.ruleta.cajero.client.CajeroCliente.saldo);
               pasoCajero = -1;
               mc.gui.setScreen(null);
               return;
            }

            if (i == 1 || i == CLICS.length - 1) {
               Screenshot.grab(mc, false);
            }

            clic(mc, CLICS[i][0], CLICS[i][1]);
         }
      });
      ClientReceiveMessageEvents.GAME.register((mensaje, encima) -> {
         if (mensaje.getString().contains("VISTA")) {
            espera = 80;
         }
      });
      ClientReceiveMessageEvents.CHAT.register((mensaje, firmado, quien, tipo, cuando) -> {
         if (mensaje.getString().contains("VISTA")) {
            espera = 80;
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         // minijuego del agujero negro: foto al aparecer, pulsa la tecla 15 veces (foto a mitad) y foto del final
         if (qte > 0 && mc.gui.screen() instanceof PantallaAgujero pa) {
            qteTick++;
            if (qteTick == 30) {
               Screenshot.grab(mc, false);
               System.out.println("QTE_FOTO_INICIO");
            }

            if (qteTick > 40 && qteTick % 4 == 0 && qte > 0) {
               pa.keyPressed(new net.minecraft.client.input.KeyEvent(pa.tecla(), 0, 0));
               if (qte == 8) {
                  Screenshot.grab(mc, false);
               }

               pa.keyReleased(new net.minecraft.client.input.KeyEvent(pa.tecla(), 0, 0));
               qte--;
               System.out.println("QTE_TECLA " + qte);
               if (qte == 0) {
                  qteFin = 10;
               }
            }
         }

         if (qteFin > 0 && --qteFin == 0) {
            Screenshot.grab(mc, false);
            System.out.println("QTE_FOTO_FIN");
         }

         if (espera > 0 && --espera == 0) {
            espera = -1;
            Screenshot.grab(mc, false);
            System.out.println("CAPTURA_HECHA");
         }
      });
   }
}
