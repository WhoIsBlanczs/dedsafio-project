package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.OfflineWhitelist;
import ar.hombrosafio.auth.OfflineWhitelistArgument;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.server.commands.WhitelistCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WhitelistCommand.class)
public abstract class OfflineWhitelistMixin {
   @Redirect(
      method = "register",
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/brigadier/CommandDispatcher;register(Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;)Lcom/mojang/brigadier/tree/LiteralCommandNode;"
      )
   )
   private static LiteralCommandNode<CommandSourceStack> hs$moderatorWhitelist(
      CommandDispatcher<CommandSourceStack> dispatcher, LiteralArgumentBuilder<CommandSourceStack> root
   ) {
      return dispatcher.register(OfflineWhitelist.restrictTree(root));
   }

   @Redirect(
      method = "register",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/commands/arguments/GameProfileArgument;gameProfile()Lnet/minecraft/commands/arguments/GameProfileArgument;",
         ordinal = 0
      )
   )
   private static GameProfileArgument hs$offlineAdd() {
      return new OfflineWhitelistArgument(false);
   }

   @Redirect(
      method = "register",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/commands/arguments/GameProfileArgument;gameProfile()Lnet/minecraft/commands/arguments/GameProfileArgument;",
         ordinal = 1
      )
   )
   private static GameProfileArgument hs$offlineRemove() {
      return new OfflineWhitelistArgument(true);
   }
}
