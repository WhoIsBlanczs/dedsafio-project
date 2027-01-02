package ar.hombrosafio;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.Recipe.CommonInfo;

public final class CompressorRecipe extends SingleItemRecipe {
   public static final MapCodec<CompressorRecipe> CODEC = RecordCodecBuilder.mapCodec(
      i -> i.group(
            CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
            Ingredient.CODEC.fieldOf("ingredient").forGetter(SingleItemRecipe::input),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CompressorRecipe::result),
            Codec.intRange(1, 4096).fieldOf("input_count").forGetter(r -> r.count),
            Codec.intRange(1, 30000).fieldOf("duration").forGetter(r -> r.duration),
            Codec.intRange(1, 4096).fieldOf("amber").forGetter(r -> r.amber)
         )
         .apply(i, (info, input, result, count, duration, amber) -> new CompressorRecipe(info, input, result, count, duration, amber))
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, CompressorRecipe> STREAM_CODEC = StreamCodec.composite(
      CommonInfo.STREAM_CODEC,
      r -> r.commonInfo,
      Ingredient.CONTENTS_STREAM_CODEC,
      SingleItemRecipe::input,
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
   public static final RecipeSerializer<CompressorRecipe> SERIALIZER = new RecipeSerializer(CODEC, STREAM_CODEC);
   public static final RecipeType<CompressorRecipe> TYPE = new RecipeType<CompressorRecipe>() {
      public String toString() {
         return "hombrosafio:compressing";
      }
   };
   final int count;
   final int duration;
   final int amber;

   public CompressorRecipe(CommonInfo info, Ingredient input, ItemStackTemplate result, int count, int duration, int amber) {
      super(info, input, result);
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
      return super.result();
   }

   public RecipeSerializer<CompressorRecipe> getSerializer() {
      return SERIALIZER;
   }

   public RecipeType<CompressorRecipe> getType() {
      return TYPE;
   }

   public RecipeBookCategory recipeBookCategory() {
      return RecipeBookCategories.CRAFTING_MISC;
   }

   public String group() {
      return "";
   }

   public boolean isSpecial() {
      return true;
   }
}
