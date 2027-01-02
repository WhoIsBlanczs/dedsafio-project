package ar.hombrosafio.wardenbow;

import ar.hombrosafio.compat.TooltipDisplay;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

public final class WardenBowItem extends BowItem {
   public WardenBowItem(Properties properties) {
      super(properties);
   }

   /** De fabrica lleva Poder VI e Infinidad; se ponen una sola vez. */
   @Override
   public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity who, int slot, boolean selected) {
      var data = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY);
      if (level instanceof ServerLevel && !data.contains("hs_de_fabrica")) {
         var tag = data.copyTag();
         tag.putBoolean("hs_de_fabrica", true);
         stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
         if (!stack.isEnchanted()) {
            var all = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
            stack.enchant(all.getHolderOrThrow(Enchantments.POWER), 6);
            stack.enchant(all.getHolderOrThrow(Enchantments.INFINITY), 1);
         }
      }
   }

   public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
      return ar.hombrosafio.compat.P.usar(this.use26(level, player, hand), player, hand);
   }

   public InteractionResult use26(Level level, Player player, InteractionHand hand) {
      if (player.isSpectator()) {
         return InteractionResult.FAIL;
      }

      player.startUsingItem(hand);
      return InteractionResult.CONSUME;
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingTime) {
      if (user instanceof Player player && !player.isSpectator()) {
         float charge = getPowerForTime(this.getUseDuration(stack, user) - remainingTime);
         if (charge < 0.1F) {
            return;
         }

         if (level instanceof ServerLevel server) {
            int power = EnchantmentHelper.getItemEnchantmentLevel(server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.POWER), stack);
            WardenEcho echo = new WardenEcho(WardenBows.ECHO, server);
            echo.setOwner(player);
            echo.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
            echo.setShotDamage(damageForCharge(charge, power));
            echo.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, charge * 3.0F, 1.0F);
            if (!server.addFreshEntity(echo)) {
               return;
            }

            stack.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            server.playSound(
               null,
               player.getX(),
               player.getY(),
               player.getZ(),
               SoundEvents.ARROW_SHOOT,
               SoundSource.PLAYERS,
               0.8F,
               1.0F / (server.getRandom().nextFloat() * 0.4F + 1.2F) + charge * 0.5F
            );
            player.awardStat(Stats.ITEM_USED.get(this));
         }

         return;
      } else {
         return;
      }
   }

   public static float damageForCharge(float charge, int power) {
      double base = 2.0 + (power > 0 ? 0.5 * (power + 1) : 0.0);
      return (float)Math.ceil(Math.clamp(charge, 0.0F, 1.0F) * 3.0 * base);
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
      super.appendHoverText(stack, context, tooltip$, flag);
      tooltip.accept(Component.translatable("tooltip.hombrosafio.warden_bow").withStyle(ChatFormatting.DARK_AQUA));
   }
}
