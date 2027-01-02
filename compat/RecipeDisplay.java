package ar.hombrosafio.compat;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
/** Receta ya resuelta para el libro: casillas con sus opciones, resultado y estacion. */
public record RecipeDisplay(String kind, List<List<ItemStack>> slots, List<ItemStack> results, ItemStack station, int duration) {
    static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> L = ItemStack.OPTIONAL_LIST_STREAM_CODEC;
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeDisplay> STREAM_CODEC = StreamCodec.of((b, r) -> { b.writeUtf(r.kind); b.writeVarInt(r.slots.size()); for (List<ItemStack> l : r.slots) L.encode(b, l); L.encode(b, r.results); ItemStack.OPTIONAL_STREAM_CODEC.encode(b, r.station); b.writeVarInt(r.duration); },
        b -> { String k = b.readUtf(); int n = b.readVarInt(); List<List<ItemStack>> s = new ArrayList<>(); for (int i = 0; i < n; i++) s.add(L.decode(b)); return new RecipeDisplay(k, s, L.decode(b), ItemStack.OPTIONAL_STREAM_CODEC.decode(b), b.readVarInt()); });
    public static List<ItemStack> ops(Ingredient i) { return i.isEmpty() ? List.of() : List.of(i.getItems()); }
    static List<ItemStack> busca(java.util.function.Predicate<ItemStack> p) { List<ItemStack> l = new ArrayList<>(); for (Item i : BuiltInRegistries.ITEM) { ItemStack s = new ItemStack(i); if (!s.isEmpty() && p.test(s)) l.add(s); } return l; }
    public static List<RecipeDisplay> de(Recipe<?> r, Level l) {
        ItemStack res; try { res = r.getResultItem(l.registryAccess()); } catch (RuntimeException e) { return List.of(); }
        List<List<ItemStack>> s = new ArrayList<>(); String k; int t = 0; ItemStack est = r.getToastSymbol();
        if (r instanceof ShapedRecipe q) { k = "shaped"; for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) s.add(x < q.getWidth() && y < q.getHeight() ? ops(q.getIngredients().get(y * q.getWidth() + x)) : List.of()); }
        else if (r instanceof SmithingRecipe q) { k = "smithing"; s.add(busca(q::isTemplateIngredient)); s.add(busca(q::isBaseIngredient)); s.add(busca(q::isAdditionIngredient)); est = new ItemStack(Items.SMITHING_TABLE); }
        else if (r instanceof AbstractCookingRecipe q) { k = "furnace"; s.add(ops(q.getIngredients().get(0))); s.add(List.of(new ItemStack(Items.COAL))); t = q.getCookingTime(); }
        else if (r instanceof StonecutterRecipe q) { k = "stonecutter"; s.add(ops(q.getIngredients().get(0))); }
        else if (r instanceof CraftingRecipe q && !q.getIngredients().isEmpty()) { k = "shapeless"; for (Ingredient i : q.getIngredients()) s.add(ops(i)); while (s.size() < 9) s.add(List.of()); }
        else return List.of();
        return List.of(new RecipeDisplay(k, s, res.isEmpty() ? List.of() : List.of(res.copy()), est, t)); } }
