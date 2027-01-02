package ar.hombrosafio.compat;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
/** Material de armadura con la forma de la 26.x, montado sobre el de la 1.21.1. */
public final class ArmorMaterial {
    public final int durabilidad; final Map<ArmorType, Integer> defensa; final float dureza, empuje; public final Holder<net.minecraft.world.item.ArmorMaterial> holder;
    public ArmorMaterial(int durabilidad, Map<ArmorType, Integer> defensa, int encanto, Holder<SoundEvent> sonido, float dureza, float empuje, TagKey<Item> repara, ResourceLocation textura) { this(durabilidad, defensa, encanto, sonido, dureza, empuje, () -> Ingredient.of(repara), textura); }
    public ArmorMaterial(int durabilidad, Map<ArmorType, Integer> defensa, int encanto, Holder<SoundEvent> sonido, float dureza, float empuje, Item repara, ResourceLocation textura) { this(durabilidad, defensa, encanto, sonido, dureza, empuje, () -> Ingredient.of(repara), textura); }
    private ArmorMaterial(int durabilidad, Map<ArmorType, Integer> defensa, int encanto, Holder<SoundEvent> sonido, float dureza, float empuje, Supplier<Ingredient> repara, ResourceLocation textura) {
        this.durabilidad = durabilidad; this.defensa = defensa; this.dureza = dureza; this.empuje = empuje;
        Map<ArmorItem.Type, Integer> m = new EnumMap<>(ArmorItem.Type.class); for (ArmorType t : ArmorType.values()) m.put(t.viejo, defensa.getOrDefault(t, 0));
        holder = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, textura, new net.minecraft.world.item.ArmorMaterial(m, encanto, sonido, repara, (textura.getPath().startsWith("vacio_") ? List.of() : List.of(new net.minecraft.world.item.ArmorMaterial.Layer(textura))), dureza, empuje)); }
    public static Map<ArmorType, Integer> makeDefense(int botas, int piernas, int pecho, int casco, int cuerpo) { return Map.of(ArmorType.BOOTS, botas, ArmorType.LEGGINGS, piernas, ArmorType.CHESTPLATE, pecho, ArmorType.HELMET, casco, ArmorType.BODY, cuerpo); }
    public Item.Properties props(Item.Properties p, ArmorType t) { return p.durability(t.getDurability(durabilidad)); }
    public Item pieza(ArmorType t, Item.Properties p) { return new ArmorItem(holder, t.viejo, props(p, t)); }
    public ItemAttributeModifiers createAttributes(ArmorType t) {
        ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder(); EquipmentSlotGroup g = EquipmentSlotGroup.bySlot(t.getSlot()); ResourceLocation id = ResourceLocation.withDefaultNamespace("armor." + t.getName());
        b.add(Attributes.ARMOR, new AttributeModifier(id, defensa.getOrDefault(t, 0), AttributeModifier.Operation.ADD_VALUE), g); b.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, dureza, AttributeModifier.Operation.ADD_VALUE), g);
        if (empuje > 0) b.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, empuje, AttributeModifier.Operation.ADD_VALUE), g);
        return b.build(); } }
