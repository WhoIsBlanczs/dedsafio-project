package net.ruleta.client;

import java.util.List;
import java.util.UUID;

import ar.hombrosafio.BonfireViewPayload;
import ar.hombrosafio.ClientUi;
import ar.hombrosafio.SanctuaryActionPayload;
import ar.hombrosafio.ViewSnapshot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.ruleta.CuchilloResurreccion;
import net.ruleta.RuletaMod;
import net.ruleta.client.ui.PantallaBase;
import net.ruleta.client.ui.Tema;

/**
 * La fogata de las almas de Micosafío con el marco de madera nuevo: a la izquierda los jugadores muertos conectados,
 * a la derecha el objeto con el que se paga, el botón Revivir y los tres métodos: cuchara + alma, tenedor y
 * Cuchillo de la Resurrección + alma (el cuchillo no se gasta, el alma sí).
 */
public class PantallaFogata extends PantallaBase {
	private static final Identifier FONDO = RuletaMod.id("textures/gui/fogata/fondo.png");
	private static final int FW = 641;
	private static final int FH = 601;
	private static final int X0 = (LIENZO_W - FW) / 2;
	private static final int Y0 = (LIENZO_H - FH) / 2;
	// zonas medidas sobre la imagen del marco
	private static final int LX = X0 + 75;
	private static final int LY = Y0 + 62;
	private static final int LW = 336 - 75;
	private static final int LH = 534 - 62;
	private static final int RX = X0 + 369;
	private static final int RW = 564 - 369;
	private static final int SX = X0 + 425;
	private static final int SY = Y0 + 203;
	private static final int SW = 501 - 425;
	private static final int SH = 274 - 203;
	private static final int BX = X0 + 390;
	private static final int BY = Y0 + 314;
	private static final int BW = 539 - 390;
	private static final int BH = 388 - 314;
	private static final int FILA = 44;

	private enum Metodo {
		CUCHARA("cuchara", "Cuchara + alma", "Gasta 1 cuchara y tu única alma al terminar el ritual."),
		TENEDOR("tenedor", "Tenedor", "Gasta 1 tenedor al terminar el ritual. No gasta tu alma."),
		CUCHILLO("cuchillo", "Cuchillo + alma", "Con el Cuchillo de la Resurrección: gasta tu alma al terminar el ritual; el cuchillo no se gasta.");

		final String id;
		final String nombre;
		final String ayuda;

		Metodo(String id, String nombre, String ayuda) {
			this.id = id;
			this.nombre = nombre;
			this.ayuda = ayuda;
		}
	}

	private Metodo metodo;
	private String elegido;
	private float scroll;
	private boolean esperando;
	private String mensaje = "";
	private BonfireViewPayload ultimo;

	public PantallaFogata() {
		super(Component.literal("La fogata de las almas"), null);
		this.ultimo = ClientUi.bonfire;
	}

	@Override
	protected boolean soloOperadores() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static BonfireViewPayload vista() {
		BonfireViewPayload v = ClientUi.bonfire;
		return v != null ? v : new BonfireViewPayload(false, false, false, 0, 0, List.of(), "", false);
	}

	private static Item item(String ns, String ruta) {
		Identifier id = Identifier.fromNamespaceAndPath(ns, ruta);
		return BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.getValue(id) : Items.AIR;
	}

	private ItemStack objeto(Metodo m) {
		return switch (m) {
			case CUCHARA -> new ItemStack(item("hombrosafio", "cuchara"));
			case TENEDOR -> new ItemStack(item("hombrosafio", "tenedor"));
			case CUCHILLO -> {
				Item c = CuchilloResurreccion.item();
				yield c == null ? ItemStack.EMPTY : new ItemStack(c);
			}
		};
	}

	private int cantidad(Metodo m, BonfireViewPayload v) {
		return switch (m) {
			case CUCHARA -> v.spoons();
			case TENEDOR -> v.forks();
			case CUCHILLO -> {
				Item c = CuchilloResurreccion.item();
				yield c == null || this.minecraft.player == null ? 0 : this.minecraft.player.getInventory().countItem(c);
			}
		};
	}

	private boolean sePuede(Metodo m, BonfireViewPayload v) {
		return switch (m) {
			case CUCHARA, CUCHILLO -> v.soulAvailable() && cantidad(m, v) > 0;
			case TENEDOR -> v.forks() > 0;
		};
	}

	private void elegirPorDefecto(BonfireViewPayload v) {
		if (this.metodo != null && sePuede(this.metodo, v)) {
			return;
		}

		ItemStack mano = this.minecraft.player != null ? this.minecraft.player.getMainHandItem() : ItemStack.EMPTY;

		for (Metodo m : Metodo.values()) {
			if (!mano.isEmpty() && mano.is(objeto(m).getItem()) && sePuede(m, v)) {
				this.metodo = m;
				return;
			}
		}

		for (Metodo m : Metodo.values()) {
			if (sePuede(m, v)) {
				this.metodo = m;
				return;
			}
		}

		if (this.metodo == null) {
			this.metodo = v.soulAvailable() ? Metodo.CUCHARA : Metodo.TENEDOR;
		}
	}

