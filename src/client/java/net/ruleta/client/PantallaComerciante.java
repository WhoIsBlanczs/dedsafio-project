package net.ruleta.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import net.ruleta.client.ui.PantallaBase;
import net.ruleta.client.ui.Tema;

/**
 * «Comerciante verde»: lo que compra el Comerciante verde de Hombrosafío (3 grupos; cada comerciante
 * elige 2 objetos de cada grupo con una cantidad entre la mínima y la máxima, y por cada compra da
 * 1 cristal verde) y el precio en cristales de lo que vende cada tipo de comerciante.
 */
public class PantallaComerciante extends PantallaBase {
	private static final int W = 920;
	private static final int H = 540;
	private static final String[][] TIPOS = {{"bolsas", "Bolsas"}, {"vitalidad", "Vitalidad"}, {"proteccion", "Protección"}, {"curacion", "Curación"}};

	private static JsonObject recibido;
	private static int version;

	private JsonObject edicion;
	private int versionVista = -1;
	private boolean cambiado;
	private boolean shift;
	private final float[] scroll = new float[3];

	public PantallaComerciante(Screen anterior) {
		super(Component.literal("Comerciante verde"), anterior);
		ClienteEstado.accion("comerciante_pedir", new JsonObject());
	}

	static void recibir(JsonObject j) {
		recibido = j;
		version++;
	}

	private int px() {
		return (LIENZO_W - W) / 2;
	}

	private int py() {
		return (LIENZO_H - H) / 2;
	}

	@Override
	protected void iniciar() {
	}

	private int paso() {
		return shift ? 10 : 1;
	}

	@Override
	protected void dibujar(GuiGraphicsExtractor g, float a) {
		if (recibido != null && versionVista != version) {
			versionVista = version;
			edicion = recibido.getAsJsonObject("actual").deepCopy();
			cambiado = false;
		}

		int px = px();
		int py = py();
		Tema.panel(g, px, py, W, H, 39, a);
		g.text(this.font, Tema.negrita("Comerciante verde"), px + 17, py + 11, Tema.alfa(Tema.BLANCO, a), false);
		String sub = recibido == null ? "Cargando…"
			: !recibido.get("hombrosafio").getAsBoolean() ? "Hombrosafío no está en el servidor"
			: (recibido.get("personalizado").getAsBoolean() ? "Personalizado" : "Original de Hombrosafío")
				+ " · cada comerciante elige 2 objetos de cada grupo; por cada compra da 1 cristal verde";
		g.text(this.font, sub + (cambiado ? " · §esin guardar" : ""), px + 17, py + 24, Tema.alfa(Tema.TEXTO, a), false);
		botonCerrar(g, px + W - 22, py + 15, a);

		if (edicion == null) {
			return;
		}

		JsonArray grupos = edicion.getAsJsonArray("grupos");

		for (int i = 0; i < grupos.size() && i < 3; i++) {
			grupo(g, i, grupos.get(i).getAsJsonArray(), px + 14 + i * 300, py + 46, 290, 330, a);
		}

		precios(g, px + 14, py + 396, a);
		int by = py + H - 38;
		boton(g, "guardar", px + 14, by, 150, 25, Tema.negrita("Guardar y aplicar"), Estilo.AZUL,
			"Guarda y hace que los comerciantes que ya existen elijan de nuevo lo que compran", () -> {
				ClienteEstado.accion("comerciante_guardar", edicion);
				cambiado = false;
			}, a);
		boton(g, "restaurar", px + 172, by, 150, 25, Tema.negrita("Restaurar original"), Estilo.ROJO,
			"Vuelve a lo que trae Hombrosafío", () -> ClienteEstado.accion("comerciante_restaurar", new JsonObject()), a);
		boton(g, "deshacer", px + 330, by, 150, 25, Tema.negrita("Deshacer cambios"), Estilo.TEXTO, null, () -> versionVista = -1, a);
		g.text(this.font, "Mayús + clic: de 10 en 10", px + 494, by + 9, Tema.alfa(Tema.GRIS, a), false);
		boton(g, "volver", px + W - 70, by, 56, 25, Tema.negrita("Volver"), Estilo.TEXTO, null, this::onClose, a);
	}

