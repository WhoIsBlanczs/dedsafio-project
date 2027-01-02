package ar.hombrosafio.mixin;

import ar.hombrosafio.DisabledNetheriteArmor;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemInput.class)
public abstract class DisabledArmorCommandMixin {
   @Inject(method = "createItemStack", at = @At("HEAD"), cancellable = true)
   private void hs$rejectNetheriteArmor(int count, boolean checkSize, CallbackInfoReturnable<ItemStack> cir) throws CommandSyntaxException {
      if (DisabledNetheriteArmor.isBlocked((Item)((ItemInput)(Object)this).getItem())) {
         throw new SimpleCommandExceptionType(Component.translatable("message.hombrosafio.netherite_armor_disabled")).create();
      }
   }
}
