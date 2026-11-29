package net.ruleta.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.ruleta.Datos;
import net.ruleta.RuletaMod;
import net.ruleta.client.ui.PantallaBase;
import net.ruleta.client.ui.Tema;

/**
 * Guía (tecla M), con la misma distribución que el menú del vídeo: marco plateado a pantalla completa,
 * cuatro botones grandes a la izquierda (Cambios & Mobs, Recetas, Misiones, Buscar), filas con una
 * ruleta al principio y los mobs u objetos en 3D, y las páginas de Misiones y Buscar con el botón de inicio.
 * Las texturas están dibujadas por nosotros (no son las del mod original).
 *
 * Los objetos de las categorías del handbook de Hombrosafío que siguen bloqueadas no salen hasta que
 * alguien las desbloquea para todos con /handbook (por ejemplo /handbook selva).
 */
public class PantallaGuia extends PantallaBase {
	private enum Vista { MOBS, RECETAS, MISIONES, BUSCAR }

	private static final Identifier MARCO = RuletaMod.id("textures/gui/guia/marco.png");
	private static final Identifier BOTON = RuletaMod.id("textures/gui/guia/boton.png");
	private static final Identifier RUEDA = RuletaMod.id("textures/gui/guia/rueda.png");
	private static final Identifier CASA = RuletaMod.id("textures/gui/guia/casa.png");

	/** Zona de contenido de las vistas con botones laterales. */
	private static final int CX = 228;
	private static final int CY = 36;
	private static final int CW = 1196 - CX;
	private static final int CH = 664 - CY;
	private static final int ALTO_FILA = 94;
	private static final int TRANSPARENTE = 0x05000000;

	/** Datos que manda el servidor. */
	static JsonObject datosMobs = new JsonObject();
	static JsonArray datosMisiones = new JsonArray();
	static final Map<String, JsonArray> RECETAS = new HashMap<>();
	static final Set<String> OCULTOS = new HashSet<>();
	private static int versionOcultos = 0;

	private static Vista vista = Vista.MOBS;
	private final Map<Vista, Float> scrolls = new HashMap<>();
	private final Map<EntityType<?>, LivingEntity> modelos = new HashMap<>();
	private String recetaDe = null;
	private long recetaPedida = 0;
	private int paginaReceta = 0;
	private int misionElegida = 0;
	private String busqueda = "";
	private String busquedaMision = "";
	private EditBox buscador;
	private EditBox buscadorMision;

	public PantallaGuia() {
		super(Component.literal("Guía"), null);
		ClienteEstado.accion("guia_ocultos", new JsonObject());
		ClienteEstado.accion("guia_mobs", new JsonObject());
		ClienteEstado.accion("guia_misiones", new JsonObject());
	}

	/** Respuestas del servidor (las reparte ClienteEstado). */
	public static void recibir(String tipo, JsonElement json) {
		switch (tipo) {
			case "guia_mobs" -> datosMobs = json.getAsJsonObject();
			case "guia_misiones" -> datosMisiones = json.getAsJsonArray();
			case "guia_receta" -> RECETAS.put(json.getAsJsonObject().get("item").getAsString(), json.getAsJsonObject().getAsJsonArray("recetas"));
			case "guia_ocultos" -> {
				OCULTOS.clear();
				json.getAsJsonArray().forEach(e -> OCULTOS.add(e.getAsString()));
				versionOcultos++;
				// lo que estaba bloqueado pudo desbloquearse: se vuelven a pedir las recetas
				RECETAS.clear();
			}
			default -> {
			}
		}
	}

	@Override
	protected boolean soloOperadores() {
		return false;
	}

	@Override
	protected void iniciar() {
		buscadorMision = campo(busquedaMision, 108, 46, 420, s -> {
			busquedaMision = s;
			scrolls.put(Vista.MISIONES, 0F);
		});
		buscador = campo(busqueda, 400, 46, 520, s -> {
			busqueda = s;
			scrolls.put(Vista.BUSCAR, 0F);
		});
		visibilidadCampos();
	}

	/** Campo de texto de Minecraft con el texto invisible: el texto se dibuja aparte, más grande. */
	private EditBox campo(String valor, int x, int y, int w, java.util.function.Consumer<String> alCambiar) {
		EditBox e = new EditBox(this.font, x, y, w, 18, Component.literal("Buscar"));
		e.setBordered(false);
		e.setMaxLength(40);
		e.setTextColor(TRANSPARENTE);
		e.setTextShadow(false);
		e.setValue(valor);
		e.setResponder(alCambiar::accept);
		return campoTexto(e, x - 4, y - 6, w + 8, 30);
	}

	private void visibilidadCampos() {
		if (buscador != null) {
			buscador.visible = vista == Vista.BUSCAR;
			buscadorMision.visible = vista == Vista.MISIONES;

			if (!buscador.visible && buscador.isFocused() || !buscadorMision.visible && buscadorMision.isFocused()) {
				this.setFocused(null);
			}
		}
	}

