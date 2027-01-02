package ar.hombrosafio.gulag;

import ar.hombrosafio.Casino;
import ar.hombrosafio.ChipTier;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.SafeFunds;
import ar.hombrosafio.SafeManager;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auction.AdminAuctions;
import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.gulag.GulagData.ReturnState;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class ApuestasGulag {
   private static final ChipTier[] FICHAS = new ChipTier[]{ChipTier.BLUE, ChipTier.GREEN, ChipTier.RED};

   private ApuestasGulag() {
   }

   static void antes(ServerPlayer var0, long var1) {
      GulagData var3 = Gulag.data();
      if (!var3.pillarsRunning && !var3.buildBattleRunning) {
         Hombrosafio var4 = Hombrosafio.instance();
         PlayerState var5 = var4.getPlayerState(var0);
         if (var5 != null) {
            long var6 = AdminAuctions.reserved(var0.level().getServer(), var0.getUUID());
            SafeFunds var8 = SafeFunds.ofRaw(var5.safeRed, var5.safeGreen, var5.safeBlue);
            BigInteger var9 = BigInteger.valueOf(var1).add(BigInteger.valueOf(var6)).subtract(var8.value());
            if (var9.signum() > 0) {
               ArrayList var10 = new ArrayList();
               ReturnState var11 = (ReturnState)var3.returns.get(var0.getUUID().toString());
               ArrayList var12 = null;
               RegistryOps var13 = null;
               if (var11 == null) {
                  sumar(var0.getInventory(), var10);
               } else {
                  var13 = var0.registryAccess().createSerializationContext(JsonOps.INSTANCE);
                  var12 = new ArrayList();

                  for (String var15 : var11.inventory) {
                     var12.add((ItemStack)ItemStack.OPTIONAL_CODEC.parse(var13, JsonParser.parseString(var15)).getOrThrow());
                  }

                  var10.addAll(var12);
               }

               sumar(var0.getEnderChestInventory(), var10);
               int[] var20 = new int[var10.size()];
               long var21 = elegir(var10, var9.longValueExact(), var20);
               if (var21 < 0L) {
                  BigInteger var22 = var8.value().subtract(BigInteger.valueOf(var6)).max(BigInteger.ZERO).add(BigInteger.valueOf(-1L - var21));
                  throw new IllegalArgumentException(
                     "No te alcanza: querés apostar "
                        + AuctionMoney.format(var1)
                        + " y podés usar "
                        + AuctionMoney.format(var22.longValueExact())
                        + (var6 > 0L ? " (tenés " + AuctionMoney.format(var6) + " apartadas por la subasta que vas ganando)" : "")
                        + ". El banco de la hermandad no cuenta. El número va en azules; también podés escribir el color: /gulag apostar <nick> 2 roja."
                  );
               }

               SafeFunds var17 = var8.credit(1L, var21);
               poner(var5, var17);

               try {
                  var4.persist();
               } catch (RuntimeException var19) {
                  poner(var5, var8);
                  throw new IllegalArgumentException("No se pudo guardar el cajero. No se apostó nada.");
               }

               for (int var18 = 0; var18 < var20.length; var18++) {
                  if (var20[var18] > 0) {
                     ((ItemStack)var10.get(var18)).shrink(var20[var18]);
                  }
               }

               if (var11 != null) {
                  for (int var23 = 0; var23 < var12.size(); var23++) {
                     if (var20[var23] > 0) {
                        var11.inventory
                           .set(var23, ((JsonElement)ItemStack.OPTIONAL_CODEC.encodeStart(var13, (ItemStack)var12.get(var23)).getOrThrow()).toString());
                     }
                  }

                  Gulag.save();
               }

               var0.getInventory().setChanged();
               var0.getEnderChestInventory().setChanged();
               SafeManager.sync(var0);
               var0.containerMenu.broadcastChanges();
            }
         }
      } else {
         throw new IllegalArgumentException("Las apuestas se cierran al empezar la partida.");
      }
   }

   private static void sumar(Container var0, List<ItemStack> var1) {
      for (int var2 = 0; var2 < var0.getContainerSize(); var2++) {
         var1.add(var0.getItem(var2));
      }
   }

   static long elegir(List<ItemStack> var0, long var1, int[] var3) {
      long var4 = 0L;

      for (ChipTier var9 : FICHAS) {
         for (int var10 = 0; var10 < var0.size() && var4 < var1; var10++) {
            ItemStack var11 = (ItemStack)var0.get(var10);
            if (!var11.isEmpty() && var11.is(Casino.chip(var9))) {
               long var12 = Math.min(var11.getCount(), (var1 - var4 - 1L) / var9.value + 1L);
               var3[var10] = (int)var12;
               var4 += var12 * var9.value;
            }
         }
      }

      return var4 >= var1 ? var4 : -1L - var4;
   }

   private static void poner(PlayerState var0, SafeFunds var1) {
      var0.safeRed = var1.red();
      var0.safeGreen = var1.green();
      var0.safeBlue = var1.blue();
   }

   public static void alCerrar(Player var0) {
      if (var0 instanceof ServerPlayer var1 && var1.connection != null) {
         SafeManager.sync(var1);
      }
   }

   static boolean permitido(Set<?> var0, Object var1) {
      String var2 = String.valueOf(var1).toLowerCase(Locale.ROOT);
      return var0.contains(var1) || var2.equals("subasta") || var2.equals("minecraft:subasta");
   }
}
