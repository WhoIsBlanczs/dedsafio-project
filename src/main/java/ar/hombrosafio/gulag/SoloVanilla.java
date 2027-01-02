package ar.hombrosafio.gulag;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class SoloVanilla {
   private static final Set<String> FUERA = Set.of(
      new String[]{
         "command_block",
         "chain_command_block",
         "repeating_command_block",
         "command_block_minecart",
         "structure_block",
         "structure_void",
         "jigsaw",
         "barrier",
         "debug_stick",
         "light",
         "test_block",
         "test_instance_block",
         "knowledge_book",
         "air"
      }
   );

   private SoloVanilla() {
   }

   static boolean sirve(Item var0) {
      if (var0 == Items.AIR) {
         return false;
      }

      ResourceLocation var1 = BuiltInRegistries.ITEM.getKey(var0);
      return var1 != null && "minecraft".equals(var1.getNamespace()) && !FUERA.contains(var1.getPath());
   }
}
