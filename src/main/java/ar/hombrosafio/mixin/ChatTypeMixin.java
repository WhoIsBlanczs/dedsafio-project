package ar.hombrosafio.mixin;

import ar.hombrosafio.ChatPresentation;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.ChatType.Bound;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatType.class)
public abstract class ChatTypeMixin {
   @Inject(
      method = "bind(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/chat/ChatType$Bound;",
      at = @At("RETURN"),
      cancellable = true
   )
   private static void hs$greenChatName(ResourceKey<ChatType> type, Entity entity, CallbackInfoReturnable<Bound> cir) {
      if (entity instanceof Player player) {
         Bound bound = (Bound)cir.getReturnValue();
         cir.setReturnValue(new Bound(bound.chatType(), ChatPresentation.playerName(player), bound.targetName()));
      }
   }

   @Inject(
      method = "bind(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/commands/CommandSourceStack;)Lnet/minecraft/network/chat/ChatType$Bound;",
      at = @At("RETURN"),
      cancellable = true
   )
   private static void hs$greenCommandChatName(ResourceKey<ChatType> type, CommandSourceStack source, CallbackInfoReturnable<Bound> cir) {
      if (source.getEntity() instanceof Player player) {
         Bound bound = (Bound)cir.getReturnValue();
         cir.setReturnValue(new Bound(bound.chatType(), ChatPresentation.playerName(player), bound.targetName()));
      }
   }
}
