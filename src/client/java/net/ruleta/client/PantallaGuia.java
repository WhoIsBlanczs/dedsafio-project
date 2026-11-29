package net.ruleta.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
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
import net.ruleta.client.ui.PantallaBase;
import net.ruleta.client.ui.Tema;

/**
 * Guía (tecla M): mobs y recetas de todos los mods instalados, agrupados por mod; misiones diarias de
 * Hombrosafío con el progreso del jugador; los cambios de dificultad activos y un buscador.
 * Diseño propio, con el estilo del menú de la ruleta.
 */
public class PantallaGuia extends PantallaBase {
	private enum Seccion { MOBS, RECETAS, MISIONES, CAMBIOS, BUSCAR }

	private static final int W = 1180;
	private static final int H = 640;
	private static final int CELDA = 52;

	/** Datos que manda el servidor (mobs: drops y biomas; misiones; recetas por objeto). */
	static JsonObject datosMobs = new JsonObject();
	static JsonArray datosMisiones = new JsonArray();
	static final Map<String, JsonArray> RECETAS = new HashMap<>();

	private static Seccion seccion = Seccion.MOBS;
	private final Map<Seccion, Float> scrolls = new HashMap<>();
	private final Map<EntityType<?>, LivingEntity> modelos = new HashMap<>();
	private String recetaDe = null;
	private int paginaReceta = 0;
	private int misionElegida = 0;
	private String busqueda = "";
	private EditBox buscador;

	public PantallaGuia() {
		super(Component.literal("Guía"), null);
		ClienteEstado.accion("guia_mobs", new JsonObject());
		ClienteEstado.accion("guia_misiones", new JsonObject());
	}

	/** Respuestas del servidor (las reparte ClienteEstado). */
	public static void recibir(String tipo, JsonElement json) {
		switch (tipo) {
			case "guia_mobs" -> datosMobs = json.getAsJsonObject();
			case "guia_misiones" -> datosMisiones = json.getAsJsonArray();
			case "guia_receta" -> RECETAS.put(json.getAsJsonObject().get("item").getAsString(), json.getAsJsonObject().getAsJsonArray("recetas"));
			default -> {
			}
		}
	}

	private int px() {
		return (LIENZO_W - W) / 2;
	}

	private int py() {
		return (LIENZO_H - H) / 2;
	}

	@Override
	protected void iniciar() {
		buscador = new EditBox(this.font, px() + 130, py() + 22, 300, 10, Component.literal("Buscar"));
		buscador.setBordered(false);
		buscador.setMaxLength(40);
		buscador.setValue(busqueda);
		buscador.setResponder(s -> {
			busqueda = s;
			scrolls.put(seccion, 0F);
		});
		campoTexto(buscador, px() + 120, py() + 14, 320, 24);
	}

	// ---------- datos ----------

	private static String modDe(String ns) {
		return FabricLoader.getInstance().getModContainer(ns).map(m -> m.getMetadata().getName())
			.orElse(ns.equals("minecraft") ? "Minecraft" : ns);
	}

	private boolean pasaFiltro(String nombre, String id) {
		if (busqueda.isBlank()) {
			return true;
		}

		String b = busqueda.toLowerCase(Locale.ROOT).strip();
		return nombre.toLowerCase(Locale.ROOT).contains(b) || id.toLowerCase(Locale.ROOT).contains(b);
	}

	private String claveMobs = null;
	private Map<String, List<EntityType<?>>> cacheMobs;
	private String claveObjetos = null;
	private Map<String, List<Item>> cacheObjetos;

	private Map<String, List<EntityType<?>>> mobsPorMod() {
		if (busqueda.equals(claveMobs)) {
			return cacheMobs;
		}

		claveMobs = busqueda;
		cacheMobs = calcularMobs();
		return cacheMobs;
	}

	private Map<String, List<Item>> objetosPorMod() {
		if (busqueda.equals(claveObjetos)) {
			return cacheObjetos;
		}

		claveObjetos = busqueda;
		cacheObjetos = calcularObjetos();
		return cacheObjetos;
	}

