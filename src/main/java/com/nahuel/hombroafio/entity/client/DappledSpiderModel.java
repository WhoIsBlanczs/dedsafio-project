package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.DappledSpiderEntity;
import net.minecraft.resources.ResourceLocation;

public class DappledSpiderModel extends DefaultedEntityGeoModel<DappledSpiderEntity> {
   public DappledSpiderModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_spider"));
   }
}
