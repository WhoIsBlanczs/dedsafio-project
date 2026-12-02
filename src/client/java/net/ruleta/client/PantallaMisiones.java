package net.ruleta.client;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.ruleta.RuletaMod;
import net.ruleta.client.ui.PantallaBase;
import net.ruleta.client.ui.Tema;

/**
 * «Misiones» del Panel con el mismo aspecto que las misiones de la Guía (tecla M): marco, tarjetas a la izquierda y la
 * misión elegida en grande a la derecha. Además se crean borradores, se les ponen o quitan objetivos, se renombran, se
 * publican, se borran y se activan o desactivan (las misiones diarias de Hombrosafío).
 */
public class PantallaMisiones extends PantallaBase {
	private static final Identifier MARCO = RuletaMod.id("textures/gui/guia/marco.png");
	private static final Identifier CASA = RuletaMod.id("textures/gui/guia/casa.png");
	private static final int TRANSPARENTE = 0x05000000;
	private static final int LX = 42;
	private static final int LY = 136;
	private static final int LW = 594;
	private static final int LH = 600 - LY;

	private int elegida = -1;
	private float scroll;
	private boolean shift;
	private int cantidad = 1;
	private String busqueda = "";
	private String nuevoNumero = "";
	private String nuevoTitulo = "";
	private String tituloEditado = "";
	private int tituloDe = -1;
	private EditBox buscador;
	private EditBox numero;
	private EditBox titulo;
	private EditBox renombre;

	public PantallaMisiones(Screen anterior) {
		super(Component.literal("Misiones"), anterior);
		ClienteEstado.accion("misiones_pedir", new JsonObject());
	}

	private static String texto(JsonObject o, String k) {
		return o.has(k) ? o.get(k).getAsString() : "";
	}

	private JsonObject actual() {
		for (JsonElement e : ClienteEstado.misiones) {
			if (e.getAsJsonObject().get("numero").getAsInt() == elegida) {
				return e.getAsJsonObject();
			}
		}

		return null;
	}

	private void enviar(String accion, int n, JsonObject extra) {
		JsonObject j = extra == null ? new JsonObject() : extra;
		j.addProperty("accion", accion);
		j.addProperty("numero", n);
		ClienteEstado.accion("misiones_accion", j);
	}

	private List<JsonObject> filtradas() {
		List<JsonObject> r = new ArrayList<>();
		String f = busqueda.strip().toLowerCase(java.util.Locale.ROOT);

		for (JsonElement e : ClienteEstado.misiones) {
			JsonObject m = e.getAsJsonObject();
			StringBuilder t = new StringBuilder("#" + m.get("numero").getAsInt() + " " + texto(m, "titulo"));

			for (JsonElement o : m.getAsJsonArray("objetivos")) {
				t.append(' ').append(Objetos.nombre(o.getAsJsonObject().get("item").getAsString(), ""));
			}

			if (f.isEmpty() || t.toString().toLowerCase(java.util.Locale.ROOT).contains(f)) {
				r.add(m);
			}
		}

		return r;
	}

	// ---------- campos ----------

	/** Campo de Minecraft con el texto invisible: el texto se dibuja aparte, más grande (como el buscador de la Guía). */
	private EditBox campo(String valor, int x, int y, int w, int max, java.util.function.Consumer<String> alCambiar) {
		EditBox e = new EditBox(this.font, x, y, w, 18, Component.literal(""));
		e.setBordered(false);
		e.setMaxLength(max);
		e.setTextColor(TRANSPARENTE);
		e.setTextShadow(false);
		e.setValue(valor);
		e.setResponder(alCambiar::accept);
		return campoTexto(e, x - 4, y - 6, w + 8, 30);
	}

