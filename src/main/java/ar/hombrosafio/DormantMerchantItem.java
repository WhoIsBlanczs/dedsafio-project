package ar.hombrosafio;

import ar.hombrosafio.auth.AuthManager;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class DormantMerchantItem extends BlockItem implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public DormantMerchantItem(Block block, Properties properties) {
      super(block, properties);
      SingletonGeoAnimatable.registerSyncedAnimatable(this);
   }

   public InteractionResult useOn(UseOnContext context) {
      Player player = context.getPlayer();
      ItemStack stack = context.getItemInHand();
      BlockPos pos = context.getClickedPos();
      Level level = context.getLevel();
      if (player != null
         && !player.isSpectator()
         && player.mayBuild()
         && !stack.isEmpty()
         && context.getClickedFace() == Direction.UP
         && player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
         VoxelShape support = level.getBlockState(pos).getCollisionShape(level, pos);
         if (support.isEmpty()) {
            return InteractionResult.FAIL;
         }

         if (level instanceof ServerLevel server) {
            if (!AuthManager.getInstance().isAuthenticated(player.getUUID())) {
               return InteractionResult.FAIL;
            }

            GreenMerchantEntity merchant = (GreenMerchantEntity)GreenMerchants.TYPE.create(server, EntitySpawnReason.SPAWN_ITEM_USE);
            if (merchant == null) {
               return InteractionResult.FAIL;
            }

            merchant.initializeFromItem(stack, (ServerPlayer)player);
            if (!merchant.isOwner(player)) {
               player.sendOverlayMessage(Component.translatable("message.hombrosafio.merchant.owner_only", new Object[]{merchant.ownerName()}));
               return InteractionResult.FAIL;
            }

            merchant.setPos(pos.getX() + 0.5, pos.getY() + support.max(Axis.Y), pos.getZ() + 0.5);
            float yaw = Mth.wrapDegrees(context.getRotation() + 180.0F);
            merchant.setYRot(yaw);
            merchant.yBodyRot = yaw;
            merchant.yHeadRot = yaw;
            AABB bounds = merchant.getBoundingBox();
            if (server.getWorldBorder().isWithinBounds(bounds)
               && server.noCollision(merchant, bounds)
               && server.getEntities(merchant, bounds, e -> e instanceof LivingEntity || e.canBeCollidedWith(merchant)).isEmpty()) {
               Component name = (Component)stack.get(DataComponents.CUSTOM_NAME);
               if (name != null) {
                  merchant.setCustomName(name);
               }

               if (!server.addFreshEntity(merchant)) {
                  return InteractionResult.FAIL;
               }

               stack.consume(1, player);
               merchant.gameEvent(GameEvent.ENTITY_PLACE, player);
               server.playSound(null, merchant.getX(), merchant.getY(), merchant.getZ(), MerchantSounds.ACTIVATE, SoundSource.BLOCKS, 0.9F, 0.8F);
               return InteractionResult.SUCCESS;
            } else {
               player.sendOverlayMessage(Component.translatable("message.hombrosafio.merchant.space"));
               return InteractionResult.FAIL;
            }
         } else {
            return InteractionResult.SUCCESS;
         }
      } else {
         return InteractionResult.FAIL;
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, context, display, tooltip, flag);
      tooltip.accept(Component.translatable("tooltip.hombrosafio.merchant.activate").withStyle(ChatFormatting.GRAY));
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data != null && data.copyTag().contains("HombrosafioMerchantKind")) {
         CompoundTag tag = data.copyTag();
         tooltip.accept(
            Component.translatable("gui.hombrosafio.merchant.owner", new Object[]{tag.getStringOr("HombrosafioMerchantOwnerName", "")})
               .withStyle(ChatFormatting.GRAY)
         );
         tooltip.accept(
            MerchantKind.fromId(tag.getStringOr("HombrosafioMerchantKind", "bolsas"))
               .displayName()
               .copy()
               .append(" · ")
               .append(
                  Component.translatable("gui.hombrosafio.merchant.level", new Object[]{GreenMerchants.levelForXp(tag.getIntOr("HombrosafioMerchantXp", 0))})
               )
               .withStyle(ChatFormatting.GRAY)
         );
         if (tag.getBooleanOr("HombrosafioMerchantRebootPending", false)) {
            tooltip.accept(Component.translatable("tooltip.hombrosafio.merchant.reboot_pending").withStyle(ChatFormatting.GOLD));
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
      consumer.accept(new GeoRenderProvider() {
         private GeoItemRenderer<DormantMerchantItem> renderer;

         public GeoItemRenderer<?> getGeoItemRenderer() {
            if (this.renderer == null) {
               this.renderer = new GeoItemRenderer(new DormantMerchantModel());
            }

            return this.renderer;
         }
      });
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
