package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.DappledZombieEntity;
import net.minecraft.resources.Identifier;

public class DappledZombieModel extends DefaultedEntityGeoModel<DappledZombieEntity> {
   public DappledZombieModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "dappled_zombie"));
   }
}
