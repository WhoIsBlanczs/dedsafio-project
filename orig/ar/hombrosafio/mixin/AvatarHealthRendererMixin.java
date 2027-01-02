package ar.hombrosafio.mixin;

import ar.hombrosafio.PlayerHealthRenderState;
import ar.hombrosafio.gulag.GulagHud;
import ar.hombrosafio.space.Spaceship;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarHealthRendererMixin {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL")
   )
   private void hs$extractHealth(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
      if (!GulagHud.hidesName(entity.getUUID()) && !(entity.getVehicle() instanceof Spaceship)) {
         Component label = null;
         if (entity instanceof Player player && player.isAlive() && !player.isSpectator() && !state.isInvisible) {
            float ratio = player.getHealth() / Math.max(1.0F, player.getMaxHealth());
            ChatFormatting color = ratio <= 0.25F ? ChatFormatting.RED : (ratio <= 0.5F ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
            MutableComponent text = Component.literal((int)Math.ceil(player.getHealth()) + " ♥").withStyle(color);
            if (player.getAbsorptionAmount() > 0.0F) {
               text.append(Component.literal(" +" + (int)Math.ceil(player.getAbsorptionAmount())).withStyle(ChatFormatting.GOLD));
            }

            label = text;
         }

         ((PlayerHealthRenderState)state).hs$healthLabel(label);
      } else {
         state.nameTag = null;
         state.scoreText = null;
         ((PlayerHealthRenderState)state).hs$healthLabel(null);
      }
   }

   @Inject(
      method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At("TAIL")
   )
   private void hs$healthAboveName(AvatarRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
      Component label = ((PlayerHealthRenderState)state).hs$healthLabel();
      if (label != null && state.nameTag != null && state.nameTagAttachment != null) {
         pose.pushPose();
         pose.translate(0.0F, 0.25875F * (state.scoreText == null ? 1 : 2), 0.0F);
         collector.submitNameTag(pose, state.nameTagAttachment, state.showExtraEars ? -10 : 0, label, !state.isDiscrete, state.lightCoords, camera);
         pose.popPose();
      }
   }
}
