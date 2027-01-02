package ar.hombrosafio;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;

public final class FogatasCliente implements ClientModInitializer {
   private static volatile List<BlockPos> sitios = List.of();

   public static boolean toca(BlockPos var0) {
      for (BlockPos var2 : sitios) {
         if (Math.abs(var0.getY() - var2.getY()) < 12 && Math.hypot(var0.getX() - var2.getX(), var0.getZ() - var2.getZ()) <= 7.0) {
            return true;
         }
      }

      return false;
   }

   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(FogatasPayload.TYPE, (var0, var1) -> sitios = var0.sitios());
      UseBlockCallback.EVENT.register((UseBlockCallback)(var0, var1, var2, var3) -> {
         if (var1.isClientSide() && !sitios.isEmpty() && Level.OVERWORLD.equals(var1.dimension())) {
            BlockPos var4 = var3.getBlockPos();
            if (toca(var4) && !SpawnProtection.isSpawnStorage(var1.getBlockState(var4))) {
               if (var2 == InteractionHand.MAIN_HAND) {
                  ClientPlayNetworking.send(new SanctuaryActionPayload("open_fire", ""));
               }

               return InteractionResult.FAIL;
            } else {
               return InteractionResult.PASS;
            }
         } else {
            return InteractionResult.PASS;
         }
      });
   }
}
