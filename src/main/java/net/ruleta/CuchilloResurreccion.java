package net.ruleta;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** El Cuchillo de la Resurrección de WatonStudio (watonstudio:cuchillodelaresurreccion), si está instalado. */
public final class CuchilloResurreccion {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("watonstudio", "cuchillodelaresurreccion");

	private CuchilloResurreccion() {
	}

	public static Item item() {
		if (!BuiltInRegistries.ITEM.containsKey(ID)) {
			return null;
		}

		Item i = BuiltInRegistries.ITEM.getValue(ID);
		return i == Items.AIR ? null : i;
	}
}
