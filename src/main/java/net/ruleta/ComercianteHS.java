package net.ruleta;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.Item;

import ar.hombrosafio.MerchantTradeCatalog;

/**
 * Lo que compra el Comerciante verde de Hombrosafío, editable desde el Panel de la ruleta.
 *
 * Cada comerciante elige 2 objetos distintos de cada uno de los 3 grupos (6 compras: le das N de ese
 * objeto y te da 1 cristal verde) y además vende su producto (bolsas, vitalidad, protección o curación)
 * por un precio en cristales. Aquí se cambian los objetos de cada grupo, sus cantidades y los precios.
 * Sin cambios guardados se usa lo original de Hombrosafío.
 */
public final class ComercianteHS {
	private static final String ARCHIVO = "ruleta_comerciante_hs.json";
	private static final String[] TIPOS = {"bolsas", "vitalidad", "proteccion", "curacion"};
	private static final int MAXIMO = 2304;

	/** Lo guardado ({"grupos":[[{item,min,max}...]x3], "precios":{tipo:precio}}) o null si es el original. */
	private static JsonObject datos;

	private ComercianteHS() {
	}

	public static void cargar() {
		JsonObject j = Servidor.leer(ARCHIVO);
		datos = j != null && valido(j) == null ? j : null;
	}

	public static boolean activo() {
		return datos != null;
	}

	// ---------------------------------------------------------------- lo original de Hombrosafío

	/** Los grupos y precios que trae Hombrosafío (leídos del propio mod). */
	public static JsonObject original() {
		JsonObject o = new JsonObject();
		JsonArray grupos = new JsonArray();

		try {
			Class<?> c = Class.forName("ar.hombrosafio.MerchantTradeCatalog");
			Field f = c.getDeclaredField("POOLS");
			f.setAccessible(true);

			for (Object pool : (List<?>) f.get(null)) {
				JsonArray g = new JsonArray();

				for (Object ch : (List<?>) pool) {
					JsonObject e = new JsonObject();
					e.addProperty("item", (String) llamar(ch, "resource"));
					e.addProperty("min", (Integer) llamar(ch, "min"));
					e.addProperty("max", (Integer) llamar(ch, "max"));
					g.add(e);
				}

				grupos.add(g);
			}
		} catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
			RuletaMod.LOGGER.warn("No se pudo leer el catálogo del comerciante de Hombrosafío: {}", e.toString());
		}

		o.add("grupos", grupos);
		JsonObject precios = new JsonObject();

		for (Object k : tipos()) {
			try {
				precios.addProperty((String) campo(k, "id"), (Integer) campo(k, "price"));
			} catch (ReflectiveOperationException | RuntimeException e) {
				// sigue con los demás
			}
		}