	@Override
	protected void iniciar() {
		buscador = campo(busqueda, 100, 50, 420, 40, s -> {
			busqueda = s;
			scroll = 0;
		});
		numero = campo(nuevoNumero, 58, 624, 70, 6, s -> nuevoNumero = s.replaceAll("[^0-9]", ""));
		titulo = campo(nuevoTitulo, 160, 624, 330, 80, s -> nuevoTitulo = s);
		renombre = campo(tituloEditado, 750, 522, 300, 80, s -> tituloEditado = s);
	}

	private void campoDibujado(GuiGraphicsExtractor g, EditBox e, String valor, String aviso, int x, int y, int w, float a) {
		g.fill(x - 8, y - 9, x + w + 8, y + 23, Tema.alfa(0xFF2C2D31, a));
		g.fill(x - 6, y - 7, x + w + 6, y + 21, Tema.alfa(e.isFocused() ? 0xFF1A1B1E : 0xFF141416, a));
		boolean vacio = valor.isEmpty();
		String mostrado = this.font.plainSubstrByWidth(vacio ? aviso : valor, w / 2 - 4);
		texto(g, mostrado, x, y, 2.0F, Tema.alfa(vacio ? 0xFF5E626C : 0xFFE6E8EE, a));

		if (e.isFocused() && ((int) (tiempo() * 2) % 2 == 0)) {
			int cx = x + (int) (this.font.width(vacio ? "" : mostrado) * 2.0F) + 2;
			g.fill(cx, y - 1, cx + 2, y + 17, Tema.alfa(0xFFE6E8EE, a));
		}
	}

	// ---------- piezas de dibujo (las de la Guía) ----------

	private void texto(GuiGraphicsExtractor g, String s, float x, float y, float escala, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(escala, escala);
		g.text(this.font, s, 0, 0, color, true);
		g.pose().popMatrix();
	}

	private void textoCentrado(GuiGraphicsExtractor g, String s, float cx, float y, float escala, int color) {
		texto(g, s, cx - this.font.width(s) * escala / 2, y, escala, color);
	}

