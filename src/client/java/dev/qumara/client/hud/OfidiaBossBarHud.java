package dev.qumara.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;

public final class OfidiaBossBarHud {
   private static float shown = 1.0F;
   private static float flash;

   public static LerpingBossEvent find(Minecraft client) {
      String name = Component.translatable("entity.qumara.ofidia").getString();

      for (LerpingBossEvent bar : ((BossBarHudAccess)client.gui.hud.getBossOverlay()).qumara$bars().values()) {
         if (bar.getName().getString().equals(name)) {
            return bar;
         }
      }

      return null;
   }

   public static void render(GuiGraphicsExtractor context, int y) {
      Minecraft client = Minecraft.getInstance();
      LerpingBossEvent bar = find(client);
      if (bar == null) {
         shown = 1.0F;
         flash = 0.0F;
      } else {
         float target = Mth.clamp(bar.getProgress(), 0.0F, 1.0F);
         if (target < shown) {
            flash = 1.0F;
         }

         shown = Mth.lerp(0.12F, shown, target);
         flash = Math.max(0.0F, flash - 0.055F);
         int width = Math.min(430, context.guiWidth() - 48);
         int height = 12;
         int x = (context.guiWidth() - width) / 2;
         int fill = Math.round(width * shown);
         boolean fury = bar.getColor() == BossBarColor.RED;
         int frame = fury ? -4705678 : -7450416;
         int glow = fury ? -47497 : -2925057;
         context.fill(x - 3, y - 3, x + width + 3, y + height + 3, -15660513);
         context.fill(x - 2, y - 2, x + width + 2, y + height + 2, frame);
         context.fill(x, y, x + width, y + height, -14609106);
         if (fill > 0) {
            context.fill(x, y, x + fill, y + height, fury ? -4640391 : -9358926);
            context.fill(x, y, x + fill, y + 2, glow);
         }

         if (flash > 0.03F) {
            int real = Math.round(width * target);
            if (fill > real) {
               context.fill(x + real, y, x + fill, y + height, (int)(flash * 150.0F) << 24 | 16769023);
            }
         }

         context.centeredText(client.font, Component.translatable("entity.qumara.ofidia"), context.guiWidth() / 2, y + 16, -1123329);
      }
   }

   private OfidiaBossBarHud() {
   }
}
