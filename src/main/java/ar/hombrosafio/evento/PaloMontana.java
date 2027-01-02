package ar.hombrosafio.evento;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.Hombrosafio;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

public final class PaloMontana {
   private PaloMontana() {
   }

   public static ItemStack create() {
      ItemStack stick = new ItemStack(Items.STICK);
      stick.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lVara de la Montaña"));
      stick.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      stick.set(
         DataComponents.LORE,
         new ItemLore(
            List.of(
               Component.literal("§7Golpea a un jugador para enviarlo"),
               Component.literal("§7directamente al spawn de la Montaña."),
               Component.literal("§eItem de Eventos")
            )
         )
      );
      return stick;
   }

   public static boolean isEventStick(ItemStack stack) {
      if (stack != null && stack.is(Items.STICK)) {
         Component customName = (Component)stack.get(DataComponents.CUSTOM_NAME);
         return customName == null
               || !customName.getString().contains("Montaña") && !customName.getString().contains("Cazador") && !customName.getString().contains("Evento")
            ? Boolean.TRUE.equals(stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE))
            : true;
      } else {
         return false;
      }
   }

   public static InteractionResult handleAttack(ServerPlayer attacker, ServerPlayer victim) {
      ItemStack weapon = attacker.getMainHandItem();
      if (!isEventStick(weapon)) {
         return InteractionResult.PASS;
      }

      if (victim.level() instanceof ServerLevel level) {
         MinecraftServer server = level.getServer();
         if (server == null) {
            return InteractionResult.PASS;
         }

         Hombrosafio hombrosafio = Hombrosafio.instance();
         BlockPos arrivalPos;
         if (hombrosafio != null && hombrosafio.getSanctuary() != null) {
            arrivalPos = hombrosafio.getSanctuary().arrival();
         } else {
            arrivalPos = new BlockPos(0, 80, 0);
         }

         double originX = victim.getX();
         double originY = victim.getY();
         double originZ = victim.getZ();
         level.playSound(null, originX, originY, originZ, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 1.2F);
         level.playSound(null, originX, originY, originZ, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0F, 1.0F);
         level.sendParticles(ParticleTypes.SONIC_BOOM, originX, originY + 1.0, originZ, 1, 0.0, 0.0, 0.0, 0.0);
         level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, originX, originY + 1.0, originZ, 35, 0.5, 0.8, 0.5, 0.2);
         ServerLevel overworld = server.overworld();
         P.teleportTo(victim, overworld, arrivalPos.getX() + 0.5, arrivalPos.getY(), arrivalPos.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
         overworld.playSound(
            null, arrivalPos.getX() + 0.5, arrivalPos.getY(), arrivalPos.getZ() + 0.5, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 2.0F, 1.0F
         );
         overworld.playSound(null, arrivalPos.getX() + 0.5, arrivalPos.getY(), arrivalPos.getZ() + 0.5, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5F, 1.2F);
         overworld.sendParticles(ParticleTypes.PORTAL, arrivalPos.getX() + 0.5, arrivalPos.getY() + 1.0, arrivalPos.getZ() + 0.5, 40, 0.5, 1.0, 0.5, 0.5);
         overworld.sendParticles(
            ParticleTypes.TOTEM_OF_UNDYING, arrivalPos.getX() + 0.5, arrivalPos.getY() + 1.0, arrivalPos.getZ() + 0.5, 25, 0.5, 0.5, 0.5, 0.2
         );
         victim.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 15));
         victim.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6§l¡ENVIADO A LA MONTAÑA!")));
         victim.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§7Teletransportado por §e" + attacker.getName().getString())));
         P.sendOverlayMessage(victim, Component.literal("§c¡" + attacker.getName().getString() + " te envió a la Montaña con la Vara de Eventos!"));
         P.sendOverlayMessage(attacker, Component.literal("§a¡Enviaste a §e" + victim.getName().getString() + " §aal spawn de la Montaña!"));
         return InteractionResult.FAIL;
      } else {
         return InteractionResult.PASS;
      }
   }
}
