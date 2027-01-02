package ar.hombrosafio;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents.ModifyCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class ItemNameColors {
   public static void register() {
      DefaultItemComponentEvents.MODIFY
         .register((ModifyCallback)context -> context.modify(item -> isModItem(BuiltInRegistries.ITEM.getKey(item)), (builder, registries, item) -> {
            Component name = (Component)builder.build().get(DataComponents.ITEM_NAME);
            if (name == null) {
               name = Component.translatable(item.getDescriptionId());
            }

            if (name.getStyle().getColor() == null || name.getStyle().getColor().getValue() == 16777215) {
               builder.set(DataComponents.ITEM_NAME, name.copy().withStyle(style -> style.withColor(color(BuiltInRegistries.ITEM.getKey(item)))));
            }
         }));
   }

   public static boolean isModItem(ResourceLocation id) {
      return id.getNamespace().equals("hombrosafio") || id.getNamespace().equals("hombroafio");
   }

   public static int color(ResourceLocation id) {
      String p = id.getPath();

      return switch (p) {
         case "calcium" -> 15986918;
         case "token_hombro" -> 16762161;
         case "compressed_crystal", "fang_sword" -> 3659183;
         case "fossil_core" -> 16037441;
         case "gleba_heart" -> 15027308;
         case "bone_necklace" -> 15057276;
         case "large_scale" -> 7716215;
         case "primitive_fiber" -> 13160083;
         case "pale_crystal" -> 10805181;
         case "amber", "amber_block", "amber_ore", "amber_sword", "casino_token", "corazon_dorado", "totem_hieron_gollem", "totem_yunque" -> 16759637;
         case "casino_token_blue" -> 5614335;
         case "casino_token_green", "cristal_verde", "totem_glebanoide" -> 5627255;
         case "casino_token_red", "corazon_rojo" -> 16737894;
         case "ender_bag", "corazon_morado", "totem_limbo" -> 12290286;
         case "totem_eon" -> 8969727;
         case "totem_nutria", "primitive_bag", "cuchara" -> 15254407;
         case "tenedor", "compressor" -> 7855581;
         default -> p.contains("upgrade_template")
            ? 12618480
            : (
               p.startsWith("jungle_")
                  ? 4643237
                  : (
                     p.contains("sulfur")
                        ? 15387746
                        : (
                           p.contains("dappled")
                              ? 12175227
                              : (
                                 p.endsWith("spawn_egg")
                                    ? 11584399
                                    : (
                                       p.contains("fruit")
                                             || p.contains("melon")
                                             || p.contains("berry")
                                             || p.contains("seeds")
                                             || p.contains("leaves")
                                             || p.contains("grass")
                                          ? 8767340
                                          : (
                                             !p.contains("safe") && !p.contains("machine") && !p.contains("comerciante") && !p.contains("protection")
                                                ? (
                                                   !p.contains("tooth") && !p.contains("claw") && !p.contains("plumage") && !p.contains("cloth")
                                                      ? 9550285
                                                      : 14075291
                                                )
                                                : 7327698
                                          )
                                    )
                              )
                        )
                  )
            );
      };
   }

   private ItemNameColors() {
   }
}
