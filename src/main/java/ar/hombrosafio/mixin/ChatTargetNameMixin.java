package ar.hombrosafio.mixin;

import ar.hombrosafio.ChatPresentation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ChatType.Bound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Bound.class)
public abstract class ChatTargetNameMixin {
   @ModifyVariable(method = "withTargetName", at = @At("HEAD"), argsOnly = true)
   private Component hs$greenWhisperRecipient(Component target) {
      return (Component)(((Bound)(Object)this).chatType().is(ChatType.MSG_COMMAND_OUTGOING)
         ? ChatPresentation.recolor(target, ChatPresentation.PLAYER_NAME_COLOR)
         : target);
   }

   @Inject(method = "decorate", at = @At("HEAD"), cancellable = true)
   private void hs$formatChatMessage(Component content, CallbackInfoReturnable<Component> cir) {
      Bound bound = (Bound)(Object)this;
      if (bound.chatType().is(ChatType.CHAT)) {
         Component formattedName = bound.name();
         if (!ChatPresentation.hasAdminPrefix(formattedName)
            && (formattedName.getStyle().getColor() == null || formattedName.getStyle().getColor().getValue() == 5635925)) {
            formattedName = ChatPresentation.recolor(formattedName, ChatPresentation.PLAYER_NAME_COLOR);
         }

         cir.setReturnValue(Component.empty().append(formattedName).append(Component.literal(": ").withStyle(ChatFormatting.WHITE)).append(content));
      }
   }

   @Inject(method = "decorateNarration", at = @At("HEAD"), cancellable = true)
   private void hs$formatChatNarration(Component content, CallbackInfoReturnable<Component> cir) {
      Bound bound = (Bound)(Object)this;
      if (bound.chatType().is(ChatType.CHAT)) {
         cir.setReturnValue(Component.literal(bound.name().getString() + " dice " + content.getString()));
      }
   }
}
