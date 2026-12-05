package net.ruleta.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Minijuego del agujero negro: muestra la tecla que hay que pulsar, la anima cada vez que se pulsa y debajo una barra
 * con las veces que lleva (hay que llegar a 15 antes de que se acabe el tiempo).
 */
public class PantallaAgujero extends Screen {
	private static PantallaAgujero activa;

	private final int tecla;
	private final int necesita;
	private final int ticksTotal;
	private int veces;
	private int edad;
	/** Animación de la tecla pulsada (de 1 a 0) y del error (temblor rojo). */
	private float pulso;
	private float error;
	private float barraVista;
	private boolean suelta = true;
	/** -1 jugando, 1 escapó, 0 lo tragó. */
	private int resultado = -1;
	private int cierre;

	private PantallaAgujero(int tecla, int necesita, int ticks) {
		super(Component.literal("Agujero negro"));
		this.tecla = tecla;
		this.necesita = Math.max(1, necesita);
		this.ticksTotal = Math.max(1, ticks);
	}

	public static void recibir(JsonElement json) {
		JsonObject o = json.getAsJsonObject();
		String estado = o.get("estado").getAsString();
		Minecraft mc = Minecraft.getInstance();

		switch (estado) {
			case "inicio" -> {
				activa = new PantallaAgujero(o.get("tecla").getAsInt(), o.get("necesita").getAsInt(), o.get("ticks").getAsInt());
				mc.gui.setScreen(activa);
			}
			case "cuenta" -> {
				if (activa != null) {
					activa.veces = Math.max(activa.veces, o.get("veces").getAsInt());
				}
			}
			case "fin" -> {
				if (activa != null) {
					activa.resultado = o.get("ok").getAsBoolean() ? 1 : 0;
					activa.veces = activa.resultado == 1 ? activa.necesita : activa.veces;
					activa.cierre = 0;
				}
			}
			default -> {
			}
		}
	}

	public int tecla() {
		return this.tecla;
	}

	private static String nombre(int tecla) {
		return tecla >= 32 && tecla < 127 ? String.valueOf((char)tecla) : "?";
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
		// sin desenfoque: se sigue viendo el agujero detrás
	}

	@Override
	public void tick() {
		this.edad++;
		this.revisarTeclado();
		if (this.resultado >= 0 && ++this.cierre > 25) {
			this.onClose();
		}
	}

	@Override
	public void removed() {
		if (activa == this) {
			activa = null;
		}
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (this.resultado >= 0) {
			return true;
		}

		if (e.key() == this.tecla) {
			this.pulsar();
		} else {
			this.error = 1.0F;
		}

		return true;
	}

