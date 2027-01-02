package ar.hombrosafio.trade;

import net.minecraft.world.SimpleContainer;

public final class TradeOfferContainer extends SimpleContainer {
   private final Runnable onChange;

   public TradeOfferContainer(Runnable onChange) {
      super(6);
      this.onChange = onChange;
   }

   public void setChanged() {
      super.setChanged();
      if (this.onChange != null) {
         this.onChange.run();
      }
   }
}
