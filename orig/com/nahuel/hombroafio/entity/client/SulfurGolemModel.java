package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.SulfurGolemEntity;
import net.minecraft.resources.Identifier;

public class SulfurGolemModel extends DefaultedEntityGeoModel<SulfurGolemEntity> {
   public SulfurGolemModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "sulfur_golem"));
   }
}
