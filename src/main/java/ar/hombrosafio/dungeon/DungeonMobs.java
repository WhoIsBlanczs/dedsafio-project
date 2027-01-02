package ar.hombrosafio.dungeon;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.monster.Zombie;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.colossus.AmberColossi;
import ar.hombrosafio.dungeon.CryptLayout.Spawn;
import ar.hombrosafio.dungeon.DungeonData.Instance;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class DungeonMobs {
   public static final String MEMBER = "hs_crypt_member";
   public static final String GUARDIAN = "hs_crypt_guardian";
   private static final Map<UUID, Long> chanting = new HashMap();
   private static final Map<UUID, Long> chantReady = new HashMap();

   private DungeonMobs() {
   }

   public static Mob create(ServerLevel level, Instance instance, Spawn plan) {
      EntityType<? extends PathfinderMob> type = switch (plan.role()) {
         case "guard" -> DungeonCreatures.GUARD;
         case "cantor" -> DungeonCreatures.CANTOR;
         case "archer" -> DungeonCreatures.ARCHER;
         case "scarab" -> DungeonCreatures.ROACH;
         case "guardian" -> AmberColossi.TYPE;
         default -> throw new IllegalArgumentException("Rol desconocido");
      };
      if (!(ar.hombrosafio.compat.P.create(type, level, EntitySpawnReason.COMMAND) instanceof Mob mob)) {
         throw new IllegalStateException("No se pudo crear el enemigo");
      } else {
         mob.setUUID(instance.mobId(plan));
         mob.addTag("hs_crypt_member");
         mob.addTag("hs_crypt_instance_" + instance.id);
         mob.addTag("hs_crypt_role_" + plan.role());
         mob.setPersistenceRequired();
         mob.setCanPickUpLoot(false);
         mob.setNoAi(true);
         if (mob instanceof Raider raider) {
            raider.setCanJoinRaid(false);
         }

         BlockPos pos = instance.origin().offset(plan.x(), plan.y(), plan.z());
         mob.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
         mob.setCustomName(null);
         mob.setCustomNameVisible(false);

         double health = switch (plan.role()) {
            case "guard" -> 64.0;
            case "archer" -> 48.0;
            case "cantor" -> 52.0;
            case "scarab" -> 22.0;
            default -> 420.0;
         };
         stat(mob, Attributes.MAX_HEALTH, health);
         mob.setHealth((float)health);
         if (plan.role().equals("guardian")) {
            mob.addTag("hs_crypt_guardian");
            return mob;
         }

         stat(mob, Attributes.ATTACK_DAMAGE, beforeDifficulty(level, plan.role().equals("guard") ? 24.0F : 12.0F));
         stat(mob, Attributes.MOVEMENT_SPEED, plan.role().equals("scarab") ? 0.38 : 0.25);
         stat(mob, Attributes.ARMOR, plan.role().equals("guard") ? 5.0 : 6.0);
         stat(mob, Attributes.FOLLOW_RANGE, 28.0);
         stat(mob, Attributes.KNOCKBACK_RESISTANCE, 0.25);
         if (plan.role().equals("scarab")) {
            stat(mob, Attributes.SCALE, 0.75);
         }

         if (plan.role().equals("guard")) {
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            mob.setItemSlot(EquipmentSlot.MAINHAND, sword);
            mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
         } else if (plan.role().equals("archer")) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
         } else if (plan.role().equals("cantor")) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BONE));
         }

         if (mob instanceof Zombie zombie) {
            zombie.setBaby(false);
         }

         for (EquipmentSlot slot : EquipmentSlot.values()) {
            mob.setDropChance(slot, 0.0F);
         }

         CryptArmaments.equip(mob, plan.role());
         return mob;
      }
   }

   private static void stat(Mob mob, Holder<Attribute> attr, double value) {
      AttributeInstance a = mob.getAttribute(attr);
      if (a != null) {
         a.setBaseValue(value);
      }
   }

   public static Mob upgradeAppearance(ServerLevel level, Instance instance, Spawn plan, Mob old) {
      if (old.isAlive() && !plan.role().equals("guardian")) {
         EntityType<?> expected = switch (plan.role()) {
            case "guard" -> DungeonCreatures.GUARD;
            case "archer" -> DungeonCreatures.ARCHER;
            case "cantor" -> DungeonCreatures.CANTOR;
            case "scarab" -> DungeonCreatures.ROACH;
            default -> old.getType();
         };
         if (old.getType() == expected) {
            return old;
         }

         Mob replacement = create(level, instance, plan);

         for (Reference<Attribute> holder : level.registryAccess().lookupOrThrow(Registries.ATTRIBUTE).listElements().toList()) {
            AttributeInstance before = old.getAttribute(holder);
            AttributeInstance after = replacement.getAttribute(holder);
            if (before != null && after != null) {
               after.setBaseValue(before.getBaseValue());

               for (AttributeModifier modifier : before.getModifiers()) {
                  after.addOrReplacePermanentModifier(modifier);
               }
            }
         }

         replacement.setHealth(Math.min(old.getHealth(), replacement.getMaxHealth()));
         replacement.setPos(old.position());
         replacement.setYRot(old.getYRot());
         replacement.setXRot(old.getXRot());
         replacement.setYHeadRot(old.getYHeadRot());
         replacement.setYBodyRot(old.yBodyRot);
         replacement.setDeltaMovement(old.getDeltaMovement());
         replacement.setNoAi(old.isNoAi());

         for (String tag : P.entityTags(old)) {
            replacement.addTag(tag);
         }

         for (MobEffectInstance effect : old.getActiveEffects()) {
            replacement.addEffect(new MobEffectInstance(effect));
         }

         for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack item = old.getItemBySlot(slot);
            if (!plan.role().equals("cantor") || slot != EquipmentSlot.HEAD || !item.is(Items.WITHER_SKELETON_SKULL)) {
               replacement.setItemSlot(slot, item.copy());
            }
         }

         replacement.removeTag("hs_crypt_arms_v2");
         old.discard();
         if (!level.addFreshEntity(replacement)) {
            throw new IllegalStateException("No se pudo actualizar la apariencia de " + replacement.getUUID());
         } else {
            return replacement;
         }
      } else {
         return old;
      }
   }

   public static float beforeDifficulty(ServerLevel level, float normal) {
      return switch (level.getDifficulty()) {
         case HARD -> normal * 2.0F / 3.0F;
         case EASY -> (normal - 1.0F) * 2.0F;
         default -> normal;
      };
   }

   public static void tick(ServerLevel level, Instance instance, Spawn plan, Mob mob) {
      if (mob.isAlive()) {
         if (mob.hasCustomName()) {
            mob.setCustomName(null);
         }

         if (mob.isCustomNameVisible()) {
            mob.setCustomNameVisible(false);
         }

         BlockPos home = mob.blockPosition();
         if (P.hasHome(mob)) {
            P.clearHome(mob);
         }

         CryptArmaments.equip(mob, plan.role());
         boolean nearby = level.players()
            .stream()
            .anyMatch(
               p -> !p.isCreative()
                  && !p.isSpectator()
                  && Math.abs(p.getY() - home.getY()) < 13.0
                  && p.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) < 784.0
            );
         mob.setNoAi(!nearby);
         if (!nearby) {
            chanting.remove(mob.getUUID());
            chantReady.remove(mob.getUUID());
         } else {
            if (!plan.role().equals("guardian")) {
               stat(mob, Attributes.ATTACK_DAMAGE, beforeDifficulty(level, plan.role().equals("guard") ? 24.0F : 12.0F));
            }

            long time = level.getGameTime();
            if (plan.role().equals("guard")) {
               if (Math.floorMod(time + mob.getUUID().hashCode(), 80) < 32) {
                  if (!mob.isUsingItem()) {
                     mob.startUsingItem(InteractionHand.OFF_HAND);
                  }
               } else {
                  mob.stopUsingItem();
               }
            }

            if (plan.role().equals("cantor")) {
               Long due = (Long)chanting.get(mob.getUUID());
               if (due == null) {
                  long next = (Long)chantReady.computeIfAbsent(mob.getUUID(), id -> time + Math.floorMod(id.hashCode(), 200));
                  if (time >= next) {
                     chanting.put(mob.getUUID(), time + 40L);
                     chantReady.put(mob.getUUID(), time + 240L);
                     mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
                     level.playSound(null, mob.blockPosition(), DungeonSounds.event("chant"), SoundSource.HOSTILE, 0.45F, 1.0F);
                  }
               } else if (time >= due) {
                  chanting.remove(mob.getUUID());

                  for (ServerPlayer p : level.players()) {
                     if (!p.isCreative() && !p.isSpectator() && p.distanceToSqr(mob) < 144.0 && mob.hasLineOfSight(p)) {
                        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
                     }
                  }

                  for (Mob ally : level.getEntitiesOfClass(
                     Mob.class, mob.getBoundingBox().inflate(12.0, 5.0, 12.0), m -> P.entityTags(m).contains("hs_crypt_instance_" + instance.id)
                  )) {
                     ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0, false, false));
                  }
               }
            }
         }
      }
   }

   static void clear() {
      chanting.clear();
      chantReady.clear();
   }
}
