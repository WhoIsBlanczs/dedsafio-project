package ar.hombrosafio.mixin;

import ar.hombrosafio.CustomTotems;
import ar.hombrosafio.coliseo.MapacheCutsceneClient;
import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.musica.FadeClient;
import ar.hombrosafio.space.FlightVisuals;
import ar.hombrosafio.space.OrbitSkyRenderer;
import ar.hombrosafio.space.Spaceship;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//CLIENTE
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
public abstract class FadeHiddenGuiMixin {
   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0))
   private void hs$fadeWithoutHud(DeltaTracker delta, boolean renderLevel, CallbackInfo info, @Local GuiGraphics graphics) {
      if (renderLevel && Minecraft.getInstance().level != null && Minecraft.getInstance().options.hideGui) {
         GuiGraphicsExtractor g = new GuiGraphicsExtractor(graphics);
         FadeClient.draw(g, delta.getGameTimeDeltaPartialTick(false));
         MapacheCutsceneClient.drawBars(g);
      }
   }

   @Inject(method = "getNightVisionScale", at = @At("HEAD"), cancellable = true)
   private static void hs$steadyLimboVision(LivingEntity entity, float partial, CallbackInfoReturnable<Float> cir) {
      if (entity instanceof Player player && CustomTotems.hasLimbo(player)) {
         cir.setReturnValue(1.0F);
      }
   }

   @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
   private void ship$warpFov(Camera camera, float partial, boolean useSetting, CallbackInfoReturnable<Double> cir) {
      float jump = OrbitSkyRenderer.jumpProgress();
      if (jump >= 0.0F) {
         cir.setReturnValue(Math.min(160.0, (Double)cir.getReturnValue() * FlightVisuals.warpFov(jump)));
      }

      Entity entity = Minecraft.getInstance().getCameraEntity();
      if (entity != null && entity.getVehicle() instanceof Spaceship ship && ship.phase() == 15) {
         double max = Settings.NAVE_VELOCIDAD.get() / 20.0;
         double over = Math.clamp((ship.getDeltaMovement().length() - max) / (max * 1.5), 0.0, 1.0);
         cir.setReturnValue((Double)cir.getReturnValue() * (1.0 + 0.22 * over));
      }
   }
}
