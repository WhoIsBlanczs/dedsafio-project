package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

public final class Zombification {
   public static final int INFECTION_TICKS = 288000;
   public static final int PILL_TICKS = 288000;
   public static final int TOTEM_TICKS = 3600;
   public static Item PILL;
   public static Holder<MobEffect> EFFECT;
   private static final Map<UUID, Integer> REMAINING = new HashMap();
   private static Path file;
   private static boolean dirty;

   private Zombification() {
   }

   public static void register() {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "pildora_zombificacion"));
      PILL = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         key,
         new Zombification.Pill(
            new Properties()
               
               .rarity(Rarity.UNCOMMON)
               .stacksTo(16)
               .food(new Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build())
               .component(DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.2F).build())
         )
      );
      EFFECT = Registry.registerForHolder(
         BuiltInRegistries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath("hombrosafio", "zombificacion"), new Zombification.Effect()
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register((ModifyEntries)out -> out.accept(PILL));
      ServerLifecycleEvents.SERVER_STARTED.register(Zombification::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> save());
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         REMAINING.clear();
         file = null;
      });
      ServerTickEvents.END_SERVER_TICK.register(Zombification::tick);
      ServerLivingEntityEvents.AFTER_DAMAGE.register((AfterDamage)(entity, source, base, taken, blocked) -> {
         if (!blocked && taken > 0.0F && entity instanceof ServerPlayer p && RouletteDifficultyChanges.isRouletteZombie(source.getEntity())) {
            bitten(p);
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (entity instanceof ServerPlayer p && infected(p)) {
            REMAINING.put(p.getUUID(), 288000);
            dirty = true;
         }
      });
   }

   public static boolean active() {
      return RouletteDifficultyChanges.zombification();
   }

   public static boolean infected(ServerPlayer p) {
      return REMAINING.containsKey(p.getUUID());
   }

   public static int remaining(ServerPlayer p) {
      return (Integer)REMAINING.getOrDefault(p.getUUID(), -1);
   }

   public static void setRemaining(ServerPlayer p, int ticks) {
      REMAINING.put(p.getUUID(), Math.max(0, ticks));
      dirty = true;
      show(p);
   }

   static void cure(ServerPlayer p) {
      REMAINING.remove(p.getUUID());
      dirty = true;
      p.removeEffect(EFFECT);
   }

   static void bitten(ServerPlayer p) {
      if (active() && !infected(p) && counts(p)) {
         REMAINING.put(p.getUUID(), 288000);
         dirty = true;
         show(p);
         p.sendSystemMessage(
            Component.literal(
                  "☣ Un zombi te contagió la Zombificación. Es para siempre: tenés 4 horas antes de que te mate. Cada Píldora de Zombificación suma 4 horas."
               )
               .withStyle(ChatFormatting.DARK_GREEN)
         );
      }
   }

   private static boolean counts(ServerPlayer p) {
      return p.isAlive() && !p.isCreative() && !p.isSpectator() && AuthManager.getInstance().isAuthenticated(p);
   }

   static void tick(MinecraftServer server) {
      for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
         if (active() && infected(p)) {
            if (counts(p)) {
               int left = remaining(p) - 1;
               REMAINING.put(p.getUUID(), left);
               dirty = true;
               if (left <= 0) {
                  expire(p);
               } else {
                  show(p);
               }
            }
         } else if (p.hasEffect(EFFECT)) {
            p.removeEffect(EFFECT);
         }
      }

      if (dirty && server.getTickCount() % 600 == 0) {
         save();
      }
   }

   private static void show(ServerPlayer p) {
      int left = remaining(p);
      if (left > 0) {
         MobEffectInstance current = p.getEffect(EFFECT);
         if (current == null || Math.abs(current.getDuration() - left) > 40) {
            if (current != null) {
               p.removeEffect(EFFECT);
            }

            p.addEffect(new MobEffectInstance(EFFECT, left, 0, false, false, true));
         }
      }
   }

   private static void expire(ServerPlayer p) {
      REMAINING.put(p.getUUID(), 3600);
      dirty = true;
      p.removeEffect(EFFECT);
      Reference<DamageType> type = p.registryAccess()
         .lookupOrThrow(Registries.DAMAGE_TYPE)
         .getOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_zombification")));
      P.hurtServer(p, p.level(), new DamageSource(type), Float.MAX_VALUE);
      if (p.isAlive()) {
         show(p);
         p.sendSystemMessage(Component.literal("Un tótem frenó la Zombificación. Tenés 3 minutos para tomar una píldora.").withStyle(ChatFormatting.RED));
      }
   }

   static String clock(int ticks) {
      int s = ticks / 20;
      return String.format("%d:%02d:%02d", new Object[]{s / 3600, s / 60 % 60, s % 60});
   }

   private static void load(MinecraftServer server) {
      REMAINING.clear();
      file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/zombification-infected.json");

      try {
         if (Files.exists(file, new LinkOption[0])) {
            Map<String, Integer> saved = (Map<String, Integer>)new Gson()
               .fromJson(Files.readString(file), (new TypeToken<Map<String, Integer>>() {}).getType());
            if (saved != null) {
               saved.forEach((k, v) -> REMAINING.put(UUID.fromString(k), v));
            }
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo leer la zombificación", e);
      }
   }

   static void save() {
      if (file != null) {
         try {
            HashMap<String, Integer> out = new HashMap();
            REMAINING.forEach((k, v) -> out.put(k.toString(), v));
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path temp = file.resolveSibling("zombification-infected.json.tmp");
            Files.writeString(temp, new Gson().toJson(out), new OpenOption[0]);
            Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            dirty = false;
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar la zombificación", e);
         }
      }
   }

   private static final class Effect extends MobEffect {
      Effect() {
         super(MobEffectCategory.HARMFUL, 5143090);
      }
   }

   private static final class Pill extends Item {
      Pill(Properties properties) {
         super(properties);
      }

      public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
         if (!level.isClientSide() && entity instanceof ServerPlayer p && !Zombification.infected(p)) {
            P.sendOverlayMessage(p, Component.literal("No tenés Zombificación: la píldora no hace nada.").withStyle(ChatFormatting.GRAY));
            return stack;
         } else {
            ItemStack result = super.finishUsingItem(stack, level, entity);
            if (!level.isClientSide() && entity instanceof ServerPlayer p) {
               Zombification.setRemaining(p, Zombification.remaining(p) + 288000);
               P.sendOverlayMessage(p, 
                  Component.literal("Zombificación frenada: " + Zombification.clock(Zombification.remaining(p))).withStyle(ChatFormatting.GREEN)
               );
            }

            return result;
         }
      }
   }
}
