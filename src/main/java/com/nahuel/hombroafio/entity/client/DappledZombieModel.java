package com.nahuel.hombroafio.entity.client;

import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.DappledZombieEntity;
import net.minecraft.resources.ResourceLocation;

public class DappledZombieModel extends DefaultedEntityGeoModel<DappledZombieEntity> {
   public DappledZombieModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_zombie"));
   }
}
