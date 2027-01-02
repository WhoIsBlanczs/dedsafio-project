package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.DappledCreeperEntity;
import net.minecraft.resources.ResourceLocation;

public class DappledCreeperModel extends DefaultedEntityGeoModel<DappledCreeperEntity> {
   public DappledCreeperModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_creeper"));
   }
}
