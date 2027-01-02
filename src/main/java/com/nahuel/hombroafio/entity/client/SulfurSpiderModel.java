package com.nahuel.hombroafio.entity.client;

import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.SulfurSpiderEntity;
import net.minecraft.resources.ResourceLocation;

public class SulfurSpiderModel extends DefaultedEntityGeoModel<SulfurSpiderEntity> {
   public SulfurSpiderModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "sulfur_spider"));
   }
}
