package net.micosafio.menu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Screenshot;

public class MenuMod implements ClientModInitializer {
	private static int ticks;
	private static int capturas;

	@Override
	public void onInitializeClient() {
		// Solo en la prueba automática (-Dmicosafio.capturas=true): capturas del menú y se cierra.
		if (Boolean.getBoolean("micosafio.capturas")) {
			ClientTickEvents.END_CLIENT_TICK.register(mc -> {
				if (mc.gui.screen() instanceof MenuMicosafio && ++ticks % 120 == 0) {
					Screenshot.grab(mc, false);
					System.out.println("CAPTURA_MENU " + ++capturas);

					if (capturas >= 3) {
						mc.stop();
					}
				}
			});
		}
	}
}
