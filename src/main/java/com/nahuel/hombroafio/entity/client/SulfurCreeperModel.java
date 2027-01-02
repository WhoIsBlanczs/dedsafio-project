package com.nahuel.hombroafio.entity.client;

import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.SulfurCreeperEntity;
import net.minecraft.resources.ResourceLocation;

public class SulfurCreeperModel extends DefaultedEntityGeoModel<SulfurCreeperEntity> {
   public SulfurCreeperModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "sulfur_creeper"));
   }
}
