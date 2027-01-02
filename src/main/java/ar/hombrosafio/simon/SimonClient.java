package ar.hombrosafio.simon;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;

public final class SimonClient {
   private SimonClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(
         SimonGlowPayload.TYPE, (payload, context) -> context.client().execute(() -> SimonGlowState.set(new HashSet(payload.players())))
      );
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> SimonGlowState.set(Set.of()));
   }
}