	private void ir(Vista v) {
		vista = v;
		recetaDe = null;
		visibilidadCampos();

		if (v == Vista.MISIONES) {
			ClienteEstado.accion("guia_misiones", new JsonObject());
		}

		if (v == Vista.BUSCAR) {
			this.setFocused(buscador);
		}
	}

	// ---------- datos ----------

	private static String modDe(String ns) {
		return FabricLoader.getInstance().getModContainer(ns).map(m -> m.getMetadata().getName())
			.orElse(ns.equals("minecraft") ? "Minecraft" : ns);
	}

	private static boolean coincide(String filtro, String nombre, String id) {
		if (filtro.isBlank()) {
			return true;
		}

		String b = filtro.toLowerCase(Locale.ROOT).strip();
		return nombre.toLowerCase(Locale.ROOT).contains(b) || id.toLowerCase(Locale.ROOT).contains(b);
	}

	private List<EntityType<?>> cacheMobs;
	private final Map<String, List<Item>> cacheObjetos = new HashMap<>();
	private int versionCache = -1;

	/** Todos los mobs (los de los mods primero), ordenados por mod. */
	private List<EntityType<?>> mobs() {
		if (cacheMobs == null) {
			List<EntityType<?>> todos = new ArrayList<>();

			for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
				// Los MISC (golems, aldeanos, armaduras...) solo si son seres vivos; flechas, barcos, etc. no.
				if (t.getCategory() != MobCategory.MISC || modelo(t) != null) {
					todos.add(t);
				}
			}

			todos.sort((a, b) -> {
				String na = BuiltInRegistries.ENTITY_TYPE.getKey(a).getNamespace();
				String nb = BuiltInRegistries.ENTITY_TYPE.getKey(b).getNamespace();
				int c = Boolean.compare(na.equals("minecraft"), nb.equals("minecraft"));
				return c != 0 ? c : na.compareTo(nb);
			});
			cacheMobs = todos;
		}

