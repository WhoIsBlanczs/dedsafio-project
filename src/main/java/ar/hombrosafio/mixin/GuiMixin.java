package ar.hombrosafio.mixin;

import ar.hombrosafio.GreenMerchantScreen;
import ar.hombrosafio.HombrosafioTitleScreen;
import ar.hombrosafio.NetheriteHammer;
import ar.hombrosafio.compat.cliente.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(Minecraft.class)
public abstract class GuiMixin {
   @Shadow
   public ClientLevel level;
   @Shadow
   private int rightClickDelay;
   @Shadow
   private long clientTickCount;
   @Unique
   private long hs$lastHammerRepairTick = Long.MIN_VALUE;

   @Redirect(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;removed()V"))
   private void hs$keepMerchantContainerDuringThemeChange(Screen previous) {
      if (!(previous instanceof MerchantScreen) || !GreenMerchantScreen.isChangingTheme()) {
         previous.removed();
      }
   }

   @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
   private Screen hombrosafio$replaceTitleScreen(Screen screen) {
      if (FabricLoader.getInstance().isModLoaded("hombrosafio-gametest") || Boolean.getBoolean("hombro.prueba")) {
         return screen;
      } else if (screen instanceof TitleScreen) {
         return new HombrosafioTitleScreen();
      } else {
         return screen == null && this.level == null ? new HombrosafioTitleScreen() : screen;
      }
   }

   @Unique
   private boolean hs$isHammerRepair() {
      Minecraft minecraft = (Minecraft)(Object)this;
      Player target = minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player player ? player : null;
      return NetheriteHammer.isRepairInteraction(minecraft.player, target);
   }

   @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
   private void hs$oneRepairInputPerTick(CallbackInfo ci) {
      if (this.hs$isHammerRepair()) {
         if (this.hs$lastHammerRepairTick == this.clientTickCount) {
            ci.cancel();
         } else {
            this.hs$lastHammerRepairTick = this.clientTickCount;
         }
      }
   }

   @Inject(method = "startUseItem", at = @At("RETURN"))
   private void hs$noRepairInputDelay(CallbackInfo ci) {
      if (this.hs$isHammerRepair()) {
         this.rightClickDelay = 0;
      }
   }
}
