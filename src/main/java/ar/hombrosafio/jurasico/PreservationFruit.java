package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

public final class PreservationFruit {
   public static final int DURATION_TICKS = 72000;
   private static final String ACTIVE = "hs_preservation_active";
   private static final String DEATH = "hs_preservation_death";
   public static final AttachmentType<Integer> REMAINING = AttachmentRegistry.create(
      JurassicContent.id("inventory_preservation_ticks"),
      builder -> builder.persistent(Codec.intRange(0, 72000)).syncWith((net.minecraft.network.codec.StreamCodec)ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
   );

   private PreservationFruit() {
   }

   private static AttachmentTarget data(Player p) {
      return p;
   }

   public static int remaining(Player p) {
      return Math.max(0, (Integer)data(p).getAttachedOrElse(REMAINING, 0));
   }

   public static boolean active(ServerPlayer p) {
      return remaining(p) > 0;
   }

   public static boolean keepingDeathInventory(ServerPlayer p) {
      return P.entityTags(p).contains("hs_preservation_death");
   }

   public static void register() {
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> server.getPlayerList().getPlayers().forEach(PreservationFruit::tick));
   }

   public static void tick(ServerPlayer p) {
      int ticks = remaining(p);
      if (p.isAlive() && ticks > 0) {
         if (ticks == 1) {
            data(p).removeAttached(REMAINING);
         } else {
            data(p).setAttached(REMAINING, ticks - 1);
         }
      }
   }

   public static void activate(ServerPlayer p) {
      P.entityTags(p).remove("hs_preservation_active");
      p.removeEffect(JurassicContent.PRESERVATION);
      data(p).setAttached(REMAINING, 72000);
      P.sendOverlayMessage(p, Component.translatable("message.hombrosafio.conservation.active").withColor(5636095));
   }

   public static void beginDeath(ServerPlayer p) {
      if (active(p)) {
         P.entityTags(p).add("hs_preservation_death");
      }

      P.entityTags(p).remove("hs_preservation_active");
      data(p).removeAttached(REMAINING);
      p.removeEffect(JurassicContent.PRESERVATION);
   }

   public static void migrateLegacy(ServerPlayer p) {
      boolean permanent = P.entityTags(p).remove("hs_preservation_active");
      MobEffectInstance legacy = p.getEffect(JurassicContent.PRESERVATION);
      if (!active(p)) {
         int ticks = legacy != null ? (legacy.isInfiniteDuration() ? 72000 : Math.clamp(legacy.getDuration(), 0, 72000)) : (permanent ? 72000 : 0);
         if (ticks > 0) {
            data(p).setAttached(REMAINING, ticks);
         }
      }

      if (legacy != null) {
         p.removeEffect(JurassicContent.PRESERVATION);
      }
   }

   public static void restore(ServerPlayer replacement, ServerPlayer previous, boolean restoreAll) {
      if (keepingDeathInventory(previous)) {
         replacement.getInventory().replaceWith(previous.getInventory());
         replacement.experienceLevel = previous.experienceLevel;
         replacement.totalExperience = previous.totalExperience;
         replacement.experienceProgress = previous.experienceProgress;
         P.entityTags(replacement).remove("hs_preservation_active");
         P.entityTags(replacement).remove("hs_preservation_death");
         data(replacement).removeAttached(REMAINING);
         replacement.removeEffect(JurassicContent.PRESERVATION);
         P.entityTags(previous).remove("hs_preservation_death");
      } else if (restoreAll && active(previous)) {
         data(replacement).setAttached(REMAINING, remaining(previous));
      }
   }
}
