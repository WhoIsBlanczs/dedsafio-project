package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.TooltipDisplay;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.HombrosafioCommandAccess;
import ar.hombrosafio.space.Spaceflight;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GlebaDevourers {
   public static EntityType<GlebaDevourer> TYPE;
   public static Item HEART;
   public static Item EGG;

   public static void register() {
      PayloadTypeRegistry.playS2C().register(DevourerGrabPayload.TYPE, DevourerGrabPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(DevourerEscapePayload.TYPE, DevourerEscapePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(DevourerEscapePayload.TYPE, (packet, context) -> context.server().execute(() -> {
         if (context.player().getVehicle() instanceof GlebaDevourer boss) {
            boss.pressEscape(context.player(), packet);
         }
      }));
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("gleba_devourer"));
      TYPE = (EntityType<GlebaDevourer>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(Builder.of(GlebaDevourer::new, MobCategory.MONSTER).sized(3.6F, 3.7F).eyeHeight(3.15F).clientTrackingRange(12).updateInterval(2), key)
      );
      FabricDefaultAttributeRegistry.register(TYPE, GlebaDevourer.attributes());
      ResourceKey<Item> core = ResourceKey.create(Registries.ITEM, Spaceflight.id("gleba_heart"));
      HEART = (Item)Registry.register(BuiltInRegistries.ITEM, core, new Item(new Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()) {
         public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
            super.appendHoverText(stack, context, tooltip$, flag);
            tooltip.accept(Component.translatable("tooltip.hombrosafio.gleba_heart").withStyle(ChatFormatting.GRAY));
         }
      });
      ResourceKey<Item> egg = ResourceKey.create(Registries.ITEM, Spaceflight.id("gleba_devourer_spawn_egg"));
      EGG = (Item)Registry.register(BuiltInRegistries.ITEM, egg, new SpawnEggItem(TYPE, 0xFFFFFF, 0xFFFFFF, new Properties()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> out.accept(HEART));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)out -> out.accept(EGG));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
         if (handler.player.getVehicle() instanceof GlebaDevourer boss) {
            boss.releaseGrab();
         }
      });
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, access, environment) -> {
         dispatcher.register(command());
         dispatcher.register((LiteralArgumentBuilder)HombrosafioCommandAccess.root().then(HombrosafioCommandAccess.admin().then(command())));
      });
   }

   private static LiteralArgumentBuilder<CommandSourceStack> command() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("devorador_gleba")
               .requires(s -> P.permissions(s).hasPermission(Permissions.COMMANDS_GAMEMASTER)))
            .executes(
               c -> summon(
                  (CommandSourceStack)c.getSource(),
                  ((CommandSourceStack)c.getSource())
                     .getPosition()
                     .add(
                        ((CommandSourceStack)c.getSource()).getEntity() == null
                           ? Vec3.ZERO
                           : Vec3.directionFromRotation(0.0F, ((CommandSourceStack)c.getSource()).getRotation().y).scale(7.0)
                     )
               )
            ))
         .then(Commands.argument("pos", Vec3Argument.vec3()).executes(c -> summon((CommandSourceStack)c.getSource(), Vec3Argument.getVec3(c, "pos"))));
   }

   private static int summon(CommandSourceStack source, Vec3 pos) {
      ServerLevel level = source.getLevel();
      GlebaDevourer boss = (GlebaDevourer)ar.hombrosafio.compat.P.create(TYPE, level, EntitySpawnReason.COMMAND);
      if (boss == null) {
         return 0;
      }

      boss.setPos(pos);
      AABB box = boss.getBoundingBox();

      for (BlockPos block : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
         if (!level.hasChunkAt(block) || level.isOutsideBuildHeight(block) || !level.getWorldBorder().isWithinBounds(block)) {
            boss.discard();
            source.sendFailure(Component.literal("Elegí una zona cargada dentro del mundo."));
            return 0;
         }
      }

      if (!level.noCollision(boss, box)) {
         boss.discard();
         source.sendFailure(Component.literal("El Devorador necesita un espacio libre de 4 × 4 × 4 bloques."));
         return 0;
      } else if (level.addFreshEntity(boss) && !boss.isRemoved()) {
         BlockPos p = BlockPos.containing(pos);
         MutableComponent message = Component.literal(
               "¡El Devorador de Gleba ha despertado! X: " + p.getX() + " Y: " + p.getY() + " Z: " + p.getZ() + " [" + level.dimension().location() + "]."
            )
            .withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD});
         level.getServer().getPlayerList().broadcastSystemMessage(message, false);
         level.getServer().sendSystemMessage(message);
         return 1;
      } else {
         boss.discard();
         source.sendFailure(Component.literal("No se pudo invocar al Devorador en esta zona."));
         return 0;
      }
   }

   private GlebaDevourers() {
   }
}
