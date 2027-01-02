package com.alvaro842.remake.client;

import com.alvaro842.remake.network.RiftStylePayload;
import com.alvaro842.remake.network.RiftSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;

public final class Dedsafio4RemakeClient implements ClientModInitializer {
   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(
         RiftStylePayload.TYPE, (payload, context) -> context.client().execute(() -> ClientRiftState.orange(payload.orange()))
      );
      ClientPlayNetworking.registerGlobalReceiver(RiftSyncPayload.TYPE, (payload, context) -> context.client().execute(() -> ClientRiftState.accept(payload)));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> ClientRiftState.clear());
   }
}
