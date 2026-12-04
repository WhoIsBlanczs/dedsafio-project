package dev.qumara.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.qumara.QumaraMod;
import dev.qumara.cinematic.QumaraCameraEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.util.Mth;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.BossEvent.BossBarColor;

public final class QumaraBossBarHud {
   private static final Identifier OVERLAY = QumaraMod.id("textures/gui/bossbar_overlay.png");
   private static final Identifier FILL = QumaraMod.id("textures/gui/bossbar_fill.png");
   private static final int TW = 724;
   private static final int TH = 192;
   private static final int FILL_X0 = 181;
   private static final int FILL_X1 = 707;
   private static final int DRAW_W = 340;
   private static float shown = 1.0F;
   private static float flash = 0.0F;

   public static LerpingBossEvent find(Minecraft mc) {
      String name = Component.translatable("entity.qumara.qumara").getString();

      for (LerpingBossEvent b : ((BossBarHudAccess)mc.gui.hud.getBossOverlay()).qumara$bars().values()) {
         if (b.getName().getString().equals(name)) {
            return b;
         }
      }

      return null;
   }

   public static void render(GuiGraphicsExtractor ctx, DeltaTracker tick) {
      Minecraft mc = Minecraft.getInstance();
      if (!mc.gui.hud.isHidden() && mc.level != null) {
         boolean cinematic = mc.getCameraEntity() instanceof QumaraCameraEntity;
         LerpingBossEvent bar = find(mc);
         if (bar == null) {
            shown = 1.0F;
            flash = 0.0F;
         } else {
            float target = bar.getProgress();
            if (target < shown) {
               flash = 1.0F;
            }

            shown = Mth.lerp(0.12F, shown, target);
            flash = Math.max(0.0F, flash - 0.06F);
            float s = 0.46961325F;
            int w = 340;
            int h = Math.round(192.0F * s);
            int x = (ctx.guiWidth() - w) / 2 + 0;
            int y = 6;
            dev.qumara.client.compat.Pintura.color(ctx, 0.22F, 0.05F, 0.13F, 1.0F);
            dev.qumara.client.compat.Pintura.blit(ctx, FILL, x, y, w, h, 0.0F, 0.0F, 724, 192, 724, 192);
            int cut = Math.round(181.0F + 527.0F * shown);
            float tint = bar.getColor() == BossBarColor.RED ? 1.0F : 0.0F;
            dev.qumara.client.compat.Pintura.color(ctx, 1.0F, 1.0F - 0.35F * tint, 1.0F - 0.45F * tint, 1.0F);
            if (cut > 0) {
               dev.qumara.client.compat.Pintura.blit(ctx, FILL, x, y, Math.round(cut * s), h, 0.0F, 0.0F, cut, 192, 724, 192);
            }

            if (flash > 0.01F) {
               int cutReal = Math.round(181.0F + 527.0F * target);
               dev.qumara.client.compat.Pintura.color(ctx, 1.0F, 0.9F, 0.9F, flash * 0.9F);
               dev.qumara.client.compat.Pintura.blit(ctx, FILL,
                  x + Math.round(cutReal * s),
                  y,
                  Math.max(1, Math.round((cut - cutReal) * s)),
                  h,
                  cutReal,
                  0.0F,
                  Math.max(1, cut - cutReal),
                  192,
                  724,
                  192
               );
            }

            dev.qumara.client.compat.Pintura.color(ctx, 1.0F, 1.0F, 1.0F, 1.0F);
            dev.qumara.client.compat.Pintura.blit(ctx, OVERLAY, x, y, w, h, 0.0F, 0.0F, 724, 192, 724, 192);
            Component name = Component.translatable("entity.qumara.qumara");
            ctx.centeredText(mc.font, name, x + Math.round(444.0F * s), y + h - 14, -801568);
         }

         if (!cinematic) {
            OfidiaBossBarHud.render(ctx, bar == null ? 6 : 55);
         }
      }
   }

   private QumaraBossBarHud() {
   }
}
