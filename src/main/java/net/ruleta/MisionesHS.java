package net.ruleta;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Editor de misiones del panel: trabaja sobre las misiones diarias de Hombrosafío
 * (ar.hombrosafio.missions.DailyMissionData). Crear, pedir objetos, quitar, publicar, activar y desactivar
 * se hacen con los mismos comandos «/misiones admin ...», así que funcionan igual que escribiéndolos.
 * Los premios se ponen en el Pedestal de misiones diarias de Hombrosafío (con OP y en creativo).
 */
public final class MisionesHS {
	private static final String DATOS = "ar.hombrosafio.missions.DailyMissionData";
	private static final String MISION = "ar.hombrosafio.missions.DailyMissionData$Mission";

	private MisionesHS() {
	}

	public static boolean disponible() {
		try {
			Class.forName(DATOS);
			return true;
		} catch (ClassNotFoundException e) {
			return false;
		}
	}

	private static Object datos(MinecraftServer server) throws ReflectiveOperationException {
		return Class.forName(DATOS).getMethod("get", MinecraftServer.class).invoke(null, server);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> mapa(Object datos, String campo) throws ReflectiveOperationException {
		Field f = datos.getClass().getField(campo);
		return (Map<String, Object>) f.get(datos);
	}

	private static Object llamar(Object o, String metodo) throws ReflectiveOperationException {
		Method m = o.getClass().getMethod(metodo);
		m.setAccessible(true);
		return m.invoke(o);
	}

	private static JsonObject json(Object datos, Object mision, String estado) throws ReflectiveOperationException {
		JsonObject o = new JsonObject();
		o.addProperty("numero", (int) llamar(mision, "day"));
		o.addProperty("titulo", (String) llamar(mision, "title"));
		o.addProperty("estado", estado);
		o.addProperty("evento", (boolean) llamar(mision, "manual"));
		String id = (String) llamar(mision, "id");
		o.addProperty("premios", (boolean) datos.getClass().getMethod("hasRewards", String.class).invoke(datos, id));
		premio(datos, id, o);
		JsonArray objetivos = new JsonArray();

		for (Object r : (List<?>) llamar(mision, "items")) {
			JsonObject g = new JsonObject();
			g.addProperty("item", (String) llamar(r, "item"));
			g.addProperty("cantidad", (int) llamar(r, "count"));
			objetivos.add(g);
		}

		o.add("objetivos", objetivos);
		return o;
	}

	/** Lo que da la misión (para el «| + 3 ficha» del título): el primer objeto del premio y cuántos de ese objeto. */
	private static void premio(Object datos, String id, JsonObject o) {
		try {
			Object contenido = mapa(datos, "rewardTemplates").get(id);

			if (contenido == null) {
				return;
			}

			List<?> items = (List<?>) llamar(contenido, "items");
			net.minecraft.world.item.ItemStack primero = null;
			int n = 0;

			for (Object x : items) {
				net.minecraft.world.item.ItemStack s = (net.minecraft.world.item.ItemStack) x;

				if (s.isEmpty()) {
					continue;
				}

				if (primero == null) {
					primero = s;
				}

				if (s.is(primero.getItem())) {
					n += s.getCount();
				}
			}

			if (primero != null) {
				o.addProperty("premio_item", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(primero.getItem()).toString());
				o.addProperty("premio_cantidad", n);
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			// sin detalle del premio
		}
	}

	/** Borradores y misiones publicadas, ordenadas por número. */
	public static JsonArray lista(MinecraftServer server) {
		JsonArray a = new JsonArray();

		if (server == null || !disponible()) {
			return a;
		}

		try {
			Object d = datos(server);
			List<JsonObject> todas = new ArrayList<>();

			for (Object m : mapa(d, "drafts").values()) {
				todas.add(json(d, m, "borrador"));
			}

			for (Object m : mapa(d, "missions").values()) {
				todas.add(json(d, m, (boolean) llamar(m, "active") ? "activa" : "inactiva"));
			}

			todas.sort(Comparator.comparingInt(o -> o.get("numero").getAsInt()));
			todas.forEach(a::add);
		} catch (ReflectiveOperationException | RuntimeException e) {
			RuletaMod.LOGGER.warn("No se pudieron leer las misiones de Hombrosafío", e);
		}

		return a;
	}

	private static void comando(ServerPlayer p, String c) {
		MinecraftServer server = p.level().getServer();
		server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), c);
	}

	private static String limpio(String s, int max) {
		String t = s == null ? "" : s.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").strip();
		return t.length() > max ? t.substring(0, max) : t;
	}

