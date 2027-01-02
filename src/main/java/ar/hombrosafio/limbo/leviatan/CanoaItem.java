package ar.hombrosafio.limbo.leviatan;

import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Pone la canoa como un bote normal (en la 1.21.1 el objeto de bote no acepta botes propios). */
public final class CanoaItem extends Item {
   public CanoaItem(Properties p) {
      super(p);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
      if (hit.getType() != HitResult.Type.BLOCK) {
         return InteractionResultHolder.pass(stack);
      }

      LeviatanCanoe canoa = new LeviatanCanoe(Leviatan.CANOE, level);
      canoa.setPos(hit.getLocation());
      canoa.xo = canoa.getX();
      canoa.yo = canoa.getY();
      canoa.zo = canoa.getZ();
      canoa.setYRot(player.getYRot());
      if (!level.noCollision(canoa, canoa.getBoundingBox())) {
         return InteractionResultHolder.fail(stack);
      }

      if (!level.isClientSide()) {
         level.addFreshEntity(canoa);
         level.gameEvent(player, GameEvent.ENTITY_PLACE, hit.getLocation());
         stack.consume(1, player);
      }

      player.awardStat(Stats.ITEM_USED.get(this));
      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
   }
}