		return cacheMobs;
	}

	/** Objetos visibles (sin los de categorías bloqueadas del handbook) que pasan el filtro. */
	private List<Item> objetos(String filtro) {
		if (versionCache != versionOcultos) {
			cacheObjetos.clear();
			versionCache = versionOcultos;
		}

		return cacheObjetos.computeIfAbsent(filtro, f -> {
			List<Item> todos = new ArrayList<>();

			for (Item i : BuiltInRegistries.ITEM) {
				String id = BuiltInRegistries.ITEM.getKey(i).toString();

				if (i != Items.AIR && !OCULTOS.contains(id) && coincide(f, new ItemStack(i).getHoverName().getString(), id)) {
					todos.add(i);
				}
			}

			todos.sort((a, b) -> {
				String na = BuiltInRegistries.ITEM.getKey(a).getNamespace();
				String nb = BuiltInRegistries.ITEM.getKey(b).getNamespace();
				int c = Boolean.compare(na.equals("minecraft"), nb.equals("minecraft"));
				return c != 0 ? c : na.compareTo(nb);
			});
			return todos;
		});
	}

	private static int siguienteId = -1000;

	private LivingEntity modelo(EntityType<?> t) {
		if (!modelos.containsKey(t)) {
			LivingEntity v = null;

			try {
				Entity e = t.create(Minecraft.getInstance().level, EntitySpawnReason.LOAD);

				if (e instanceof LivingEntity l) {
					// sin id el renderizador de GeckoLib (y otros) falla
					l.setId(siguienteId--);
					v = l;
				}
			} catch (RuntimeException ex) {
				// algunos mobs no se pueden crear fuera del mundo
			}

			modelos.put(t, v);
		}

		return modelos.get(t);
	}

	private List<JsonObject> misionesFiltradas(String filtro) {
		List<JsonObject> r = new ArrayList<>();

		for (JsonElement e : datosMisiones) {
			JsonObject m = e.getAsJsonObject();
			StringBuilder texto = new StringBuilder(m.get("titulo").getAsString());

			for (JsonElement o : m.getAsJsonArray("objetivos")) {
				texto.append(' ').append(Objetos.nombre(o.getAsJsonObject().get("item").getAsString(), ""));
			}

			if (coincide(filtro, texto.toString(), "#" + m.get("numero").getAsInt())) {
				r.add(m);
			}
		}

		return r;
	}

	private static int[] progreso(JsonObject m) {
		int tiene = 0;
		int pide = 0;

		for (JsonElement g : m.getAsJsonArray("objetivos")) {
			JsonObject o = g.getAsJsonObject();
			int c = o.get("cantidad").getAsInt();
			pide += c;
			tiene += Math.min(c, o.has("tiene") ? o.get("tiene").getAsInt() : 0);
		}

		return new int[]{tiene, pide};
	}

	// ---------- piezas de dibujo ----------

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

	/** Luces de colores animadas en las ranuras del marco. */
	private void luces(GuiGraphicsExtractor g, float a) {
		float t = tiempo() * 0.35F;
		int[][] horizontales = {{583, 10, 698, 21}, {487, 697, 584, 707}, {613, 697, 668, 707}, {697, 697, 794, 707}, {331, 699, 392, 707}, {889, 699, 950, 707}};

		for (int[] r : horizontales) {
			for (int x = r[0]; x < r[2]; x += 3) {
				g.fill(x, r[1], Math.min(r[2], x + 3), r[3], arcoiris(t + x / 160F, a * 0.95F));
			}
		}

		int[][] verticales = {{11, 251, 20, 450}, {11, 561, 20, 640}, {1260, 251, 1269, 450}, {1260, 561, 1269, 640}};

		for (int[] r : verticales) {
			for (int y = r[1]; y < r[3]; y += 3) {
				g.fill(r[0], y, r[2], Math.min(r[3], y + 3), arcoiris(t + y / 160F, a * 0.95F));
			}
		}
	}

	private void rueda(GuiGraphicsExtractor g, int x, int y, int lado, float a) {
		g.blit(RenderPipelines.GUI_TEXTURED, RUEDA, x, y, 0, 0, lado, lado, 32, 32, 32, 32, Tema.alfa(0xFFFFFFFF, a));
	}

	private void botonCasa(GuiGraphicsExtractor g, int x, int y, Runnable accion, float a) {
		boolean hv = encima(x, y, 48, 48);
		g.blit(RenderPipelines.GUI_TEXTURED, CASA, x, y, 0, 0, 48, 48, 16, 16, 16, 16, Tema.alfa(hv ? 0xFFFFFFFF : 0xFFE0E0E8, a));

		if (hv) {
			tooltip("Inicio");
		}

		zona(x, y, 48, 48, accion);
	}

	private void barra(GuiGraphicsExtractor g, int x, int y, int h, float s, int total, float a) {
		g.fill(x, y, x + 3, y + h, Tema.alfa(0xFF1C1F28, a));

		if (total <= h) {
			g.fill(x, y, x + 3, y + h, Tema.alfa(0xFF5A606E, a));
			return;
		}

		int alto = Math.max(24, h * h / total);
		int pos = (int) ((h - alto) * (s / (total - h)));
		g.fill(x, y + pos, x + 3, y + pos + alto, Tema.alfa(0xFF8C93A3, a));
	}

	private float scroll(int maximo) {
		float s = Mth.clamp(scrolls.getOrDefault(vista, 0F), 0, Math.max(0, maximo));
		scrolls.put(vista, s);
		return s;
	}

	private void campoBusqueda(GuiGraphicsExtractor g, EditBox e, String valor, String aviso, int x, int y, float a) {
		objeto(g, new ItemStack(Items.SPYGLASS), x - 44, y - 6, 1.6F);
		boolean vacio = valor.isEmpty();
		String mostrado = vacio ? aviso : valor;
		texto(g, mostrado, x, y, 2.0F, Tema.alfa(vacio ? 0xFF6E7280 : 0xFFE6E8EE, a));

		if (e.isFocused() && ((int) (tiempo() * 2) % 2 == 0)) {
			int cx = x + (int) (this.font.width(vacio ? "" : valor) * 2.0F) + 2;
			g.fill(cx, y - 1, cx + 2, y + 17, Tema.alfa(0xFFE6E8EE, a));
		}
	}

	// ---------- dibujo ----------

	@Override
	protected void dibujar(GuiGraphicsExtractor g, float a) {
		g.blit(RenderPipelines.GUI_TEXTURED, MARCO, 0, 0, 0, 0, LIENZO_W, LIENZO_H, LIENZO_W, LIENZO_H, Tema.alfa(0xFFFFFFFF, a));
		luces(g, a);

		switch (vista) {
			case MOBS, RECETAS -> {
				laterales(g, a);

				if (vista == Vista.RECETAS && recetaDe != null) {
					receta(g, CX, CY, CW, CH, a);
				} else {
					filas(g, vista == Vista.MOBS ? filasMobs() : filasObjetos(), CX, CY, CW, CH, a);
				}
			}
			case MISIONES -> misiones(g, a);
			case BUSCAR -> buscar(g, a);
		}
	}

	private void laterales(GuiGraphicsExtractor g, float a) {
		Object[][] b = {
			{Vista.MOBS, Items.BOOK, "Cambios & Mobs"},
			{Vista.RECETAS, Items.IRON_SWORD, "Recetas"},
			{Vista.MISIONES, Items.PAPER, "Misiones"},
			{Vista.BUSCAR, Items.SPYGLASS, "Buscar"}
		};

		for (int i = 0; i < b.length; i++) {
			int x = 58;
			int y = 33 + i * 164;
			Vista v = (Vista) b[i][0];
			boolean hv = encima(x, y, 144, 144);
			float k = anim("lat" + i, hv ? 1 : 0, 16);
			int tinte = Tema.mezclar(0xFFFFFFFF, 0xFF7A7F8A, k);
			g.blit(RenderPipelines.GUI_TEXTURED, BOTON, x, y, 0, 0, 144, 144, 144, 144, Tema.alfa(tinte, a));
			objeto(g, new ItemStack((Item) b[i][1]), x + 32, y + 32, 5.0F);

			if (hv) {
				g.fill(x + 14, y + 14, x + 130, y + 130, Tema.alfa(0x66101218, a * k));
				tooltip((String) b[i][2]);
			}

			zona(x, y, 144, 144, () -> ir(v));
		}
	}

	/** Una fila de la cuadrícula: la ruleta del principio (con su rótulo) y hasta N cosas. */
	private record Fila(String rotulo, List<Object> cosas) {
	}

	private static <T> void partir(List<Fila> filas, String rotulo, List<T> cosas, int porFila) {
		for (int i = 0; i < cosas.size(); i += porFila) {
			filas.add(new Fila(rotulo, new ArrayList<>(cosas.subList(i, Math.min(cosas.size(), i + porFila)))));
		}
	}

	private List<Fila> filasMobs() {
		List<Fila> f = new ArrayList<>();
		// Primero los cambios de dificultad activos
		partir(f, "Cambios de dificultad activos", new ArrayList<>(ClienteEstado.CAMBIOS), 8);
		Map<String, List<EntityType<?>>> porMod = new LinkedHashMap<>();

		for (EntityType<?> t : mobs()) {
			porMod.computeIfAbsent(BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace(), k -> new ArrayList<>()).add(t);
		}

		porMod.forEach((mod, l) -> partir(f, modDe(mod), l, 8));
		return f;
	}

	private List<Fila> filasObjetos() {
		List<Fila> f = new ArrayList<>();
		Map<String, List<Item>> porMod = new LinkedHashMap<>();

		for (Item i : objetos("")) {
			porMod.computeIfAbsent(BuiltInRegistries.ITEM.getKey(i).getNamespace(), k -> new ArrayList<>()).add(i);
		}

		porMod.forEach((mod, l) -> partir(f, modDe(mod), l, 8));
		return f;
	}

	private void filas(GuiGraphicsExtractor g, List<Fila> filas, int x, int y, int w, int h, float a) {
		int total = filas.size() * ALTO_FILA;
		float s = scroll(total - h);
		int celdasX = x + 100;
		int celda = (w - 100 - 14) / 8;
		g.enableScissor(x, y, x + w, y + h);

		for (int i = 0; i < filas.size(); i++) {
			int fy = y + i * ALTO_FILA - (int) s;

			if (fy + ALTO_FILA < y || fy > y + h) {
				continue;
			}

			Fila fila = filas.get(i);
			rueda(g, x + 6, fy + 7, 80, a);

			if (encima(x + 6, fy + 7, 80, 80) && ratonY >= y && ratonY < y + h) {
				tooltip(fila.rotulo());
			}

			for (int j = 0; j < fila.cosas().size(); j++) {
				int cx = celdasX + j * celda;
				boolean hv = encima(cx, fy, celda, ALTO_FILA) && ratonY >= y && ratonY < y + h;

				if (hv) {
					g.fill(cx + 2, fy + 2, cx + celda - 2, fy + ALTO_FILA - 2, Tema.alfa(0x40FFFFFF, a));
				}

				celda(g, fila.cosas().get(j), cx, fy, celda, ALTO_FILA, hv, a);
			}
		}

		g.disableScissor();
		barra(g, x + w - 6, y + 4, h - 8, s, total, a);
	}

	/** Dibuja una casilla según lo que contenga: mob, objeto, misión o cambio de dificultad. */
	private void celda(GuiGraphicsExtractor g, Object o, int x, int y, int w, int h, boolean hv, float a) {
		if (o instanceof EntityType<?> t) {
			LivingEntity e = modelo(t);
			boolean activo = activoPorRuleta(t);

			if (activo) {
				g.fill(x + 4, y + 4, x + w - 4, y + h - 4, Tema.alfa(0x30E5484D, a));
			}

			if (e != null) {
				float alto = Math.max(e.getBbHeight(), e.getBbWidth() * 0.85F);
				int tam = (int) Mth.clamp(64.0F / Math.max(0.35F, alto), 6, 64);

				try {
					InventoryScreen.extractEntityInInventoryFollowsMouse(g, x, y, x + w, y + h, tam, 0.0625F, x + w * 0.5F + 60, y + h * 0.5F + 10, e);
				} catch (RuntimeException ex) {
					// si un mob no se puede dibujar se muestra "?" en vez de cerrar el juego
					modelos.put(t, null);
				}
			} else {
				textoCentrado(g, "?", x + w / 2F, y + h / 2F - 8, 2.0F, Tema.alfa(0xFF6E7280, a));
			}

			if (hv) {
				tooltip(infoMob(t));
			}
		} else if (o instanceof Item it) {
			ItemStack st = new ItemStack(it);
			objeto(g, st, x + w / 2F - 24, y + h / 2F - 24, 3.0F);

			if (hv) {
				tooltip(st.getHoverName().getString() + "\n§8" + modDe(BuiltInRegistries.ITEM.getKey(it).getNamespace()) + "\n§7Clic: ver su receta");
				zona(x, y, w, h, () -> verReceta(BuiltInRegistries.ITEM.getKey(it).toString()));
			}
		} else if (o instanceof JsonObject m) {
			JsonArray obj = m.getAsJsonArray("objetivos");
			ItemStack icono = obj.isEmpty() ? new ItemStack(Items.PAPER) : Objetos.stack(obj.get(0).getAsJsonObject().get("item").getAsString());
			objeto(g, icono, x + w / 2F - 24, y + h / 2F - 30, 3.0F);
			textoCentrado(g, "#" + m.get("numero").getAsInt(), x + w / 2F, y + h - 20, 1.0F, Tema.alfa(0xFF7FE8C9, a));

			if (hv) {
				tooltip(m.get("titulo").getAsString() + "\n§7Clic: ver la misión");
				zona(x, y, w, h, () -> {
					busquedaMision = "";
					buscadorMision.setValue("");
					ir(Vista.MISIONES);
					misionElegida = Math.max(0, misionesFiltradas("").indexOf(m));
				});
			}
		} else if (o instanceof String c) {
			Datos.Entrada e = Datos.porId(c);
			String titulo = e != null ? e.titulo() : Datos.tituloCambio(c);
			g.fill(x + 6, y + 6, x + w - 6, y + h - 6, Tema.alfa(0x55E5484D, a));
			g.fill(x + 6, y + 6, x + w - 6, y + 8, Tema.alfa(0xFFE5484D, a));
			int ly = y + 16;

			for (String linea : Tema.lineas(this.font, titulo, w - 20, 5)) {
				textoCentrado(g, linea, x + w / 2F, ly, 1.0F, Tema.alfa(0xFFFFFFFF, a));
				ly += 11;
			}

			if (hv) {
				tooltip("§c" + titulo + (e != null && !e.texto().isBlank() ? "\n§7" + e.texto() : ""));
			}
		}
	}

	private static boolean activoPorRuleta(EntityType<?> t) {
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(t).toString();
		return ClienteEstado.CAMBIOS.contains(id) || ClienteEstado.CAMBIOS.contains(t.toShortString());
	}

	private String infoMob(EntityType<?> t) {
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(t).toString();
		StringBuilder sb = new StringBuilder(t.getDescription().getString());
		JsonObject o = datosMobs.has(id) ? datosMobs.getAsJsonObject(id) : null;

		if (o != null) {
			JsonArray d = o.getAsJsonArray("drops");
			sb.append("\n§6⚔ Drop:");

			if (d.isEmpty()) {
				sb.append("\n§f Nada");
			} else {
				d.forEach(e -> sb.append("\n§f ").append(Objetos.nombre(e.getAsString(), e.getAsString())));
			}

			JsonArray b = o.getAsJsonArray("biomas");
			sb.append("\n§a✿ Aparece en:");

			if (b.isEmpty()) {
				sb.append("\n§f Lugares especiales");
			} else {
				for (int i = 0; i < Math.min(4, b.size()); i++) {
					Identifier bi = Identifier.tryParse(b.get(i).getAsString());
					sb.append("\n§f ").append(bi == null ? b.get(i).getAsString() : Component.translatable("biome." + bi.getNamespace() + "." + bi.getPath()).getString());
				}

				if (b.size() > 4) {
					sb.append("\n§7 y ").append(b.size() - 4).append(" más");
				}
			}
		}

		if (activoPorRuleta(t)) {
			sb.append("\n§c● Activo por la ruleta");
		}

		return sb.toString();
	}

	// ---------- recetas ----------

	private void verReceta(String item) {
		recetaDe = item;
		paginaReceta = 0;
		vista = Vista.RECETAS;
		visibilidadCampos();
		pedirReceta(item);
	}

	private void pedirReceta(String item) {
		if (!RECETAS.containsKey(item) && System.currentTimeMillis() - recetaPedida > 1000) {
			recetaPedida = System.currentTimeMillis();
			JsonObject j = new JsonObject();
			j.addProperty("item", item);
			ClienteEstado.accion("guia_receta", j);
		}
	}

	private ItemStack opcion(JsonArray opciones) {
		if (opciones == null || opciones.isEmpty()) {
			return ItemStack.EMPTY;
		}

		int i = (int) (tiempo() / 1.2F) % opciones.size();
		return Objetos.stack(opciones.get(i).getAsString());
	}

	private void ranura(GuiGraphicsExtractor g, int x, int y, JsonArray opciones, float a) {
		g.fill(x, y, x + 56, y + 56, Tema.alfa(0xFF8B8F99, a));
		g.fill(x + 2, y + 2, x + 54, y + 54, Tema.alfa(0xFF15181F, a));
		ItemStack s = opcion(opciones);

		if (!s.isEmpty()) {
			objeto(g, s, x + 4, y + 4, 3.0F);

			if (encima(x, y, 56, 56)) {
				tooltip(s.getHoverName().getString() + "\n§7Clic: ver su receta");
				String id = Objetos.id(s.getItem());
				zona(x, y, 56, 56, () -> verReceta(id));
			}
		}
	}

	private void receta(GuiGraphicsExtractor g, int x, int y, int w, int h, float a) {
		ItemStack obj = Objetos.stack(recetaDe);
		boolean hvAtras = encima(x + 6, y + 8, 120, 26);
		texto(g, "◀ Recetas", x + 10, y + 12, 2.0F, Tema.alfa(hvAtras ? 0xFFFFFFFF : 0xFFB8BCC8, a));
		zona(x + 6, y + 8, 120, 26, () -> recetaDe = null);
		objeto(g, obj, x + w / 2F - 32, y + 20, 4.0F);
		textoCentrado(g, obj.getHoverName().getString(), x + w / 2F, y + 92, 2.5F, Tema.alfa(0xFFF7E26B, a));
		textoCentrado(g, modDe(Identifier.tryParse(recetaDe).getNamespace()), x + w / 2F, y + 120, 1.0F, Tema.alfa(0xFF8C93A3, a));
		JsonArray lista = RECETAS.get(recetaDe);

		if (lista == null) {
			pedirReceta(recetaDe);
			textoCentrado(g, "Buscando recetas…", x + w / 2F, y + h / 2F, 2.0F, Tema.alfa(0xFF8C93A3, a));
			return;
		}

		if (lista.isEmpty()) {
			textoCentrado(g, "Este objeto no se fabrica: se encuentra, se suelta o se comercia.", x + w / 2F, y + h / 2F, 1.6F, Tema.alfa(0xFF8C93A3, a));
			return;
		}

		paginaReceta = Mth.clamp(paginaReceta, 0, lista.size() - 1);
		JsonObject r = lista.get(paginaReceta).getAsJsonObject();
		String tipo = r.get("tipo").getAsString();
		JsonArray ent = r.getAsJsonArray("entradas");
		String titulo = switch (tipo) {
			case "horno" -> "Horno";
			case "cortapiedras" -> "Cortapiedras";
			case "herreria" -> "Mesa de herrería";
			default -> "Mesa de trabajo";
		};
		textoCentrado(g, titulo, x + w / 2F, y + 150, 2.0F, Tema.alfa(0xFFE6E8EE, a));
		int gx = x + w / 2 - 190;
		int gy = y + 190;

		if (tipo.equals("mesa")) {
			int ancho = r.get("ancho").getAsInt();

			for (int i = 0; i < 9; i++) {
				int fila = i / 3;
				int col = i % 3;
				int idx = fila * ancho + col;
				ranura(g, gx + col * 60, gy + fila * 60, col < ancho && idx < ent.size() ? ent.get(idx).getAsJsonArray() : null, a);
			}
		} else {
			for (int i = 0; i < ent.size(); i++) {
				ranura(g, gx + i * 60, gy + 60, ent.get(i).getAsJsonArray(), a);
			}
		}

		texto(g, "→", gx + 214, gy + 70, 3.0F, Tema.alfa(0xFFFFFFFF, a));
		JsonArray res = new JsonArray();
		res.add(r.get("resultado").getAsString());
		ranura(g, gx + 270, gy + 60, res, a);
		int n = r.get("cantidad").getAsInt();

		if (n > 1) {
			texto(g, "×" + n, gx + 334, gy + 80, 2.0F, Tema.alfa(0xFFFFFFFF, a));
		}

		if (lista.size() > 1) {
			int by = y + h - 50;
			boolean hvA = encima(x + w / 2 - 110, by, 40, 30);
			boolean hvS = encima(x + w / 2 + 70, by, 40, 30);
			texto(g, "◀", x + w / 2F - 100, by + 6, 2.0F, Tema.alfa(hvA ? 0xFFFFFFFF : 0xFFB8BCC8, a));
			textoCentrado(g, (paginaReceta + 1) + " / " + lista.size(), x + w / 2F, by + 6, 2.0F, Tema.alfa(0xFFE6E8EE, a));
			texto(g, "▶", x + w / 2F + 80, by + 6, 2.0F, Tema.alfa(hvS ? 0xFFFFFFFF : 0xFFB8BCC8, a));
			zona(x + w / 2 - 110, by, 40, 30, () -> paginaReceta--);
			zona(x + w / 2 + 70, by, 40, 30, () -> paginaReceta++);
		}
	}

	// ---------- misiones ----------

	private static String descripcion(JsonObject m) {
		JsonArray obj = m.getAsJsonArray("objetivos");

		if (obj.isEmpty()) {
			return "Misión de evento";
		}

		JsonObject o = obj.get(0).getAsJsonObject();
		int c = o.get("cantidad").getAsInt();
		String nombre = Objetos.nombre(o.get("item").getAsString(), "");
		return "Junta §b" + (c > 1 ? c + " " : "") + nombre + "§f" + (obj.size() > 1 ? " y " + (obj.size() - 1) + " más" : "");
	}

	private void misiones(GuiGraphicsExtractor g, float a) {
		campoBusqueda(g, buscadorMision, busquedaMision, "Buscar misión...", 108, 46, a);
		List<JsonObject> l = misionesFiltradas(busquedaMision);
		int x = 42;
		int y = 128;
		int w = 594;
		int h = 664 - y;

		if (l.isEmpty()) {
			textoCentrado(g, datosMisiones.isEmpty()
				? (ClienteEstado.hombrosafio ? "Todavía no hay misiones activas." : "Las misiones son las diarias de Hombrosafío.")
				: "Ninguna misión coincide.", 640, 340, 2.0F, Tema.alfa(0xFFB8BCC8, a));
			botonCasa(g, 616, 600, () -> ir(Vista.MOBS), a);
			return;
		}

		int paso = 107;
		int total = l.size() * paso;
		float s = scroll(total - h);
		g.enableScissor(x - 2, y, x + w + 2, y + h);

		for (int i = 0; i < l.size(); i++) {
			JsonObject m = l.get(i);
			int cy = y + i * paso - (int) s;

			if (cy + 88 < y || cy > y + h) {
				continue;
			}

			boolean sel = i == misionElegida;
			boolean hv = encima(x, cy, w, 88) && ratonY >= y;
			int[] p = progreso(m);
			boolean hecha = p[1] > 0 && p[0] >= p[1];
			// tarjeta
			g.fill(x, cy, x + w, cy + 88, Tema.alfa(sel ? 0xFFE8EAF0 : hv ? 0xFF8A8E98 : 0xFF5C606A, a));
			g.fill(x + 2, cy + 2, x + w - 2, cy + 86, Tema.alfa(0xFF4A4D55, a));
			g.fill(x + 2, cy + 2, x + 40, cy + 86, Tema.alfa(0xFF3A3D44, a));
			// estado y chincheta
			g.fill(x + 15, cy + 14, x + 27, cy + 26, Tema.alfa(0xFF1A1C20, a));
			g.fill(x + 16, cy + 15, x + 26, cy + 25, Tema.alfa(hecha ? 0xFF3BD24A : sel ? 0xFF58C85E : 0xFF6A6E78, a));
			objeto(g, new ItemStack(Items.TRIPWIRE_HOOK), x + 11, cy + 52, 1.2F);
			// icono
			g.fill(x + 50, cy + 10, x + 122, cy + 82, Tema.alfa(0xFF1B1D22, a));
			JsonArray obj = m.getAsJsonArray("objetivos");
			ItemStack icono = obj.isEmpty() ? new ItemStack(Items.PAPER) : Objetos.stack(obj.get(0).getAsJsonObject().get("item").getAsString());
			objeto(g, icono, x + 62, cy + 22, 3.0F);
			// título
			boolean principal = i == 0 && busquedaMision.isBlank();
			g.fill(x + 138, cy + 6, x + w - 14, cy + 30, Tema.alfa(0xFF15171B, a));
			String titulo = (principal ? "★ " : "▣ ") + m.get("titulo").getAsString() + (m.get("premios").getAsBoolean() ? "  §e✦" : "");
			texto(g, this.font.plainSubstrByWidth(titulo, (w - 170) / 2), x + 144, cy + 10, 2.0F, Tema.alfa(principal ? 0xFFF7E26B : 0xFF7FE8C9, a));
			texto(g, this.font.plainSubstrByWidth(descripcion(m), (w - 170) * 10 / 18), x + 144, cy + 38, 1.8F, Tema.alfa(0xFFE6E8EE, a));
			// progreso
			g.fill(x + 138, cy + 64, x + w - 64, cy + 72, Tema.alfa(0xFF15171B, a));

			if (p[1] > 0 && p[0] > 0) {
				g.fill(x + 138, cy + 64, x + 138 + (w - 202) * p[0] / p[1], cy + 72, Tema.alfa(0xFF3BD24A, a));
			}

			String cuenta = p[0] + "/" + p[1];
			texto(g, cuenta, x + w - 18 - this.font.width(cuenta) * 1.6F, cy + 62, 1.6F, Tema.alfa(0xFFE6E8EE, a));
			int idx = i;

			if (cy >= y - 10 && cy + 88 <= y + h + 10) {
				zona(x, Math.max(cy, y), w, Math.min(cy + 88, y + h) - Math.max(cy, y), () -> misionElegida = idx);
			}
		}

		g.disableScissor();
		barra(g, x + w + 6, y, h, s, total, a);
		botonCasa(g, 616, 600, () -> ir(Vista.MOBS), a);

		// detalle de la misión elegida
		misionElegida = Mth.clamp(misionElegida, 0, l.size() - 1);
		JsonObject m = l.get(misionElegida);
		boolean principal = misionElegida == 0 && busquedaMision.isBlank();
		int dx = 968;
		String titulo = (principal ? "★ " : "▣ ") + m.get("titulo").getAsString();
		float esc = Math.min(3.0F, 460.0F / Math.max(1, this.font.width(titulo)));
		textoCentrado(g, titulo, dx, 66, esc, Tema.alfa(principal ? 0xFFF7E26B : 0xFF7FE8C9, a));
		JsonArray obj = m.getAsJsonArray("objetivos");

		if (obj.isEmpty()) {
			objeto(g, new ItemStack(Items.PAPER), dx - 80, 140, 10.0F);
			textoCentrado(g, "Misión de evento", dx, 350, 2.0F, Tema.alfa(0xFFE6E8EE, a));
			return;
		}

		// si pide varias cosas, el objeto grande va cambiando
		int k = (int) (tiempo() / 2.0F) % obj.size();
		JsonObject o = obj.get(k).getAsJsonObject();
		int c = o.get("cantidad").getAsInt();
		int t = Math.min(c, o.has("tiene") ? o.get("tiene").getAsInt() : 0);
		ItemStack st = Objetos.stack(o.get("item").getAsString());
		objeto(g, st, dx - 80, 140, 10.0F);
		String desc = "Junta §b" + (c > 1 ? c + " " : "") + st.getHoverName().getString();
		textoCentrado(g, desc, dx, 345, 2.0F, Tema.alfa(0xFFE6E8EE, a));
		g.fill(736, 448, 1200, 456, Tema.alfa(0xFF2A2C32, a));

		if (t > 0) {
			g.fill(736, 448, 736 + 464 * t / Math.max(1, c), 456, Tema.alfa(t >= c ? 0xFF3BD24A : 0xFF5D7DCD, a));
		}

		textoCentrado(g, t + "/" + c, dx, 466, 1.8F, Tema.alfa(0xFFE6E8EE, a));

		if (obj.size() > 1) {
			textoCentrado(g, "Objetivo " + (k + 1) + " de " + obj.size(), dx, 500, 1.4F, Tema.alfa(0xFF8C93A3, a));
		}

		textoCentrado(g, m.get("premios").getAsBoolean() ? "Tiene premios: entrégala en el pedestal de misiones." : "Sin premios configurados todavía.",
			dx, 600, 1.2F, Tema.alfa(0xFF8C93A3, a));
	}

	// ---------- buscar ----------

	private void buscar(GuiGraphicsExtractor g, float a) {
		campoBusqueda(g, buscador, busqueda, "Buscar...", 400, 46, a);
		botonCasa(g, 616, 600, () -> ir(Vista.MOBS), a);
		List<Fila> f = new ArrayList<>();

		if (!busqueda.isBlank()) {
			List<EntityType<?>> mobs = new ArrayList<>();

			for (EntityType<?> t : mobs()) {
				if (coincide(busqueda, t.getDescription().getString(), BuiltInRegistries.ENTITY_TYPE.getKey(t).toString())) {
					mobs.add(t);
				}
			}

			List<String> cambios = new ArrayList<>();

			for (String c : ClienteEstado.CAMBIOS) {
				if (coincide(busqueda, Datos.tituloCambio(c), c)) {
					cambios.add(c);
				}
			}

			partir(f, "Cambios de dificultad", cambios, 8);
			partir(f, "Mobs", mobs, 8);
			partir(f, "Recetas", objetos(busqueda), 8);
			partir(f, "Misiones", misionesFiltradas(busqueda), 8);
		}

		if (f.isEmpty()) {
			textoCentrado(g, busqueda.isBlank() ? "Todavía no hay nada en el Diario." : "No se encontró nada con «" + busqueda + "».", 640, 340, 2.0F, Tema.alfa(0xFFB8BCC8, a));
			return;
		}

		filas(g, f, 120, 96, 1040, 490, a);
	}

	@Override
	protected boolean desplazar(double mx, double my, double cantidad) {
		scrolls.put(vista, scrolls.getOrDefault(vista, 0F) - (float) cantidad * 60);
		return true;
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
		// La M (o la tecla que tenga la Guía) también la cierra, salvo escribiendo en un buscador.
		boolean escribiendo = buscador != null && (buscador.isFocused() || buscadorMision.isFocused());

		if (!escribiendo && RuletaClient.GUIA != null && RuletaClient.GUIA.matches(e)) {
			this.onClose();
			return true;
		}

		return super.keyPressed(e);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
