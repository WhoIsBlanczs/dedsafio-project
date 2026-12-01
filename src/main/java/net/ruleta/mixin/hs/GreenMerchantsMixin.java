package net.ruleta.mixin.hs;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import ar.hombrosafio.MerchantKind;
import net.ruleta.ComercianteHS;

/** El precio en cristales del producto de cada comerciante sale de lo guardado en el Panel. */
@Pseudo
@Mixin(targets = "ar.hombrosafio.GreenMerchants", remap = false)
public abstract class GreenMerchantsMixin {
	@Redirect(
		method = "createOffers(Lar/hombrosafio/MerchantKind;I[ILjava/util/List;)Lnet/minecraft/world/item/trading/MerchantOffers;",
		at = @At(value = "FIELD", target = "Lar/hombrosafio/MerchantKind;price:I", opcode = org.objectweb.asm.Opcodes.GETFIELD),
		require = 0
	)
	private static int ruleta$precio(MerchantKind k) {
		return ComercianteHS.precio(k.id, k.price);
	}
}
