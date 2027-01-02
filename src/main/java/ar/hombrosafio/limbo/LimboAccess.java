package ar.hombrosafio.limbo;

import ar.hombrosafio.auth.AuthManager;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class LimboAccess {
   public static final boolean TESTING = false;

   public static boolean allowed(Player p) {
      return p != null && !(p instanceof ServerPlayer sp && !AuthManager.getInstance().isAuthenticated(sp));
   }

   public static boolean canCraft(Player p) {
      return true;
   }

   public static boolean hiddenRecipe(ResourceLocation id) {
      return false;
   }

   public static boolean content(ItemStack s) {
      if (s.isEmpty()) {
         return false;
      }

      ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
      return id.getNamespace().equals("hombrosafio") && id.getPath().startsWith("limbo_");
   }

   public static boolean blocked(Player p, ItemStack s) {
      return content(s) && !allowed(p);
   }

   public static void register() {
      TridentesLimbo.registra();
      UseItemCallback.EVENT
         .register(ar.hombrosafio.compat.P.usar((ar.hombrosafio.compat.P.Usar)(p, l, h) -> (InteractionResult)(blocked(p, p.getItemInHand(h)) ? InteractionResult.FAIL : InteractionResult.PASS)));
      UseBlockCallback.EVENT
         .register((UseBlockCallback)(p, l, h, hit) -> (InteractionResult)(blocked(p, p.getItemInHand(h)) ? InteractionResult.FAIL : InteractionResult.PASS));
      UseEntityCallback.EVENT
         .register(
            (UseEntityCallback)(p, l, h, e, hit) -> (InteractionResult)(!blocked(p, p.getItemInHand(h)) && (!(e instanceof LimboGhost) || allowed(p))
               ? InteractionResult.PASS
               : InteractionResult.FAIL)
         );
      AttackBlockCallback.EVENT
         .register(
            (AttackBlockCallback)(p, l, h, pos, side) -> (InteractionResult)(blocked(p, p.getItemInHand(h)) ? InteractionResult.FAIL : InteractionResult.PASS)
         );
      PlayerBlockBreakEvents.BEFORE.register((Before)(l, p, pos, state, be) -> !blocked(p, p.getMainHandItem()));
      AttackEntityCallback.EVENT
         .register(
            (AttackEntityCallback)(p, l, h, e, hit) -> (InteractionResult)(!blocked(p, p.getItemInHand(h)) && (!(e instanceof LimboGhost) || allowed(p))
               ? InteractionResult.PASS
               : InteractionResult.FAIL)
         );
   }

   private LimboAccess() {
   }
}
