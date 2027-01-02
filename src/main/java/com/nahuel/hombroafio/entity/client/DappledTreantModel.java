package com.nahuel.hombroafio.entity.client;

import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.DappledTreantEntity;
import net.minecraft.resources.ResourceLocation;

public class DappledTreantModel extends DefaultedEntityGeoModel<DappledTreantEntity> {
   public DappledTreantModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_treant"));
   }
}
