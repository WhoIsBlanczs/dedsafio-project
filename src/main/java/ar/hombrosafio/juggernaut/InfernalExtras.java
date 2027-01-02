package ar.hombrosafio.juggernaut;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import java.util.ArrayDeque;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class InfernalExtras implements ModInitializer {
   private static final String MARCA = "mico_bastion_revisado";
   private static final float PROB_POR_BRUTO = 0.12F;
   private static final ArrayDeque<Object[]> PENDIENTES = new ArrayDeque();
   private static final String LISTA = "armadura_infernal_stats_v1";
   private static final String[] PIEZAS = new String[]{"helmet", "chestplate", "leggings", "boots"};
   private static final int[] ARMADURA = new int[]{5, 10, 8, 5};
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   private static Item item(String var0) {
      try {
         Item var1 = (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.parse(var0));
         return var1 != null && var1 != Items.AIR ? var1 : null;
      } catch (Throwable var2) {
         return null;
      }
   }

   private static String tipo(Entity var0) {
      try {
         return BuiltInRegistries.ENTITY_TYPE.getKey(var0.getType()).toString();
      } catch (Throwable var2) {
         return "";
      }
   }

   public void onInitialize() {
      ServerLivingEntityEvents.AFTER_DEATH.register(InfernalExtras::alMorir);
      ServerLivingEntityEvents.ALLOW_DAMAGE.register(InfernalExtras::permitirDanio);
      ServerEntityEvents.ENTITY_LOAD.register((e, l) -> alCargar(e, l, EntitySpawnReason.NATURAL, false));
      ServerTickEvents.END_SERVER_TICK.register(InfernalExtras::alTick);
   }

   private static void alMorir(LivingEntity var0, DamageSource var1) {
      try {
         if (!(var0.level() instanceof ServerLevel var2)) {
            return;
         }

         if (!(var1.getEntity() instanceof Player)) {
            return;
         }

         String var12 = tipo(var0);
         float var4;
         byte var5;
         byte var6;
         switch (var12) {
            case "hombrosafio:piglin_juggernaut":
               var4 = 0.5F;
               var5 = 1;
               var6 = 5;
               break;
            case "minecraft:hoglin":
               var4 = 0.1F;
               var5 = 1;
               var6 = 5;
               break;
            case "minecraft:piglin_brute":
               var4 = 0.05F;
               var5 = 1;
               var6 = 3;
               break;
            case "minecraft:piglin":
               var4 = 0.01F;
               var5 = 1;
               var6 = 1;
               break;
            default:
               return;
         }

         RandomSource var13 = var2.getRandom();
         if (var13.nextFloat() >= var4) {
            return;
         }

         Item var14 = item("modminds:cuerno_de_infernal_bull");
         if (var14 == null) {
            return;
         }

         int var9 = var5 + var13.nextInt(var6 - var5 + 1);
         ItemEntity var10 = new ItemEntity(var2, var0.getX(), var0.getY() + 0.5, var0.getZ(), new ItemStack(var14, var9));
         var2.addFreshEntity(var10);
      } catch (Throwable var11) {
      }
   }

   private static boolean setInfernal(LivingEntity var0) {
      String[] var1 = new String[]{"helmet", "chestplate", "leggings", "boots"};
      EquipmentSlot[] var2 = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

      for (int var3 = 0; var3 < 4; var3++) {
         ItemStack var4 = var0.getItemBySlot(var2[var3]);
         Item var5 = item("modminds:armadura_infernal_" + var1[var3]);
         if (var5 == null || var4.isEmpty() || var4.getItem() != var5) {
            return false;
         }
      }

      return true;
   }

   private static boolean permitirDanio(LivingEntity var0, DamageSource var1, float var2) {
      try {
         if (var1.is(DamageTypeTags.IS_FIRE) && setInfernal(var0)) {
            var0.clearFire();
            return false;
         }
      } catch (Throwable var4) {
      }

      return true;
   }

   private static void prepararArmaduras(MinecraftServer var0) {
      Item[] var1 = new Item[4];
      boolean var2 = false;

      for (int var3 = 0; var3 < 4; var3++) {
         var1[var3] = item("modminds:armadura_infernal_" + PIEZAS[var3]);
         var2 |= var1[var3] != null;
      }

      if (var2) {
         for (Object var4 : var0.getPlayerList().getPlayers()) {
            ServerPlayer var5 = (ServerPlayer)var4;
            Inventory var6 = var5.getInventory();

            for (int var7 = 0; var7 < var6.getContainerSize(); var7++) {
               preparar(var6.getItem(var7), var1);
            }

            for (EquipmentSlot var10 : SLOTS) {
               preparar(var5.getItemBySlot(var10), var1);
            }
         }
      }
   }

   private static void preparar(ItemStack var0, Item[] var1) {
      if (var0 != null && !var0.isEmpty()) {
         int var2 = -1;

         for (int var3 = 0; var3 < 4; var3++) {
            if (var1[var3] != null && var0.getItem() == var1[var3]) {
               var2 = var3;
            }
         }

         if (var2 >= 0) {
            CompoundTag var6 = ((CustomData)var0.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag();
            if (!var6.contains("armadura_infernal_stats_v1")) {
               ResourceLocation var4 = ResourceLocation.fromNamespaceAndPath("modminds", "armadura_infernal." + PIEZAS[var2]);
               EquipmentSlotGroup var5 = EquipmentSlotGroup.bySlot(SLOTS[var2]);
               var0.set(
                  DataComponents.ATTRIBUTE_MODIFIERS,
                  ItemAttributeModifiers.builder()
                     .add(Attributes.ARMOR, new AttributeModifier(var4, ARMADURA[var2], Operation.ADD_VALUE), var5)
                     .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(var4, 4.0, Operation.ADD_VALUE), var5)
                     .add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(var4, 0.2, Operation.ADD_VALUE), var5)
                     .build()
               );
               var6.putBoolean("armadura_infernal_stats_v1", true);
               var0.set(DataComponents.CUSTOM_DATA, CustomData.of(var6));
            }
         }
      }
   }

   private static boolean alCargar(Entity var0, ServerLevel var1, EntitySpawnReason var2, boolean var3) {
      try {
         if (var1.dimension() != Level.NETHER) {
            return true;
         }

         if (var2 == EntitySpawnReason.COMMAND
            || var2 == EntitySpawnReason.SPAWN_ITEM_USE
            || var2 == EntitySpawnReason.SPAWNER
            || var2 == EntitySpawnReason.TRIAL_SPAWNER
            || var2 == EntitySpawnReason.DISPENSER
            || var2 == EntitySpawnReason.BREEDING) {
            return true;
         }

         if (!"minecraft:piglin_brute".equals(tipo(var0))) {
            return true;
         }

         if (P.entityTags(var0).contains("mico_bastion_revisado")) {
            return true;
         }

         var0.addTag("mico_bastion_revisado");
         synchronized (PENDIENTES) {
            PENDIENTES.add(new Object[]{var1, var0});
         }
      } catch (Throwable var7) {
      }

      return true;
   }

   private static void alTick(MinecraftServer var0) {
      if (var0.getTickCount() % 10 == 0) {
         try {
            prepararArmaduras(var0);
         } catch (Throwable var7) {
         }
      }

      for (int var1 = 0; var1 < 4; var1++) {
         Object[] var2;
         synchronized (PENDIENTES) {
            var2 = (Object[])PENDIENTES.poll();
         }

         if (var2 == null) {
            return;
         }

         try {
            intentar((ServerLevel)var2[0], (Entity)var2[1]);
         } catch (Throwable var5) {
         }
      }
   }

   private static void intentar(ServerLevel var0, Entity var1) {
      if (!var1.isRemoved() && PiglinJuggernauts.TYPE != null) {
         RandomSource var2 = var0.getRandom();
         if (!(var2.nextFloat() >= 0.12F)) {
            double var3 = var1.getX();
            double var5 = var1.getY();
            double var7 = var1.getZ();
            List var9 = var0.getEntitiesOfClass(
               Entity.class,
               new AABB(var3 - 96.0, var5 - 64.0, var7 - 96.0, var3 + 96.0, var5 + 64.0, var7 + 96.0),
               var0x -> var0x.getType() == PiglinJuggernauts.TYPE
            );
            if (var9.isEmpty()) {
               Entity var10 = ar.hombrosafio.compat.P.create(PiglinJuggernauts.TYPE, var0, EntitySpawnReason.STRUCTURE);
               if (var10 != null) {
                  BlockPos var11 = var1.blockPosition();
                  double[] var12 = null;

                  for (int var13 = 0; var13 < 24 && var12 == null; var13++) {
                     int var14 = var13 == 0 ? 0 : var2.nextInt(13) - 6;
                     int var15 = var13 == 0 ? 0 : var2.nextInt(13) - 6;
                     int var16 = var13 == 0 ? 0 : var2.nextInt(5) - 2;
                     BlockPos var17 = var11.offset(var14, var16, var15);
                     if (var0.isLoaded(var17)) {
                        var10.setPos(var17.getX() + 0.5, var17.getY(), var17.getZ() + 0.5);
                        if (var0.noCollision(var10) && !var0.isEmptyBlock(var17.below())) {
                           var12 = new double[]{var17.getX() + 0.5, var17.getY(), var17.getZ() + 0.5};
                        }
                     }
                  }

                  if (var12 != null) {
                     var10.setPos(var12[0], var12[1], var12[2]);
                     if (var10 instanceof Mob var18) {
                        var18.setPersistenceRequired();
                     }

                     var0.addFreshEntity(var10);
                  }
               }
            }
         }
      }
   }
}