	private void pulsar() {
		if (!this.suelta || this.resultado >= 0) {
			return;
		}

		this.suelta = false;
		this.veces = Math.min(this.necesita, this.veces + 1);
		this.pulso = 1.0F;
		JsonObject j = new JsonObject();
		j.addProperty("tecla", this.tecla);
		ClienteEstado.accion("agujero_tecla", j);
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.8F + 0.06F * this.veces));
	}

	/**
	 * Lee el teclado directamente (cada fotograma), por si otro mod se queda con los eventos de teclado de la pantalla.
	 */
	private void revisarTeclado() {
		boolean abajo;
		try {
			abajo = com.mojang.blaze3d.platform.InputConstants.isKeyDown(this.tecla);
		} catch (Throwable t) {
			return;
		}

		if (abajo) {
			this.pulsar();
		} else {
			this.suelta = true;
		}
	}

	@Override
	public boolean keyReleased(KeyEvent e) {
		if (e.key() == this.tecla) {
			this.suelta = true;
		}

		return true;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		this.revisarTeclado();
		int w = this.width;
		int h = this.height;
		float t = this.edad + pt;
		this.pulso = Math.max(0.0F, this.pulso - 0.12F);
		this.error = Math.max(0.0F, this.error - 0.06F);
		this.barraVista += ((float)this.veces / this.necesita - this.barraVista) * 0.35F;

		// viñeta morada que late
		int alfa = (int)(70 + 30 * Math.sin(t * 0.25));
		g.fillGradient(0, 0, w, h / 3, alfa << 24 | 0x2A0040, 0x00000000);
		g.fillGradient(0, h * 2 / 3, w, h, 0x00000000, alfa << 24 | 0x2A0040);

		int cx = w / 2;
		int cy = h / 2 - 10;

		// título
		String titulo = this.resultado == 1 ? "¡ESCAPASTE!" : this.resultado == 0 ? "TE TRAGÓ EL AGUJERO NEGRO" : "¡TE ESTÁ SUCCIONANDO UN AGUJERO NEGRO!";
		int colorTitulo = this.resultado == 1 ? 0xFF55FF77 : this.resultado == 0 ? 0xFFFF4444 : 0xFFE9B6FF;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy - 62);
		float st = 1.6F + (this.resultado < 0 ? 0.05F * (float)Math.sin(t * 0.4) : 0.0F);
		g.pose().scale(st, st);
		g.centeredText(this.font, titulo, 0, 0, colorTitulo);
		g.pose().popMatrix();

		if (this.resultado < 0) {
			g.centeredText(this.font, "Pulsa la tecla " + this.necesita + " veces para escapar", cx, cy - 44, 0xFFFFFFFF);
		}

		// la tecla: un botón de teclado que se hunde al pulsarlo
		int lado = 46;
		float hundido = this.pulso;
		float temblor = this.error > 0.0F ? (float)Math.sin(t * 3.1) * 4.0F * this.error : 0.0F;
		float escala = 1.0F - 0.12F * hundido + (this.resultado < 0 ? 0.03F * (float)Math.sin(t * 0.3) : 0.0F);
		int alto = 6; // grosor del lateral de la tecla
		g.pose().pushMatrix();
		g.pose().translate(cx + temblor, cy + 4 + hundido * (alto - 1));
		g.pose().scale(escala, escala);
		int x0 = -lado / 2;
		int y0 = -lado / 2;
		int lateral = this.error > 0.0F ? 0xFF7A1F2A : 0xFF3B1A5C;
		int cara = this.error > 0.0F ? Mth.hsvToArgb(0.0F, 0.6F, 0.95F, 255) : 0xFFEDE3FF;
		int borde = 0xFF120420;
		// sombra
		g.fill(x0 + 3, y0 + 5 + (int)(alto * (1 - hundido)), x0 + lado + 3, y0 + lado + 5 + (int)(alto * (1 - hundido)), 0x66000000);
		// lateral (se ve menos cuando está hundida)
		int lat = (int)Math.round(alto * (1.0F - hundido));
		g.fill(x0, y0 + lat, x0 + lado, y0 + lado + lat, lateral);
		g.fill(x0, y0, x0 + lado, y0 + lado, cara);
		g.outline(x0, y0, lado, lado + lat, borde);
		// brillo de arriba
		g.fill(x0 + 3, y0 + 3, x0 + lado - 3, y0 + 7, 0x55FFFFFF);
		g.pose().pushMatrix();
		g.pose().scale(3.0F, 3.0F);
		g.centeredText(this.font, nombre(this.tecla), 0, -4, 0xFF2A0A44);
		g.pose().popMatrix();
		g.pose().popMatrix();

		// destello al pulsar
		if (hundido > 0.0F) {
			int a = (int)(hundido * 120);
			int r = (int)(lado * 0.5F + (1.0F - hundido) * 26);
			g.outline(cx - r, cy + 4 - r, r * 2, r * 2, a << 24 | 0xD9A6FF);
		}

		// barra con las veces que lleva
		int bw = 220;
		int bh = 14;
		int bx = cx - bw / 2;
		int by = cy + 46;
		g.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, 0xFF120420);
		g.fill(bx, by, bx + bw, by + bh, 0xFF2B1240);
		int lleno = (int)(bw * Mth.clamp(this.barraVista, 0.0F, 1.0F));
		g.fillGradient(bx, by, bx + lleno, by + bh, 0xFFC77DFF, 0xFF7B2CBF);
		for (int i = 1; i < this.necesita; i++) {
			int sx = bx + bw * i / this.necesita;
			g.fill(sx, by, sx + 1, by + bh, 0x66120420);
		}

		g.centeredText(this.font, this.veces + " / " + this.necesita, cx, by + 3, 0xFFFFFFFF);

		// tiempo que queda
		if (this.resultado < 0) {
			float queda = Mth.clamp(1.0F - t / this.ticksTotal, 0.0F, 1.0F);
			int tw = (int)(bw * queda);
			int color = queda > 0.4F ? 0xFF55FFFF : queda > 0.2F ? 0xFFFFCC33 : 0xFFFF4444;
			g.fill(bx, by + bh + 6, bx + tw, by + bh + 9, color);
			g.centeredText(this.font, String.format("%.1f s", queda * this.ticksTotal / 20.0F), cx, by + bh + 13, 0xFFCCCCCC);
		}
	}
}
