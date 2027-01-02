package ar.hombrosafio.mixin;

import ar.hombrosafio.HombrosafioCommandAccess;
import ar.hombrosafio.ModerationAudit;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
public class CommandsMixin {
   @Inject(method = "performPrefixedCommand", at = @At("HEAD"), cancellable = true)
   private void hs$onPerformPrefixedCommand(CommandSourceStack source, String command, CallbackInfo ci) {
      if (!HombrosafioCommandAccess.allow(source, command)) {
         ModerationAudit.command(source, command);
         ci.cancel();
      } else if (source.getEntity() instanceof ServerPlayer muted && !ModeratorAccess.allowCommand(muted, command)) {
         ci.cancel();
      } else if (source.getEntity() instanceof ServerPlayer p && !Gulag.allowsCommand(p, command)) {
         ci.cancel();
      } else {
         if (source.getEntity() instanceof ServerPlayer player && !AuthManager.getInstance().mayRunCommand(player, command)) {
            ci.cancel();
            AuthManager.getInstance().prompt(player);
         }
      }
   }

   @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
   private void hs$guardParsedCommands(ParseResults<CommandSourceStack> parsed, String input, CallbackInfo ci) {
      ModerationAudit.command((CommandSourceStack)parsed.getContext().getSource(), input);
      if (!HombrosafioCommandAccess.allow((CommandSourceStack)parsed.getContext().getSource(), input)) {
         ci.cancel();
      } else if (((CommandSourceStack)parsed.getContext().getSource()).getEntity() instanceof ServerPlayer muted && !ModeratorAccess.allowCommand(muted, input)
         )
       {
         ci.cancel();
      } else if (((CommandSourceStack)parsed.getContext().getSource()).getEntity() instanceof ServerPlayer p && !Gulag.allowsCommand(p, input)) {
         ci.cancel();
      } else {
         if (((CommandSourceStack)parsed.getContext().getSource()).getEntity() instanceof ServerPlayer player
            && !AuthManager.getInstance().mayRunCommand(player, input)) {
            ci.cancel();
            AuthManager.getInstance().prompt(player);
         }
      }
   }
}
