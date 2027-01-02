package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.SulfurSkeletonEntity;
import net.minecraft.resources.Identifier;

public class SulfurSkeletonModel extends DefaultedEntityGeoModel<SulfurSkeletonEntity> {
   public SulfurSkeletonModel() {
      super(Identifier.fromNamespaceAndPath("hombroafio", "sulfur_skeleton"));
   }
}
