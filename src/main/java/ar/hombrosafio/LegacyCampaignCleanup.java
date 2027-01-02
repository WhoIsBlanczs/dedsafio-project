package ar.hombrosafio;

import net.minecraft.world.entity.EntityType;
import ar.hombrosafio.compat.P;
import java.util.Set;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

final class LegacyCampaignCleanup {
   static void cleanMob(LivingEntity mob) {
      if (!P.entityTags(mob).contains("hs_sulfur")) {
         Set<String> tags = Set.copyOf(P.entityTags(mob));
         boolean variant = tags.contains("hs_variante");
         boolean marked = variant || tags.contains("hs_evaluado") || tags.contains("hs_veneno") || tags.stream().anyMatch(t -> t.startsWith("hs_rule_"));
         if (marked) {
            AttributeSupplier defaults = DefaultAttributes.getSupplier((EntityType<? extends net.minecraft.world.entity.LivingEntity>)mob.getType());
            if (defaults != null) {
               if (variant || tags.contains("hs_rule_TITANS")) {
                  AttributeInstance attr = mob.getAttribute(Attributes.MAX_HEALTH);
                  if (attr != null) {
                     attr.setBaseValue(defaults.getBaseValue(Attributes.MAX_HEALTH));
                  }

                  mob.setHealth(Math.min(mob.getHealth(), mob.getMaxHealth()));
               }

               if (variant || tags.contains("hs_rule_HUNTERS")) {
                  AttributeInstance attr = mob.getAttribute(Attributes.MOVEMENT_SPEED);
                  if (attr != null) {
                     attr.setBaseValue(defaults.getBaseValue(Attributes.MOVEMENT_SPEED));
                  }
               }

               if (variant || tags.contains("hs_rule_BRUTALITY")) {
                  AttributeInstance attr = mob.getAttribute(Attributes.ATTACK_DAMAGE);
                  if (attr != null && defaults.hasAttribute(Attributes.ATTACK_DAMAGE)) {
                     attr.setBaseValue(defaults.getBaseValue(Attributes.ATTACK_DAMAGE));
                  }
               }
            }

            MobEffectInstance resistance = mob.getEffect(MobEffects.FIRE_RESISTANCE);
            if ((variant || tags.contains("hs_rule_EMBERS")) && resistance != null && resistance.getDuration() > 1000000) {
               mob.removeEffect(MobEffects.FIRE_RESISTANCE);
            }

            if (variant && mob.getCustomName() != null) {
               String name = mob.getCustomName().getString();
               if (Set.of("Acorazado", "Acechador", "Venenoso", "Berserker").stream().anyMatch(t -> name.startsWith(t + " "))) {
                  mob.setCustomName(null);
               }
            }

            for (String tag : tags) {
               if (tag.equals("hs_variante") || tag.equals("hs_evaluado") || tag.equals("hs_veneno") || tag.startsWith("hs_rule_")) {
                  mob.removeTag(tag);
               }
            }
         }
      }
   }
}
