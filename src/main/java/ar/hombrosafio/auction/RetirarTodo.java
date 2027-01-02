package ar.hombrosafio.auction;

import ar.hombrosafio.auction.AuctionStore.State;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class RetirarTodo {
   private RetirarTodo() {
   }

   public static void entregar(ServerPlayer var0) {
      AuctionStore var1 = AuctionHouse.data(var0);
      if (var0.containerMenu != var0.inventoryMenu && !(var0.containerMenu instanceof AuctionMenu)) {
         throw new IllegalStateException("Cerrá el otro inventario antes de retirar.");
      }

      if (!var0.containerMenu.getCarried().isEmpty()) {
         throw new IllegalStateException("Dejá el objeto del cursor en tu inventario primero.");
      }

      AuctionHouse.expire(var0);
      String var2 = var0.getUUID().toString();
      List var3 = (List)var1.state().inbox.getOrDefault(var2, List.of());
      if (var3.isEmpty()) {
         long var15 = var1.state().listings.values().stream().filter(var1x -> var1x.seller().equals(var2)).count();
         AuctionHouse.message(
            var0,
            var15 == 0L
               ? "§eNo tenés objetos para retirar."
               : "§eNo tenés objetos para retirar. Seguís teniendo " + var15 + " en venta: para sacarlos usá /ah misventas, hacé clic en el objeto y confirmá."
         );
      } else {
         Object var4 = AuctionStore.inventory(var0);
         ArrayList var5 = new ArrayList();
         int var6 = 0;
         int var7 = 0;

         for (String var9 : (List<String>)var3) {
            ItemStack var10;
            try {
               var10 = var1.decode(var9);
            } catch (RuntimeException var14) {
               var5.add(var9);
               var7++;
               continue;
            }

            ArrayList var11 = new ArrayList();

            for (ItemStack var13 : (Iterable<ItemStack>)var4) {
               var11.add(var13.copy());
            }

            if (AuctionMoney.insert(var11, var10)) {
               var4 = var11;
               var6++;
            } else {
               var5.add(var9);
            }
         }

         if (var6 > 0) {
            State var16 = var1.state().copy();
            var16.inbox.put(var2, var5);
            var1.transact(var0, (List)var4, var16);
         }

         int var17 = var5.size() - var7;
         StringBuilder var18 = new StringBuilder(var6 > 0 ? "§aRetiraste " + var6 + (var6 == 1 ? " objeto." : " objetos.") : "§cNo se pudo retirar nada.");
         if (var17 > 0) {
            var18.append(" §eNo entran ").append(var17).append(": hacé espacio y repetí /ah retirar.");
         }

         if (var7 > 0) {
            var18.append(" §cHay ").append(var7).append(" que no se pueden leer (de un mod que falta); siguen guardados.");
         }

         AuctionHouse.message(var0, var18.toString());
      }
   }
}
