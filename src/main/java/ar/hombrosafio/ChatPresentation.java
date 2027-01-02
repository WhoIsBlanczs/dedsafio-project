package ar.hombrosafio;

import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class ChatPresentation {
   public static final TextColor PLAYER_NAME_COLOR = TextColor.fromRgb(4641173);
   public static final TextColor SPECIAL_NAME_COLOR = TextColor.fromRgb(16751908);
   public static final Resource SPECIAL_NAME_FONT = new Resource(ResourceLocation.fromNamespaceAndPath("hombrosafio", "special_chat_name"));
   public static final TextColor ADMIN_TAG_COLOR = TextColor.fromLegacyFormat(ChatFormatting.RED);
   public static final Component ADMIN_TAG = Component.literal("[Admin] ")
      .withStyle(
         s -> s.withColor(ADMIN_TAG_COLOR)
            .withBold(true)
            .withFont(FontDescription.DEFAULT)
            .withHoverEvent(new ShowText(Component.literal("Rango: Administrador").withStyle(ChatFormatting.RED)))
      );

   public static TextColor nameColor(String name, boolean admin) {
      return "hombro".equalsIgnoreCase(name) ? SPECIAL_NAME_COLOR : (admin ? ADMIN_TAG_COLOR : PLAYER_NAME_COLOR);
   }

   private ChatPresentation() {
   }

   public static boolean hasAdminPrefix(Component component) {
      return component == null ? false : component.getString().startsWith("[Admin]");
   }

   public static boolean isAdmin(Player player) {
      return ModeratorAccess.isAdmin(player);
   }

   public static MutableComponent recolor(Component original, TextColor color) {
      MutableComponent result;
      if (original.getContents() instanceof TranslatableContents translated) {
         Object[] args = Arrays.stream(translated.getArgs()).map(arg -> arg instanceof Component child ? recolor(child, color) : arg).toArray();
         result = Component.translatableWithFallback(translated.getKey(), translated.getFallback(), args);
      } else {
         result = original.plainCopy();
      }

      result.setStyle(original.getStyle().withColor(color));
      original.getSiblings().forEach(child -> result.append(recolor(child, color)));
      return result;
   }

   public static MutableComponent recolor(Component original, ChatFormatting color) {
      return recolor(original, TextColor.fromLegacyFormat(color));
   }

   public static Component plainPlayerName(Player player) {
      String name = player.getName().getString();
      Style style = player.getDisplayName().getStyle().withColor(nameColor(name, isAdmin(player))).withBold(false);
      if ("hombro".equalsIgnoreCase(name)) {
         style = style.withFont(SPECIAL_NAME_FONT);
      }

      return Component.literal(name).setStyle(style);
   }

   public static Component playerName(Player player) {
      Component baseName = plainPlayerName(player);
      if (isAdmin(player) && !"hombro".equalsIgnoreCase(player.getName().getString())) {
         Component tag = ADMIN_TAG.copy().withStyle(s -> s.withClickEvent(baseName.getStyle().getClickEvent()));
         return Component.empty().setStyle(baseName.getStyle()).append(tag).append(baseName);
      } else {
         return baseName;
      }
   }

   public static void totemConsumed(ServerPlayer player, ItemStack consumed) {
      Component item = (Component)(consumed.is(CustomTotems.NUTRIA)
         ? Component.translatable("message.hombrosafio.nutritotem")
         : consumed.getItem().getName(new ItemStack(consumed.getItem())));
      Component message = Component.translatable("message.hombrosafio.totem_consumed", new Object[]{plainPlayerName(player), item})
         .withStyle(ChatFormatting.GOLD);
      player.level().getServer().getPlayerList().broadcastSystemMessage(message, false);
   }

   public static void broadcastRevival(MinecraftServer server, String targetName, String actorName) {
      if (server != null) {
         Component message = Component.literal(targetName + " fue revivido por " + actorName).withStyle(ChatFormatting.AQUA);
         server.getPlayerList().broadcastSystemMessage(message, false);
      }
   }
}
