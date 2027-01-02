package ar.hombrosafio;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CustomTotemClientEffects {
   private static Player pendingPlayer;

   private CustomTotemClientEffects() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(
         TotemActivationPayload.TYPE, (payload, context) -> context.client().execute(() -> pendingPlayer = context.client().player)
      );
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> pendingPlayer = null);
   }

   public static ItemStack takeActivation(Player player) {
      if (pendingPlayer != player) {
         return ItemStack.EMPTY;
      }

      pendingPlayer = null;
      return new ItemStack(CustomTotems.EON);
   }
}
