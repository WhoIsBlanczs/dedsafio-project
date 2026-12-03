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
	private enum Vista { INICIO, MOBS, RECETAS, MISIONES, BUSCAR }

	private static final Identifier MARCO = RuletaMod.id("textures/gui/guia/marco.png");
	private static final Identifier BOTON = RuletaMod.id("textures/gui/guia/boton.png");
	private static final Identifier CASA = RuletaMod.id("textures/gui/guia/casa.png");
	private static final Identifier RECETA = RuletaMod.id("textures/gui/guia/receta.png");
	private static final Identifier CIRCULO = RuletaMod.id("textures/gui/guia/tarjeta_circulo.png");
	private static final Identifier ALFILER = RuletaMod.id("textures/gui/guia/tarjeta_alfiler.png");
	private static final net.minecraft.sounds.SoundEvent CLIC = net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
		net.minecraft.resources.Identifier.fromNamespaceAndPath("ruletafanproject", "guia_clic"));
	private boolean sonoAlAbrir;

	/** Zona de contenido de las vistas con botones laterales. */
	private static final int CX = 228;
	private static final int CY = 34;
	private static final int CW = 1196 - CX;
	private static final int CH = 666 - CY;
	private static final int ALTO_FILA = 95;
	private static final int TRANSPARENTE = 0x05000000;

	/** Datos que manda el servidor. */
	static JsonObject datosMobs = new JsonObject();
	static JsonArray datosMisiones = new JsonArray();
	static final Map<String, JsonArray> RECETAS = new HashMap<>();
	static final Set<String> OCULTOS = new HashSet<>();
	/** Categorías abiertas de la vista Objetos: [{id, nombre, icono, items}]. */
	static JsonArray categorias = new JsonArray();
	private static int versionOcultos = 0;

	/** Como en el video, la Guía siempre abre en el inicio: solo los cuatro botones. */
	private Vista vista = Vista.INICIO;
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
			case "guia_categorias" -> categorias = json.getAsJsonArray();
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

	/** El clic de la Guía del video (en lugar del botón de Minecraft). */
	@Override
	protected void sonidoClic() {
		this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(CLIC, 1.0F));
	}

	/** En el video la Guía aparece de golpe, sin fundido. */
	@Override
	protected float entrada() {
		return 1;
	}

	@Override
	protected boolean soloOperadores() {
		return false;
	}

	@Override
	protected void iniciar() {
		buscadorMision = campo(busquedaMision, 100, 50, 420, s -> {
			busquedaMision = s;
			scrolls.put(Vista.MISIONES, 0F);
		});
		buscador = campo(busqueda, 372, 48, 520, s -> {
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

	/** Luces de colores animadas dentro de las cápsulas del marco. */
	private void luces(GuiGraphicsExtractor g, float a) {
		float t = tiempo() * 0.35F;
		int[][] capsulas = {{590, 11, 692, 23}, {346, 685, 410, 695}, {506, 685, 590, 695}, {622, 685, 660, 695}, {696, 685, 780, 695},
			{876, 685, 938, 695}, {54, 694, 86, 702}, {1196, 694, 1228, 702}, {13, 256, 25, 452}, {13, 578, 25, 640}, {1254, 256, 1266, 452}, {1254, 578, 1266, 640}};

		for (int[] r : capsulas) {
			boolean vertical = r[3] - r[1] > r[2] - r[0];
			int largo = vertical ? r[3] - r[1] : r[2] - r[0];

			for (int p = 2; p < largo - 2; p += 4) {
				float h = t + (vertical ? r[1] + p : r[0] + p) / 140F;
				int c = arcoiris(h, a);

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

	/** Cuadrícula azul tenue del fondo (solo en las páginas con botones). */
	private void cuadricula(GuiGraphicsExtractor g, float a) {
		int c = Tema.alfa(0xFF0C1A34, a);

		for (int x = 36 + 52; x < 1244; x += 70) {
			g.fill(x, 26, x + 1, 670, c);
		}

		for (int y = 26 + 40; y < 670; y += 70) {
			g.fill(36, y, 1244, y + 1, c);
		}
	}

	private static final Identifier RUEDA_ANIM = RuletaMod.id("textures/gui/guia/rueda_anim.png");

	/** La ruleta del principio de cada fila gira y se balancea como en el video (32 cuadros, una vuelta cada 4 s). */
	private void rueda(GuiGraphicsExtractor g, int x, int y, int lado, float a) {
		int cuadro = (int) (tiempo() * 8) % 32;
		g.blit(RenderPipelines.GUI_TEXTURED, RUEDA_ANIM, x, y, 0, cuadro * 16, lado, lado, 16, 16, 16, 512, Tema.alfa(0xFFFFFFFF, a));
	}

	private void botonCasa(GuiGraphicsExtractor g, int x, int y, Runnable accion, float a) {
		boolean hv = encima(x, y, 48, 48);
		float k = anim("casa", hv ? 1 : 0, 16);
		int crece = Math.round(k * 3);
		g.blit(RenderPipelines.GUI_TEXTURED, CASA, x - crece, y + 4 - crece, 0, 0, 52 + crece * 2, 44 + crece * 2, 104, 87, 104, 87,
			Tema.alfa(Tema.mezclar(0xFFE0E0E8, 0xFF8A8F99, k), a));

		if (hv) {
			tooltip("Inicio");
		}

		zona(x, y, 48, 48, accion);
	}

	private void barra(GuiGraphicsExtractor g, int x, int y, int h, float s, int total, float a) {
		int alto = total <= h ? h : Math.max(30, h * h / total);
		int pos = total <= h ? 0 : (int) ((h - alto) * (s / (total - h)));
		g.fill(x, y + pos, x + 5, y + pos + alto, Tema.alfa(0xFFC4C8D0, a));
		g.fill(x + 4, y + pos, x + 5, y + pos + alto, Tema.alfa(0xFF8E939E, a));
	}

	/**
	 * Desplazamiento suave como en el video: la rueda del ratón fija un destino y la lista se desliza hasta él
	 * rápido al principio y frenando al final (se mueve la mitad del camino que falta cada ~1/40 s).
	 */
	private float scroll(int maximo) {
		float s = Mth.clamp(scrolls.getOrDefault(vista, 0F), 0, Math.max(0, maximo));
		scrolls.put(vista, s);
		return anim("scroll." + vista, s, 28);
	}

	private void campoBusqueda(GuiGraphicsExtractor g, EditBox e, String valor, String aviso, int x, int y, float a) {
		g.blit(RenderPipelines.GUI_TEXTURED, RuletaMod.id("textures/gui/guia/icono_lupa.png"), x - 46, y - 10, 0, 0, 32, 32, 32, 32, 32, 32, Tema.alfa(0xFFFFFFFF, a));
		boolean vacio = valor.isEmpty();
		String mostrado = vacio ? aviso : valor;
		texto(g, mostrado, x, y, 2.0F, Tema.alfa(vacio ? 0xFF5E626C : 0xFFE6E8EE, a));

		if (e.isFocused() && ((int) (tiempo() * 2) % 2 == 0)) {
			int cx = x + (int) (this.font.width(vacio ? "" : valor) * 2.0F) + 2;
			g.fill(cx, y - 1, cx + 2, y + 17, Tema.alfa(0xFFE6E8EE, a));
		}
	}

	// ---------- dibujo ----------

	@Override
	protected void dibujar(GuiGraphicsExtractor g, float a) {
		if (!sonoAlAbrir) {
			sonoAlAbrir = true;
			sonidoClic();
		}

		g.blit(RenderPipelines.GUI_TEXTURED, MARCO, 0, 0, 0, 0, LIENZO_W, LIENZO_H, LIENZO_W, LIENZO_H, Tema.alfa(0xFFFFFFFF, a));

		switch (vista) {
			case INICIO -> {
				cuadricula(g, a);
				laterales(g, a);
			}
			case MOBS, RECETAS -> {
				cuadricula(g, a);
				laterales(g, a);

				if (vista == Vista.RECETAS && recetaDe != null) {
					receta(g, CX, CY, CW, CH, a);
				} else if (vista == Vista.RECETAS && categorias.isEmpty()) {
					// sin categorías abiertas la vista queda vacía, como en el video; a los admins se les dice cómo abrirlas
					if (ClienteEstado.admin) {
						textoCentrado(g, "Ninguna categoría activada. Actívalas para todos con:", CX + CW / 2F, CY + CH / 2F - 16, 1.4F, Tema.alfa(0xFF5E626C, a));
						textoCentrado(g, "/hombrosafio admin config categoria <espacio|gleba|ancestral|limbo|magia...> activar", CX + CW / 2F, CY + CH / 2F + 4, 1.2F, Tema.alfa(0xFF5E626C, a));
					}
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
			{Vista.MOBS, "btn_libro", "Cambios & Mobs"},
			{Vista.RECETAS, "btn_espada", "Objetos"},
			{Vista.MISIONES, "btn_pergamino", "Misiones"},
			{Vista.BUSCAR, "btn_lupa", "Buscar"}
		};
		// medidas sacadas del video: botones de 32x32 píxeles dibujados a 14/3 px cada uno
		int[] ys = {37, 196, 364, 522};
		// los cuatro botones flotan juntos, como en el video: suben y bajan un píxel de la textura (14/3 del lienzo)
		// una vez por segundo, a saltos de píxel entero (1/3 s arriba, 1/6 s al medio, 1/3 s abajo, 1/6 s al medio)
		int flota = Math.round(Math.round(Mth.sin(tiempo() * Mth.TWO_PI)) * 14 / 3F);

		for (int i = 0; i < b.length; i++) {
			int x = 56;
			int y = ys[i] + flota;
			Vista v = (Vista) b[i][0];
			boolean hv = encima(x, ys[i], 149, 149);
			// como en el video: al pasar el ratón el botón se oscurece al instante (sin hundirse)
			String tex = "textures/gui/guia/" + b[i][1] + (hv ? "_hover" : "") + ".png";
			g.blit(RenderPipelines.GUI_TEXTURED, RuletaMod.id(tex), x, y, 0, 0, 149, 149, 32, 32, 32, 32, Tema.alfa(0xFFFFFFFF, a));

			if (hv) {
				tooltip((String) b[i][2]);
			}

			zona(x, ys[i], 149, 149, () -> ir(v));
		}
	}

	/** Una fila de la cuadrícula: la ruleta del principio (con su rótulo) y hasta N cosas. */
	private record Fila(String rotulo, String icono, List<Object> cosas) {
	}

	private static <T> void partir(List<Fila> filas, String rotulo, List<T> cosas, int porFila) {
		for (int i = 0; i < cosas.size(); i += porFila) {
			filas.add(new Fila(rotulo, null, new ArrayList<>(cosas.subList(i, Math.min(cosas.size(), i + porFila)))));
		}
	}

	private List<Fila> filasMobs() {
		// Todo seguido como en el menú original: primero los cambios de dificultad activos y después los mobs.
		List<Object> todo = new ArrayList<>(ClienteEstado.CAMBIOS);
		todo.addAll(mobs());
		List<Fila> f = new ArrayList<>();
		partir(f, "Cambios & Mobs", todo, 8);
		return f;
	}

	/** Una o más filas por categoría abierta; la fila empieza con el icono de la categoría en vez de la ruleta. */
	private List<Fila> filasObjetos() {
		List<Fila> f = new ArrayList<>();

		for (JsonElement e : categorias) {
			JsonObject c = e.getAsJsonObject();
			List<Object> cosas = new ArrayList<>();

			for (JsonElement it : c.getAsJsonArray("items")) {
				Identifier k = Identifier.tryParse(it.getAsString());

				if (k != null && BuiltInRegistries.ITEM.containsKey(k)) {
					cosas.add(BuiltInRegistries.ITEM.getValue(k));
				}
			}

			for (int i = 0; i < cosas.size(); i += 8) {
				f.add(new Fila(c.get("nombre").getAsString(), c.get("icono").getAsString(), new ArrayList<>(cosas.subList(i, Math.min(cosas.size(), i + 8)))));
			}
		}

		return f;
	}

	private void filas(GuiGraphicsExtractor g, List<Fila> filas, int x, int y, int w, int h, float a) {
		int total = filas.size() * ALTO_FILA;
		float s = scroll(total - h);
		int celdasX = x + 102;
		int celda = (w - 102 - 12) / 8;
		g.enableScissor(x, y, x + w, y + h);

		for (int i = 0; i < filas.size(); i++) {
			int fy = y + i * ALTO_FILA - (int) s;

			if (fy + ALTO_FILA < y || fy > y + h) {
				continue;
			}

			Fila fila = filas.get(i);

			if (fila.icono() != null) {
				// icono de la categoría y su nombre (solo en la primera fila de cada una)
				boolean primera = i == 0 || !fila.rotulo().equals(filas.get(i - 1).rotulo());

				if (primera) {
					objeto(g, Objetos.stack(fila.icono()), x + 18, fy + 6, 4.0F);
					textoCentrado(g, fila.rotulo(), x + 50, fy + 76, 1.0F, Tema.alfa(0xFFE6E8EE, a));

					if (encima(x + 7, fy + 2, 88, ALTO_FILA - 4) && ratonY >= y && ratonY < y + h) {
						tooltip(fila.rotulo());
					}
				}
			} else {
				rueda(g, x + 7, fy + 5, 85, a);
			}

			for (int j = 0; j < fila.cosas().size(); j++) {
				int cx = celdasX + j * celda;
				boolean hv = encima(cx, fy, celda, ALTO_FILA) && ratonY >= y && ratonY < y + h;

				celda(g, fila.cosas().get(j), cx, fy, celda, ALTO_FILA, hv, a);
			}
		}

		g.disableScissor();
		barra(g, x + w + 4, y + 10, h - 20, s, total, a);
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
				int tam = (int) Mth.clamp(Math.min(80.0F / Math.max(0.3F, e.getBbHeight()), 92.0F / Math.max(0.3F, e.getBbWidth() * 1.4F)), 6, 80);

				try {
					InventoryScreen.extractEntityInInventoryFollowsMouse(g, x - 6, y - 6, x + w + 6, y + h + 4, tam, 0.0625F, x + w * 0.5F + 45, y + h * 0.35F, e);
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

	/** Un objeto dentro de una casilla negra del panel de receta (48x48). */
	private void celdaReceta(GuiGraphicsExtractor g, int x, int y, JsonArray opciones, float a) {
		ItemStack s = opcion(opciones);

		if (s.isEmpty()) {
			return;
		}

		objeto(g, s, x + 4, y + 4, 2.5F);

		if (encima(x, y, 48, 48)) {
			g.fill(x, y, x + 48, y + 48, Tema.alfa(0x40FFFFFF, a));
			tooltip(s.getHoverName().getString() + "\n§7Clic: ver su receta");
			String id = Objetos.id(s.getItem());
			zona(x, y, 48, 48, () -> verReceta(id));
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
		// el panel de receta (cuadrícula 3x3 a la izquierda, resultado a la derecha), al doble de su tamaño
		int px = x + w / 2 - 250;
		int py = y + 140;
		g.blit(RenderPipelines.GUI_TEXTURED, RECETA, px, py, 0, 0, 500, 320, 250, 160, 250, 160, Tema.alfa(0xFFFFFFFF, a));
		texto(g, titulo, px + 30, py + 38, 2.0F, Tema.alfa(0xFFE6E8EE, a));
		int[] cx = {18, 47, 75};
		int[] cy = {55, 85, 114};

		if (tipo.equals("mesa")) {
			int ancho = r.get("ancho").getAsInt();

			for (int i = 0; i < 9; i++) {
				int fila = i / 3;
				int col = i % 3;
				int idx = fila * ancho + col;
				celdaReceta(g, px + cx[col] * 2, py + cy[fila] * 2, col < ancho && idx < ent.size() ? ent.get(idx).getAsJsonArray() : null, a);
			}
		} else {
			for (int i = 0; i < ent.size() && i < 3; i++) {
				celdaReceta(g, px + cx[i] * 2, py + cy[1] * 2, ent.get(i).getAsJsonArray(), a);
			}
		}

		ItemStack resultado = Objetos.stack(r.get("resultado").getAsString());
		int rx = px + 344 - 40;
		int ry = py + 194 - 50;
		objeto(g, resultado, rx, ry, 5.0F);

		if (encima(rx, ry, 80, 80)) {
			tooltip(resultado.getHoverName().getString());
		}

		int n = r.get("cantidad").getAsInt();
		textoCentrado(g, (n > 1 ? n + " × " : "") + resultado.getHoverName().getString(), px + 344, py + 250, 1.6F, Tema.alfa(0xFF2A2D35, a));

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

	/** Como las misiones originales: «Crea» lo que se fabrica en la mesa, «Junta» varias cosas, «Consigue» una. */
	private static String verbo(int c) {
		return c > 1 ? "Junta " : "Consigue ";
	}

	private static String accion(JsonObject o, String nombre) {
		int c = o.get("cantidad").getAsInt();
		boolean crea = o.has("crea") && o.get("crea").getAsBoolean();
		String articulo = c > 1 ? c + " " : (nombre.endsWith("a") ? "una " : "un ");
		return (crea ? "Crea " : c > 1 ? "Junta " : "Consigue ") + articulo + "§9" + nombre;
	}

	private static String descripcion(JsonObject m) {
		JsonArray obj = m.getAsJsonArray("objetivos");

		if (obj.isEmpty()) {
			return "Misión de evento";
		}

		JsonObject o = obj.get(0).getAsJsonObject();
		int c = o.get("cantidad").getAsInt();
		String nombre = Objetos.nombre(o.get("item").getAsString(), "");
		return accion(o, nombre) + "§f" + (obj.size() > 1 ? " y " + (obj.size() - 1) + " más" : "");
	}

	/** «| + 3» y el objeto del premio, detrás del título (como «Misión Guía | + 3 ficha»). */
	private void premio(GuiGraphicsExtractor g, JsonObject m, int x, int y, float a) {
		if (!m.has("premio_item")) {
			return;
		}

		String t = " | + " + m.get("premio_cantidad").getAsInt() + " ";
		texto(g, t, x, y, 2.0F, Tema.alfa(0xFFF0F0F0, a));
		objeto(g, Objetos.stack(m.get("premio_item").getAsString()), x + this.font.width(t) * 2, y - 2, 1.25F);
	}

	private static String tituloMision(JsonObject m, boolean principal) {
		return (principal ? "★ " : "▤") + m.get("titulo").getAsString();
	}

	private void misiones(GuiGraphicsExtractor g, float a) {
		campoBusqueda(g, buscadorMision, busquedaMision, "Buscar misión...", 100, 50, a);
		List<JsonObject> l = misionesFiltradas(busquedaMision);
		int x = 42;
		int y = 136;
		int w = 594;
		int h = 620 - y;
		botonCasa(g, 619, 588, () -> ir(Vista.INICIO), a);

		if (l.isEmpty()) {
			textoCentrado(g, datosMisiones.isEmpty()
				? (ClienteEstado.hombrosafio ? "Todavía no hay misiones activas." : "Las misiones son las diarias de Hombrosafío.")
				: "Ninguna misión coincide.", 640, 276, 2.0F, Tema.alfa(0xFFC8CCD4, a));
			return;
		}

		int paso = 107;
		int total = l.size() * paso;
		float s = scroll(total - h);
		g.enableScissor(x - 2, y, x + w + 2, y + h);

		for (int i = 0; i < l.size(); i++) {
			JsonObject m = l.get(i);
			int cy = y + i * paso - (int) s;

			if (cy + 96 < y || cy > y + h) {
				continue;
			}

			boolean sel = i == misionElegida;
			boolean hv = encima(x, cy, w, 96) && ratonY >= y && ratonY < y + h;
			int[] p = progreso(m);
			boolean hecha = p[1] > 0 && p[0] >= p[1];
			boolean principal = i == 0 && busquedaMision.isBlank();
			// tarjeta
			g.fill(x, cy, x + w, cy + 96, Tema.alfa(sel ? 0xFFD8DADF : 0xFF2C2D31, a));
			g.fill(x + 2, cy + 2, x + w - 2, cy + 94, Tema.alfa(sel ? 0xFF8E9096 : hv ? 0xFF5E6066 : 0xFF4B4C51, a));
			g.fill(x + 40, cy + 2, x + 42, cy + 94, Tema.alfa(0xFF2A2B2F, a));
			// estado y chincheta
			// círculo (verde si está hecha o elegida) y alfiler, como en la tarjeta original
			if (hecha || sel) {
				g.fill(x + 15, cy + 18, x + 27, cy + 30, Tema.alfa(0xFF3FD255, a));
			}

			g.blit(RenderPipelines.GUI_TEXTURED, CIRCULO, x + 9, cy + 12, 0, 0, 24, 24, 54, 54, 54, 54, Tema.alfa(0xFFFFFFFF, a));
			g.blit(RenderPipelines.GUI_TEXTURED, ALFILER, x + 7, cy + 54, 0, 0, 28, 28, 64, 64, 64, 64, Tema.alfa(0xFFFFFFFF, a));
			// icono
			g.fill(x + 53, cy + 10, x + 126, cy + 83, Tema.alfa(0xFF1D1E21, a));
			g.fill(x + 54, cy + 11, x + 125, cy + 82, Tema.alfa(0xFF2C2D31, a));
			JsonArray obj = m.getAsJsonArray("objetivos");
			ItemStack icono = obj.isEmpty() ? new ItemStack(Items.PAPER) : Objetos.stack(obj.get(0).getAsJsonObject().get("item").getAsString());
			objeto(g, icono, x + 61, cy + 18, 3.5F);
			// título
			g.fill(x + 139, cy + 11, x + 579, cy + 39, Tema.alfa(0xFF141416, a));
			String titulo = this.font.plainSubstrByWidth(tituloMision(m, principal), 150);
			texto(g, titulo, x + 144, cy + 16, 2.0F, Tema.alfa(principal ? 0xFFF7E85A : 0xFF5FE3D0, a));
			premio(g, m, x + 144 + this.font.width(titulo) * 2, cy + 16, a);
			texto(g, this.font.plainSubstrByWidth(descripcion(m), 240), x + 144, cy + 47, 1.8F, Tema.alfa(0xFFF0F0F0, a));
			// progreso
			g.fill(x + 139, cy + 74, x + 533, cy + 84, Tema.alfa(0xFF1C1C1F, a));

			if (p[1] > 0 && p[0] > 0) {
				g.fill(x + 139, cy + 74, x + 139 + 394 * p[0] / p[1], cy + 84, Tema.alfa(0xFF3FD255, a));
			}

			texto(g, p[0] + "/" + p[1], x + 539, cy + 73, 1.4F, Tema.alfa(0xFFD0D2D8, a));
			int idx = i;
			int z0 = Math.max(cy, y);
			int z1 = Math.min(cy + 96, y + h);

			if (z1 > z0) {
				zona(x, z0, w, z1 - z0, () -> misionElegida = idx);
			}
		}

		g.disableScissor();
		barra(g, x + w + 2, y, h, s, total, a);

		// detalle de la misión elegida
		misionElegida = Mth.clamp(misionElegida, 0, l.size() - 1);
		JsonObject m = l.get(misionElegida);
		boolean principal = misionElegida == 0 && busquedaMision.isBlank();
		String titulo = tituloMision(m, principal);
		float esc = Math.min(3.0F, 490.0F / Math.max(1, this.font.width(titulo)));
		texto(g, titulo, 1195 - this.font.width(titulo) * esc, 66, esc, Tema.alfa(principal ? 0xFFF7E85A : 0xFF5FE3D0, a));
		JsonArray obj = m.getAsJsonArray("objetivos");

		if (obj.isEmpty()) {
			objeto(g, new ItemStack(Items.PAPER), 880, 150, 10.0F);
			texto(g, "Misión de evento", 734, 343, 2.0F, Tema.alfa(0xFFF0F0F0, a));
			return;
		}

		// si pide varias cosas, el objeto grande va cambiando
		int k = (int) (tiempo() / 2.0F) % obj.size();
		JsonObject o = obj.get(k).getAsJsonObject();
		int c = o.get("cantidad").getAsInt();
		int t = Math.min(c, o.has("tiene") ? o.get("tiene").getAsInt() : 0);
		ItemStack st = Objetos.stack(o.get("item").getAsString());
		objeto(g, st, 880, 150, 10.0F);
		texto(g, accion(o, st.getHoverName().getString()), 734, 343, 2.0F, Tema.alfa(0xFFF0F0F0, a));
		g.fill(736, 448, 1200, 456, Tema.alfa(0xFF1F2023, a));

		if (t > 0) {
			g.fill(736, 448, 736 + 464 * t / Math.max(1, c), 456, Tema.alfa(0xFF3FD255, a));
		}

		textoCentrado(g, t + "/" + c, 966, 462, 1.6F, Tema.alfa(0xFFE6E8EE, a));

		if (obj.size() > 1) {
			textoCentrado(g, "Objetivo " + (k + 1) + " de " + obj.size(), 966, 500, 1.3F, Tema.alfa(0xFF8C93A3, a));
		}
	}

	// ---------- buscar ----------

	private void buscar(GuiGraphicsExtractor g, float a) {
		campoBusqueda(g, buscador, busqueda, "Buscar...", 372, 48, a);
		botonCasa(g, 619, 588, () -> ir(Vista.INICIO), a);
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
			textoCentrado(g, busqueda.isBlank() ? "Todavía no hay nada en el Diario." : "No se encontró nada con «" + busqueda + "».", 638, 268, 2.0F, Tema.alfa(0xFFC8CCD4, a));
			return;
		}

		filas(g, f, 120, 96, 1080, 476, a);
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
