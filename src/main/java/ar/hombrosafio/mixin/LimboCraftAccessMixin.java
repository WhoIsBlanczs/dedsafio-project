package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.LimboAccess;
import java.util.Optional;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CraftingMenu.class)
public class LimboCraftAccessMixin {
   @Inject(method = "slotChangedCraftingGrid", at = @At("HEAD"), cancellable = true)
   private static void limbo$craft(
      AbstractContainerMenu menu,
      net.minecraft.world.level.Level level,
      Player player,
      CraftingContainer input,
      ResultContainer result,
      RecipeHolder<CraftingRecipe> hint,
      CallbackInfo ci
   ) {
      if (!LimboAccess.canCraft(player)) {
         Optional<RecipeHolder<CraftingRecipe>> recipe = level.getServer()
            .getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, input.asCraftInput(), level, hint);
         if (!recipe.isEmpty() && LimboAccess.hiddenRecipe(((RecipeHolder)recipe.get()).id())) {
            result.setRecipeUsed(null);
            result.setItem(0, ItemStack.EMPTY);
            menu.setRemoteSlot(0, ItemStack.EMPTY);
            ((ServerPlayer)player).connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, ItemStack.EMPTY));
            ci.cancel();
         }
      }
   }
}
