package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.VoidStalkerEntity;
import net.minecraft.resources.Identifier;

public class VoidStalkerModel extends DefaultedEntityGeoModel<VoidStalkerEntity> {
   public VoidStalkerModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "void_stalker"));
   }
}
