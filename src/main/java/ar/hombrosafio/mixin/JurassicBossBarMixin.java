package ar.hombrosafio.mixin;

import ar.hombrosafio.coliseo.MapacheBossBar;
import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.crystal.CrystalClient;
import ar.hombrosafio.gleba.nonato.NonatoBossBar;
import ar.hombrosafio.jurasico.client.QueenBossBar;
import ar.hombrosafio.limbo.leviatan.LeviatanBossBar;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.gui.components.BossHealthOverlay.class)
public abstract class JurassicBossBarMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   @Final
   Map<UUID, LerpingBossEvent> events;

   @Shadow
   private void drawBar(GuiGraphics graphics, int x, int y, BossEvent event) {
      throw new AssertionError();
   }

   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void jurassicBars(GuiGraphics gg, CallbackInfo ci) {
      if (this.events.values().stream().anyMatch(e -> QueenBossBar.isQueen(e) || NonatoBossBar.is(e) || LeviatanBossBar.is(e) || CrystalClient.isBar(e) || MapacheBossBar.is(e))) {
         GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(gg);
         gg.pose().pushPose();
         graphics.nextStratum();
         int y = 8;
         int limit = Math.max(graphics.guiHeight() / 3, Math.min(graphics.guiHeight() - 16, graphics.guiHeight() / 2));

         for (LerpingBossEvent event : this.events.values()) {
            if (QueenBossBar.isQueen(event)) {
               y += QueenBossBar.draw(graphics, this.minecraft.font, event, y) + 8;
            } else if (NonatoBossBar.is(event)) {
               y += NonatoBossBar.draw(graphics, this.minecraft.font, event, y) + 8;
            } else if (LeviatanBossBar.is(event)) {
               y += LeviatanBossBar.draw(graphics, this.minecraft.font, event, y) + 8;
            } else if (MapacheBossBar.is(event)) {
               y += MapacheBossBar.draw(graphics, this.minecraft.font, event, y) + 8;
            } else if (CrystalClient.isBar(event)) {
               y += CrystalClient.drawBar(graphics, this.minecraft.font, event, y) + 6;
            } else {
               this.drawBar(gg, graphics.guiWidth() / 2 - 91, y + 9, event);
               graphics.text(this.minecraft.font, event.getName(), graphics.guiWidth() / 2 - this.minecraft.font.width(event.getName()) / 2, y, -1);
               y += 19;
            }

            if (y >= limit) {
               break;
            }
         }

         gg.pose().popPose();
         ci.cancel();
      }
   }
}
