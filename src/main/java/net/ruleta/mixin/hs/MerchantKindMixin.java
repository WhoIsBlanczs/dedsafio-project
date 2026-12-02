package net.ruleta.mixin.hs;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import ar.hombrosafio.MerchantKind;
import net.minecraft.util.RandomSource;
import net.ruleta.ComercianteHS;

/** Los productos quitados en el Panel (bolsas, vitalidad, protección o curación) no los vende ningún Comerciante verde. */
@Pseudo
@Mixin(targets = "ar.hombrosafio.MerchantKind", remap = false)
public abstract class MerchantKindMixin {
	private static List<MerchantKind> ruleta$permitidos() {
		List<MerchantKind> l = new ArrayList<>();

		for (MerchantKind k : MerchantKind.values()) {
			if (ComercianteHS.vende(k.id)) {
				l.add(k);
			}
		}

		return l;
	}

	@Inject(method = "activeKind", at = @At("RETURN"), cancellable = true, require = 0)
	private void ruleta$activo(CallbackInfoReturnable<MerchantKind> cir) {
		MerchantKind k = cir.getReturnValue();
		if (k != null && !ComercianteHS.vende(k.id)) {
			List<MerchantKind> l = ruleta$permitidos();
			if (!l.isEmpty()) {
				cir.setReturnValue(l.get(Math.floorMod(k.id.hashCode(), l.size())));
			}
		}
	}

	@Inject(method = "random", at = @At("RETURN"), cancellable = true, require = 0)
	private static void ruleta$azar(RandomSource r, CallbackInfoReturnable<MerchantKind> cir) {
		MerchantKind k = cir.getReturnValue();
		if (k != null && !ComercianteHS.vende(k.id)) {
			List<MerchantKind> l = ruleta$permitidos();
			if (!l.isEmpty()) {
				cir.setReturnValue(l.get(r.nextInt(l.size())));
			}
		}
	}

	@Inject(method = "another", at = @At("RETURN"), cancellable = true, require = 0)
	private void ruleta$otro(RandomSource r, CallbackInfoReturnable<MerchantKind> cir) {
		MerchantKind k = cir.getReturnValue();
		if (k != null && !ComercianteHS.vende(k.id)) {
			List<MerchantKind> l = ruleta$permitidos();
			l.remove((Object)this);
			if (!l.isEmpty()) {
				cir.setReturnValue(l.get(r.nextInt(l.size())));
			}
		}
	}
}
