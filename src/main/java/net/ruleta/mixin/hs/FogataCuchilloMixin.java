package net.ruleta.mixin.hs;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import ar.hombrosafio.RevivalMethod;
import ar.hombrosafio.SanctuaryActionPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ruleta.CuchilloResurreccion;

/**
 * La fogata de Micosafío también revive con el Cuchillo de la Resurrección (de WatonStudio): funciona como la cuchara
 * (hace falta tener tu alma y se gasta al terminar el ritual), pero el cuchillo no se consume.
 */
@Pseudo
@Mixin(targets = "ar.hombrosafio.Hombrosafio", remap = false)
public abstract class FogataCuchilloMixin {
	@Shadow
	private MinecraftServer server;
	@Shadow
	private int ritualTicks;

	@Shadow
	abstract boolean startRevival(ServerPlayer actor, ServerPlayer target, RevivalMethod method);

	/** El ritual en curso se pagó con el cuchillo. */
	@Unique
	private boolean ruleta$cuchillo;
	@Unique
	private boolean ruleta$pidiendoCuchillo;

	@Inject(method = "handleSanctuaryAction", at = @At("HEAD"), cancellable = true, require = 0)
	private void ruleta$reviveCuchillo(ServerPlayer jugador, SanctuaryActionPayload payload, CallbackInfo ci) {
		if (!"revive_cuchillo".equals(payload.action())) {
			return;
		}

		ci.cancel();
		UUID objetivo;

		try {
			objetivo = UUID.fromString(payload.data());
		} catch (IllegalArgumentException e) {
			return;
		}

		if (this.server == null) {
			return;
		}

		this.ruleta$pidiendoCuchillo = true;

		try {
			this.startRevival(jugador, this.server.getPlayerList().getPlayer(objetivo), RevivalMethod.SPOON);
		} finally {
			this.ruleta$pidiendoCuchillo = false;
		}
	}

	@Inject(method = "startRevival", at = @At("HEAD"), require = 0)
	private void ruleta$marcar(ServerPlayer actor, ServerPlayer target, RevivalMethod method, CallbackInfoReturnable<Boolean> cir) {
		// mientras hay un ritual en curso no se toca: ese ritual sigue pagándose como empezó
		if (this.ritualTicks <= 0) {
			this.ruleta$cuchillo = this.ruleta$pidiendoCuchillo;
		}
	}

	@Redirect(method = {"startRevival", "hasRitualPayment"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;countItem(Lnet/minecraft/world/item/Item;)I"), require = 0)
	private int ruleta$contar(Inventory inv, Item item) {
		if (this.ruleta$cuchillo) {
			Item c = CuchilloResurreccion.item();
			return c == null ? 0 : inv.countItem(c);
		}

		return inv.countItem(item);
	}

	/** Con el cuchillo no se gasta ningún objeto (solo el alma, que la fogata ya quita al pagar con «cuchara»). */
	@Redirect(method = "consumeRitualPayment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"), require = 0)
	private boolean ruleta$noGastarCuchillo(ItemStack stack, Object item) {
		if (this.ruleta$cuchillo) {
			return false;
		}

		return stack.is((Item) item);
	}
}
