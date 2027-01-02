package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Prediction;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

public final class QueenAttacks {
   public static final int ESCAPE_PRESSES = 30;
   public static final int PULL_TICKS = 600;
   public static final double PULL_SPEED = 0.05;
   private static final Map<UUID, QueenAttacks.Pull> PULLS = new ConcurrentHashMap();

   public static void register() {
      for (QueenAttacks.Attack attack : QueenAttacks.Attack.values()) {
         ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, JurassicContent.id(attack.itemId()));
         QueenAttacks.ControlItem item = (QueenAttacks.ControlItem)Registry.register(
            BuiltInRegistries.ITEM, key, new QueenAttacks.ControlItem(new Properties().stacksTo(1), attack)
         );
         JurassicContent.ITEMS.put(attack.itemId(), item);
      }

      PayloadTypeRegistry.playS2C().register(QueenPullPayload.TYPE, QueenPullPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(QueenEscapePayload.TYPE, QueenEscapePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(QueenEscapePayload.TYPE, (p, c) -> c.server().execute(() -> press(c.player(), p)));
      ServerTickEvents.END_SERVER_TICK
         .register(
            (EndTick)server -> {
               for (Entry<UUID, QueenAttacks.Pull> entry : List.copyOf(PULLS.entrySet())) {
                  ServerPlayer p = server.getPlayerList().getPlayer((UUID)entry.getKey());
                  QueenAttacks.Pull state = (QueenAttacks.Pull)entry.getValue();
                  if (p == null) {
                     PULLS.remove(entry.getKey());
                  } else if (!p.isAlive()
                     || p.isCreative()
                     || p.isSpectator()
                     || !state.queen.isAlive()
                     || state.queen.isRemoved()
                     || p.level() != state.queen.level()
                     || p.distanceToSqr(state.queen) > 9025.0
                     || p.level().getGameTime() >= state.until) {
                     release(p);
                  } else if (server.getTickCount() % 20 == 0) {
                     send(p, state, true);
                  }
               }
            }
         );
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, s) -> PULLS.remove(h.player.getUUID()));
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> PULLS.clear());
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("reina").requires(ModeratorAccess::admin))
                  .then(
                     Commands.literal("herramientas")
                        .executes(
                           c -> {
                              ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                              for (QueenAttacks.Attack attackx : QueenAttacks.Attack.values()) {
                                 P.placeItemBackInInventory(player.getInventory(), new ItemStack(JurassicContent.item(attackx.itemId())), Prediction.SERVER_ONLY);
                              }

                              ((CommandSourceStack)c.getSource())
                                 .sendSuccess(
                                    () -> Component.literal("Recibiste los seis controles de la Reina. Click derecho para activar cada ataque."), false
                                 );
                              return 1;
                           }
                        )
                  )
            )
         );
   }

   public static CarnivorousQueen find(ServerPlayer p) {
      return (CarnivorousQueen)p.level()
         .getEntitiesOfClass(CarnivorousQueen.class, p.getBoundingBox().inflate(120.0), q -> q.isAlive() && !q.isRemoved())
         .stream()
         .min(Comparator.comparingDouble(p::distanceToSqr))
         .orElse(null);
   }

   public static boolean activate(ServerPlayer p, QueenAttacks.Attack attack) {
      if (!ModeratorAccess.isAdmin(p)) {
         p.sendSystemMessage(Component.literal("Solo un administrador u OP autenticado puede controlar la Reina."), true);
         return false;
      } else {
         CarnivorousQueen queen = find(p);
         if (queen == null) {
            p.sendSystemMessage(Component.literal("No hay una Reina activa a menos de 120 bloques."), true);
            return false;
         } else {
            queen.perform(attack);
            p.sendSystemMessage(Component.literal("Reina: " + attack.label), true);
            LoggerFactory.getLogger("QueenControls")
               .info("{} activó {} con Reina {} en {}", new Object[]{P.name(p.getGameProfile()), attack.id, queen.getUUID(), p.level().dimension().location()});
            return true;
         }
      }
   }

   public static boolean pulling(ServerPlayer p) {
      return PULLS.containsKey(p.getUUID());
   }

   public static Vec3 pullVector(ServerPlayer p) {
      QueenAttacks.Pull s = (QueenAttacks.Pull)PULLS.get(p.getUUID());
      if (s != null && s.queen.level() == p.level() && s.queen.isAlive()) {
         Vec3 d = s.queen.position().subtract(p.position()).multiply(1.0, 0.0, 1.0);
         return d.lengthSqr() < 0.01 ? Vec3.ZERO : d.normalize().scale(0.05);
      } else {
         return Vec3.ZERO;
      }
   }

   public static QueenPullPayload view(ServerPlayer p) {
      QueenAttacks.Pull s = (QueenAttacks.Pull)PULLS.get(p.getUUID());
      return s == null ? null : new QueenPullPayload(s.session, s.presses, true, s.queen.position(), s.required);
   }

   public static void pull(CarnivorousQueen queen) {
      pull(queen, queen.participants());
   }

   public static void pull(LivingEntity queen, List<ServerPlayer> targets) {
      for (ServerPlayer p : targets) {
         QueenAttacks.Pull old = (QueenAttacks.Pull)PULLS.get(p.getUUID());
         if (old == null || old.queen != queen) {
            QueenAttacks.Pull state = new QueenAttacks.Pull(queen);
            PULLS.put(p.getUUID(), state);
            p.stopRiding();
            send(p, state, true);
         }
      }
   }

   public static void press(ServerPlayer p, QueenEscapePayload packet) {
      QueenAttacks.Pull s = (QueenAttacks.Pull)PULLS.get(p.getUUID());
      if (s != null && s.session.equals(packet.session()) && AuthManager.getInstance().isAuthenticated(p)) {
         if (packet.sequence() > s.sequence) {
            s.sequence = packet.sequence();
            if (!packet.down()) {
               s.held = false;
            } else if (!s.held) {
               s.held = true;
               long tick = p.level().getGameTime();
               if (tick > s.lastPress) {
                  s.lastPress = tick;
                  if (++s.presses >= s.required) {
                     release(p);
                  } else {
                     send(p, s, true);
                  }
               }
            }
         }
      }
   }

   private static void send(ServerPlayer p, QueenAttacks.Pull s, boolean active) {
      if (ServerPlayNetworking.canSend(p, QueenPullPayload.TYPE)) {
         ServerPlayNetworking.send(p, new QueenPullPayload(s.session, s.presses, active, s.queen.position(), s.required));
      }
   }

   public static void release(ServerPlayer p) {
      QueenAttacks.Pull s = (QueenAttacks.Pull)PULLS.remove(p.getUUID());
      if (s != null) {
         send(p, s, false);
      }
   }

   public static void cleanup(UUID owner) {
      for (Entry<UUID, QueenAttacks.Pull> e : List.copyOf(PULLS.entrySet())) {
         if (((QueenAttacks.Pull)e.getValue()).queen.getUUID().equals(owner)) {
            ServerPlayer p = ((QueenAttacks.Pull)e.getValue()).queen.level().getServer().getPlayerList().getPlayer((UUID)e.getKey());
            if (p != null) {
               release(p);
            } else {
               PULLS.remove(e.getKey());
            }
         }
      }
   }

   public enum Attack {
      SEEDS("semillas", "Semillas explosivas"),
      SHOCKWAVE("onda", "Onda expansiva"),
      SUMMON("invocacion", "Invocación"),
      PULL("atraccion", "Atracción"),
      VINES("lianas", "Lianas"),
      BULBS("bulbos", "Bulbos regeneradores");

      public final String id;
      public final String label;

      Attack(String id, String label) {
         this.id = id;
         this.label = label;
      }

      public String itemId() {
         return "queen_control_" + this.id;
      }
   }

   private static final class ControlItem extends Item {
      final QueenAttacks.Attack attack;

      ControlItem(Properties p, QueenAttacks.Attack attack) {
         super(p);
         this.attack = attack;
      }public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level l, Player p, InteractionHand hand) {
      return ar.hombrosafio.compat.P.usar(this.use26(l, p, hand), p, hand);
   }

   public InteractionResult use26(Level l, Player p, InteractionHand hand) {
         if (p instanceof ServerPlayer serverPlayer) {
            QueenAttacks.activate(serverPlayer, this.attack);
         }

         return InteractionResult.SUCCESS;
      }

      public InteractionResult useOn(UseOnContext c) {
         if (c.getPlayer() instanceof ServerPlayer p) {
            QueenAttacks.activate(p, this.attack);
         }

         return InteractionResult.SUCCESS;
      }
   }

   private static final class Pull {
      final LivingEntity queen;
      final UUID session = UUID.randomUUID();
      final long until;
      final int required;
      int presses;
      int sequence;
      long lastPress = Long.MIN_VALUE;
      boolean held;

      Pull(LivingEntity queen) {
         this.queen = queen;
         this.required = QueenSettings.presses();
         this.until = queen.level().getGameTime() + Math.max(600L, this.required * 40L);
      }
   }
}