	private void objeto(GuiGraphicsExtractor g, ItemStack st, float x, float y, float escala) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(escala, escala);
		g.item(st, 0, 0);
		g.pose().popMatrix();
	}

	private static int arcoiris(float h, float a) {
		return Tema.alfa(0xFF000000 | Mth.hsvToRgb(((h % 1) + 1) % 1, 0.75F, 1.0F), a);
	}

	private void luces(GuiGraphicsExtractor g, float a) {
		float t = tiempo() * 0.35F;
		int[][] capsulas = {{590, 11, 692, 23}, {346, 685, 410, 695}, {506, 685, 590, 695}, {622, 685, 660, 695}, {696, 685, 780, 695},
			{876, 685, 938, 695}, {54, 694, 86, 702}, {1196, 694, 1228, 702}, {13, 256, 25, 452}, {13, 578, 25, 640}, {1254, 256, 1266, 452}, {1254, 578, 1266, 640}};

		for (int[] r : capsulas) {
			boolean vertical = r[3] - r[1] > r[2] - r[0];
			int largo = vertical ? r[3] - r[1] : r[2] - r[0];

			for (int p = 2; p < largo - 2; p += 4) {
				int c = arcoiris(t + (vertical ? r[1] + p : r[0] + p) / 140F, a);

				if (vertical) {
					g.fill(r[0] + 2, r[1] + p, r[2] - 2, r[1] + p + 3, c);
					g.fill(r[0] + 5, r[1] + p + 1, r[0] + 7, r[1] + p + 2, Tema.alfa(0xCCFFFFFF, a));
				} else {
					g.fill(r[0] + p, r[1] + 2, r[0] + p + 3, r[3] - 2, c);
					g.fill(r[0] + p + 1, r[1] + 4, r[0] + p + 2, r[1] + 5, Tema.alfa(0xCCFFFFFF, a));
				}
			}
		}
	}

	/** Botón con el aspecto de las tarjetas de la Guía. */
	private void botonGuia(GuiGraphicsExtractor g, String id, int x, int y, int w, int h, String s, int color, String ayuda, Runnable accion, float a) {
		boolean hv = encima(x, y, w, h);
		float k = anim("bg." + id, hv ? 1 : 0, 16);
		g.fill(x, y, x + w, y + h, Tema.alfa(0xFF2C2D31, a));
		g.fill(x + 2, y + 2, x + w - 2, y + h - 2, Tema.alfa(Tema.mezclar(0xFF4B4C51, 0xFF6A6C72, k), a));
		g.fill(x + 2, y + h - 5, x + w - 2, y + h - 2, Tema.alfa(color, a));
		float esc = Math.min(1.6F, (w - 12) / (float) Math.max(1, this.font.width(s)));
		textoCentrado(g, s, x + w / 2.0F, y + (h - 3) / 2.0F - 4 * esc, esc, Tema.alfa(0xFFF0F0F0, a));

		if (hv && ayuda != null) {
			tooltip(ayuda);
		}

		zona(x, y, w, h, accion);
	}

	// ---------- dibujo ----------

	@Override
	protected void dibujar(GuiGraphicsExtractor g, float a) {
		g.blit(RenderPipelines.GUI_TEXTURED, MARCO, 0, 0, 0, 0, LIENZO_W, LIENZO_H, LIENZO_W, LIENZO_H, Tema.alfa(0xFFFFFFFF, a));
		luces(g, a);
		g.blit(RenderPipelines.GUI_TEXTURED, RuletaMod.id("textures/gui/guia/icono_lupa.png"), 54, 40, 0, 0, 32, 32, 32, 32, 32, 32, Tema.alfa(0xFFFFFFFF, a));
		campoDibujado(g, buscador, busqueda, "Buscar misión...", 100, 50, 420, a);
		lista(g, a);
		nueva(g, a);
		detalle(g, a);
		boolean hv = encima(1180, 610, 48, 48);
		g.blit(RenderPipelines.GUI_TEXTURED, CASA, 1180, 610, 0, 0, 48, 48, 16, 16, 16, 16, Tema.alfa(hv ? 0xFFFFFFFF : 0xFFE0E0E8, a));

		if (hv) {
			tooltip("Volver al Panel");
		}

		zona(1180, 610, 48, 48, this::onClose);
	}

	private void lista(GuiGraphicsExtractor g, float a) {
		List<JsonObject> l = filtradas();

		if (l.isEmpty()) {
			textoCentrado(g, ClienteEstado.misiones.isEmpty()
				? (ClienteEstado.hombrosafio ? "Todavía no hay misiones: crea una abajo." : "Hombrosafío no está en el servidor.")
				: "Ninguna misión coincide.", LX + LW / 2.0F, 276, 2.0F, Tema.alfa(0xFFC8CCD4, a));
			return;
		}

		int paso = 107;
		int total = l.size() * paso;
		scroll = Mth.clamp(scroll, 0, Math.max(0, total - LH));
		g.enableScissor(LX - 2, LY, LX + LW + 2, LY + LH);

		for (int i = 0; i < l.size(); i++) {
			JsonObject m = l.get(i);
			int cy = LY + i * paso - (int) scroll;

			if (cy + 96 < LY || cy > LY + LH) {
				continue;
			}

			int n = m.get("numero").getAsInt();
			boolean sel = n == elegida;
			boolean hv = encima(LX, cy, LW, 96) && ratonY >= LY && ratonY < LY + LH;
			String estado = texto(m, "estado");
			int colorEstado = estado.equals("activa") ? 0xFF3FD255 : estado.equals("borrador") ? 0xFFEEA632 : 0xFF8C93A3;
			// tarjeta
			g.fill(LX, cy, LX + LW, cy + 96, Tema.alfa(sel ? 0xFFD8DADF : 0xFF2C2D31, a));
			g.fill(LX + 2, cy + 2, LX + LW - 2, cy + 94, Tema.alfa(sel ? 0xFF8E9096 : hv ? 0xFF5E6066 : 0xFF4B4C51, a));
			g.fill(LX + 40, cy + 2, LX + 42, cy + 94, Tema.alfa(0xFF2A2B2F, a));
			// estado (gema) y número
			g.fill(LX + 13, cy + 17, LX + 27, cy + 31, Tema.alfa(0xFF141518, a));
			g.fill(LX + 15, cy + 19, LX + 25, cy + 29, Tema.alfa(colorEstado, a));
			g.fill(LX + 16, cy + 20, LX + 19, cy + 23, Tema.alfa(0xCCFFFFFF, a));
			textoCentrado(g, "#" + n, LX + 21, cy + 62, 1.0F, Tema.alfa(0xFFE6E8EE, a));
			// icono
			g.fill(LX + 53, cy + 10, LX + 126, cy + 83, Tema.alfa(0xFF1D1E21, a));
			g.fill(LX + 54, cy + 11, LX + 125, cy + 82, Tema.alfa(0xFF2C2D31, a));
			JsonArray obj = m.getAsJsonArray("objetivos");
			ItemStack icono = obj.isEmpty() ? new ItemStack(Items.PAPER) : Objetos.stack(obj.get(0).getAsJsonObject().get("item").getAsString());
			objeto(g, icono, LX + 61, cy + 18, 3.5F);
			// título y resumen
			g.fill(LX + 139, cy + 11, LX + 579, cy + 39, Tema.alfa(0xFF141416, a));
			String t = "▤" + texto(m, "titulo") + (m.get("premios").getAsBoolean() ? " §e✦" : "");
			texto(g, this.font.plainSubstrByWidth(t, 215), LX + 144, cy + 16, 2.0F, Tema.alfa(0xFF5FE3D0, a));
			texto(g, this.font.plainSubstrByWidth(descripcion(m), 240), LX + 144, cy + 47, 1.8F, Tema.alfa(0xFFF0F0F0, a));
			String det = (estado.equals("borrador") ? "Borrador" : estado.equals("activa") ? "Activa" : "Inactiva")
				+ " · " + (m.get("premios").getAsBoolean() ? "con premios" : "sin premios");
			texto(g, det, LX + 139, cy + 73, 1.4F, Tema.alfa(colorEstado, a));
			int z0 = Math.max(cy, LY);
			int z1 = Math.min(cy + 96, LY + LH);

			if (z1 > z0) {
				zona(LX, z0, LW, z1 - z0, () -> {
					elegida = n;
					tituloDe = -1;
				});
			}
		}

		g.disableScissor();
		int alto = total <= LH ? LH : Math.max(30, LH * LH / total);
		int pos = total <= LH ? 0 : (int) ((LH - alto) * (scroll / (total - LH)));
		g.fill(LX + LW + 4, LY + pos, LX + LW + 9, LY + pos + alto, Tema.alfa(0xFFC4C8D0, a));
	}

	private void nueva(GuiGraphicsExtractor g, float a) {
		texto(g, "#", 42, 624, 2.0F, Tema.alfa(0xFF8C93A3, a));
		campoDibujado(g, numero, nuevoNumero, "Nº", 58, 624, 70, a);
		campoDibujado(g, titulo, nuevoTitulo, "Título de la misión nueva", 160, 624, 330, a);
		botonGuia(g, "crear", 506, 612, 130, 44, "+ Crear", 0xFF3FD255, "Crea el borrador (como /misiones admin crear)", () -> {
			if (!nuevoNumero.isEmpty() && !nuevoTitulo.isBlank()) {
				int n = Integer.parseInt(nuevoNumero);
				JsonObject j = new JsonObject();
				j.addProperty("titulo", nuevoTitulo.strip());
				enviar("crear", n, j);
				elegida = n;
				tituloDe = -1;
				nuevoTitulo = "";
				nuevoNumero = "";
				titulo.setValue("");
				numero.setValue("");
			}
		}, a);
	}

	private void detalle(GuiGraphicsExtractor g, float a) {
		if (actual() == null && !ClienteEstado.misiones.isEmpty() && elegida == -1) {
			// la primera, elegida de entrada (como en la Guía)
			List<JsonObject> l = filtradas();
			elegida = l.isEmpty() ? -1 : l.get(0).get("numero").getAsInt();
		}

		JsonObject m = actual();
		boolean borrador = m != null && texto(m, "estado").equals("borrador");
		renombre.visible = borrador;

		if (m == null) {
			textoCentrado(g, "Elige una misión", 966, 250, 3.0F, Tema.alfa(0xFF5FE3D0, a));
			int y = 320;

			for (String l : Tema.lineas(this.font, "o crea una nueva abajo. Un borrador se completa con los objetos a entregar y los premios del Pedestal de misiones diarias (con OP y en creativo); después se publica.", 280, 12)) {
				textoCentrado(g, l, 966, y, 1.5F, Tema.alfa(0xFFC8CCD4, a));
				y += 20;
			}

			return;
		}

		int n = m.get("numero").getAsInt();
		String estado = texto(m, "estado");

		if (tituloDe != n) {
			tituloDe = n;
			tituloEditado = texto(m, "titulo");
			renombre.setValue(tituloEditado);
		}

		String t = "▤" + texto(m, "titulo");
		float esc = Math.min(3.0F, 490.0F / Math.max(1, this.font.width(t)));
		texto(g, t, 1195 - this.font.width(t) * esc, 66, esc, Tema.alfa(0xFF5FE3D0, a));
		boolean premios = m.get("premios").getAsBoolean();
		String linea = "#" + n + " · " + (borrador ? "Borrador" : estado.equals("activa") ? "Publicada · activa" : "Publicada · inactiva");
		texto(g, linea, 1195 - this.font.width(linea) * 1.5F, 104, 1.5F, Tema.alfa(0xFFC8CCD4, a));
		String lp = premios ? "Premios puestos en el Pedestal ✦" : "Sin premios: ponlos en el Pedestal de misiones diarias";
		texto(g, lp, 1195 - this.font.width(lp) * 1.3F, 124, 1.3F, Tema.alfa(premios ? 0xFF3FD255 : 0xFFEEA632, a));

		JsonArray obj = m.getAsJsonArray("objetivos");
		// el objeto grande (va cambiando si pide varias cosas)
		if (obj.isEmpty()) {
			objeto(g, new ItemStack(Items.PAPER), 734, 160, 6.0F);
		} else {
			int k = (int) (tiempo() / 2.0F) % obj.size();
			objeto(g, Objetos.stack(obj.get(k).getAsJsonObject().get("item").getAsString()), 734, 160, 6.0F);
		}

		// objetivos
		texto(g, m.get("evento").getAsBoolean() ? "Misión de evento (la otorga un admin)" : "Objetos a entregar", 850, 160, 1.5F, Tema.alfa(0xFF8C93A3, a));
		int oy = 182;

		for (int i = 0; i < obj.size() && i < 7; i++) {
			JsonObject o = obj.get(i).getAsJsonObject();
			String item = texto(o, "item");
			g.fill(850, oy, 1200, oy + 30, Tema.alfa(0xFF2C2D31, a));
			g.fill(852, oy + 2, 1198, oy + 28, Tema.alfa(0xFF4B4C51, a));
			objeto(g, Objetos.stack(item), 856, oy + 3, 1.5F);
			String s = o.get("cantidad").getAsInt() + " × " + Objetos.nombre(item, "");
			texto(g, this.font.plainSubstrByWidth(s, 190), 884, oy + 9, 1.4F, Tema.alfa(0xFFF0F0F0, a));

			if (borrador) {
				botonGuia(g, "q" + i, 1170, oy + 3, 24, 24, "×", 0xFFE04848, "Quitar este objetivo", () -> {
					JsonObject j = new JsonObject();
					j.addProperty("item", item);
					enviar("quitar", n, j);
				}, a);
			}

			oy += 34;
		}

		if (obj.size() > 7) {
			texto(g, "… y " + (obj.size() - 7) + " más", 856, oy, 1.3F, Tema.alfa(0xFF8C93A3, a));
		}

		if (borrador && !m.get("evento").getAsBoolean()) {
			int y = 430;
			texto(g, "Cantidad", 734, y + 12, 1.5F, Tema.alfa(0xFFC8CCD4, a));
			botonGuia(g, "menos", 820, y, 36, 36, "−", 0xFF8C93A3, "Mayús: de 10 en 10", () -> cantidad = Math.max(1, cantidad - (shift ? 10 : 1)), a);
			textoCentrado(g, "×" + cantidad, 896, y + 10, 2.0F, Tema.alfa(0xFFF0F0F0, a));
			botonGuia(g, "mas", 936, y, 36, 36, "+", 0xFF8C93A3, "Mayús: de 10 en 10", () -> cantidad = Math.min(2304, cantidad + (shift ? 10 : 1)), a);
			botonGuia(g, "objetivo", 990, y, 210, 36, "+ Añadir objeto", 0xFF4A90E8, "Elige el objeto a entregar (como /misiones admin pedir)",
				() -> abrir(new PantallaSelectorItem(this, item -> {
					JsonObject j = new JsonObject();
					j.addProperty("item", Objetos.id(item));
					j.addProperty("cantidad", cantidad);
					enviar("pedir", n, j);
				})), a);
			texto(g, "Título", 734, 492, 1.5F, Tema.alfa(0xFFC8CCD4, a));
			campoDibujado(g, renombre, tituloEditado, "Título", 750, 522, 300, a);
			botonGuia(g, "renombrar", 1070, 510, 130, 40, "Renombrar", 0xFF4A90E8, null, () -> {
				if (!tituloEditado.isBlank()) {
					JsonObject j = new JsonObject();
					j.addProperty("titulo", tituloEditado.strip());
					enviar("renombrar", n, j);
				}
			}, a);
		}

		int by = 612;

		if (borrador) {
			botonGuia(g, "publicar", 734, by, 140, 44, "Publicar", 0xFF3FD255, "Necesita al menos un objetivo y premios en el pedestal",
				() -> enviar("publicar", n, null), a);
			botonGuia(g, "borrar", 882, by, 140, 44, "Borrar", 0xFFE04848, "Borra el borrador", () -> {
				enviar("borrar", n, null);
				elegida = -1;
			}, a);
		} else if (estado.equals("activa")) {
			botonGuia(g, "desactivar", 734, by, 140, 44, "Desactivar", 0xFFE04848, "Deja de estar disponible; lo ya ganado se conserva",
				() -> enviar("desactivar", n, null), a);
		} else {
			botonGuia(g, "activar", 734, by, 140, 44, "Activar", 0xFF3FD255, null, () -> enviar("activar", n, null), a);
		}

		botonGuia(g, "recargar", 1030, by, 140, 44, "Actualizar", 0xFF8C93A3, "Vuelve a leer las misiones del servidor (por ejemplo, tras poner premios)",
			() -> ClienteEstado.accion("misiones_pedir", new JsonObject()), a);
	}

	private static String descripcion(JsonObject m) {
		JsonArray obj = m.getAsJsonArray("objetivos");

		if (obj.isEmpty()) {
			return m.get("evento").getAsBoolean() ? "Misión de evento" : "§7Sin objetivos todavía";
		}

		JsonObject o = obj.get(0).getAsJsonObject();
		int c = o.get("cantidad").getAsInt();
		String nombre = Objetos.nombre(o.get("item").getAsString(), "");
		return (c > 1 ? "Junta " : "Consigue ") + "§9" + (c > 1 ? c + " " : "") + nombre + "§f" + (obj.size() > 1 ? " y " + (obj.size() - 1) + " más" : "");
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		shift = event.hasShiftDown();
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	protected boolean desplazar(double mx, double my, double cantidad) {
		scroll -= (float) cantidad * 60;
		return true;
	}
}
