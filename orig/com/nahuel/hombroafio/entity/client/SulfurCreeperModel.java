package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.SulfurCreeperEntity;
import net.minecraft.resources.Identifier;

public class SulfurCreeperModel extends DefaultedEntityGeoModel<SulfurCreeperEntity> {
   public SulfurCreeperModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "sulfur_creeper"));
   }
}
