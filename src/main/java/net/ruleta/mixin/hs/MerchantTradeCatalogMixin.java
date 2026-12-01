package net.ruleta.mixin.hs;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.util.RandomSource;

import ar.hombrosafio.MerchantTradeCatalog;
import net.ruleta.ComercianteHS;

/** Las compras del Comerciante verde salen de lo guardado en el Panel (si hay algo guardado). */
@Pseudo
@Mixin(targets = "ar.hombrosafio.MerchantTradeCatalog", remap = false)
public abstract class MerchantTradeCatalogMixin {
	@Inject(method = "roll", at = @At("HEAD"), cancellable = true, require = 0)
	private static void ruleta$tirar(RandomSource r, CallbackInfoReturnable<List<MerchantTradeCatalog.Buy>> cir) {
		if (ComercianteHS.activo()) {
			cir.setReturnValue(ComercianteHS.tirar(r));
		}
	}

	@Inject(method = "isValid", at = @At("HEAD"), cancellable = true, require = 0)
	private static void ruleta$valido(List<MerchantTradeCatalog.Buy> l, CallbackInfoReturnable<Boolean> cir) {
		if (ComercianteHS.activo()) {
			cir.setReturnValue(ComercianteHS.encaja(l));
		}
	}
}
