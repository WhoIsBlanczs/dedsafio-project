package ar.hombrosafio.limbo.client;

import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.SoulStatus;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import ar.hombrosafio.compat.cliente.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;

public final class SoulIndicatorClient {
   private static Boolean available;
   private static Boolean drawnState;
   private static long frames;

   public static long renderedFrames() {
      return frames;
   }

   public static Boolean drawnState() {
      return drawnState;
   }

   public static Boolean status() {
      return available;
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(SoulStatus.TYPE, (p, c) -> c.client().execute(() -> available = p.available()));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> available = null);
   }

   public static void draw(Screen screen, AbstractContainerMenu menu, GuiGraphicsExtractor g, int left, int top, int mx, int my) {
      Minecraft mc = Minecraft.getInstance();
      if (available != null && mc.player != null && (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) {
         if (!(screen instanceof CreativeModeInventoryScreen creative && !creative.isInventoryOpen())) {
            for (Slot slot : menu.slots) {
               if (InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD.equals(slot.getNoItemIcon())) {
                  frames++;
                  drawnState = available;
                  int x = left + slot.x;
                  int y = top + slot.y - 19;
                  g.blit(
                     RenderPipelines.GUI_TEXTURED,
                     Limbo.id("textures/gui/soul_" + (available ? AlmaViva.cuadro() : "empty") + ".png"),
                     x,
                     y,
                     0.0F,
                     0.0F,
                     16,
                     16,
                     16,
                     16
                  );
                  if (available) {
                     long time = mc.level == null ? 0L : mc.level.getGameTime();

                     for (int i = 0; i < 0; i++) {
                        double phase = (time + i * 11) % 40L / 40.0;
                        int px = x + 6 + (int)Math.round(Math.sin(phase * Math.PI * 2.0 + i) * 2.0);
                        int py = y + 11 - (int)(phase * 7.0);
                        g.fill(px, py, px + 1, py + 2, -4588801);
                     }
                  }

                  if (mx >= x && mx < x + 16 && my >= y && my < y + 16) {
                     g.setTooltipForNextFrame(
                        mc.font,
                        Component.literal(available ? "Conservás tu alma · disponible para revivir con una cuchara" : "Alma gastada · recuperala en el Limbo"),
                        mx,
                        my
                     );
                  }
                  break;
               }
            }
         }
      }
   }

   private SoulIndicatorClient() {
   }
}
