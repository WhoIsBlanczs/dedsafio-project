package ar.hombrosafio.auction;

import ar.hombrosafio.auction.AuctionMenu.View;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.LoggerFactory;

public final class PaginasMercado {
   private static final Map<AuctionMenu, Integer> ACTUAL = new WeakHashMap();
   private static Field vista;
   private static Field acciones;
   private static Field pagina;

   private PaginasMercado() {
   }

   public static LiteralCommandNode<CommandSourceStack> registrar(CommandDispatcher<CommandSourceStack> var0, LiteralArgumentBuilder<CommandSourceStack> var1) {
      var1.then(
         Commands.literal("pagina")
            .then(
               Commands.argument("numero", IntegerArgumentType.integer(1, 5000))
                  .executes(
                     var0x -> ir(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), IntegerArgumentType.getInteger(var0x, "numero") - 1, false)
                  )
            )
      );
      var1.then(Commands.literal("siguiente").executes(var0x -> ir(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), 1, true)));
      var1.then(Commands.literal("anterior").executes(var0x -> ir(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), -1, true)));
      return var0.register(var1);
   }

   private static int ir(ServerPlayer var0, int var1, boolean var2) {
      try {
         View var3 = View.MARKET;
         int var4 = 0;
         if (var0.containerMenu instanceof AuctionMenu var5) {
            View var8 = vista(var5);
            if (var8 == View.MARKET || var8 == View.OWN || var8 == View.INBOX) {
               var3 = var8;
            }

            var4 = paginaDe(var5);
         }

         abrir(var0, var3, Math.max(0, Math.min(5000, var2 ? var4 + var1 : var1)), null);
         return 1;
      } catch (RuntimeException | ReflectiveOperationException var7) {
         var0.sendSystemMessage(Component.literal("§c" + (var7.getMessage() == null ? "No se pudo pasar de página." : var7.getMessage())));
         return 0;
      }
   }

   static void ocultar(AuctionMenu var0) {
      for (int var4 : new int[]{45, 46}) {
         ItemStack var5 = var0.getContainer().getItem(var4);
         if (!var5.isEmpty() && var5.getItem() == Items.ARROW) {
            var5.set(ar.hombrosafio.compat.Componentes.ITEM_MODEL, ResourceLocation.withDefaultNamespace("air"));
         } else if (var5.getItem() == Items.GLASS_PANE) {
            var0.getContainer().setItem(var4, ItemStack.EMPTY);
         }
      }
   }

   public static void recibir(ServerPlayer var0, String var1) {
      try {
         if (!(var0.containerMenu instanceof AuctionMenu var2 && var2.stillValid(var0))) {
            return;
         }

         String var6 = var1.trim();
         if (var6.startsWith("ir:")) {
            View var4 = vista(var2);
            if (var4 == View.MARKET || var4 == View.OWN || var4 == View.INBOX) {
               abrir(var0, var4, Math.max(0, Math.min(5000, Integer.parseInt(var6.substring(3)))), null);
            }

            return;
         }

         ir(var0, var6.startsWith("-") ? -1 : 1, true);
      } catch (Exception var5) {
         LoggerFactory.getLogger("hombrosafio").warn("Mercado: no se pudo pasar de página", var5);
         var0.sendSystemMessage(Component.literal("§cNo se pudo pasar de página: " + var5));
      }
   }

   static void abrir(ServerPlayer var0, View var1, int var2, String var3) {
      try {
         if (var0.containerMenu instanceof AuctionMenu var4 && vista(var4) == var1 && var3 == null) {
            AuctionHouse.data(var0);
            AuctionHouse.expire(var0);
            AuctionMenu var10 = new AuctionMenu(var4.containerId, var0.getInventory(), var1, var2, null);
            Container var6 = var10.getContainer();
            Container var7 = var4.getContainer();

            for (int var8 = 0; var8 < 54; var8++) {
               var7.setItem(var8, var6.getItem(var8));
            }

            Map var11 = acciones(var4);
            var11.clear();
            var11.putAll(acciones(var10));
            ACTUAL.put(var4, var2);
            var4.broadcastFullState();
            return;
         }
      } catch (ReflectiveOperationException var9) {
         LoggerFactory.getLogger("hombrosafio").warn("Mercado: se vuelve a abrir la ventana", var9);
      }

      AuctionHouse.open(var0, var1, var2, var3);
   }

   private static int paginaDe(AuctionMenu var0) throws ReflectiveOperationException {
      Integer var1 = (Integer)ACTUAL.get(var0);
      if (var1 != null) {
         return var1;
      }

      if (pagina == null) {
         pagina = AuctionMenu.class.getDeclaredField("page");
         pagina.setAccessible(true);
      }

      return pagina.getInt(var0);
   }

   private static View vista(AuctionMenu var0) throws ReflectiveOperationException {
      if (vista == null) {
         vista = AuctionMenu.class.getDeclaredField("view");
         vista.setAccessible(true);
      }

      return (View)vista.get(var0);
   }

   private static Map<Integer, Runnable> acciones(AuctionMenu var0) throws ReflectiveOperationException {
      if (acciones == null) {
         acciones = AuctionMenu.class.getDeclaredField("actions");
         acciones.setAccessible(true);
      }

      return (Map<Integer, Runnable>)acciones.get(var0);
   }
}
