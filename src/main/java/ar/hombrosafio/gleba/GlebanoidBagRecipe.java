package ar.hombrosafio.gleba;

import ar.hombrosafio.PrimitiveBags;
import ar.hombrosafio.space.Spaceflight;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

public final class GlebanoidBagRecipe implements CraftingRecipe {
   public static final RecipeSerializer<GlebanoidBagRecipe> SERIALIZER = new ar.hombrosafio.compat.Serializador(
      RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(GlebanoidBagRecipe::new, r -> r.recipe), RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(GlebanoidBagRecipe::new, r -> r.recipe)
   );
   private final ShapelessRecipe recipe;

   private GlebanoidBagRecipe(ShapelessRecipe recipe) {
      this.recipe = recipe;
   }

   public static void register() {
      Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Spaceflight.id("glebanoid_bag_upgrade"), SERIALIZER);
   }

   public boolean matches(CraftingInput input, Level level) {
      return this.recipe.matches(input, level);
   }

   public ItemStack assemble(CraftingInput input, net.minecraft.core.HolderLookup.Provider lookup) {
      ItemStack result = this.recipe.assemble(input, lookup);

      for (int i = 0; i < input.size(); i++) {
         if (input.getItem(i).is(PrimitiveBags.ITEM)) {
            return input.getItem(i).transmuteCopy(result.getItem(), result.getCount());
         }
      }

      return ItemStack.EMPTY;
   }

   public RecipeSerializer<GlebanoidBagRecipe> getSerializer() {
      return SERIALIZER;
   }

   public CraftingBookCategory category() {
      return this.recipe.category();
   }

   public boolean showNotification() {
      return this.recipe.showNotification();
   }

   public String getGroup() {
      return this.recipe.getGroup();
   }

   public boolean canCraftInDimensions(int width, int height) {
      return this.recipe.canCraftInDimensions(width, height);
   }

   public ItemStack getResultItem(net.minecraft.core.HolderLookup.Provider lookup) {
      return this.recipe.getResultItem(lookup);
   }

   public net.minecraft.core.NonNullList<net.minecraft.world.item.crafting.Ingredient> getIngredients() {
      return this.recipe.getIngredients();
   }
}
