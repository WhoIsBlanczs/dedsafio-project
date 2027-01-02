package ar.hombrosafio;

import ar.hombrosafio.auth.AuthManager;
import java.util.Set;
import me.lucko.fabric.api.permissions.v0.PermissionCheckEvent;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

final class LedgerModeratorPermissions {
   private static final Set<String> READ = Set.of(
      "ledger.commands.root",
      "ledger.commands.player",
      "ledger.commands.tp",
      "ledger.commands.inspect",
      "ledger.commands.search",
      "ledger.commands.lookup",
      "ledger.commands.page",
      "ledger.commands.status"
   );

   static void register() {
      PermissionCheckEvent.EVENT
         .register(
            (PermissionCheckEvent)(source, permission) -> {
               if (source instanceof CommandSourceStack stack
                  && stack.getEntity() instanceof ServerPlayer p
                  && ModeratorAccess.moderator(p)
                  && !ModeratorAccess.admin(stack)) {
                  if (!AuthManager.getInstance().isAuthenticated(p)) {
                     return TriState.FALSE;
                  }

                  if (permission.startsWith("ledger.")) {
                     return !READ.contains(permission) && !permission.startsWith("ledger.parameter.") ? TriState.FALSE : TriState.TRUE;
                  }
               }

               return TriState.DEFAULT;
            }
         );
   }
}
