package net.micosafio.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Menú principal de Micosafio 1: el vídeo de fondo, el logo arriba a la izquierda y tres botones:
 * JUGAR (entra al servidor), OPCIONES (las opciones del juego) y SALIR (cierra el juego).
 */
public class MenuMicosafio extends Screen {
	public static final String IP = "149.202.84.78:25648";

	private static final Identifier LOGO = tex("logo");
	private static final Identifier[] BOTONES = {tex("jugar"), tex("opciones"), tex("salir")};
	private static final int[][] TAM = {{507, 96}, {729, 96}, {429, 96}};
	private static final int LOGO_W = 1000;
	private static final int LOGO_H = 546;

	private final float[] brillo = new float[3];
	private long ultimo = System.nanoTime();

	public MenuMicosafio() {
		super(Component.literal("Micosafio 1"));
	}

	private static Identifier tex(String n) {
		return Identifier.fromNamespaceAndPath("micosafio_menu", "textures/gui/" + n + ".png");
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		// el fondo es el vídeo, se dibuja en extractRenderState
	}

	/** Rectángulo de cada botón: x, y, ancho, alto (en coordenadas de la pantalla). */
	private int[] caja(int i, float extra) {
		float alto = Math.max(10, this.height * 0.027F) * (1 + extra * 0.11F);
		float ancho = alto * TAM[i][0] / TAM[i][1];
		float cx = this.width * 0.313F;
		float cy = this.height * (0.50F + i * 0.105F);
		return new int[]{Math.round(cx - ancho / 2), Math.round(cy - alto / 2), Math.round(ancho), Math.round(alto)};
	}

	private int encima(int mx, int my) {
		for (int i = 0; i < 3; i++) {
			int[] c = caja(i, 0);
			int m = Math.max(3, c[3] / 3);

			if (mx >= c[0] - m && mx < c[0] + c[2] + m && my >= c[1] - m && my < c[1] + c[3] + m) {
				return i;
			}
		}

		return -1;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		long ahora = System.nanoTime();
		float dt = Math.min(0.1F, (ahora - ultimo) / 1.0e9F);
		ultimo = ahora;

		// Fondo: el vídeo cubriendo toda la pantalla (sin deformarse)
		g.fill(0, 0, this.width, this.height, 0xFF0A0614);

		Fondo.Imagen fondo = Fondo.actualizar();

		if (fondo != null) {
			float esc = Math.max(this.width / (float) Fondo.ANCHO, this.height / (float) Fondo.ALTO);
			int w = Math.round(Fondo.ANCHO * esc);
			int h = Math.round(Fondo.ALTO * esc);
			int x = (this.width - w) / 2;
			int y = (this.height - h) / 2;
			g.blit(RenderPipelines.GUI_TEXTURED, fondo.base(), x, y, 0, 0, w, h, Fondo.ANCHO, Fondo.ALTO, Fondo.ANCHO, Fondo.ALTO);

			if (fondo.encima() != null) {
				int alfa = Math.round(fondo.mezcla() * 255);
				g.blit(RenderPipelines.GUI_TEXTURED, fondo.encima(), x, y, 0, 0, w, h, Fondo.ANCHO, Fondo.ALTO, Fondo.ANCHO, Fondo.ALTO, alfa << 24 | 0xFFFFFF);
			}
		}

		// Logo arriba a la izquierda
		int lw = Math.round(this.width * 0.36F);
		int lh = lw * LOGO_H / LOGO_W;
		g.blit(RenderPipelines.GUI_TEXTURED, LOGO, Math.round(this.width * 0.313F) - lw / 2, Math.round(this.height * 0.005F), 0, 0, lw, lh, LOGO_W, LOGO_H, LOGO_W, LOGO_H);

		// Botones
		int sobre = encima(mx, my);

		for (int i = 0; i < 3; i++) {
			brillo[i] = Mth.clamp(brillo[i] + (i == sobre ? dt : -dt) * 5, 0, 1);
			// zoom suave (sube y baja con curva, no de golpe)
			float k = brillo[i] * brillo[i] * (3 - 2 * brillo[i]);
			int[] c = caja(i, k);
			int gris = Math.round(Mth.lerp(k, 220, 255));
			int color = 0xFF000000 | gris << 16 | gris << 8 | gris;
			g.blit(RenderPipelines.GUI_TEXTURED, BOTONES[i], c[0], c[1], 0, 0, c[2], c[3], TAM[i][0], TAM[i][1], TAM[i][0], TAM[i][1], color);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doble) {
		int i = encima((int) e.x(), (int) e.y());

		if (i < 0) {
			return super.mouseClicked(e, doble);
		}

		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));

		switch (i) {
			case 0 -> jugar();
			case 1 -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options));
			default -> this.minecraft.stop();
		}

		return true;
	}

	private void jugar() {
		ServerData servidor = new ServerData("Micosafio", IP, ServerData.Type.OTHER);
		ConnectScreen.startConnecting(this, this.minecraft, ServerAddress.parseString(IP), servidor, false, null);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
