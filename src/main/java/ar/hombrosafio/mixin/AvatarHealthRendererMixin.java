package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.gulag.GulagHud;
import ar.hombrosafio.space.Spaceship;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.scores.DisplaySlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
public abstract class AvatarHealthRendererMixin {
   @Unique
   private static final String HS$NAME = "renderNameTag(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V";

   @Inject(method = HS$NAME, at = @At("HEAD"), cancellable = true)
   private void hs$hideName(AbstractClientPlayer who, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial, CallbackInfo ci) {
      if (GulagHud.hidesName(who.getUUID()) || who.getVehicle() instanceof Spaceship) {
         ci.cancel();
      }
   }

   @Inject(method = HS$NAME, at = @At("TAIL"))
   private void hs$healthAboveName(AbstractClientPlayer who, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial, CallbackInfo ci) {
      if (who.isAlive() && !who.isSpectator() && !who.isInvisible()) {
         float ratio = who.getHealth() / Math.max(1.0F, who.getMaxHealth());
         ChatFormatting color = ratio <= 0.25F ? ChatFormatting.RED : (ratio <= 0.5F ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
         MutableComponent text = Component.literal((int)Math.ceil(who.getHealth()) + " ♥").withStyle(color);
         if (who.getAbsorptionAmount() > 0.0F) {
            text.append(Component.literal(" +" + (int)Math.ceil(who.getAbsorptionAmount())).withStyle(ChatFormatting.GOLD));
         }

         boolean score = who.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < 100.0 && who.getScoreboard().getDisplayObjective(DisplaySlot.BELOW_NAME) != null;
         pose.pushPose();
         pose.translate(0.0F, 0.25875F * (score ? 2 : 1), 0.0F);
         new SubmitNodeCollector(buffers).submitNameTag(pose, who.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, who.getViewYRot(partial)), "deadmau5".equals(who.getGameProfile().getName()) ? -10 : 0, text, !who.isDiscrete(), light, CameraRenderState.ya());
         pose.popPose();
      }
   }
}
