package ar.hombrosafio.mixin;

import ar.hombrosafio.BankRankingsClient;
import ar.hombrosafio.gulag.GulagHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public abstract class GulagTabMixin {
   @Unique
   private boolean bankLayout;

   @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
   private void hs$gulagRankingOnly(GuiGraphicsExtractor g, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
      this.bankLayout = false;
      if (GulagHud.active()) {
         ci.cancel();
      } else {
         if (BankRankingsClient.enabled()) {
            this.bankLayout = true;
            BankRankingsClient.begin(g);
         }
      }
   }

   @ModifyVariable(method = "extractRenderState", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private int hs$bankWidth(int width) {
      return !GulagHud.active() && BankRankingsClient.enabled() ? 660 : width;
   }

   @Inject(method = "extractRenderState", at = @At("RETURN"))
   private void hs$bankPanels(GuiGraphicsExtractor g, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
      if (this.bankLayout) {
         this.bankLayout = false;
         BankRankingsClient.end(g);
      }
   }
}
