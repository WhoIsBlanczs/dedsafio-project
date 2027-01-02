package ar.hombrosafio.mixin;

import ar.hombrosafio.BankRankingsClient;
import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.gulag.GulagHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.gui.components.PlayerTabOverlay.class)
public abstract class GulagTabMixin {
   @Unique
   private GuiGraphicsExtractor hs$banco;

   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void hs$gulagRankingOnly(GuiGraphics g, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
      this.hs$banco = null;
      if (GulagHud.active()) {
         ci.cancel();
      } else if (BankRankingsClient.enabled()) {
         this.hs$banco = new GuiGraphicsExtractor(g);
         BankRankingsClient.begin(this.hs$banco);
      }
   }

   @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private int hs$bankWidth(int width) {
      return !GulagHud.active() && BankRankingsClient.enabled() ? 660 : width;
   }

   @Inject(method = "render", at = @At("RETURN"))
   private void hs$bankPanels(GuiGraphics g, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
      if (this.hs$banco != null) {
         BankRankingsClient.end(this.hs$banco);
         this.hs$banco = null;
      }
   }
}
