package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class DimensionesFuera implements ModInitializer {
   private static final Set<String> FUERA = Set.of(
      "ghostsafio:espacio", "ghostsafio:gleba", "ghostsafio:jurasico", "modminds:limbo", "modminds:mounstrosity_dimension", "nexo:prehistorico"
   );

   public static boolean fuera(ResourceKey<Level> var0) {
      return var0 != null && FUERA.contains(var0.location().toString());
   }

   public static ServerLevel nivel(MinecraftServer var0, ResourceKey<Level> var1) {
      return fuera(var1) ? null : var0.getLevel(var1);
   }

   public void onInitialize() {
      ServerTickEvents.END_SERVER_TICK.register((EndTick)var0 -> {
         if (var0.getTickCount() % 20 == 11) {
            for (ServerPlayer var2 : List.copyOf(var0.getPlayerList().getPlayers())) {
               if (var2.isAlive() && fuera(var2.level().dimension())) {
                  sacar(var0, var2);
               }
            }
         }
      });
   }

   private static void sacar(MinecraftServer var0, ServerPlayer var1) {
      ServerLevel var2 = var0.overworld();
      BlockPos var3 = var1.adjustSpawnLocation(var2, P.getRespawnData(var2).pos());
      var1.stopRiding();
      P.teleportTo(var1, var2, var3.getX() + 0.5, var3.getY(), var3.getZ() + 0.5, Set.of(), var1.getYRot(), var1.getXRot(), true);
      var1.fallDistance = (float)(0.0);
      var1.sendSystemMessage(Component.literal("§eEsa dimensión ya no existe. Volviste al spawn."));
   }
}
