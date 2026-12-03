package net.ruleta.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;

/** Cuando Micosafío abre su pantalla de la fogata, se abre la nueva (marco de madera y Cuchillo de la Resurrección). */
@Mixin(Gui.class)
public abstract class FogataPantallaMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 0)
	private Screen ruleta$fogata(Screen s) {
		if (s != null && s.getClass().getName().equals("ar.hombrosafio.BonfireScreen")) {
			return new net.ruleta.client.PantallaFogata();
		}

		return s;
	}
}
