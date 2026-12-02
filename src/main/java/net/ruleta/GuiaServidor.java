package net.ruleta;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Datos de la Guía (tecla M) que solo tiene el servidor: qué suelta cada mob y dónde aparece,
 * las recetas de un objeto y las misiones diarias de Hombrosafío con el progreso del jugador.
 */
public final class GuiaServidor {
	private static JsonObject mobs;

	private GuiaServidor() {
	}

	public static void olvidar() {
		mobs = null;
	}

	/** Para cada mob: objetos que suelta (tirando su tabla de botín varias veces) y biomas donde aparece. */
	public static JsonObject mobs(MinecraftServer server) {
		if (mobs != null) {
			return mobs;
		}

		JsonObject r = new JsonObject();
		ServerLevel nivel = server.overworld();

		for (EntityType<?> tipo : BuiltInRegistries.ENTITY_TYPE) {
			if (tipo.getCategory() == MobCategory.MISC && !tipo.canSummon()) {
				continue;
			}

			JsonObject o = new JsonObject();
			o.add("drops", drops(nivel, tipo));
			o.add("biomas", biomas(server, tipo));
			r.add(BuiltInRegistries.ENTITY_TYPE.getKey(tipo).toString(), o);
		}

		mobs = r;
		return r;
	}

	private static JsonArray drops(ServerLevel nivel, EntityType<?> tipo) {
		Set<String> ids = new LinkedHashSet<>();

		try {
			if (tipo.getDefaultLootTable().isEmpty()) {
				return new JsonArray();
			}

			Entity e = tipo.create(nivel, EntitySpawnReason.COMMAND);

			if (!(e instanceof LivingEntity vivo)) {
				return new JsonArray();
			}

			vivo.setPos(0.0, 64.0, 0.0);
			LootTable tabla = nivel.getServer().reloadableRegistries().getLootTable(tipo.getDefaultLootTable().get());
			LootParams p = new LootParams.Builder(nivel)
				.withParameter(LootContextParams.THIS_ENTITY, vivo)
				.withParameter(LootContextParams.ORIGIN, vivo.position())
				.withParameter(LootContextParams.DAMAGE_SOURCE, nivel.damageSources().generic())
				.create(LootContextParamSets.ENTITY);

			for (int i = 0; i < 24 && ids.size() < 8; i++) {
				for (ItemStack s : tabla.getRandomItems(p, 1234L + i * 7919L)) {
					if (!s.isEmpty()) {
						ids.add(BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
					}
				}
			}

			e.discard();
		} catch (RuntimeException ex) {
			// Algunos mobs necesitan más contexto para su botín: se muestra sin drops.
		}

		JsonArray a = new JsonArray();
		ids.forEach(a::add);
		return a;
	}

	private static JsonArray biomas(MinecraftServer server, EntityType<?> tipo) {
		JsonArray a = new JsonArray();

		server.registryAccess().lookupOrThrow(Registries.BIOME).listElements().forEach(h -> {
			MobSpawnSettings b = aparicion(h.value());

			if (b == null) {
				return;
			}

			for (MobCategory c : MobCategory.values()) {
				boolean esta = b.getMobsInCategory(c).unwrap().stream().anyMatch(w -> w.value().type() == tipo);

				if (esta) {
					a.add(h.key().identifier().toString());
					break;
				}
			}
		});

		return a;
	}

	/** En 26.3 las apariciones de mobs de un bioma son el atributo de entorno natural_mob_spawns. */
	private static MobSpawnSettings aparicion(Biome b) {
		try {
			return b.getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static JsonArray ranura(SlotDisplay s, ContextMap ctx) {
		JsonArray a = new JsonArray();

		for (ItemStack st : s.resolveForStacks(ctx)) {
			if (!st.isEmpty() && a.size() < 12) {
				a.add(BuiltInRegistries.ITEM.getKey(st.getItem()).toString());
			}
		}

		return a;
	}

	private static JsonObject receta(RecipeDisplay d, ContextMap ctx) {
		JsonObject o = new JsonObject();
		JsonArray entradas = new JsonArray();

		if (d instanceof ShapedCraftingRecipeDisplay s) {
			o.addProperty("tipo", "mesa");
			o.addProperty("ancho", s.width());
			o.addProperty("alto", s.height());
			s.ingredients().forEach(i -> entradas.add(ranura(i, ctx)));
		} else if (d instanceof ShapelessCraftingRecipeDisplay s) {
			o.addProperty("tipo", "mesa");
			int n = s.ingredients().size();
			o.addProperty("ancho", n <= 4 ? 2 : 3);
			o.addProperty("alto", n <= 2 ? 1 : n <= 4 ? 2 : 3);
			s.ingredients().forEach(i -> entradas.add(ranura(i, ctx)));
		} else if (d instanceof FurnaceRecipeDisplay s) {
			o.addProperty("tipo", "horno");
			entradas.add(ranura(s.ingredient(), ctx));
		} else if (d instanceof StonecutterRecipeDisplay s) {
			o.addProperty("tipo", "cortapiedras");
			entradas.add(ranura(s.input(), ctx));
		} else if (d instanceof SmithingRecipeDisplay s) {
			o.addProperty("tipo", "herreria");
			entradas.add(ranura(s.template(), ctx));
			entradas.add(ranura(s.base(), ctx));
			entradas.add(ranura(s.addition(), ctx));
		} else {
			return null;
		}

		o.add("entradas", entradas);
		ItemStack res = d.result().resolveForFirstStack(ctx);
		o.addProperty("resultado", BuiltInRegistries.ITEM.getKey(res.getItem()).toString());
		o.addProperty("cantidad", res.getCount());
		o.addProperty("estacion", BuiltInRegistries.ITEM.getKey(d.craftingStation().resolveForFirstStack(ctx).getItem()).toString());
		return o;
	}

	/** Recetas cuyo resultado es el objeto pedido (mesa, horno, cortapiedras, herrería). */
	public static JsonObject recetas(MinecraftServer server, String item) {
		JsonObject r = new JsonObject();
		r.addProperty("item", item);
		JsonArray lista = new JsonArray();
		Item objetivo = BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(item)).orElse(null);

		if (objetivo != null) {
			ContextMap ctx = SlotDisplayContext.fromLevel(server.overworld());

			for (RecipeHolder<?> h : server.getRecipeManager().getRecipes()) {
				for (RecipeDisplay d : h.value().display()) {
					try {
						if (d.result().resolveForFirstStack(ctx).is(objetivo) && lista.size() < 12) {
							JsonObject o = receta(d, ctx);

							if (o != null) {
								lista.add(o);
							}
						}
					} catch (RuntimeException e) {
						// receta rara de otro mod: se salta
					}
				}
			}
		}

		r.add("recetas", lista);
		return r;
	}

	/** Misiones publicadas y activas de Hombrosafío con lo que el jugador ya tiene en el inventario. */
	public static JsonArray misiones(ServerPlayer p) {
		JsonArray r = new JsonArray();

		for (var e : MisionesHS.lista(p.level().getServer())) {
			JsonObject m = e.getAsJsonObject();

			if (!m.get("estado").getAsString().equals("activa")) {
				continue;
			}

			List<JsonObject> obj = new ArrayList<>();

			for (var g : m.getAsJsonArray("objetivos")) {
				JsonObject o = g.getAsJsonObject().deepCopy();
				Item it = BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(o.get("item").getAsString())).orElse(null);
				int tiene = 0;

				if (it != null) {
					for (ItemStack s : p.getInventory()) {
						if (s.is(it)) {
							tiene += s.getCount();
						}
					}
				}

				o.addProperty("tiene", tiene);
				boolean crea = false;

				for (var rr : recetas(p.level().getServer(), o.get("item").getAsString()).getAsJsonArray("recetas")) {
					crea |= rr.getAsJsonObject().get("tipo").getAsString().equals("mesa");
				}

				o.addProperty("crea", crea);
				obj.add(o);
			}

			JsonArray a = new JsonArray();
			obj.forEach(a::add);
			m.add("objetivos", a);
			r.add(m);
		}

		return r;
	}

	/**
	 * Objetos que el handbook de Hombrosafío tiene ocultos porque su categoría sigue bloqueada
	 * (se desbloquea para todos con /handbook <categoría>, por ejemplo /handbook selva).
	 * Sin Hombrosafío no hay nada oculto.
	 */
	public static JsonArray ocultos(ServerPlayer p) {
		JsonArray r = new JsonArray();

		try {
			Class<?> c = Class.forName("ar.hombrosafio.handbook.HandbookCategories");
			java.lang.reflect.Method m = c.getMethod("items", List.class, ServerPlayer.class);
			List<String> todos = new ArrayList<>();

			for (Item i : BuiltInRegistries.ITEM) {
				todos.add(BuiltInRegistries.ITEM.getKey(i).toString());
			}

			@SuppressWarnings("unchecked")
			Set<String> visibles = new java.util.HashSet<>((List<String>) m.invoke(null, todos, p));

			for (String s : todos) {
				if (!visibles.contains(s)) {
					r.add(s);
				}
			}
		} catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
			// Hombrosafío no está o cambió: no se oculta nada
		}

		return r;
	}

	public static JsonObject sinRecetas(String item) {
		JsonObject o = new JsonObject();
		o.addProperty("item", item);
		o.add("recetas", new JsonArray());
		return o;
	}
}