	private Map<String, List<EntityType<?>>> calcularMobs() {
		Map<String, List<EntityType<?>>> r = new LinkedHashMap<>();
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

		for (EntityType<?> t : todos) {
			Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(t);

			if (pasaFiltro(t.getDescription().getString(), id.toString())) {
				r.computeIfAbsent(id.getNamespace(), k -> new ArrayList<>()).add(t);
			}
		}

		return r;
	}

	private Map<String, List<Item>> calcularObjetos() {
		Map<String, List<Item>> r = new LinkedHashMap<>();
		List<Item> todos = new ArrayList<>();

		for (Item i : BuiltInRegistries.ITEM) {
			if (i != Items.AIR) {
				todos.add(i);
			}
		}

		todos.sort((a, b) -> {
			String na = BuiltInRegistries.ITEM.getKey(a).getNamespace();
			String nb = BuiltInRegistries.ITEM.getKey(b).getNamespace();
			int c = Boolean.compare(na.equals("minecraft"), nb.equals("minecraft"));
			return c != 0 ? c : na.compareTo(nb);
		});

		for (Item i : todos) {
			Identifier id = BuiltInRegistries.ITEM.getKey(i);

			if (pasaFiltro(new ItemStack(i).getHoverName().getString(), id.toString())) {
				r.computeIfAbsent(id.getNamespace(), k -> new ArrayList<>()).add(i);
			}
		}

		return r;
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

	// ---------- dibujo ----------

	@Override
	protected void dibujar(GuiGraphicsExtractor g, float a) {
		int px = px();
		int py = py();
		Tema.panel(g, px, py, W, H, 48, a);
		g.text(this.font, Tema.negrita("Guía"), px + 18, py + 20, Tema.alfa(Tema.BLANCO, a), false);
		Tema.caja(g, px + 120, py + 14, 320, 24, Tema.alfa(Tema.CAMPO, a), Tema.alfa(Tema.CAMPO_BORDE, a));

		if (busqueda.isEmpty() && !buscador.isFocused()) {
			g.text(this.font, "Buscar…", px + 130, py + 22, Tema.alfa(Tema.GRIS_OSCURO, a), false);
		}

		botonCerrar(g, px + W - 22, py + 22, a);
		pestanas(g, px + 14, py + 62, a);
		int cx = px + 104;
		int cy = py + 62;
		int cw = W - 104 - 16;
		int ch = H - 62 - 14;

		switch (seccion) {
			case MOBS -> mobs(g, cx, cy, cw, ch, a);
			case RECETAS -> {
				if (recetaDe != null) {
					receta(g, cx, cy, cw, ch, a);
				} else {
					objetos(g, cx, cy, cw, ch, a);
				}
			}
			case MISIONES -> misiones(g, cx, cy, cw, ch, a);
			case CAMBIOS -> cambios(g, cx, cy, cw, ch, a);
			case BUSCAR -> buscar(g, cx, cy, cw, ch, a);
		}
	}

	private void pestanas(GuiGraphicsExtractor g, int x, int y, float a) {
		Object[][] p = {
			{Seccion.MOBS, Items.ZOMBIE_SPAWN_EGG, "Cambios y Mobs"},
			{Seccion.RECETAS, Items.CRAFTING_TABLE, "Recetas"},
			{Seccion.MISIONES, Items.WRITABLE_BOOK, "Misiones"},
			{Seccion.CAMBIOS, Items.REDSTONE_TORCH, "Cambios de dificultad"},
			{Seccion.BUSCAR, Items.SPYGLASS, "Buscar"}
		};

		for (int i = 0; i < p.length; i++) {
			Seccion s = (Seccion) p[i][0];
			int by = y + i * 92;
			boolean activa = s == seccion;
			boolean hv = encima(x, by, 76, 80);
			float k = anim("pest" + i, activa ? 1 : hv ? 0.5F : 0, 14);
			Tema.caja(g, x, by, 76, 80, Tema.alfa(Tema.mezclar(Tema.TARJETA, Tema.SELECCION, k), a), Tema.alfa(Tema.mezclar(Tema.TARJETA_BORDE, Tema.AZUL_BORDE, k), a));
			g.pose().pushMatrix();
			g.pose().translate(x + 22, by + 14);
			g.pose().scale(2.0F, 2.0F);
			g.item(new ItemStack((Item) p[i][1]), 0, 0);
			g.pose().popMatrix();
			Tema.textoCentrado(g, this.font, Component.literal(((String) p[i][2]).split(" ")[0]), x + 38, by + 62, Tema.alfa(activa ? Tema.BLANCO : Tema.GRIS, a), false);

			if (hv) {
				tooltip((String) p[i][2]);
			}

			zona(x, by, 76, 80, () -> {
				seccion = s;
				recetaDe = null;

				if (s == Seccion.MISIONES) {
					ClienteEstado.accion("guia_misiones", new JsonObject());
				}
			});
		}
	}

	private float scroll(int maximo) {
		float s = Mth.clamp(scrolls.getOrDefault(seccion, 0F), 0, Math.max(0, maximo));
		scrolls.put(seccion, s);
		return s;
	}

	private void barra(GuiGraphicsExtractor g, int x, int y, int h, float s, int total, float a) {
		if (total <= h) {
			return;
		}

		int alto = Math.max(24, h * h / total);
		int pos = (int) ((h - alto) * (s / (total - h)));
		g.fill(x, y, x + 4, y + h, Tema.alfa(Tema.PISTA, a));
		g.fill(x, y + pos, x + 4, y + pos + alto, Tema.alfa(Tema.GRIS, a));
	}

	/** Cuadrícula agrupada por mod con un rótulo por mod. Devuelve el alto total. */
	private <T> int cuadricula(GuiGraphicsExtractor g, int x, int y, int w, int h, Map<String, List<T>> grupos, Celda<T> celda, float a) {
		int cols = Math.max(1, (w - 12) / CELDA);
		int total = 0;

		for (List<T> l : grupos.values()) {
			total += 22 + ((l.size() + cols - 1) / cols) * CELDA + 8;
		}

		float s = scroll(total - h);
		g.enableScissor(x, y, x + w, y + h);
		int cy = y - (int) s;

		for (Map.Entry<String, List<T>> e : grupos.entrySet()) {
			if (cy + 22 > y && cy < y + h) {
				g.fill(x, cy + 2, x + w - 12, cy + 18, Tema.alfa(0xFF1B2232, a));
				g.text(this.font, Tema.negrita(modDe(e.getKey())), x + 8, cy + 6, Tema.alfa(Tema.AZUL_CLARO, a), false);
				g.text(this.font, e.getValue().size() + "", x + w - 40, cy + 6, Tema.alfa(Tema.GRIS, a), false);
			}

			cy += 22;
			List<T> l = e.getValue();

			for (int i = 0; i < l.size(); i++) {
				int gx = x + (i % cols) * CELDA;
				int gy = cy + (i / cols) * CELDA;

				if (gy + CELDA < y || gy > y + h) {
					continue;
				}

				boolean hv = encima(gx + 2, gy + 2, CELDA - 4, CELDA - 4) && gy >= y - 10 && gy + CELDA <= y + h + 10;
				Tema.caja(g, gx + 2, gy + 2, CELDA - 4, CELDA - 4, Tema.alfa(hv ? 0xFF243049 : 0xFF141A26, a), Tema.alfa(hv ? Tema.AZUL_BORDE : 0xFF1F2636, a));
				celda.dibujar(g, l.get(i), gx + 2, gy + 2, CELDA - 4, hv);
			}

			cy += ((l.size() + cols - 1) / cols) * CELDA + 8;
		}

		g.disableScissor();
		barra(g, x + w - 6, y, h, s, total, a);
		return total;
	}

	private interface Celda<T> {
		void dibujar(GuiGraphicsExtractor g, T t, int x, int y, int lado, boolean encima);
	}

	private void mobs(GuiGraphicsExtractor g, int x, int y, int w, int h, float a) {
		cuadricula(g, x, y, w, h, mobsPorMod(), (gg, t, cx, cy, lado, hv) -> {
			LivingEntity e = modelo(t);

			if (e != null) {
				float alto = Math.max(e.getBbHeight(), e.getBbWidth());
				int tam = (int) Mth.clamp(lado * 0.42F / Math.max(0.4F, alto), 3, 40);
				try {
					InventoryScreen.extractEntityInInventoryFollowsMouse(gg, cx, cy, cx + lado, cy + lado, tam, 0.0625F, cx + lado / 2.0F, cy + lado / 3.0F, e);
				} catch (RuntimeException ex) {
					// si un mob no se puede dibujar se muestra "?" en vez de cerrar el juego
					modelos.put(t, null);
				}
			} else {
				Tema.textoCentrado(gg, this.font, Component.literal("?"), cx + lado / 2, cy + lado / 2 - 4, Tema.alfa(Tema.GRIS, a), false);
			}

			if (hv) {
				tooltip(infoMob(t));
			}
		}, a);
	}

	private String infoMob(EntityType<?> t) {
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(t).toString();
		StringBuilder sb = new StringBuilder(t.getDescription().getString()).append("\n§8").append(id);
		JsonObject o = datosMobs.has(id) ? datosMobs.getAsJsonObject(id) : null;

		if (o != null) {
			JsonArray d = o.getAsJsonArray("drops");
			sb.append("\n§6Suelta: §f");

			if (d.isEmpty()) {
				sb.append("nada");
			} else {
				List<String> n = new ArrayList<>();
				d.forEach(e -> n.add(Objetos.nombre(e.getAsString(), e.getAsString())));
				sb.append(String.join(", ", n));
			}

			JsonArray b = o.getAsJsonArray("biomas");
			sb.append("\n§aAparece en: §f");

			if (b.isEmpty()) {
				sb.append("lugares especiales");
			} else {
				List<String> n = new ArrayList<>();

				for (int i = 0; i < Math.min(4, b.size()); i++) {
					Identifier bi = Identifier.tryParse(b.get(i).getAsString());
					n.add(bi == null ? b.get(i).getAsString() : Component.translatable("biome." + bi.getNamespace() + "." + bi.getPath()).getString());
				}

				sb.append(String.join(", ", n));

				if (b.size() > 4) {
					sb.append(" y ").append(b.size() - 4).append(" más");
				}
			}
		}

		if (ClienteEstado.CAMBIOS.contains(id) || ClienteEstado.CAMBIOS.contains(t.toShortString())) {
			sb.append("\n§cActivo por la ruleta");
		}

		return sb.toString();
	}

	private void objetos(GuiGraphicsExtractor g, int x, int y, int w, int h, float a) {
		cuadricula(g, x, y, w, h, objetosPorMod(), (gg, it, cx, cy, lado, hv) -> {
			gg.pose().pushMatrix();
			gg.pose().translate(cx + lado / 2.0F - 16, cy + lado / 2.0F - 16);
			gg.pose().scale(2.0F, 2.0F);
			gg.item(new ItemStack(it), 0, 0);
			gg.pose().popMatrix();

			if (hv) {
				tooltip(new ItemStack(it).getHoverName().getString() + "\n§8" + BuiltInRegistries.ITEM.getKey(it) + "\n§7Clic: ver su receta");
				zona(cx, cy, lado, lado, () -> verReceta(BuiltInRegistries.ITEM.getKey(it).toString()));
			}
		}, a);
	}

	private void verReceta(String item) {
		recetaDe = item;
		paginaReceta = 0;
		seccion = Seccion.RECETAS;

		if (!RECETAS.containsKey(item)) {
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
		Tema.caja(g, x, y, 40, 40, Tema.alfa(0xFF141A26, a), Tema.alfa(0xFF2A3346, a));
		ItemStack s = opcion(opciones);

		if (!s.isEmpty()) {
			g.pose().pushMatrix();
			g.pose().translate(x + 4, y + 4);
			g.pose().scale(2.0F, 2.0F);
			g.item(s, 0, 0);
			g.pose().popMatrix();

			if (encima(x, y, 40, 40)) {
				tooltip(s.getHoverName().getString() + "\n§7Clic: ver su receta");
				String id = Objetos.id(s.getItem());
				zona(x, y, 40, 40, () -> verReceta(id));
			}
		}
	}

	private void receta(GuiGraphicsExtractor g, int x, int y, int w, int h, float a) {
		ItemStack obj = Objetos.stack(recetaDe);
		boton(g, "atras", x, y, 90, 24, Tema.negrita("← Recetas"), Estilo.TEXTO, null, () -> recetaDe = null, a);
		g.pose().pushMatrix();
		g.pose().translate(x + 110, y);
		g.pose().scale(1.5F, 1.5F);
		g.item(obj, 0, 0);
		g.pose().popMatrix();
		g.text(this.font, Tema.negrita(obj.getHoverName().getString()), x + 140, y + 4, Tema.alfa(Tema.BLANCO, a), false);
		g.text(this.font, modDe(Identifier.tryParse(recetaDe).getNamespace()), x + 140, y + 15, Tema.alfa(Tema.GRIS, a), false);
		JsonArray lista = RECETAS.get(recetaDe);

		if (lista == null) {
			Tema.textoCentrado(g, this.font, Component.literal("Buscando recetas…"), x + w / 2, y + h / 2, Tema.alfa(Tema.GRIS, a), false);
			return;
		}

		if (lista.isEmpty()) {
			Tema.textoCentrado(g, this.font, Component.literal("Este objeto no se fabrica: se encuentra, se suelta o se comercia."), x + w / 2, y + h / 2, Tema.alfa(Tema.GRIS, a), false);
			return;
		}

		paginaReceta = Mth.clamp(paginaReceta, 0, lista.size() - 1);
		JsonObject r = lista.get(paginaReceta).getAsJsonObject();
		String tipo = r.get("tipo").getAsString();
		JsonArray ent = r.getAsJsonArray("entradas");
		int gx = x + w / 2 - 170;
		int gy = y + 120;
		String titulo = switch (tipo) {
			case "horno" -> "Horno";
			case "cortapiedras" -> "Cortapiedras";
			case "herreria" -> "Mesa de herrería";
			default -> "Mesa de trabajo";
		};
		Tema.textoCentrado(g, this.font, Tema.negrita(titulo), x + w / 2, y + 80, Tema.alfa(Tema.TEXTO, a), false);

		if (tipo.equals("mesa")) {
			int ancho = r.get("ancho").getAsInt();

			for (int i = 0; i < 9; i++) {
				int cx = gx + (i % 3) * 44;
				int cy = gy + (i / 3) * 44;
				int fila = i / 3;
				int col = i % 3;
				int idx = fila * ancho + col;
				ranura(g, cx, cy, col < ancho && idx < ent.size() ? ent.get(idx).getAsJsonArray() : null, a);
			}
		} else {
			for (int i = 0; i < ent.size(); i++) {
				ranura(g, gx + i * 44, gy + 44, ent.get(i).getAsJsonArray(), a);
			}
		}

		g.text(this.font, Tema.negrita("→"), gx + 160, gy + 62, Tema.alfa(Tema.BLANCO, a), false);
		JsonArray res = new JsonArray();
		res.add(r.get("resultado").getAsString());
		ranura(g, gx + 200, gy + 44, res, a);
		int n = r.get("cantidad").getAsInt();

		if (n > 1) {
			g.text(this.font, "×" + n, gx + 244, gy + 70, Tema.alfa(Tema.BLANCO, a), false);
		}

		if (lista.size() > 1) {
			boton(g, "rant", x + w / 2 - 80, y + h - 40, 30, 24, Component.literal("◀"), Estilo.TEXTO, null, () -> paginaReceta--, a);
			Tema.textoCentrado(g, this.font, Component.literal((paginaReceta + 1) + " / " + lista.size()), x + w / 2, y + h - 32, Tema.alfa(Tema.TEXTO, a), false);
			boton(g, "rsig", x + w / 2 + 50, y + h - 40, 30, 24, Component.literal("▶"), Estilo.TEXTO, null, () -> paginaReceta++, a);
		}
	}

	private List<JsonObject> misionesFiltradas() {
		List<JsonObject> r = new ArrayList<>();

		for (JsonElement e : datosMisiones) {
			JsonObject m = e.getAsJsonObject();

			if (pasaFiltro(m.get("titulo").getAsString(), "#" + m.get("numero").getAsInt())) {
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

	private void misiones(GuiGraphicsExtractor g, int x, int y, int w, int h, float a) {
		List<JsonObject> l = misionesFiltradas();

		if (l.isEmpty()) {
			Tema.textoCentrado(g, this.font, Component.literal(ClienteEstado.hombrosafio ? "No hay misiones activas ahora." : "Las misiones son las diarias de Hombrosafío, que no está en el servidor."),
				x + w / 2, y + h / 2, Tema.alfa(Tema.GRIS, a), false);
			return;
		}

		int lw = 440;
		int total = l.size() * 74;
		float s = scroll(total - h);
		g.enableScissor(x, y, x + lw, y + h);

		for (int i = 0; i < l.size(); i++) {
			JsonObject m = l.get(i);
			int cy = y + i * 74 - (int) s;

			if (cy + 70 < y || cy > y + h) {
				continue;
			}

			boolean sel = i == misionElegida;
			boolean hv = encima(x, cy, lw - 10, 70);
			Tema.caja(g, x, cy, lw - 10, 70, Tema.alfa(sel ? Tema.SELECCION : hv ? 0xFF1E2538 : Tema.TARJETA, a), Tema.alfa(sel ? Tema.AZUL_BORDE : Tema.TARJETA_BORDE, a));
			JsonArray obj = m.getAsJsonArray("objetivos");
			ItemStack icono = obj.isEmpty() ? new ItemStack(Items.WRITABLE_BOOK) : Objetos.stack(obj.get(0).getAsJsonObject().get("item").getAsString());
			g.pose().pushMatrix();
			g.pose().translate(x + 10, cy + 19);
			g.pose().scale(2.0F, 2.0F);
			g.item(icono, 0, 0);
			g.pose().popMatrix();
			g.text(this.font, Tema.negrita("#" + m.get("numero").getAsInt() + "  " + m.get("titulo").getAsString()), x + 54, cy + 10, Tema.alfa(0xFF7FE8C9, a), false);
			String que = obj.isEmpty() ? "Misión de evento" : "Entrega " + obj.get(0).getAsJsonObject().get("cantidad").getAsInt() + " " + Objetos.nombre(obj.get(0).getAsJsonObject().get("item").getAsString(), "")
				+ (obj.size() > 1 ? " y " + (obj.size() - 1) + " más" : "");
			g.text(this.font, this.font.plainSubstrByWidth(que, lw - 80), x + 54, cy + 26, Tema.alfa(Tema.TEXTO, a), false);
			int[] p = progreso(m);
			g.fill(x + 54, cy + 46, x + lw - 60, cy + 50, Tema.alfa(Tema.PISTA, a));

			if (p[1] > 0) {
				g.fill(x + 54, cy + 46, x + 54 + (lw - 114) * p[0] / p[1], cy + 50, Tema.alfa(0xFF34E048, a));
			}

			g.text(this.font, p[0] + "/" + p[1], x + lw - 54, cy + 43, Tema.alfa(Tema.GRIS, a), false);
			int idx = i;

			if (cy >= y && cy + 70 <= y + h) {
				zona(x, cy, lw - 10, 70, () -> misionElegida = idx);
			}
		}

		g.disableScissor();
		barra(g, x + lw - 6, y, h, s, total, a);
		misionElegida = Mth.clamp(misionElegida, 0, l.size() - 1);
		JsonObject m = l.get(misionElegida);
		int dx = x + lw + 20;
		int dw = w - lw - 20;
		Tema.textoCentrado(g, this.font, Tema.negrita(m.get("titulo").getAsString()), dx + dw / 2, y + 10, Tema.alfa(0xFFF2D04A, a), false);
		int oy = y + 40;

		for (JsonElement e : m.getAsJsonArray("objetivos")) {
			JsonObject o = e.getAsJsonObject();
			int c = o.get("cantidad").getAsInt();
			int t = Math.min(c, o.get("tiene").getAsInt());
			ItemStack st = Objetos.stack(o.get("item").getAsString());
			g.pose().pushMatrix();
			g.pose().translate(dx + 20, oy);
			g.pose().scale(2.0F, 2.0F);
			g.item(st, 0, 0);
			g.pose().popMatrix();
			g.text(this.font, c + " × " + st.getHoverName().getString(), dx + 64, oy + 6, Tema.alfa(Tema.BLANCO, a), false);
			g.fill(dx + 64, oy + 20, dx + dw - 70, oy + 24, Tema.alfa(Tema.PISTA, a));
			g.fill(dx + 64, oy + 20, dx + 64 + (dw - 134) * t / Math.max(1, c), oy + 24, Tema.alfa(t >= c ? 0xFF34E048 : 0xFF5D7DCD, a));
			g.text(this.font, t + "/" + c, dx + dw - 60, oy + 17, Tema.alfa(Tema.GRIS, a), false);
			oy += 44;
		}

		g.text(this.font, m.get("premios").getAsBoolean() ? "Tiene premios: entrégala con /misiones (Hombrosafío)." : "Sin premios configurados todavía.",
			dx + 20, y + h - 20, Tema.alfa(Tema.GRIS, a), false);
	}

	private void cambios(GuiGraphicsExtractor g, int x, int y, int w, int h, float a) {
		List<String> l = new ArrayList<>();

		for (String c : ClienteEstado.CAMBIOS) {
			if (pasaFiltro(Datos.tituloCambio(c), c)) {
				l.add(c);
			}
		}

		g.text(this.font, Tema.negrita("Cambios de dificultad activos"), x, y + 2, Tema.alfa(Tema.BLANCO, a), false);

		if (l.isEmpty()) {
			Tema.textoCentrado(g, this.font, Component.literal("No hay cambios de dificultad activos."), x + w / 2, y + h / 2, Tema.alfa(Tema.GRIS, a), false);
			return;
		}

		int total = 24 + l.size() * 64;
		float s = scroll(total - h);
		g.enableScissor(x, y + 20, x + w, y + h);

		for (int i = 0; i < l.size(); i++) {
			int cy = y + 24 + i * 64 - (int) s;

			if (cy + 60 < y || cy > y + h) {
				continue;
			}

			Datos.Entrada e = Datos.porId(l.get(i));
			String titulo = e != null ? e.titulo() : Datos.tituloCambio(l.get(i));
			Tema.caja(g, x, cy, w - 14, 58, Tema.alfa(Tema.TARJETA, a), Tema.alfa(0xFF8A3A52, a));
			g.fill(x, cy, x + 4, cy + 58, Tema.alfa(0xFFE5484D, a));
			g.text(this.font, Tema.negrita(titulo), x + 14, cy + 8, Tema.alfa(Tema.BLANCO, a), false);
			int ly = cy + 22;

			for (String linea : Tema.lineas(this.font, e != null ? e.texto() : "", w - 40, 3)) {
				g.text(this.font, linea, x + 14, ly, Tema.alfa(Tema.TEXTO, a), false);
				ly += 11;
			}
		}

		g.disableScissor();
		barra(g, x + w - 6, y + 20, h - 20, s, total, a);
	}

	private void buscar(GuiGraphicsExtractor g, int x, int y, int w, int h, float a) {
		if (busqueda.isBlank()) {
			Tema.textoCentrado(g, this.font, Component.literal("Escribe arriba para buscar mobs, objetos, misiones y cambios de todos los mods."), x + w / 2, y + h / 2, Tema.alfa(Tema.GRIS, a), false);
			return;
		}

		Map<String, List<Object>> r = new LinkedHashMap<>();
		mobsPorMod().values().forEach(l -> l.forEach(t -> r.computeIfAbsent("Mobs", k -> new ArrayList<>()).add(t)));
		objetosPorMod().values().forEach(l -> l.forEach(i -> r.computeIfAbsent("Objetos", k -> new ArrayList<>()).add(i)));
		misionesFiltradas().forEach(m -> r.computeIfAbsent("Misiones", k -> new ArrayList<>()).add(m));
		ClienteEstado.CAMBIOS.stream().filter(c -> pasaFiltro(Datos.tituloCambio(c), c)).forEach(c -> r.computeIfAbsent("Cambios", k -> new ArrayList<>()).add(c));

		if (r.isEmpty()) {
			Tema.textoCentrado(g, this.font, Component.literal("Nada coincide con «" + busqueda + "»."), x + w / 2, y + h / 2, Tema.alfa(Tema.GRIS, a), false);
			return;
		}

		cuadricula(g, x, y, w, h, r, (gg, o, cx, cy, lado, hv) -> {
			if (o instanceof EntityType<?> t) {
				LivingEntity e = modelo(t);

				if (e != null) {
					int tam = (int) Mth.clamp(lado * 0.42F / Math.max(0.4F, Math.max(e.getBbHeight(), e.getBbWidth())), 3, 40);
					InventoryScreen.extractEntityInInventoryFollowsMouse(gg, cx, cy, cx + lado, cy + lado, tam, 0.0625F, cx + lado / 2.0F, cy + lado / 3.0F, e);
				}

				if (hv) {
					tooltip(infoMob(t));
				}
			} else if (o instanceof Item it) {
				gg.pose().pushMatrix();
				gg.pose().translate(cx + lado / 2.0F - 16, cy + lado / 2.0F - 16);
				gg.pose().scale(2.0F, 2.0F);
				gg.item(new ItemStack(it), 0, 0);
				gg.pose().popMatrix();

				if (hv) {
					tooltip(new ItemStack(it).getHoverName().getString() + "\n§7Clic: ver su receta");
					zona(cx, cy, lado, lado, () -> verReceta(BuiltInRegistries.ITEM.getKey(it).toString()));
				}
			} else if (o instanceof JsonObject m) {
				Tema.textoCentrado(gg, this.font, Tema.negrita("#" + m.get("numero").getAsInt()), cx + lado / 2, cy + lado / 2 - 4, Tema.alfa(0xFF7FE8C9, a), false);

				if (hv) {
					tooltip(m.get("titulo").getAsString() + "\n§7Clic: ver la misión");
					zona(cx, cy, lado, lado, () -> {
						seccion = Seccion.MISIONES;
						misionElegida = misionesFiltradas().indexOf(m);
					});
				}
			} else if (o instanceof String c) {
				gg.pose().pushMatrix();
				gg.pose().translate(cx + lado / 2.0F - 16, cy + lado / 2.0F - 16);
				gg.pose().scale(2.0F, 2.0F);
				gg.item(new ItemStack(Items.REDSTONE_TORCH), 0, 0);
				gg.pose().popMatrix();

				if (hv) {
					Datos.Entrada e = Datos.porId(c);
					tooltip(Datos.tituloCambio(c) + (e != null ? "\n§7" + e.texto() : ""));
				}
			}
		}, a);
	}

	@Override
	protected boolean desplazar(double mx, double my, double cantidad) {
		scrolls.put(seccion, scrolls.getOrDefault(seccion, 0F) - (float) cantidad * 48);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
