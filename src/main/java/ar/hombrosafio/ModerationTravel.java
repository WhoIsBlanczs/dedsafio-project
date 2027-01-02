package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.limbo.Limbo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class ModerationTravel {
   private static final String STICK_TAG = "HombrosafioModeratorReturn";

   private ModerationTravel() {
   }

   public static void register() {
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         boolean dirty = false;

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            PlayerState state = state(p);
            if (state.moderatorSpectatorPrevious != null) {
               if (!state.eliminated && !Gulag.managed(p) && p.isSpectator()) {
                  if (AuthManager.getInstance().isAuthenticated(p) && !ModerationTools.allowed(p)) {
                     p.setCamera(p);
                     p.setGameMode(GameType.SURVIVAL);
                     p.fallDistance = (float)(0.0);
                     state.moderatorSpectatorPrevious = null;
                     dirty = true;
                     audit(p, "espectador desactivado por pérdida de permisos");
                  }
               } else {
                  state.moderatorSpectatorPrevious = null;
                  dirty = true;
               }
            }
         }

         if (dirty) {
            persist();
         }
      });
   }

   private static void require(ServerPlayer p) {
      if (!ModerationTools.allowed(p)) {
         throw new IllegalStateException("Necesitás rango moderador u OP y una sesión iniciada.");
      }
   }

   private static PlayerState state(ServerPlayer p) {
      return Hombrosafio.instance().getPlayerState(p);
   }

   private static void persist() {
      Hombrosafio.instance().persist();
   }

   private static void audit(ServerPlayer p, String detail) {
      ModerationAudit.action(p.createCommandSourceStack(), detail);
   }

   private static void free(ServerPlayer p) {
      if (!p.isAlive() || state(p).eliminated || Gulag.managed(p) || Gulag.inMap(p.level())) {
         throw new IllegalStateException("No se puede usar este comando estando eliminado o participando en el gulag/evento.");
      }
   }

   public static void spectator(ServerPlayer p, boolean enabled) {
      require(p);
      free(p);
      if (enabled) {
         if (p.isSpectator()) {
            p.sendSystemMessage(Component.literal("Ya estás en modo espectador."));
            return;
         }

         ModeratorMode.stop(p, true, "modo espectador");
         String previous = state(p).moderatorSpectatorPrevious;
         state(p).moderatorSpectatorPrevious = p.gameMode.getGameModeForPlayer().getName();

         try {
            persist();
         } catch (RuntimeException e) {
            state(p).moderatorSpectatorPrevious = previous;
            throw e;
         }

         p.closeContainer();
         p.stopRiding();
         p.setGameMode(GameType.SPECTATOR);
      } else {
         if (!p.isSpectator()) {
            p.sendSystemMessage(Component.literal("No estás en modo espectador."));
            return;
         }

         String previous = state(p).moderatorSpectatorPrevious;
         GameType mode = previous == null ? GameType.SURVIVAL : GameType.byName(previous);
         if (mode == GameType.SPECTATOR) {
            mode = GameType.SURVIVAL;
         }

         p.setCamera(p);
         p.setGameMode(mode);
         state(p).moderatorSpectatorPrevious = null;
         persist();
      }

      p.fallDistance = (float)(0.0);
      audit(p, "espectador " + (enabled ? "activar" : "desactivar"));
      p.sendSystemMessage(
         Component.literal(enabled ? "Modo espectador activado." : "Modo espectador desactivado: " + p.gameMode.getGameModeForPlayer().getName() + ".")
      );
   }

   public static void mountain(ServerPlayer p) {
      require(p);
      free(p);
      Sanctuary sanctuary = Hombrosafio.instance().getSanctuary();
      ServerLevel level = p.level().getServer().overworld();
      if (sanctuary != null && sanctuary.near(level, sanctuary.heart().getX(), sanctuary.heart().getY(), sanctuary.heart().getZ())) {
         BlockPos preferred = sanctuary.arrival();

         for (int radius = 0; radius <= 8; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
               for (int dz = -radius; dz <= radius; dz++) {
                  if (Math.max(Math.abs(dx), Math.abs(dz)) == radius) {
                     for (int dy : new int[]{0, 1, -1, 2, -2}) {
                        BlockPos pos = preferred.offset(dx, dy, dz);
                        level.getChunkAt(pos);
                        if (Limbo.safe(level, pos)) {
                           move(p, level, new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5), 180.0F, 0.0F);
                           audit(p, "volver a la montana");
                           p.sendSystemMessage(Component.literal("Volviste a la montaña."));
                           return;
                        }
                     }
                  }
               }
            }
         }

         throw new IllegalStateException("La llegada a la montaña está obstruida.");
      } else {
         throw new IllegalStateException("La montaña todavía no está configurada.");
      }
   }

   private static void target(ServerPlayer actor, ServerPlayer target) {
      require(actor);
      free(actor);
      if (actor == target) {
         throw new IllegalArgumentException("Elegí a otro jugador.");
      }

      if (target.level().getServer().getPlayerList().getPlayer(target.getUUID()) == target && AuthManager.getInstance().isAuthenticated(target)) {
         free(target);
         if (target.isSpectator()) {
            throw new IllegalStateException("No se puede traer a un espectador.");
         }

         if (!ModeratorAccess.admin(actor.createCommandSourceStack())) {
            ModeratorAccess.protectTarget(actor.createCommandSourceStack(), P.nameAndId(target));
         }
      } else {
         throw new IllegalStateException("El jugador debe estar conectado y autenticado.");
      }
   }

   public static boolean pending(ServerPlayer p) {
      return state(p).moderatorReturn != null;
   }

   public static void bring(ServerPlayer actor, ServerPlayer target) {
      target(actor, target);
      if (pending(target)) {
         throw new IllegalStateException(target.getName().getString() + " ya tiene un retorno pendiente.");
      }

      Vec3 landing = actor.position();
      ServerLevel destinationLevel = ((net.minecraft.server.level.ServerLevel)actor.level());
      BlockPos feet = BlockPos.containing(landing);
      if (destinationLevel.getWorldBorder().isWithinBounds(feet)
         && destinationLevel.noCollision(target, target.getBoundingBox().move(landing.subtract(target.position())))) {
         ModerationTravel.ReturnPoint saved = ModerationTravel.ReturnPoint.of(target);
         state(target).moderatorReturn = saved;

         try {
            persist();
         } catch (RuntimeException e) {
            state(target).moderatorReturn = null;
            throw e;
         }

         try {
            move(target, (ServerLevel)actor.level(), actor.position(), actor.getYRot(), actor.getXRot());
         } catch (RuntimeException e) {
            state(target).moderatorReturn = null;
            persist();
            throw e;
         }

         audit(actor, "traer_retorno " + target.getName().getString() + " " + target.getUUID() + " desde " + saved);
         actor.sendSystemMessage(Component.literal("Trajiste a " + target.getName().getString() + ". Su posición de regreso quedó guardada."));
         target.sendSystemMessage(Component.literal("Un moderador te trajo. Tu posición de regreso quedó guardada."));
      } else {
         throw new IllegalStateException("Tu posición está obstruida: movete a un lugar libre antes de traer jugadores.");
      }
   }

   public static void clearReturn(ServerPlayer actor, UUID id, String name) {
      require(actor);
      PlayerState state = Hombrosafio.instance().findPlayerState(id);
      if (state != null && state.moderatorReturn != null) {
         ModerationTravel.ReturnPoint saved = state.moderatorReturn;
         state.moderatorReturn = null;

         try {
            persist();
         } catch (RuntimeException e) {
            state.moderatorReturn = saved;
            throw e;
         }

         audit(actor, "quitar_retorno " + name + " " + id + " (era " + saved + ")");
         actor.sendSystemMessage(Component.literal("Se quitó el retorno pendiente de " + name + "."));
      } else {
         throw new IllegalStateException(name + " no tiene un retorno pendiente.");
      }
   }

   public static void clearAllReturns(ServerPlayer actor) {
      require(actor);
      LinkedHashMap<PlayerState, ModerationTravel.ReturnPoint> cleared = new LinkedHashMap();

      for (PlayerState state : Hombrosafio.instance().allPlayerStates()) {
         if (state.moderatorReturn != null) {
            cleared.put(state, state.moderatorReturn);
            state.moderatorReturn = null;
         }
      }

      if (cleared.isEmpty()) {
         throw new IllegalStateException("No hay retornos pendientes.");
      }

      try {
         persist();
      } catch (RuntimeException e) {
         cleared.forEach((statex, saved) -> statex.moderatorReturn = saved);
         throw e;
      }

      audit(actor, "quitar_retorno todos (" + cleared.size() + ")");
      actor.sendSystemMessage(Component.literal("Se quitaron " + cleared.size() + " retornos pendientes."));
   }

   public static void bringRandom(ServerPlayer actor, int count) {
      require(actor);
      free(actor);
      if (count < 1) {
         throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
      }

      ArrayList<ServerPlayer> candidates = new ArrayList();

      for (ServerPlayer p : actor.level().getServer().getPlayerList().getPlayers()) {
         if (!pending(p)) {
            try {
               target(actor, p);
               candidates.add(p);
            } catch (IllegalArgumentException | IllegalStateException var6) {
            }
         }
      }

      if (count > candidates.size()) {
         throw new IllegalArgumentException("Solo hay " + candidates.size() + " jugadores disponibles sin retorno pendiente.");
      }

      Collections.shuffle(candidates);

      for (int i = 0; i < count; i++) {
         bring(actor, (ServerPlayer)candidates.get(i));
      }

      audit(actor, "traer_retorno aleatorios " + count);
   }

   public static ItemStack stick() {
      ItemStack stack = new ItemStack(Items.STICK);
      CompoundTag data = new CompoundTag();
      data.putBoolean("HombrosafioModeratorReturn", true);
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
      stack.set(DataComponents.CUSTOM_NAME, Component.literal("Palo de retorno").withStyle(ChatFormatting.AQUA));
      stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      stack.set(
         DataComponents.LORE,
         new ItemLore(
            List.of(Component.literal("Golpeá a un jugador para devolverlo a su posición guardada."), Component.literal("Uso exclusivo de moderadores y OP."))
         )
      );
      return stack;
   }

   public static boolean isStick(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return stack.is(Items.STICK) && data != null && P.getBooleanOr(data.copyTag(), "HombrosafioModeratorReturn", false);
   }

   public static void giveStick(ServerPlayer p) {
      require(p);
      free(p);
      if (!p.getInventory().add(stick())) {
         throw new IllegalStateException("Necesitás un espacio libre en el inventario.");
      }

      audit(p, "palo_retorno entregado");
      p.sendSystemMessage(Component.literal("Recibiste el palo de retorno."));
   }

   public static InteractionResult handleAttack(ServerPlayer actor, ServerPlayer target) {
      if (!isStick(actor.getMainHandItem())) {
         return InteractionResult.PASS;
      }

      try {
         returnPlayer(actor, target);
      } catch (IllegalArgumentException | IllegalStateException e) {
         actor.sendSystemMessage(Component.literal(e.getMessage()).withStyle(ChatFormatting.RED));
      }

      return InteractionResult.SUCCESS;
   }

   public static void returnPlayer(ServerPlayer actor, ServerPlayer target) {
      target(actor, target);
      ModerationTravel.ReturnPoint saved = state(target).moderatorReturn;
      if (saved == null) {
         throw new IllegalStateException("Ese jugador no tiene una posición de retorno guardada.");
      }

      if (!saved.finite()) {
         throw new IllegalStateException("La posición guardada no es válida.");
      }

      ServerLevel level = actor.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(saved.dimension())));
      if (level == null) {
         throw new IllegalStateException("La dimensión de regreso no está disponible. El retorno sigue guardado.");
      }

      Vec3 original = new Vec3(saved.x(), saved.y(), saved.z());
      Vec3 destination = safeReturn(target, level, original);
      if (destination == null) {
         throw new IllegalStateException(
            "No hay un regreso seguro cerca de "
               + saved.dimension()
               + " "
               + String.format(Locale.ROOT, "%.1f %.1f %.1f", new Object[]{saved.x(), saved.y(), saved.z()})
               + ". El retorno sigue guardado. Para rescatarlo: /mod montana y /mod traer "
               + target.getName().getString()
               + "."
         );
      }

      move(target, level, destination, saved.yaw(), saved.pitch());
      state(target).moderatorReturn = null;

      try {
         persist();
      } catch (RuntimeException e) {
         state(target).moderatorReturn = saved;
         throw e;
      }

      audit(actor, "devolver con palo " + target.getName().getString() + " " + target.getUUID() + " origen guardado=" + saved + " llegada=" + destination);
      actor.sendSystemMessage(Component.literal("Devolviste a " + target.getName().getString() + " a su posición original."));
      target.sendSystemMessage(Component.literal("Volviste a tu posición original."));
   }

   private static Vec3 safeReturn(ServerPlayer p, ServerLevel l, Vec3 original) {
      if (clearReturn(p, l, original)) {
         return original;
      }

      BlockPos center = BlockPos.containing(original);

      for (int radius = 0; radius <= 8; radius++) {
         for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6, 7, -7, 8, -8}) {
            for (int x = -radius; x <= radius; x++) {
               for (int z = -radius; z <= radius; z++) {
                  if (Math.max(Math.abs(x), Math.abs(z)) == radius) {
                     BlockPos pos = center.offset(x, dy, z);
                     if (pos.getY() >= P.getMinY(l) + 1 && !(pos.getY() + p.getBbHeight() > P.getMaxY(l) + 1) && l.getWorldBorder().isWithinBounds(pos)) {
                        l.getChunkAt(pos);
                        Vec3 candidate = Vec3.atBottomCenterOf(pos);
                        if (Limbo.safe(l, pos) && clearReturn(p, l, candidate)) {
                           return candidate;
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private static boolean clearReturn(ServerPlayer p, ServerLevel l, Vec3 destination) {
      BlockPos pos = BlockPos.containing(destination);
      if (l.getWorldBorder().isWithinBounds(pos) && !(destination.y < P.getMinY(l)) && !(destination.y + p.getBbHeight() > P.getMaxY(l) + 1)) {
         l.getChunkAt(pos);
         return l.getFluidState(pos).isEmpty()
            && l.getFluidState(pos.above()).isEmpty()
            && !l.getBlockState(pos).is(Blocks.FIRE)
            && !l.getBlockState(pos).is(Blocks.SOUL_FIRE)
            && l.noCollision(p, p.getBoundingBox().move(destination.subtract(p.position())));
      } else {
         return false;
      }
   }

   public static void teleportStaff(ServerPlayer p, ServerLevel level, Vec3 destination) {
      require(p);
      free(p);
      move(p, level, destination, p.getYRot(), 0.0F);
   }

   private static void move(ServerPlayer p, ServerLevel level, Vec3 destination, float yaw, float pitch) {
      p.closeContainer();
      p.stopRiding();
      p.setCamera(p);
      if (!P.teleportTo(p, level, destination.x, destination.y, destination.z, Set.of(), yaw, pitch, true)) {
         throw new IllegalStateException("No se pudo completar el teletransporte.");
      }

      ModerationIsland.release(p);
      p.setDeltaMovement(Vec3.ZERO);
      p.fallDistance = (float)(0.0);
   }

   public record ReturnPoint(String dimension, double x, double y, double z, float yaw, float pitch) {
      static ModerationTravel.ReturnPoint of(ServerPlayer p) {
         return new ModerationTravel.ReturnPoint(p.level().dimension().location().toString(), p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
      }

      boolean finite() {
         return Double.isFinite(this.x) && Double.isFinite(this.y) && Double.isFinite(this.z) && Float.isFinite(this.yaw) && Float.isFinite(this.pitch);
      }
   }
}
