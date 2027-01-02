package com.nahuel.hombroafio.entity.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.nahuel.hombroafio.entity.custom.DappledSkeletonEntity;
import net.minecraft.resources.ResourceLocation;

public class DappledSkeletonModel extends DefaultedEntityGeoModel<DappledSkeletonEntity> {
   public DappledSkeletonModel() {
      super(ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_skeleton"));
   }
}
