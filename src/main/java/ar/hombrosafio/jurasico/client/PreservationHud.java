package ar.hombrosafio.jurasico.client;

import ar.hombrosafio.jurasico.JurassicContent;
import ar.hombrosafio.jurasico.PreservationFruit;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public final class PreservationHud {
   private static ItemStack icon;

   public static void register() {
      HudElementRegistry.attachElementAfter(VanillaHudElements.MOB_EFFECTS, JurassicContent.id("preservation_timer"), (g, delta) -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.player.isAlive()) {
            if (PreservationFruit.remaining(mc.player) > 0) {
               if (icon == null) {
                  icon = new ItemStack(JurassicContent.item("preservation_fruit"));
               }

               g.pose().pushMatrix();
               g.pose().translate(g.guiWidth() / 2.0F + 99.0F, g.guiHeight() - 40);
               g.pose().scale(0.75F, 0.75F);
               g.item(icon, 0, 0);
               g.pose().popMatrix();
            }
         }
      });
   }

   private PreservationHud() {
   }
}
