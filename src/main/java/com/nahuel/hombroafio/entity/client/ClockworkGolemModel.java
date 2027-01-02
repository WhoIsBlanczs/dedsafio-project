package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.ClockworkGolemEntity;
import net.minecraft.resources.ResourceLocation;

public class ClockworkGolemModel extends DefaultedEntityGeoModel<ClockworkGolemEntity> {
   public ClockworkGolemModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "clockwork_golem"));
   }
}
