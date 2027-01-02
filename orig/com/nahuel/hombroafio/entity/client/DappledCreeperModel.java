package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.DappledCreeperEntity;
import net.minecraft.resources.Identifier;

public class DappledCreeperModel extends DefaultedEntityGeoModel<DappledCreeperEntity> {
   public DappledCreeperModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "dappled_creeper"));
   }
}