	private ViewSnapshot.Fallen seleccionado(List<ViewSnapshot.Fallen> l) {
		for (ViewSnapshot.Fallen f : l) {
			if (f.id().equals(this.elegido)) {
				return f;
			}
		}

		this.elegido = l.isEmpty() ? null : l.get(0).id();
		return l.isEmpty() ? null : l.get(0);
	}

	private static void enviar(String accion, String dato) {
		ClientPlayNetworking.send((CustomPacketPayload) (Object) new SanctuaryActionPayload(accion, dato));
	}

	@Override
	public void tick() {
		BonfireViewPayload v = ClientUi.bonfire;

		if (v != null && v != this.ultimo) {
			this.ultimo = v;
			this.esperando = false;

			if (!v.message().isEmpty()) {
				this.mensaje = v.message();
			}

			if (v.started()) {
				this.onClose();
			}
		}
	}

	private void revivir(ViewSnapshot.Fallen f) {
		if (this.esperando || f == null || this.metodo == null) {
			return;
		}

		this.esperando = true;
		this.mensaje = "";
		enviar("revive_" + this.metodo.id, f.id());
	}

	// ---------------------------------------------------------------- dibujo

	private void texto(GuiGraphicsExtractor g, String s, float x, float y, float esc, int color, boolean sombra) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(esc, esc);
		g.text(this.font, s, 0, 0, color, sombra);
		g.pose().popMatrix();
	}

	private void centrado(GuiGraphicsExtractor g, String s, float cx, float y, float esc, int color, boolean sombra) {
		texto(g, s, cx - this.font.width(s) * esc / 2F, y, esc, color, sombra);
	}

	/** Botón de madera: tabla oscura con borde, más clara al pasar el ratón o si está elegida. */
	private void tabla(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean activo, boolean marcado, float a) {
		boolean hv = activo && encima(x, y, w, h);
		int fondo = !activo ? 0xFF3A2414 : marcado ? 0xFF7A4A22 : hv ? 0xFF5E3A1C : 0xFF4A2C16;
		g.fill(x, y, x + w, y + h, Tema.alfa(0xFF24140A, a));
		g.fill(x + 2, y + 2, x + w - 2, y + h - 2, Tema.alfa(fondo, a));
		g.fill(x + 2, y + 2, x + w - 2, y + 4, Tema.alfa(marcado ? 0xFF9A6634 : 0xFF6A4424, a));

		if (marcado) {
			g.fill(x, y, x + w, y + 2, Tema.alfa(0xFFE8C88A, a));
			g.fill(x, y + h - 2, x + w, y + h, Tema.alfa(0xFFE8C88A, a));
			g.fill(x, y, x + 2, y + h, Tema.alfa(0xFFE8C88A, a));
			g.fill(x + w - 2, y, x + w, y + h, Tema.alfa(0xFFE8C88A, a));
		}
	}

	@Override
	protected void dibujar(GuiGraphicsExtractor g, float a) {
		BonfireViewPayload v = vista();
		List<ViewSnapshot.Fallen> caidos = v.fallen();
		elegirPorDefecto(v);
		ViewSnapshot.Fallen sel = seleccionado(caidos);

		g.blit(RenderPipelines.GUI_TEXTURED, FONDO, X0, Y0, 0, 0, FW, FH, FW, FH, FW, FH, Tema.alfa(0xFFFFFFFF, a));

		// ---- lista de jugadores muertos
		int total = caidos.size() * FILA;
		this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, total - LH));
		g.enableScissor(LX, LY, LX + LW, LY + LH);

		for (int i = 0; i < caidos.size(); i++) {
			ViewSnapshot.Fallen f = caidos.get(i);
			int fy = LY + i * FILA - (int) this.scroll;

			if (fy + FILA < LY || fy > LY + LH) {
				continue;
			}

			boolean elegida = f.id().equals(this.elegido);
			boolean hv = encima(LX, fy, LW, FILA) && ratonY >= LY && ratonY < LY + LH;

			if (elegida) {
				g.fill(LX, fy, LX + LW, fy + FILA - 2, Tema.alfa(0xFF7A4A22, a));
			} else if (hv) {
				g.fill(LX, fy, LX + LW, fy + FILA - 2, Tema.alfa(0x40FFFFFF, a));
			}

			g.fill(LX, fy + FILA - 2, LX + LW, fy + FILA, Tema.alfa(0xFF6A4424, a));
			UUID uuid;

			try {
				uuid = UUID.fromString(f.id());
			} catch (IllegalArgumentException e) {
				uuid = new UUID(0, 0);
			}

			PlayerInfo info = this.minecraft.getConnection() != null ? this.minecraft.getConnection().getPlayerInfo(uuid) : null;
			PlayerFaceExtractor.extractRenderState(g, info == null ? DefaultPlayerSkin.get(uuid) : info.getSkin(), LX + 10, fy + 8, 26);
			texto(g, this.font.plainSubstrByWidth(f.name(), (int) ((LW - 56) / 1.6F)), LX + 46, fy + 15, 1.6F, Tema.alfa(elegida ? 0xFFFFF4DC : 0xFF3B2412, a), elegida);

			if (!this.esperando) {
				int z0 = Math.max(fy, LY);
				int z1 = Math.min(fy + FILA, LY + LH);

				if (z1 > z0) {
					zona(LX, z0, LW, z1 - z0, () -> this.elegido = f.id());
				}
			}
		}

		g.disableScissor();

		if (caidos.isEmpty()) {
			centrado(g, "No hay jugadores muertos", LX + LW / 2F, LY + LH / 2F - 14, 1.5F, Tema.alfa(0xFF5A3A1E, a), false);
			centrado(g, "conectados.", LX + LW / 2F, LY + LH / 2F + 4, 1.5F, Tema.alfa(0xFF5A3A1E, a), false);
		}

		// ---- panel derecho
		int cx = RX + RW / 2;
		centrado(g, "Revivir", cx, Y0 + 98, 2.2F, Tema.alfa(0xFFF6E7C8, a), true);

		String estado = !this.mensaje.isEmpty() ? this.mensaje
			: v.busy() ? "Hay un ritual en curso. Esperá a que termine."
			: !v.canRevive() ? "Necesitás estar vivo y en supervivencia para revivir."
			: !v.soulAvailable() ? "Tu alma ya fue usada: solo podés revivir con tenedor."
			: "";
		int ly = Y0 + 132;

		for (String linea : Tema.lineas(this.font, estado, (int) ((RW - 24) / 1.1F), 4)) {
			centrado(g, linea, cx, ly, 1.1F, Tema.alfa(this.mensaje.isEmpty() ? 0xFFF0D7A8 : 0xFFFFC27A, a), false);
			ly += 12;
		}

		// objeto con el que se paga (clic: pasa al siguiente método disponible)
		ItemStack st = objeto(this.metodo);

		if (!st.isEmpty()) {
			g.pose().pushMatrix();
			g.pose().translate(SX + SW / 2F - 24, SY + SH / 2F - 24);
			g.pose().scale(3F, 3F);
			g.item(st, 0, 0);
			g.pose().popMatrix();
		}

		int n = cantidad(this.metodo, v);
		String cuenta = String.valueOf(n);
		texto(g, cuenta, SX + SW - 6 - this.font.width(cuenta) * 1.4F, SY + SH - 16, 1.4F, Tema.alfa(n > 0 ? 0xFFFFEED8 : 0xFFE06060, a), true);

		if (encima(SX, SY, SW, SH)) {
			tooltip(this.metodo.nombre + "\n§7" + this.metodo.ayuda);
		}

		// botón Revivir (la tabla oscura grande del marco)
		boolean puede = !this.esperando && sel != null && v.canRevive() && !v.busy() && sePuede(this.metodo, v);
		boolean hvR = puede && encima(BX, BY, BW, BH);

		if (hvR) {
			g.fill(BX + 3, BY + 3, BX + BW - 3, BY + BH - 3, Tema.alfa(0x30FFFFFF, a));
		} else if (!puede) {
			g.fill(BX + 3, BY + 3, BX + BW - 3, BY + BH - 3, Tema.alfa(0x50000000, a));
		}

		centrado(g, this.esperando ? "..." : "Revivir", BX + BW / 2F, BY + BH / 2F - 9, 2.0F, Tema.alfa(puede ? 0xFFF6E7C8 : 0xFF9A8670, a), true);

		if (puede) {
			zona(BX, BY, BW, BH, () -> revivir(sel));
		}

		// los tres métodos
		int my = Y0 + 398;
		int mw = 170;
		int mx = cx - mw / 2;

		for (Metodo m : Metodo.values()) {
			boolean ok = !this.esperando && sePuede(m, v);
			boolean marcado = m == this.metodo;
			tabla(g, mx, my, mw, 32, ok || marcado, marcado, a);
			centrado(g, m.nombre, cx, my + 11, 1.4F, Tema.alfa(ok || marcado ? 0xFFF6E7C8 : 0xFF8E7A64, a), true);

			if (encima(mx, my, mw, 32)) {
				int c = cantidad(m, v);
				tooltip(m.ayuda + "\n§7Tenés " + c + (m == Metodo.TENEDOR ? "" : v.soulAvailable() ? " · alma disponible" : " · alma ya usada"));
			}

			if (ok) {
				zona(mx, my, mw, 32, () -> {
					this.metodo = m;
					this.mensaje = "";
				});
			}

			my += 38;
		}
	}

	@Override
	protected boolean desplazar(double mx, double my, double cantidad) {
		this.scroll -= (float) cantidad * FILA;
		return true;
	}

	@Override
	public void onClose() {
		enviar("close_fire", "");
		this.minecraft.gui.setScreen(null);
	}
}