	/** Una acción del editor del panel. */
	public static void accion(ServerPlayer p, JsonObject j) {
		if (!disponible()) {
			p.sendSystemMessage(Component.literal("Hombrosafío no está en el servidor: no hay misiones diarias que editar.").withStyle(ChatFormatting.RED));
			return;
		}

		String que = j.has("accion") ? j.get("accion").getAsString() : "";
		int n = j.has("numero") ? j.get("numero").getAsInt() : 0;

		if (n < 1 || n > 100000) {
			p.sendSystemMessage(Component.literal("El número de misión tiene que ir de 1 a 100000.").withStyle(ChatFormatting.RED));
			return;
		}

		switch (que) {
			case "crear" -> comando(p, "misiones admin crear " + n + " " + limpio(j.get("titulo").getAsString(), 80));
			case "pedir" -> comando(p, "misiones admin pedir " + n + " " + limpio(j.get("item").getAsString(), 200) + " "
					+ Math.max(1, Math.min(2304, j.get("cantidad").getAsInt())));
			case "quitar" -> comando(p, "misiones admin quitar " + n + " " + limpio(j.get("item").getAsString(), 200));
			case "publicar" -> comando(p, "misiones admin publicar " + n);
			case "activar" -> comando(p, "misiones admin activar " + n);
			case "desactivar" -> comando(p, "misiones admin desactivar " + n);
			case "renombrar" -> renombrar(p, n, limpio(j.get("titulo").getAsString(), 80));
			case "borrar" -> borrar(p, n);
			default -> {
			}
		}
	}

	/** Cambia el título de un borrador (Hombrosafío no tiene comando para esto). */
	private static void renombrar(ServerPlayer p, int n, String titulo) {
		if (titulo.isEmpty()) {
			p.sendSystemMessage(Component.literal("El título debe tener entre 1 y 80 caracteres.").withStyle(ChatFormatting.RED));
			return;
		}

		try {
			Object d = datos(p.level().getServer());
			Object b = d.getClass().getMethod("draftForNumber", int.class).invoke(d, n);

			if (b == null) {
				p.sendSystemMessage(Component.literal("Solo se puede renombrar un borrador (las publicadas ya las ven los jugadores).").withStyle(ChatFormatting.RED));
				return;
			}

			Class<?> mc = Class.forName(MISION);
			Object nueva;

			try {
				// Hombrosafío 0.33+: conserva el resto de datos de la misión (fichas, secundaria...)
				nueva = mc.getMethod("withTitle", String.class).invoke(b, titulo);
			} catch (NoSuchMethodException viejo) {
				Constructor<?> k = mc.getConstructor(String.class, String.class, int.class, String.class, List.class, boolean.class, boolean.class);
				nueva = k.newInstance(llamar(b, "id"), llamar(b, "date"), llamar(b, "day"), titulo, llamar(b, "items"), false, llamar(b, "manual"));
			}
			d.getClass().getMethod("putDraft", mc).invoke(d, nueva);
			p.sendSystemMessage(Component.literal("Borrador renombrado: " + titulo + " (#" + n + ").").withStyle(ChatFormatting.GREEN));
		} catch (ReflectiveOperationException | RuntimeException e) {
			RuletaMod.LOGGER.warn("No se pudo renombrar la misión", e);
			p.sendSystemMessage(Component.literal("No se pudo renombrar la misión. Mira la consola del servidor.").withStyle(ChatFormatting.RED));
		}
	}

	/** Borra un borrador que todavía no se publicó. */
	private static void borrar(ServerPlayer p, int n) {
		try {
			Object d = datos(p.level().getServer());
			Object b = d.getClass().getMethod("draftForNumber", int.class).invoke(d, n);

			if (b == null) {
				p.sendSystemMessage(Component.literal("Solo se pueden borrar borradores. Una misión publicada se desactiva.").withStyle(ChatFormatting.RED));
				return;
			}

			mapa(d, "drafts").remove((String) llamar(b, "date"));
			d.getClass().getMethod("setDirty").invoke(d);
			p.sendSystemMessage(Component.literal("Borrador borrado: " + llamar(b, "title") + " (#" + n + ").").withStyle(ChatFormatting.GREEN));
		} catch (ReflectiveOperationException | RuntimeException e) {
			RuletaMod.LOGGER.warn("No se pudo borrar la misión", e);
			p.sendSystemMessage(Component.literal("No se pudo borrar la misión. Mira la consola del servidor.").withStyle(ChatFormatting.RED));
		}
	}
}
