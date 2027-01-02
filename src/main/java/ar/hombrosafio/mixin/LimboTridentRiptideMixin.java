package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboContent;
import ar.hombrosafio.limbo.LimboWater;
import ar.hombrosafio.limbo.TridentesLimbo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TridentItem.class)
public abstract class LimboTridentRiptideMixin {
   @Unique
   private static boolean hs$limboBlocksRiptide(ItemStack stack, Level level, Player player) {
      if (TridentesLimbo.bloquea(stack, level, player)) {
         return true;
      }

      if (Limbo.is(level)
         && !stack.is((Item)LimboContent.ITEMS.get("limbo_trident"))
         && !(EnchantmentHelper.getTridentSpinAttackStrength(stack, player) <= 0.0F)) {
         AABB box = player.getBoundingBox().deflate(0.001);

         for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            FluidState fluid = level.getFluidState(pos);
            if (fluid.getType() instanceof LimboWater && pos.getY() + fluid.getHeight(level, pos) > box.minY) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @Inject(method = "use", at = @At("HEAD"), cancellable = true)
   private void hs$startRiptide(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<net.minecraft.world.InteractionResultHolder<ItemStack>> cir) {
      if (hs$limboBlocksRiptide(player.getItemInHand(hand), level, player)) {
         cir.setReturnValue(net.minecraft.world.InteractionResultHolder.fail(player.getItemInHand(hand)));
      }
   }

   @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
   private void hs$releaseRiptide(ItemStack stack, Level level, LivingEntity entity, int remaining, org.spongepowered.asm.mixin.injection.callback.CallbackInfo cir) {
      if (entity instanceof Player player && hs$limboBlocksRiptide(stack, level, player)) {
         cir.cancel();
      }
   }
}
