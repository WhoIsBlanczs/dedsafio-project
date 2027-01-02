package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;

public final class QueenArenaProtection {
   public static void register() {
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, tile) -> !QueenArena.protectedAt(level, pos));
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, level, hand, hit) -> {
               Item item = player.getItemInHand(hand).getItem();
               boolean edit = item instanceof BlockItem
                  || item instanceof BucketItem
                  || item == Items.FLINT_AND_STEEL
                  || item == Items.FIRE_CHARGE
                  || item == Items.BONE_MEAL;
               if (edit && (QueenArena.protectedAt(level, hit.getBlockPos()) || QueenArena.protectedAt(level, hit.getBlockPos().relative(hit.getDirection())))) {
                  if (player instanceof ServerPlayer p) {
                     P.sendOverlayMessage(p, Component.literal("La arena de la Reina está protegida."));
                  }

                  return InteractionResult.FAIL;
               } else {
                  return InteractionResult.PASS;
               }
            }
         );
      UseItemCallback.EVENT
         .register(ar.hombrosafio.compat.P.usar((ar.hombrosafio.compat.P.Usar)(player, level, hand) -> {
               if (!(player.getItemInHand(hand).getItem() instanceof BucketItem)) {
                  return InteractionResult.PASS;
               } else {
                  return (InteractionResult)(!(
                        player.pick(6.0, 0.0F, false) instanceof BlockHitResult block
                           && (
                              QueenArena.protectedAt(level, block.getBlockPos())
                                 || QueenArena.protectedAt(level, block.getBlockPos().relative(block.getDirection()))
                           )
                     )
                     ? InteractionResult.PASS
                     : InteractionResult.FAIL);
               }
            }
         ));
   }
}
