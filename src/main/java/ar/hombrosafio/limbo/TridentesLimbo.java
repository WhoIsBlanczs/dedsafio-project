package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import java.util.List;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

public final class TridentesLimbo {
   private TridentesLimbo() {
   }

   static boolean mal(ItemStack var0, Level var1) {
      return !var0.isEmpty() && var0.getItem() instanceof TridentItem var2 && var2 == LimboContent.ITEMS.get("limbo_trident") != Limbo.is(var1);
   }

   public static boolean bloquea(ItemStack var0, Level var1, Player var2) {
      if (!mal(var0, var1)) {
         return false;
      }

      P.sendOverlayMessage(var2, 
         Component.literal(Limbo.is(var1) ? "§cEn el Limbo solo funciona el Tridente del Limbo" : "§cEl Tridente del Limbo solo funciona en el Limbo")
      );
      return true;
   }

   public static void registra() {
      AttackEntityCallback.EVENT
         .register(
            (AttackEntityCallback)(var0, var1, var2, var3, var4) -> (InteractionResult)(!var0.isSpectator() && bloquea(var0.getItemInHand(var2), var1, var0)
               ? InteractionResult.FAIL
               : InteractionResult.PASS)
         );
   }

   public static Properties descripcion(Properties var0) {
      return var0.component(
         DataComponents.LORE,
         new ItemLore(List.of(Component.literal("Solo funciona en el Limbo").withStyle(var0x -> var0x.withColor(ChatFormatting.GRAY).withItalic(false))))
      );
   }
}