		o.add("precios", precios);
		return o;
	}

	private static Object[] tipos() {
		try {
			return Class.forName("ar.hombrosafio.MerchantKind").getEnumConstants();
		} catch (ReflectiveOperationException | LinkageError e) {
			return new Object[0];
		}
	}

	private static Object llamar(Object o, String metodo) throws ReflectiveOperationException {
		Method m = o.getClass().getDeclaredMethod(metodo);
		m.setAccessible(true);
		return m.invoke(o);
	}

	private static Object campo(Object o, String nombre) throws ReflectiveOperationException {
		Field f = o.getClass().getField(nombre);
		return f.get(o);
	}

	/** Para el Panel: lo que se usa ahora, lo original y el producto de cada tipo de comerciante. */
	public static JsonObject paraPanel() {
		JsonObject o = new JsonObject();
		JsonObject orig = original();
		o.add("actual", datos != null ? datos.deepCopy() : orig.deepCopy());
		o.add("original", orig);
		o.addProperty("personalizado", datos != null);
		o.addProperty("hombrosafio", !orig.getAsJsonArray("grupos").isEmpty());
		JsonArray productos = new JsonArray();

		for (Object k : tipos()) {
			try {
				JsonObject p = new JsonObject();
				p.addProperty("tipo", (String) campo(k, "id"));
				p.addProperty("item", BuiltInRegistries.ITEM.getKey((Item) llamar(k, "product")).toString());
				productos.add(p);
			} catch (ReflectiveOperationException | RuntimeException e) {
				// sin ese producto
			}
		}

		o.add("productos", productos);
		return o;
	}

	// ---------------------------------------------------------------- guardar / restaurar

	/** Comprueba lo que manda el Panel. Devuelve el problema o null si está bien. */
	static String valido(JsonObject j) {
		if (!j.has("grupos") || !j.get("grupos").isJsonArray() || j.getAsJsonArray("grupos").size() != 3) {
			return "tienen que ser 3 grupos";
		}

		int n = 1;

		for (JsonElement g : j.getAsJsonArray("grupos")) {
			Set<String> vistos = new HashSet<>();

			for (JsonElement e : g.getAsJsonArray()) {
				JsonObject o = e.getAsJsonObject();
				String item = o.get("item").getAsString();
				Identifier id = Identifier.tryParse(item);

				if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
					return "el objeto «" + item + "» no existe";
				}

				int min = o.get("min").getAsInt();
				int max = o.get("max").getAsInt();

				if (min < 1 || max < min || max > MAXIMO) {
					return "las cantidades de «" + item + "» tienen que ir de 1 a " + MAXIMO + " (y la mínima no puede ser mayor que la máxima)";
				}

				vistos.add(item);
			}

			if (j.has("desactivados") && j.getAsJsonArray("desactivados").size() >= TIPOS.length) {
				return "tiene que vender al menos un producto";
			}

			if (vistos.size() < 2) {
				return "el grupo " + n + " necesita al menos 2 objetos distintos (cada comerciante elige 2 de cada grupo)";
			}

			n++;
		}

		return null;
	}

	/** Guarda lo del Panel y lo aplica a los comerciantes cargados. Devuelve el problema o null. */
	public static String guardar(MinecraftServer server, JsonObject j) {
		String problema = valido(j);

		if (problema != null) {
			return problema;
		}

		JsonObject limpio = new JsonObject();
		limpio.add("grupos", j.getAsJsonArray("grupos").deepCopy());
		JsonObject precios = new JsonObject();

		for (String t : TIPOS) {
			if (j.has("precios") && j.getAsJsonObject("precios").has(t)) {
				precios.addProperty(t, Math.max(1, Math.min(MAXIMO, j.getAsJsonObject("precios").get(t).getAsInt())));
			}
		}

		limpio.add("precios", precios);
		JsonArray fuera = new JsonArray();

		if (j.has("desactivados")) {
			for (JsonElement e : j.getAsJsonArray("desactivados")) {
				if (java.util.Arrays.asList(TIPOS).contains(e.getAsString())) {
					fuera.add(e.getAsString());
				}
			}
		}

		limpio.add("desactivados", fuera);
		datos = limpio;
		Servidor.escribir(ARCHIVO, limpio);
		aplicar(server);
		return null;
	}

	public static void restaurar(MinecraftServer server) {
		datos = null;

		try {
			java.nio.file.Files.deleteIfExists(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(ARCHIVO));
		} catch (java.io.IOException e) {
			// se queda el archivo, pero ya no se usa
		}

		aplicar(server);
	}

	/** Los comerciantes que ya existen eligen de nuevo sus compras y rehacen su lista de comercios. */
	public static int aplicar(MinecraftServer server) {
		int n = 0;

		try {
			Class<?> clase = Class.forName("ar.hombrosafio.GreenMerchantEntity");
			Field catalogo = clase.getDeclaredField("buyCatalog");
			catalogo.setAccessible(true);
			Field ofertas = AbstractVillager.class.getDeclaredField("offers");
			ofertas.setAccessible(true);
			Method tirar = Class.forName("ar.hombrosafio.MerchantTradeCatalog").getMethod("roll", RandomSource.class);

			for (ServerLevel nivel : server.getAllLevels()) {
				for (Entity e : nivel.getAllEntities()) {
					if (clase.isInstance(e)) {
						catalogo.set(e, tirar.invoke(null, e.getRandom()));
						ofertas.set(e, null);
						n++;
					}
				}
			}
		} catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
			RuletaMod.LOGGER.warn("No se pudo actualizar a los comerciantes de Hombrosafío: {}", e.toString());
		}

		return n;
	}

	// ---------------------------------------------------------------- lo que usan los mixins

	/** Igual que el original: de cada grupo, 2 objetos distintos con una cantidad al azar entre su mínima y máxima. */
	public static List<MerchantTradeCatalog.Buy> tirar(RandomSource r) {
		List<MerchantTradeCatalog.Buy> l = new ArrayList<>(6);

		for (JsonElement g : datos.getAsJsonArray("grupos")) {
			JsonArray arr = g.getAsJsonArray();
			int a = r.nextInt(arr.size());
			int b = r.nextInt(arr.size() - 1);

			if (b >= a) {
				b++;
			}

			l.add(compra(arr.get(a).getAsJsonObject(), r));
			l.add(compra(arr.get(b).getAsJsonObject(), r));
		}

		return List.copyOf(l);
	}

	private static MerchantTradeCatalog.Buy compra(JsonObject o, RandomSource r) {
		int min = o.get("min").getAsInt();
		int max = o.get("max").getAsInt();
		return new MerchantTradeCatalog.Buy(o.get("item").getAsString(), min + r.nextInt(max - min + 1));
	}

	/** Si las compras guardadas de un comerciante encajan con los grupos actuales (si no, elige otras). */
	public static boolean encaja(List<MerchantTradeCatalog.Buy> l) {
		JsonArray grupos = datos.getAsJsonArray("grupos");

		if (l == null || l.size() != grupos.size() * 2) {
			return false;
		}

		for (int i = 0; i < grupos.size(); i++) {
			MerchantTradeCatalog.Buy a = l.get(i * 2);
			MerchantTradeCatalog.Buy b = l.get(i * 2 + 1);

			if (a.resource().equals(b.resource()) || !acepta(grupos.get(i).getAsJsonArray(), a) || !acepta(grupos.get(i).getAsJsonArray(), b)) {
				return false;
			}
		}

		return true;
	}

	private static boolean acepta(JsonArray grupo, MerchantTradeCatalog.Buy c) {
		for (JsonElement e : grupo) {
			JsonObject o = e.getAsJsonObject();

			if (o.get("item").getAsString().equals(c.resource()) && c.quantity() >= o.get("min").getAsInt() && c.quantity() <= o.get("max").getAsInt()) {
				return true;
			}
		}

		return false;
	}

	/** Precio en cristales del producto de un tipo de comerciante. */
	/** Si el Comerciante verde puede vender ese producto (no se quitó en el Panel). */
	public static boolean vende(String tipo) {
		if (datos == null || !datos.has("desactivados")) {
			return true;
		}

		for (JsonElement e : datos.getAsJsonArray("desactivados")) {
			if (e.getAsString().equals(tipo)) {
				return false;
			}
		}

		return true;
	}

	public static int precio(String tipo, int original) {
		if (datos != null && datos.has("precios") && datos.getAsJsonObject("precios").has(tipo)) {
			return datos.getAsJsonObject("precios").get(tipo).getAsInt();
		}

		return original;
	}
}
