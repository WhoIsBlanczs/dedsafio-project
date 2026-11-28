package net.ruleta.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import net.ruleta.client.ui.PantallaBase;
import net.ruleta.client.ui.Tema;

/**
 * «Misiones»: crea y edita las misiones diarias de Hombrosafío. Una misión nueva es un borrador:
 * se le ponen objetivos (objetos a entregar), se le ponen premios en el Pedestal de misiones diarias
 * de Hombrosafío y se publica. Las publicadas se activan o desactivan.
 */
public class PantallaMisiones extends PantallaBase {
	private static final int W = 778;
	private static final int H = 468;

	private int elegida = -1;
	private float scroll;
	private boolean shift;
	private int cantidad = 1;
	private String nuevoNumero = "";
	private String nuevoTitulo = "";
	private String tituloEditado = null;
	private int tituloDe = -1;
	private EditBox numero;
	private EditBox titulo;
	private EditBox renombre;

	public PantallaMisiones(Screen anterior) {
		super(Component.literal("Misiones"), anterior);
		ClienteEstado.accion("misiones_pedir", new JsonObject());
	}

	private int px() {
		return (LIENZO_W - W) / 2;
	}

	private int py() {
		return (LIENZO_H - H) / 2;
	}

	private static JsonArray lista() {
		return ClienteEstado.misiones;
	}

	private JsonObject actual() {
		JsonArray a = lista();

		for (JsonElement e : a) {
			if (e.getAsJsonObject().get("numero").getAsInt() == elegida) {
				return e.getAsJsonObject();
			}
		}

		return null;
	}

	private static String texto(JsonObject o, String k) {
		return o.has(k) ? o.get(k).getAsString() : "";
	}

	private void enviar(String accion, int n, JsonObject extra) {
		JsonObject j = extra == null ? new JsonObject() : extra;
		j.addProperty("accion", accion);
		j.addProperty("numero", n);
		ClienteEstado.accion("misiones_accion", j);
	}

	@Override
	protected void iniciar() {
		int x = px() + 14;
		int y = py() + 418;
		numero = new EditBox(this.font, x + 6, y + 7, 46, 10, Component.literal("Número"));
		numero.setBordered(false);
		numero.setMaxLength(6);

		numero.setValue(nuevoNumero);
		numero.setResponder(s -> nuevoNumero = s.replaceAll("[^0-9]", ""));
		campoTexto(numero, x, y, 58, 24);

		titulo = new EditBox(this.font, x + 72, y + 7, 160, 10, Component.literal("Título"));
		titulo.setBordered(false);
		titulo.setMaxLength(80);
		titulo.setValue(nuevoTitulo);
		titulo.setResponder(s -> nuevoTitulo = s);
		campoTexto(titulo, x + 66, y, 172, 24);

		int rx = px() + 300;
		renombre = new EditBox(this.font, rx + 6, py() + 75, 330, 10, Component.literal("Título de la misión"));
		renombre.setBordered(false);
		renombre.setMaxLength(80);
		renombre.setValue(tituloEditado == null ? "" : tituloEditado);
		renombre.setResponder(s -> tituloEditado = s);
		campoTexto(renombre, rx, py() + 68, 342, 24);
	}

	@Override
	protected void dibujar(GuiGraphicsExtractor g, float a) {
		int px = px();
		int py = py();
		Tema.panel(g, px, py, W, H, 39, a);
		g.text(this.font, Tema.negrita("Misiones"), px + 17, py + 11, Tema.alfa(Tema.BLANCO, a), false);
		g.text(this.font, ClienteEstado.hombrosafio ? "Las misiones diarias de Hombrosafío: borradores, objetivos, publicar y activar"
				: "Hombrosafío no está en el servidor: no hay misiones diarias", px + 17, py + 24, Tema.alfa(Tema.TEXTO, a), false);
		botonCerrar(g, px + W - 22, py + 15, a);

		lista(g, px + 14, py + 46, 270, 360, a);
		detalle(g, px + 300, py + 46, a);

		// Nueva misión
		g.text(this.font, "NUEVA MISIÓN (NÚMERO Y TÍTULO)", px + 14, py + 406, Tema.alfa(Tema.GRIS_OSCURO, a), false);
		Tema.caja(g, px + 14, py + 418, 58, 24, Tema.alfa(Tema.CONTROL, a), Tema.alfa(Tema.TARJETA_BORDE, a));
		Tema.caja(g, px + 80, py + 418, 172, 24, Tema.alfa(Tema.CONTROL, a), Tema.alfa(Tema.TARJETA_BORDE, a));
		boton(g, "crear", px + 258, py + 418, 26, 24, Tema.negrita("+"), Estilo.AZUL, "Crea el borrador (como /misiones admin crear)", () -> {
			if (!nuevoNumero.isEmpty() && !nuevoTitulo.isBlank()) {
				int n = Integer.parseInt(nuevoNumero);
				JsonObject j = new JsonObject();
				j.addProperty("titulo", nuevoTitulo.strip());
				enviar("crear", n, j);
				elegida = n;
				tituloDe = -1;
				nuevoTitulo = "";
				titulo.setValue("");
			}
		}, a);

		boton(g, "volver", px + 708, py + 434, 56, 25, Tema.negrita("Volver"), Estilo.TEXTO, null, this::onClose, a);
	}