	private void grupo(GuiGraphicsExtractor g, int gi, JsonArray l, int x, int y, int w, int h, float a) {
		g.text(this.font, Tema.negrita("GRUPO " + (gi + 1)), x, y, Tema.alfa(Tema.BLANCO, a), false);
		g.text(this.font, l.size() < 2 ? "§cfaltan objetos (mínimo 2)" : l.size() + " objetos · se eligen 2", x + 62, y, Tema.alfa(Tema.GRIS, a), false);
		g.text(this.font, "MÍN", x + 152, y + 14, Tema.alfa(Tema.GRIS_OSCURO, a), false);
		g.text(this.font, "MÁX", x + 214, y + 14, Tema.alfa(Tema.GRIS_OSCURO, a), false);
		int ly = y + 26;
		int lh = h - 60;
		Tema.caja(g, x, ly, w, lh, Tema.alfa(0xFF10141C, a), Tema.alfa(Tema.TARJETA_BORDE, a));
		int alto = l.size() * 30;
		scroll[gi] = Math.max(0, Math.min(scroll[gi], Math.max(0, alto - lh + 6)));
		g.enableScissor(x + 1, ly + 1, x + w - 1, ly + lh - 1);

		for (int i = 0; i < l.size(); i++) {
			JsonObject o = l.get(i).getAsJsonObject();
			int ry = ly + 4 + i * 30 - (int) scroll[gi];

			if (ry + 26 < ly || ry > ly + lh) {
				continue;
			}

			boolean visible = ry >= ly && ry + 26 <= ly + lh;
			String item = o.get("item").getAsString();
			Tema.caja(g, x + 4, ry, w - 8, 26, Tema.alfa(Tema.TARJETA, a), Tema.alfa(Tema.TARJETA_BORDE, a));
			ItemStack s = Objetos.stack(item);

			if (!s.isEmpty()) {
				g.item(s, x + 9, ry + 5);
			}

			g.text(this.font, this.font.plainSubstrByWidth(Objetos.nombre(item, item), 104), x + 30, ry + 9, Tema.alfa(Tema.BLANCO, a), false);

			if (encima(x + 4, ry, 130, 26) && visible) {
				tooltip(Objetos.nombre(item, item) + "\n§8" + item);
			}

			if (visible) {
				numero(g, "min" + gi + "_" + i, o, "min", x + 136, ry + 4, a);
				numero(g, "max" + gi + "_" + i, o, "max", x + 198, ry + 4, a);
				int idx = i;
				boton(g, "q" + gi + "_" + i, x + w - 30, ry + 4, 20, 18, Component.literal("×"), Estilo.ROJO, "Quitar", () -> {
					l.remove(idx);
					cambiado = true;
				}, a);
			}
		}

		g.disableScissor();
		boton(g, "add" + gi, x, y + h - 28, w, 24, Tema.negrita("+ Añadir objeto"), Estilo.AZUL, "Elige un objeto que el comerciante pueda comprar",
			() -> abrir(new PantallaSelectorItem(this, it -> {
				String id = Objetos.id(it);

				for (JsonElement e : l) {
					if (e.getAsJsonObject().get("item").getAsString().equals(id)) {
						return;
					}
				}

				JsonObject n = new JsonObject();
				n.addProperty("item", id);
				n.addProperty("min", 16);
				n.addProperty("max", 32);
				l.add(n);
				cambiado = true;
			})), a);
	}

	/** − valor + para la cantidad mínima o máxima de una compra. */
	private void numero(GuiGraphicsExtractor g, String clave, JsonObject o, String campo, int x, int y, float a) {
		int v = o.get(campo).getAsInt();
		boton(g, clave + "-", x, y, 16, 18, Component.literal("−"), Estilo.TEXTO, null, () -> {
			int n = Math.max(1, v - paso());
			o.addProperty(campo, n);

			if (campo.equals("max") && n < o.get("min").getAsInt()) {
				o.addProperty("min", n);
			}

			cambiado = true;
		}, a);
		Tema.textoCentrado(g, this.font, Component.literal(String.valueOf(v)), x + 31, y + 5, Tema.alfa(Tema.BLANCO, a), false);
		boton(g, clave + "+", x + 46, y, 16, 18, Component.literal("+"), Estilo.TEXTO, null, () -> {
			int n = Math.min(2304, v + paso());
			o.addProperty(campo, n);

			if (campo.equals("min") && n > o.get("max").getAsInt()) {
				o.addProperty("max", n);
			}

			cambiado = true;
		}, a);
	}

