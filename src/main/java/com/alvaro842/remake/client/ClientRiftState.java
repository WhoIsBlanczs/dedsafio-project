package com.alvaro842.remake.client;

import com.alvaro842.remake.RiftTimeline;
import com.alvaro842.remake.network.RiftSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;

public final class ClientRiftState {
   private static RiftSyncPayload state = RiftSyncPayload.NONE;
   private static boolean orange;
   static float seconds;
   static float spread;
   static float sweep;
   static float line;
   static float open;
   static float fade;
   static float seed;

   public static void orange(boolean value) {
      orange = value;
   }

   public static boolean orange() {
      return orange;
   }

   private ClientRiftState() {
   }

   public static void accept(RiftSyncPayload payload) {
      state = payload;
   }

   public static void clear() {
      state = RiftSyncPayload.NONE;
      orange = false;
   }

   static boolean update(float partialTick) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && level.dimension() == Level.OVERWORLD) {
         long now = level.getGameTime();
         if (!RiftTimeline.isVisible(now, state.startTick(), state.stopTick())) {
            return false;
         }

         seconds = Math.max(0.0F, ((float)(now - state.startTick()) + partialTick) / 20.0F);
         float phase = RiftTimeline.phase(now, state.startTick(), state.stopTick(), partialTick, orange ? 11.0F : 21.5F);
         spread = RiftTimeline.spread(phase);
         sweep = RiftTimeline.sweep(phase);
         line = orange ? -1.0F : RiftTimeline.line(phase);
         open = orange ? 0.0F : RiftTimeline.open(phase);
         fade = 1.0F;
         seed = (state.seed() & 65535) / 65536.0F;
         return fade > 0.0F && (state.stopTick() < 0L || phase > 0.0F);
      } else {
         return false;
      }
   }

   static float coverage(float partialTick) {
      return update(partialTick) ? spread * fade : 0.0F;
   }
}
