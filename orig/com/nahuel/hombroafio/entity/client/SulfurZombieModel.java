package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.SulfurZombieEntity;
import net.minecraft.resources.Identifier;

public class SulfurZombieModel extends DefaultedEntityGeoModel<SulfurZombieEntity> {
   public SulfurZombieModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "sulfur_zombie"));
   }
}