	private void lista(GuiGraphicsExtractor g, int x, int y, int w, int h, float a) {
		JsonArray arr = lista();
		int alto = arr.size() * 46;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, alto - h)));
		Tema.caja(g, x, y, w, h, Tema.alfa(0xFF10141C, a), Tema.alfa(Tema.TARJETA_BORDE, a));
		g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);

		for (int i = 0; i < arr.size(); i++) {
			JsonObject o = arr.get(i).getAsJsonObject();
			int cy = y + 4 + i * 46 - (int) scroll;

			if (cy + 42 < y || cy > y + h) {
				continue;
			}

			int n = o.get("numero").getAsInt();
			boolean sel = n == elegida;
			boolean hv = encima(x + 4, cy, w - 8, 42);
			float k = anim("m" + n, sel ? 1 : hv ? 0.5F : 0, 14);
			Tema.caja(g, x + 4, cy, w - 8, 42, Tema.alfa(Tema.mezclar(Tema.TARJETA, 0xFF1E2840, k), a), Tema.alfa(Tema.mezclar(Tema.TARJETA_BORDE, Tema.AZUL_BORDE, k), a));
			g.text(this.font, Tema.negrita("#" + n), x + 12, cy + 8, Tema.alfa(Tema.BLANCO, a), false);
			String t = this.font.plainSubstrByWidth(texto(o, "titulo"), w - 70);
			g.text(this.font, t, x + 50, cy + 8, Tema.alfa(Tema.BLANCO, a), false);
			String estado = texto(o, "estado");
			int color = estado.equals("activa") ? 0xFF34E048 : estado.equals("borrador") ? 0xFFEEA632 : 0xFF9AA3B5;
			String det = (estado.equals("borrador") ? "Borrador" : estado.equals("activa") ? "Activa" : "Inactiva")
					+ " · " + o.getAsJsonArray("objetivos").size() + " objetivos · " + (o.get("premios").getAsBoolean() ? "con premios" : "sin premios");
			g.text(this.font, det, x + 12, cy + 24, Tema.alfa(color, a), false);

			if (cy >= y && cy + 42 <= y + h) {
				zona(x + 4, cy, w - 8, 42, () -> {
					elegida = n;
					tituloDe = -1;
				});
			}
		}

		g.disableScissor();

		if (arr.isEmpty()) {
			Tema.textoCentrado(g, this.font, Component.literal("Todavía no hay misiones."), x + w / 2, y + 40, Tema.alfa(Tema.GRIS, a), false);
			Tema.textoCentrado(g, this.font, Component.literal("Crea una abajo con su número y título."), x + w / 2, y + 54, Tema.alfa(Tema.GRIS, a), false);
		}
	}

	private void detalle(GuiGraphicsExtractor g, int x, int y, float a) {
		JsonObject m = actual();
		renombre.visible = m != null && texto(m, "estado").equals("borrador");

		if (m == null) {
			for (String l : Tema.lineas(this.font, "Elige una misión de la lista o crea una nueva. Una misión nueva es un borrador: añádele los objetos que hay que entregar, ponle los premios en el Pedestal de misiones diarias de Hombrosafío (con OP y en creativo, abre el pedestal, elige la misión y cierra el editor para guardar) y después publícala. Las publicadas salen en /misiones y en la guía de cada jugador.", 460, 12)) {
				g.text(this.font, l, x, y, Tema.alfa(Tema.TEXTO, a), false);
				y += 12;
			}

			return;
		}

		int n = m.get("numero").getAsInt();
		String estado = texto(m, "estado");
		boolean borrador = estado.equals("borrador");

		if (tituloDe != n) {
			tituloDe = n;
			tituloEditado = texto(m, "titulo");
			renombre.setValue(tituloEditado);
		}

		g.text(this.font, Tema.negrita("Misión #" + n), x, y, Tema.alfa(Tema.BLANCO, a), false);
		g.text(this.font, borrador ? "Borrador" : estado.equals("activa") ? "Publicada · activa" : "Publicada · inactiva", x + 120, y, Tema.alfa(Tema.TEXTO, a), false);
		g.text(this.font, "TÍTULO", x, y + 13, Tema.alfa(Tema.GRIS_OSCURO, a), false);

		if (borrador) {
			Tema.caja(g, x, y + 22, 342, 24, Tema.alfa(Tema.CONTROL, a), Tema.alfa(Tema.TARJETA_BORDE, a));
			boton(g, "renombrar", x + 350, y + 22, 112, 24, Tema.negrita("Cambiar título"), Estilo.AZUL, null, () -> {
				if (tituloEditado != null && !tituloEditado.isBlank()) {
					JsonObject j = new JsonObject();
					j.addProperty("titulo", tituloEditado.strip());
					enviar("renombrar", n, j);
				}
			}, a);
		} else {
			g.text(this.font, texto(m, "titulo"), x, y + 29, Tema.alfa(Tema.BLANCO, a), false);
		}

		boolean premios = m.get("premios").getAsBoolean();
		g.text(this.font, "PREMIOS", x, y + 56, Tema.alfa(Tema.GRIS_OSCURO, a), false);
		g.text(this.font, premios ? "Configurados en el Pedestal de misiones diarias" : "Sin premios: ponlos en el Pedestal de misiones diarias (OP y creativo)",
				x, y + 67, Tema.alfa(premios ? 0xFF34E048 : 0xFFEEA632, a), false);

		g.text(this.font, m.get("evento").getAsBoolean() ? "OBJETIVOS (misión de evento: la otorga un admin)" : "OBJETIVOS (OBJETOS A ENTREGAR)", x, y + 86, Tema.alfa(Tema.GRIS_OSCURO, a), false);
		JsonArray obj = m.getAsJsonArray("objetivos");
		int oy = y + 98;

		for (int i = 0; i < obj.size() && i < 8; i++) {
			JsonObject o = obj.get(i).getAsJsonObject();
			String item = texto(o, "item");
			Tema.caja(g, x, oy, 462, 26, Tema.alfa(Tema.TARJETA, a), Tema.alfa(Tema.TARJETA_BORDE, a));
			ItemStack s = Objetos.stack(item);

			if (!s.isEmpty()) {
				g.item(s, x + 5, oy + 5);
			}

			g.text(this.font, o.get("cantidad").getAsInt() + " × " + Objetos.nombre(item, ""), x + 28, oy + 9, Tema.alfa(Tema.BLANCO, a), false);

			if (borrador) {
				boton(g, "q" + i, x + 436, oy + 3, 20, 20, Component.literal("×"), Estilo.ROJO, "Quitar este objetivo", () -> {
					JsonObject j = new JsonObject();
					j.addProperty("item", item);
					enviar("quitar", n, j);
				}, a);
			}

			oy += 30;
		}

		if (obj.size() > 8) {
			g.text(this.font, "… y " + (obj.size() - 8) + " más", x, oy, Tema.alfa(Tema.GRIS, a), false);
			oy += 12;
		}

		if (borrador && !m.get("evento").getAsBoolean()) {
			g.text(this.font, "Cantidad:", x, oy + 7, Tema.alfa(Tema.TEXTO, a), false);
			boton(g, "menos", x + 56, oy + 2, 19, 18, Component.literal("−"), Estilo.TEXTO, null, () -> cantidad = Math.max(1, cantidad - (shift ? 10 : 1)), a);
			Tema.textoCentrado(g, this.font, Component.literal("×" + cantidad), x + 98, oy + 7, Tema.alfa(Tema.BLANCO, a), false);
			boton(g, "mas", x + 122, oy + 2, 19, 18, Component.literal("+"), Estilo.TEXTO, null, () -> cantidad = Math.min(2304, cantidad + (shift ? 10 : 1)), a);
			boton(g, "objetivo", x + 150, oy, 160, 22, Tema.negrita("+ Añadir objeto"), Estilo.AZUL, "Elige el objeto a entregar (como /misiones admin pedir)",
					() -> abrir(new PantallaSelectorItem(this, item -> {
						JsonObject j = new JsonObject();
						j.addProperty("item", Objetos.id(item));
						j.addProperty("cantidad", cantidad);
						enviar("pedir", n, j);
					})), a);
		}

		int by = py() + 434;

		if (borrador) {
			boton(g, "publicar", x, by, 110, 25, Tema.negrita("Publicar"), Estilo.AZUL,
					"Publica la misión (necesita al menos un objetivo y premios en el pedestal)", () -> enviar("publicar", n, null), a);
			boton(g, "borrar", x + 118, by, 110, 25, Tema.negrita("Borrar borrador"), Estilo.ROJO, null, () -> {
				enviar("borrar", n, null);
				elegida = -1;
			}, a);
		} else if (estado.equals("activa")) {
			boton(g, "desactivar", x, by, 110, 25, Tema.negrita("Desactivar"), Estilo.ROJO, "Deja de estar disponible; fichas y premios ya obtenidos se conservan",
					() -> enviar("desactivar", n, null), a);
		} else {
			boton(g, "activar", x, by, 110, 25, Tema.negrita("Activar"), Estilo.AZUL, null, () -> enviar("activar", n, null), a);
		}

		boton(g, "recargar", x + 236, by, 110, 25, Tema.negrita("Actualizar"), Estilo.TEXTO, "Vuelve a leer las misiones del servidor (por ejemplo, tras poner premios)",
				() -> ClienteEstado.accion("misiones_pedir", new JsonObject()), a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		shift = event.hasShiftDown();
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	protected boolean desplazar(double mx, double my, double cantidad) {
		scroll -= (float) cantidad * 40;
		return true;
	}
}
