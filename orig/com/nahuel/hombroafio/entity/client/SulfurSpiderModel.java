package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.SulfurSpiderEntity;
import net.minecraft.resources.Identifier;

public class SulfurSpiderModel extends DefaultedEntityGeoModel<SulfurSpiderEntity> {
   public SulfurSpiderModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "sulfur_spider"));
   }
}
