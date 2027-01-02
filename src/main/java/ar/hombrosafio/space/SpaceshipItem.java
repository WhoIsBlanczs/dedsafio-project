package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.TooltipDisplay;
import ar.hombrosafio.SpawnProtection;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class SpaceshipItem extends Item {
   public SpaceshipItem(Properties p) {
      super(p);
   }

   public static Component ownerDescription(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      String name = data == null ? "" : P.getStringOr(data.copyTag(), "ShipOwnerName", "");
      return Component.literal("Dueño original: " + (name.isBlank() ? "desconocido" : name))
         .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
      super.appendHoverText(stack, context, tooltip$, flag);
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data != null && !P.getStringOr(data.copyTag(), "ShipOwnerName", "").isBlank()) {
         ItemLore lore = (ItemLore)stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
         if (lore.lines().stream().noneMatch(line -> line.getString().startsWith("Dueño original: "))) {
            tooltip.accept(ownerDescription(stack));
         }
      }
   }

   public InteractionResult useOn(UseOnContext c) {
      Level l = c.getLevel();
      BlockState s = l.getBlockState(c.getClickedPos());
      if (RedPlanetWorld.is(l)) {
         return this.placeOnGleba(c);
      }

      if (!s.is(Spaceflight.PAD)) {
         return InteractionResult.PASS;
      }

      if (l.isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (c.getPlayer() instanceof ServerPlayer p && Spaceflight.auth(p)) {
         BlockPos base = LaunchPad.center(c.getClickedPos(), s);
         if (LaunchPad.intact(l, base)
            && !LaunchPad.occupied(l, base)
            && l.getWorldBorder().isWithinBounds(base)
            && (!SpawnProtection.isSpawnArea(l, base) || SpawnProtection.canBuildAtSpawn(p))) {
            AABB clearance = new AABB(base.getX() - 2.05, base.getY() + 0.13, base.getZ() - 2.05, base.getX() + 3.05, base.getY() + 5.7, base.getZ() + 3.05);
            if (!l.noCollision(clearance)) {
               P.sendOverlayMessage(p, Component.literal("Dejá libre el espacio sobre la plataforma."));
               return InteractionResult.FAIL;
            }

            Spaceship ship = new Spaceship(Spaceflight.SHIP, l);
            ship.setPos(base.getX() + 0.5, base.getY() + 0.125, base.getZ() + 0.5);
            ship.setYRot(p.getYRot());
            ship.home(base);
            ship.provenance(p, c.getItemInHand());
            ship.color(((DyedItemColor)c.getItemInHand().getOrDefault(DataComponents.DYED_COLOR, new DyedItemColor(15330793, true))).rgb());
            CustomData data = (CustomData)c.getItemInHand().get(DataComponents.CUSTOM_DATA);
            if (data != null) {
               CompoundTag tag = data.copyTag();
               ship.fuel(Spaceship.savedFuel(P.getIntOr(tag, "Fuel", P.getBooleanOr(tag, "Fueled", false) ? 1 : 0), P.getIntOr(tag, "FuelVersion", 0)));
            }

            if (!l.addFreshEntity(ship)) {
               return InteractionResult.FAIL;
            }

            ShipAudit.record(p, ship, "place", ship.getPickResult());
            if (!p.isCreative()) {
               c.getItemInHand().shrink(1);
            }

            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.FAIL;
      }
   }

   private InteractionResult placeOnGleba(UseOnContext c) {
      Level l = c.getLevel();
      BlockState state = l.getBlockState(c.getClickedPos());
      if (c.getClickedFace() == Direction.UP && (state.is(GlebaContent.LANDING_DECK) || state.is(GlebaContent.LANDING_FRAME))) {
         if (l.isClientSide()) {
            return InteractionResult.SUCCESS;
         }

         if (c.getPlayer() instanceof ServerPlayer p && Spaceflight.auth(p)) {
            CustomData data = (CustomData)c.getItemInHand().get(DataComponents.CUSTOM_DATA);
            CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
            if (!tag.contains("ReturnHome")) {
               P.sendOverlayMessage(p, Component.literal("Esta nave no tiene guardada una plataforma de regreso al Overworld."));
               return InteractionResult.FAIL;
            }

            ServerLevel level = (ServerLevel)l;
            Spaceship ship = new Spaceship(Spaceflight.SHIP, l);
            GlebaLandingPlatform platform = GlebaLandingPlatform.get(level);
            BlockPos site = platform.reserveAt(level, ship.getUUID(), c.getClickedPos());
            if (site == null) {
               P.sendOverlayMessage(p, Component.literal("Elegí una bahía metálica libre y con espacio para la nave."));
               return InteractionResult.FAIL;
            }

            ship.placeOnGleba(BlockPos.of(P.getLongOr(tag, "ReturnHome", 0L)), site);
            ship.provenance(p, c.getItemInHand());
            ship.setYRot(p.getYRot());
            ship.color(((DyedItemColor)c.getItemInHand().getOrDefault(DataComponents.DYED_COLOR, new DyedItemColor(15330793, true))).rgb());
            ship.fuel(Spaceship.savedFuel(P.getIntOr(tag, "Fuel", P.getBooleanOr(tag, "Fueled", false) ? 1 : 0), P.getIntOr(tag, "FuelVersion", 0)));
            if (!l.addFreshEntity(ship)) {
               platform.release(ship.getUUID());
               return InteractionResult.FAIL;
            }

            ShipAudit.record(p, ship, "place", ship.getPickResult());
            if (!p.isCreative()) {
               c.getItemInHand().shrink(1);
            }

            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.FAIL;
      }
   }
}
