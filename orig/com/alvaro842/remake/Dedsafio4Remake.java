package com.alvaro842.remake;

import com.alvaro842.remake.network.RiftStylePayload;
import com.alvaro842.remake.network.RiftSyncPayload;
import com.alvaro842.remake.server.RiftEvent;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;

public final class Dedsafio4Remake implements ModInitializer {
   public static final String MODID = "dedsafio4remake";

   public void onInitialize() {
      PayloadTypeRegistry.clientboundPlay().register(RiftStylePayload.TYPE, RiftStylePayload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(RiftSyncPayload.TYPE, RiftSyncPayload.STREAM_CODEC);
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, access, environment) -> RiftEvent.register(dispatcher));
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> RiftEvent.syncTo(handler.player));
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> RiftEvent.clear());
   }
}