	private void precios(GuiGraphicsExtractor g, int x, int y, float a) {
		g.text(this.font, Tema.negrita("PRECIO DE LO QUE VENDE (EN CRISTALES VERDES)"), x, y, Tema.alfa(Tema.BLANCO, a), false);

		if (!edicion.has("precios")) {
			edicion.add("precios", new JsonObject());
		}

		JsonObject precios = edicion.getAsJsonObject("precios");
		JsonArray productos = recibido.getAsJsonArray("productos");

		for (int i = 0; i < TIPOS.length; i++) {
			String tipo = TIPOS[i][0];
			int cx = x + i * 222;
			int cy = y + 14;
			Tema.caja(g, cx, cy, 214, 46, Tema.alfa(Tema.TARJETA, a), Tema.alfa(Tema.TARJETA_BORDE, a));
			String item = null;

			for (JsonElement e : productos) {
				if (e.getAsJsonObject().get("tipo").getAsString().equals(tipo)) {
					item = e.getAsJsonObject().get("item").getAsString();
				}
			}

			if (item != null) {
				g.item(Objetos.stack(item), cx + 8, cy + 15);

				if (encima(cx + 4, cy + 4, 26, 38)) {
					tooltip(Objetos.nombre(item, item));
				}
			}

			g.text(this.font, Tema.negrita(TIPOS[i][1]), cx + 32, cy + 9, Tema.alfa(Tema.BLANCO, a), false);
			int v = precios.has(tipo) ? precios.get(tipo).getAsInt() : 0;

			if (v <= 0) {
				// sin precio guardado: el original
				JsonObject orig = recibido.getAsJsonObject("original").getAsJsonObject("precios");
				v = orig.has(tipo) ? orig.get(tipo).getAsInt() : 1;
				precios.addProperty(tipo, v);
			}

			int valor = v;
			if (!edicion.has("desactivados")) {
				edicion.add("desactivados", new JsonArray());
			}

			JsonArray fuera = edicion.getAsJsonArray("desactivados");
			boolean quitado = false;

			for (JsonElement e : fuera) {
				quitado |= e.getAsString().equals(tipo);
			}

			boolean quitadoF = quitado;
			boton(g, "x" + i, cx + 194, cy + 2, 16, 13, Component.literal(quitado ? "+" : "×"), quitado ? Estilo.AZUL : Estilo.ROJO,
				quitado ? "Volver a venderlo" : "Quitar: ningún comerciante lo venderá", () -> {
					if (quitadoF) {
						for (int k = 0; k < fuera.size(); k++) {
							if (fuera.get(k).getAsString().equals(tipo)) {
								fuera.remove(k);
								break;
							}
						}
					} else if (fuera.size() < TIPOS.length - 1) {
						fuera.add(tipo);
					}

					cambiado = true;
				}, a);

			if (quitado) {
				g.fill(cx + 1, cy + 1, cx + 213, cy + 45, Tema.alfa(0xB0101010, a));
				g.text(this.font, Tema.negrita("No se vende"), cx + 32, cy + 26, Tema.alfa(0xFFE04848, a), false);
				continue;
			}

			g.text(this.font, valor + " cristales", cx + 32, cy + 26, Tema.alfa(Tema.TEXTO, a), false);
			boton(g, "p" + i + "-", cx + 140, cy + 20, 24, 20, Component.literal("−"), Estilo.TEXTO, null, () -> {
				precios.addProperty(tipo, Math.max(1, valor - paso()));
				cambiado = true;
			}, a);
			boton(g, "p" + i + "+", cx + 168, cy + 20, 24, 20, Component.literal("+"), Estilo.TEXTO, null, () -> {
				precios.addProperty(tipo, Math.min(2304, valor + paso()));
				cambiado = true;
			}, a);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		shift = event.hasShiftDown();
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	protected boolean desplazar(double mx, double my, double cantidad) {
		int i = Math.floorDiv(ratonX - px() - 14, 300);

		if (i >= 0 && i < 3) {
			scroll[i] -= (float) cantidad * 40;
		}

		return true;
	}
}
