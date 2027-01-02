package ar.hombrosafio.compat;
import net.minecraft.world.entity.EquipmentSlot; import net.minecraft.world.item.ArmorItem;
public enum ArmorType { HELMET(ArmorItem.Type.HELMET), CHESTPLATE(ArmorItem.Type.CHESTPLATE), LEGGINGS(ArmorItem.Type.LEGGINGS), BOOTS(ArmorItem.Type.BOOTS), BODY(ArmorItem.Type.BODY); public final ArmorItem.Type viejo; ArmorType(ArmorItem.Type t) { viejo = t; } public String getName() { return viejo.getName(); } public EquipmentSlot getSlot() { return viejo.getSlot(); } public int getDurability(int n) { return viejo.getDurability(n); } }
