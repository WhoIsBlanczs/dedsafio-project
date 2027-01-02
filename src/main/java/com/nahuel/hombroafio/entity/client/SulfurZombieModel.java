package com.nahuel.hombroafio.entity.client;

import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.SulfurZombieEntity;
import net.minecraft.resources.ResourceLocation;

public class SulfurZombieModel extends DefaultedEntityGeoModel<SulfurZombieEntity> {
   public SulfurZombieModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "sulfur_zombie"));
   }
}
