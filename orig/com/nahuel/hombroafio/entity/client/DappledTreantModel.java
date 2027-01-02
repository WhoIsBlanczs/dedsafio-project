package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.DappledTreantEntity;
import net.minecraft.resources.Identifier;

public class DappledTreantModel extends DefaultedEntityGeoModel<DappledTreantEntity> {
   public DappledTreantModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "dappled_treant"));
   }
}
