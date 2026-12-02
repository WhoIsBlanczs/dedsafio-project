package net.micosafio.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

import net.micosafio.menu.MenuMicosafio;

/** Cada vez que el juego quiere abrir el menú principal, abre el de Micosafio. */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen micosafio$menu(Screen pantalla) {
		return pantalla instanceof TitleScreen ? new MenuMicosafio() : pantalla;
	}
}
