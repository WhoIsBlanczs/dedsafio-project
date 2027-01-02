package ar.hombrosafio.compat;
import net.minecraft.tags.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
public record ToolMaterial(TagKey<Block> no, int usos, float velocidad, float dano, int encanto, TagKey<Item> repara) implements Tier {
    public int getUses() { return usos; } public float getSpeed() { return velocidad; } public float getAttackDamageBonus() { return dano; } public TagKey<Block> getIncorrectBlocksForDrops() { return no; } public int getEnchantmentValue() { return encanto; } public Ingredient getRepairIngredient() { return Ingredient.of(repara); } }
