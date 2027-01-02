package ar.hombrosafio;

import ar.hombrosafio.auth.AuthManager;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class DormantMerchantEntity extends Entity implements GeoEntity {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public DormantMerchantEntity(EntityType<? extends DormantMerchantEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   protected void defineSynchedData(Builder builder) {
   }

   protected void addAdditionalSaveData(ValueOutput output) {
   }

   protected void readAdditionalSaveData(ValueInput input) {
      this.setNoGravity(true);
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      if (this.level() instanceof ServerLevel server && !this.isRemoved()) {
         BlockPos pos = this.blockPosition();
         if (this.getCustomName() == null
            && server.isInWorldBounds(pos.above())
            && server.getBlockState(pos).canBeReplaced()
            && server.getBlockState(pos.above()).canBeReplaced()) {
            Direction facing = Direction.fromYRot(this.getYRot());
            server.setBlock(pos, (BlockState)GreenMerchants.DORMANT_BLOCK.defaultBlockState().setValue(DormantMerchantBlock.FACING, facing), 3);
            if (!server.getBlockState(pos).is(GreenMerchants.DORMANT_BLOCK)) {
               return;
            }
         } else {
            ItemStack stack = new ItemStack(GreenMerchants.DORMANT_ITEM);
            if (this.getCustomName() != null) {
               stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
            }

            this.spawnAtLocation(server, stack);
         }

         this.discard();
      }
   }

   public void move(MoverType type, Vec3 movement) {
   }

   public void push(Entity entity) {
   }

   public void push(Vec3 movement) {
   }

   public void push(double x, double y, double z) {
   }

   public void pushFromExplosion(Vec3 movement) {
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canBeCollidedWith(Entity entity) {
      return !this.isRemoved();
   }

   public PushReaction getPistonPushReaction() {
      return PushReaction.IGNORE_ENTITY;
   }

   public ItemStack getPickResult() {
      return new ItemStack(GreenMerchants.DORMANT_ITEM);
   }

   public InteractionResult interact(Player player, InteractionHand hand, Vec3 hit) {
      return InteractionResult.PASS;
   }

   public boolean hurtServer(ServerLevel level, DamageSource damage, float amount) {
      if (damage.is(DamageTypes.GENERIC_KILL)) {
         if (this.isRemoved()) {
            return false;
         }

         this.discard();
         return true;
      } else if (!this.isRemoved()
         && !(amount <= 0.0F)
         && damage.getDirectEntity() instanceof ServerPlayer player
         && !player.isSpectator()
         && player.mayBuild()
         && AuthManager.getInstance().isAuthenticated(player.getUUID())) {
         ItemStack item = new ItemStack(GreenMerchants.DORMANT_ITEM);
         if (this.getCustomName() != null) {
            item.set(DataComponents.CUSTOM_NAME, this.getCustomName());
         }

         this.discard();
         this.spawnAtLocation(level, item);
         level.playSound(null, this.getX(), this.getY(), this.getZ(), MerchantSounds.PICKUP, SoundSource.BLOCKS, 0.8F, 0.8F);
         return true;
      } else {
         return false;
      }
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
