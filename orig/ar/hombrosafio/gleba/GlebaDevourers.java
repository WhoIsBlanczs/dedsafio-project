package ar.hombrosafio.gleba;

import ar.hombrosafio.HombrosafioCommandAccess;
import ar.hombrosafio.space.Spaceflight;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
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
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.EntitySpawnReason;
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
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GlebaDevourers {
   public static EntityType<GlebaDevourer> TYPE;
   public static Item HEART;
   public static Item EGG;

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(DevourerGrabPayload.TYPE, DevourerGrabPayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(DevourerEscapePayload.TYPE, DevourerEscapePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(DevourerEscapePayload.TYPE, (packet, context) -> context.server().execute(() -> {
         if (context.player().getVehicle() instanceof GlebaDevourer boss) {
            boss.pressEscape(context.player(), packet);
         }
      }));
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("gleba_devourer"));
      TYPE = (EntityType<GlebaDevourer>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         Builder.of(GlebaDevourer::new, MobCategory.MONSTER).sized(3.6F, 3.7F).eyeHeight(3.15F).clientTrackingRange(12).updateInterval(2).build(key)
      );
      FabricDefaultAttributeRegistry.register(TYPE, GlebaDevourer.attributes());
      ResourceKey<Item> core = ResourceKey.create(Registries.ITEM, Spaceflight.id("gleba_heart"));
      HEART = (Item)Registry.register(BuiltInRegistries.ITEM, core, new Item(new Properties().setId(core).stacksTo(16).rarity(Rarity.EPIC).fireResistant()) {
         public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, display, tooltip, flag);
            tooltip.accept(Component.translatable("tooltip.hombrosafio.gleba_heart").withStyle(ChatFormatting.GRAY));
         }
      });
      ResourceKey<Item> egg = ResourceKey.create(Registries.ITEM, Spaceflight.id("gleba_devourer_spawn_egg"));
      EGG = (Item)Registry.register(BuiltInRegistries.ITEM, egg, new SpawnEggItem(new Properties().setId(egg).spawnEgg(TYPE)));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register((ModifyOutput)out -> out.accept(HEART));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyOutput)out -> out.accept(EGG));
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
               .requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)))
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
      GlebaDevourer boss = (GlebaDevourer)TYPE.create(level, EntitySpawnReason.COMMAND);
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
               "¡El Devorador de Gleba ha despertado! X: " + p.getX() + " Y: " + p.getY() + " Z: " + p.getZ() + " [" + level.dimension().identifier() + "]."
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
