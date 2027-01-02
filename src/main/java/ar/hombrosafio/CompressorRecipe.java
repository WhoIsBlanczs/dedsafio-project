package ar.hombrosafio;

import ar.hombrosafio.compat.ItemStackTemplate;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;

public final class CompressorRecipe extends SingleItemRecipe {
   public static final MapCodec<CompressorRecipe> CODEC = RecordCodecBuilder.mapCodec(
      i -> i.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(CompressorRecipe::input),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CompressorRecipe::result),
            Codec.intRange(1, 4096).fieldOf("input_count").forGetter(r -> r.count),
            Codec.intRange(1, 30000).fieldOf("duration").forGetter(r -> r.duration),
            Codec.intRange(1, 4096).fieldOf("amber").forGetter(r -> r.amber)
         )
         .apply(i, (input, result, count, duration, amber) -> new CompressorRecipe(input, result, count, duration, amber))
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, CompressorRecipe> STREAM_CODEC = StreamCodec.composite(
      Ingredient.CONTENTS_STREAM_CODEC,
      CompressorRecipe::input,
      ItemStackTemplate.STREAM_CODEC,
      CompressorRecipe::result,
      ByteBufCodecs.VAR_INT,
      r -> r.count,
      ByteBufCodecs.VAR_INT,
      r -> r.duration,
      ByteBufCodecs.VAR_INT,
      r -> r.amber,
      CompressorRecipe::new
   );
   public static final RecipeSerializer<CompressorRecipe> SERIALIZER = new ar.hombrosafio.compat.Serializador(CODEC, STREAM_CODEC);
   public static final RecipeType<CompressorRecipe> TYPE = new RecipeType<CompressorRecipe>() {
      public String toString() {
         return "hombrosafio:compressing";
      }
   };
   final int count;
   final int duration;
   final int amber;

   public CompressorRecipe(Ingredient input, ItemStackTemplate result, int count, int duration, int amber) {
      super(TYPE, SERIALIZER, "", input, result.create());
      this.count = count;
      this.duration = duration;
      this.amber = amber;
      if (duration < count || duration < amber) {
         throw new IllegalArgumentException("Compression duration must be at least input_count and amber");
      }
   }

   public int inputCount() {
      return this.count;
   }

   public int amberCost() {
      return this.amber;
   }

   public int durationTicks() {
      return this.duration;
   }

   public ItemStackTemplate result() {
      return new ItemStackTemplate(this.result);
   }

   public Ingredient input() {
      return this.ingredient;
   }

   public boolean matches(net.minecraft.world.item.crafting.SingleRecipeInput in, net.minecraft.world.level.Level level) {
      return this.ingredient.test(in.item());
   }

   public RecipeSerializer<CompressorRecipe> getSerializer() {
      return SERIALIZER;
   }

   public RecipeType<CompressorRecipe> getType() {
      return TYPE;
   }

   public String getGroup() {
      return "";
   }

   public boolean isSpecial() {
      return true;
   }
}
