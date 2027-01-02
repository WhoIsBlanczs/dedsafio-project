package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.oil.Distillation;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Spaceship extends Entity {
   public static final int GROUND = 0;
   public static final int CHARGING = 1;
   public static final int COUNTDOWN = 2;
   public static final int ASCENT = 3;
   public static final int ORBIT = 4;
   public static final int DESCENT = 5;
   public static final int LANDING = 6;
   public static final int CHARGE_TICKS = 100;
   public static final int COUNTDOWN_TICKS = 60;
   public static final int MAX_FUEL = 100;
   public static final int TRIP_FUEL = 20;
   public static final int JUMP = 7;
   public static final int RED_ORBIT = 8;
   public static final int RETURN_JUMP = 9;
   public static final int STABILIZE_TICKS = 60;
   public static final int JUMP_TICKS = 200;
   public static final int CRUISE = 10;
   public static final int ARRIVAL_ALIGN = 11;
   public static final int RED_DESCENT = 12;
   public static final int RED_ASCENT = 13;
   public static final int RED_LANDING = 14;
   public static final int CRUISE_TICKS = 40;
   public static final int FREE_ORBIT = 15;
   public static final int AIM_HOLD_TICKS = 40;
   public static final int PARK_TICKS = 600;
   public static final double DOCK_SPEED = 0.2;
   public static final float MODEL_SCALE = 1.25F;
   public static final float TARGET_TILT = 77.3F;
   public static final double ORBIT_HEIGHT = 780.0;
   private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PROGRESS = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SKIP_HOLD = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> RED_PLANET = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> PLANET = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DESTINATION = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<BlockPos> HOME = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.BLOCK_POS);
   private static final EntityDataAccessor<Float> TILT = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> NITRO = SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.INT);
   public static final int NITRO_TICKS = 80;
   public static final int NITRO_RECHARGE = 160;
   public static final double NITRO_SPEED = 2.5;
   public static final double NITRO_PUSH = 3.0;
   public static final double NITRO_BURN = 4.0;
   public static final double ASCENT_BURN = 0.012;
   public static final double JUMP_BURN = 0.05;
   public static final int JUMP_FUEL = 10;
   private static final Set<Spaceship> CREWED = Collections.newSetFromMap(new WeakHashMap());
   private long tickedAt = -1L;
   private float tiltO;
   private float canopy;
   private float canopyO;
   private float legs;
   private float legsO;
   private float lastCanopy;
   private boolean animated;
   public UUID owner;
   public String ownerName = "";
   private BlockPos home = BlockPos.ZERO;
   private BlockPos redSite = BlockPos.ZERO;
   boolean held;
   private boolean returnArmed;
   boolean skipArmed;
   private boolean aimArmed;
   private long lastControl = -100L;
   private int returnHold;
   private int aimHold;
   private int thrust;
   private float lookYaw;
   private float lookPitch;
   private boolean loadedFlight;
   private int parkIdle;
   private boolean hasForced;
   private int forcedX;
   private int forcedZ;
   private double burned;
   private boolean boost;
   private boolean racing;
   private boolean raceLocked;

   public long tickedAt() {
      return this.tickedAt;
   }

   public static void catchUp(MinecraftServer server) {
      for (Spaceship ship : List.copyOf(CREWED)) {
         if (!(!ship.isRemoved() && ship.isVehicle() && ship.level() instanceof ServerLevel l)) {
            CREWED.remove(ship);
         } else if (ship.tickedAt != l.getGameTime() && ship.flying()) {
            ship.setOldPosAndRot();
            ship.tickCount++;
            ship.tick();

            for (Entity rider : ship.getPassengers()) {
               ship.positionRider(rider);
            }
         }
      }
   }

   public float canopyOpen(float partial) {
      return Mth.lerp(partial, this.canopyO, this.canopy);
   }

   public float legsOut(float partial) {
      return Mth.lerp(partial, this.legsO, this.legs);
   }

   private void animate() {
      int phase = this.phase();
      float canopyTarget = (phase == 0 || phase == 8) && this.getPassengers().isEmpty() ? 1.0F : 0.0F;
      float legsTarget = phase != 0 && phase != 1 && phase != 2 && phase != 8 && phase != 6 && phase != 14 ? 0.0F : 1.0F;
      if (!this.animated) {
         this.canopy = this.canopyO = canopyTarget;
         this.legs = this.legsO = legsTarget;
         this.lastCanopy = canopyTarget;
         this.animated = true;
      } else {
         if (canopyTarget != this.lastCanopy) {
            this.lastCanopy = canopyTarget;
            this.level()
               .playLocalSound(
                  this.getX(),
                  this.getY() + 3.0,
                  this.getZ(),
                  canopyTarget > 0.0F ? ShipSounds.CANOPY_OPEN : ShipSounds.CANOPY_CLOSE,
                  SoundSource.NEUTRAL,
                  0.8F,
                  1.0F,
                  false
               );
         }

         this.canopyO = this.canopy;
         this.legsO = this.legs;
         this.canopy = this.canopy + Math.clamp(canopyTarget - this.canopy, -0.06F, 0.06F);
         this.legs = this.legs + Math.clamp(legsTarget - this.legs, -0.045F, 0.045F);
      }
   }

   public BlockPos home() {
      return this.level().isClientSide() ? (BlockPos)this.entityData.get(HOME) : this.home;
   }

   public void home(BlockPos p) {
      this.home = p.immutable();
      this.entityData.set(HOME, this.home);
   }

   public static int tripFuel() {
      return Settings.NAVE_COMBUSTIBLE_MINIMO.getInt();
   }

   private boolean burn(double percent) {
      if (this.fuel() <= 0) {
         return false;
      }

      this.burned += percent;

      while (this.burned >= 1.0 && this.fuel() > 0) {
         this.burned--;
         this.fuel(this.fuel() - 1);
      }

      return true;
   }

   public int nitro() {
      return (Integer)this.entityData.get(NITRO);
   }

   public boolean boosting() {
      return this.nitro() > 0;
   }

   public Spaceship(EntityType<? extends Spaceship> type, Level l) {
      super(type, l);
      this.setNoGravity(true);
   }

   protected void defineSynchedData(Builder b) {
      b.define(COLOR, 15330793);
      b.define(PHASE, 0);
      b.define(PROGRESS, 0);
      b.define(FUEL, 0);
      b.define(SKIP_HOLD, 0);
      b.define(HOME, BlockPos.ZERO);
      b.define(RED_PLANET, false);
      b.define(PLANET, 0);
      b.define(DESTINATION, Planet.GLEBA.ordinal());
      b.define(TILT, 0.0F);
      b.define(NITRO, 0);
   }

   private final ar.hombrosafio.compat.Interpolador interpolacion = new ar.hombrosafio.compat.Interpolador(this, 2);

   public void lerpTo(double x, double y, double z, float yr, float xr, int pasos) {
      this.interpolacion.objetivo(x, y, z, yr, xr);
   }

   public int color() {
      return (Integer)this.entityData.get(COLOR);
   }

   public void color(int rgb) {
      this.entityData.set(COLOR, rgb & 16777215);
   }

   public int phase() {
      return (Integer)this.entityData.get(PHASE);
   }

   public int progress() {
      return (Integer)this.entityData.get(PROGRESS);
   }

   public int fuel() {
      return (Integer)this.entityData.get(FUEL);
   }

   public void fuel(int v) {
      this.entityData.set(FUEL, Math.clamp(v, 0, 100));
   }

   public boolean fueled() {
      return this.fuel() >= tripFuel();
   }

   public void fueled(boolean v) {
      this.fuel(v ? tripFuel() : 0);
   }

   public static int savedFuel(int value, int version) {
      return Math.clamp(version >= 2 ? value : Math.clamp(value, 0, 5) * 20, 0, 100);
   }

   private void state(int phase, int progress) {
      this.entityData.set(PHASE, phase);
      this.entityData.set(PROGRESS, progress);
      if (phase == 3 || phase == 13) {
         this.skipArmed = false;
      }
   }

   public boolean flying() {
      return this.phase() >= 3 && this.phase() != 8;
   }

   public float tilt(float partial) {
      return Mth.lerp(partial, this.tiltO, this.tilt());
   }

   public float tilt() {
      return (Float)this.entityData.get(TILT);
   }

   public void setTilt(float value) {
      this.entityData.set(TILT, Math.clamp(value, 0.0F, 180.0F));
   }

   public Vec3 cabinOffset(Vec3 local, float partial) {
      return local.xRot((float)(-Math.toRadians(this.tilt(partial)))).yRot((float)(-Math.toRadians(Mth.rotLerp(partial, this.yRotO, this.getYRot()))));
   }

   public Vec3 noseDirection() {
      return this.cabinOffset(new Vec3(0.0, 1.0, 0.0), 1.0F);
   }

   public BlockPos redSite() {
      return this.redSite;
   }

   public boolean redPlanet() {
      return (Boolean)this.entityData.get(RED_PLANET);
   }

   public Planet planet() {
      return Planet.byId((Integer)this.entityData.get(PLANET));
   }

   public Planet destination() {
      return Planet.byId((Integer)this.entityData.get(DESTINATION));
   }

   private boolean away() {
      return this.inSpace() ? this.planet().away() : Planet.away(this.level());
   }

   public boolean inSpace() {
      return SpaceWorld.is(this.level());
   }

   public boolean dockable() {
      return this.inSpace() && !this.racing && this.phase() == 15 && this.getDeltaMovement().length() < 0.2;
   }

   private void arriveAt(Planet p) {
      this.entityData.set(PLANET, p.ordinal());
      this.entityData.set(RED_PLANET, p == Planet.GLEBA);
   }

   public boolean jumping() {
      return this.phase() == 7 || this.phase() == 9;
   }

   public boolean owned(Player p) {
      return p != null;
   }

   public void control(ServerPlayer p, boolean down) {
      this.control(p, down, 0, p.getYRot(), p.getXRot());
   }

   public void control(ServerPlayer p, boolean down, int thrust, float yaw, float pitch) {
      this.control(p, down, thrust, false, yaw, pitch);
   }

   public void control(ServerPlayer p, boolean down, int thrust, boolean boost, float yaw, float pitch) {
      if (this.getFirstPassenger() == p && this.owned(p) && Spaceflight.auth(p)) {
         this.boost = boost;
         if (this.phase() == 8 && !down) {
            this.returnArmed = true;
         }

         if (this.canSkip() && !down) {
            this.skipArmed = true;
         }

         if (this.phase() == 15 && !down) {
            this.aimArmed = true;
         }

         this.thrust = Math.clamp(thrust, -1, 1);
         if (Float.isFinite(yaw)) {
            this.lookYaw = Mth.wrapDegrees(yaw);
         }

         if (Float.isFinite(pitch)) {
            this.lookPitch = Math.clamp(pitch, -90.0F, 90.0F);
         }

         long now = this.level().getGameTime();
         if (now != this.lastControl || this.held != down) {
            this.lastControl = now;
            this.held = down;
         }
      }
   }

   public int aim() {
      return FlightVisuals.aim(this.noseDirection(), !this.away());
   }

   public boolean canSkip() {
      return switch (this.phase()) {
         case 3, 4, 7, 9, 10, 11, 13 -> true;
         default -> false;
      };
   }

   public int skipHold() {
      return (Integer)this.entityData.get(SKIP_HOLD);
   }

   void skipTravel(ServerPlayer pilot) {
      boolean red = this.away();

      boolean destination = switch (this.phase()) {
         case 3, 7 -> true;
         default -> !red;
         case 9, 13 -> false;
         case 11 -> red;
      };
      MinecraftServer server = ((ServerLevel)this.level()).getServer();
      Planet from = this.planet();
      Planet target = destination ? (this.destination().away() ? this.destination() : Planet.GLEBA) : Planet.EARTH;
      ServerLevel level = server.getLevel(target.key());
      BlockPos site = target.away() ? this.redSite : this.home;
      if (level != null && target.away() && (from != target || this.redSite.equals(BlockPos.ZERO))) {
         site = this.landingOn(server, target);
         if (site != null) {
            this.redSite = site;
         }
      }

      Spaceship ship = level != null && site != null
         ? this.moveTo(
            level, new Vec3(site.getX() + 0.5, Math.min(P.getMaxY(level) - 16, site.getY() + 160), site.getZ() + 0.5), target, new Vec3(0.0, -0.4, 0.0)
         )
         : null;
      if (ship == null) {
         this.entityData.set(SKIP_HOLD, 0);
         this.held = false;
         P.sendOverlayMessage(pilot, Component.literal("No se pudo omitir: no hay un aterrizaje seguro disponible."));
      } else {
         if (from.away() && from != target) {
            ServerLevel left = server.getLevel(from.key());
            if (left != null) {
               GlebaLandingPlatform.get(left).release(ship.getUUID());
            }
         }

         OmitirViaje.llegar(ship, 0.0F);
         ship.setYRot(0.0F);
         ship.state(target.away() ? 12 : 5, 0);
         ship.held = false;
         ship.skipArmed = false;
         ship.entityData.set(SKIP_HOLD, 0);
         ship.returnArmed = false;
         ship.returnHold = 0;

         for (Entity rider : ship.getPassengers()) {
            ship.positionRider(rider);
         }
      }
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean isPushable() {
      return false;
   }

   public boolean canBeCollidedWith(Entity e) {
      return !this.isRemoved() && !this.racing && !(e instanceof Spaceship s && s.racing) && (e == null || !e.isPassengerOfSameVehicle(this));
   }

   public void push(Entity e) {
   }

   public void push(Vec3 v) {
   }

   public void push(double x, double y, double z) {
   }

   public void pushFromExplosion(Vec3 v) {
   }

   public String ownerLabel() {
      if (this.level() instanceof ServerLevel l && this.owner != null) {
         ServerPlayer online = l.getServer().getPlayerList().getPlayer(this.owner);
         PlayerState saved = Hombrosafio.instance().findPlayerState(this.owner);
         if (online != null) {
            this.ownerName = online.getName().getString();
         } else if (saved != null && saved.name != null) {
            this.ownerName = saved.name;
         }
      }

      return this.ownerName.isBlank() ? "desconocido" : this.ownerName;
   }

   public void provenance(ServerPlayer placer, ItemStack source) {
      CustomData data = (CustomData)source.get(DataComponents.CUSTOM_DATA);
      if (data != null) {
         CompoundTag tag = data.copyTag();

         try {
            this.owner = UUID.fromString(P.getStringOr(tag, "ShipOwner", ""));
            this.ownerName = P.getStringOr(tag, "ShipOwnerName", "");
         } catch (IllegalArgumentException var6) {
         }
      }

      if (this.owner == null) {
         this.owner = placer.getUUID();
         this.ownerName = placer.getName().getString();
      }

      this.setCustomName(Component.literal("Nave de " + this.ownerLabel()));
   }

   public ItemStack getPickResult() {
      ItemStack item = this.away() ? Spaceflight.portable(this.color(), this.fuel(), this.home()) : Spaceflight.portable(this.color(), this.fuel());
      CustomData existing = (CustomData)item.get(DataComponents.CUSTOM_DATA);
      CompoundTag tag = existing == null ? new CompoundTag() : existing.copyTag();
      if (this.owner != null) {
         tag.putString("ShipOwner", this.owner.toString());
      }

      tag.putString("ShipOwnerName", this.ownerLabel());
      item.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      item.set(DataComponents.CUSTOM_NAME, Component.literal("Nave de " + this.ownerLabel()));
      item.set(DataComponents.LORE, new ItemLore(List.of(SpaceshipItem.ownerDescription(item))));
      return item;
   }

   public void placeOnGleba(BlockPos origin, BlockPos site) {
      this.home(origin);
      this.redSite = site.immutable();
      this.arriveAt(Planet.away(this.level()) ? Planet.of(this.level()) : Planet.GLEBA);
      this.state(8, 0);
      this.setPos(site.getX() + 0.5, site.getY() + 0.125, site.getZ() + 0.5);
   }

   protected boolean canAddPassenger(Entity e) {
      return (!this.flying() || this.dockable())
         && this.phase() != 2
         && this.getPassengers().size() < 2
         && e instanceof ServerPlayer p
         && Spaceflight.auth(p)
         && (!this.getPassengers().isEmpty() || this.owned(p));
   }

   public LivingEntity getControllingPassenger() {
      return null;
   }

   public Vec3 getPassengerRidingPosition(Entity passenger) {
      int seat = this.getPassengers().indexOf(passenger);
      return this.position().add(this.cabinOffset(new Vec3(0.0, (seat == 0 ? 37.5 : 12.0) * 1.25 / 16.0, -0.1171875), 1.0F));
   }

   protected void positionRider(Entity passenger, MoveFunction move) {
      Vec3 p = this.getPassengerRidingPosition(passenger);
      move.accept(passenger, p.x, p.y, p.z);
      passenger.fallDistance = (float)(0.0);
      if (passenger instanceof LivingEntity living) {
         living.setYBodyRot(this.getYRot() + 180.0F);
      }
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      for (int x : new int[]{3, -3, 0}) {
         for (int z : new int[]{0, 2, -2}) {
            BlockPos q = BlockPos.containing(this.getX() + x, this.getY(), this.getZ() + z);
            if (this.level().hasChunkAt(q)
               && this.level().getBlockState(q.below()).isFaceSturdy(this.level(), q.below(), Direction.UP)
               && this.level()
                  .noCollision(
                     passenger,
                     passenger.getBoundingBox().move(q.getX() + 0.5 - passenger.getX(), q.getY() + 0.1 - passenger.getY(), q.getZ() + 0.5 - passenger.getZ())
                  )) {
               return new Vec3(q.getX() + 0.5, q.getY() + 0.13, q.getZ() + 0.5);
            }
         }
      }

      return this.position().add(0.0, 0.3, 2.0);
   }

   public InteractionResult interact(Player who, InteractionHand hand, Vec3 hit) {
      if (this.level().isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (this.isRemoved()) {
         return InteractionResult.FAIL;
      }

      if (who instanceof ServerPlayer p && Spaceflight.auth(p) && !(p.distanceToSqr(this) > 36.0)) {
         ItemStack stack = p.getItemInHand(hand);
         if (this.flying() || this.phase() == 2 || !stack.is(Distillation.GASOLINE)) {
            DyeColor dye = stack.getItem() instanceof net.minecraft.world.item.DyeItem tinte ? tinte.getDyeColor() : null;
            if (this.phase() == 0 && this.owned(p) && this.getPassengers().isEmpty() && dye != null) {
               this.color(dye.getTextureDiffuseColor());
               if (!p.isCreative()) {
                  stack.shrink(1);
               }

               this.sound(SoundEvents.DYE_USE, 0.6F, 1.0F);
               return InteractionResult.SUCCESS;
            } else if ((this.phase() == 0 || this.phase() == 8) && this.owned(p) && p.isShiftKeyDown() && stack.isEmpty() && this.getPassengers().isEmpty()) {
               if (this.owner == null) {
                  this.owner = p.getUUID();
                  this.ownerName = p.getName().getString();
               }

               ItemStack portable = this.getPickResult();
               ShipAudit.record(p, this, "pickup", portable);
               this.discard();
               if (!p.getInventory().add(portable)) {
                  P.spawnAtLocation(this, (ServerLevel)this.level(), portable);
               }

               return InteractionResult.SUCCESS;
            } else {
               if (this.phase() == 0 || this.phase() == 1 || this.phase() == 8) {
                  if (this.getPassengers().isEmpty() && !this.owned(p)) {
                     P.sendOverlayMessage(p, Component.literal("Esperá al dueño para subir como acompañante."));
                     return InteractionResult.FAIL;
                  }

                  if (P.startRiding(p, this, false, false)) {
                     p.setYRot(this.getYRot() + 180.0F);
                     p.setXRot(0.0F);
                     p.setYHeadRot(this.getYRot() + 180.0F);
                     p.setYBodyRot(this.getYRot() + 180.0F);
                     return InteractionResult.SUCCESS;
                  }
               }

               return (InteractionResult)(this.dockable() && this.getPassengers().size() < 2 && P.startRiding(p, this, false, false)
                  ? InteractionResult.SUCCESS
                  : InteractionResult.FAIL);
            }
         } else if (this.fuel() >= 100) {
            P.sendOverlayMessage(p, Component.literal("El tanque está lleno: 100%."));
            return InteractionResult.SUCCESS;
         } else {
            int lo = Math.min(Settings.NAVE_RECARGA_MIN.getInt(), Settings.NAVE_RECARGA_MAX.getInt());
            int hi = Math.max(Settings.NAVE_RECARGA_MIN.getInt(), Settings.NAVE_RECARGA_MAX.getInt());
            this.fuel(this.fuel() + lo + this.random.nextInt(hi - lo + 1));
            p.setItemInHand(hand, ItemUtils.createFilledResult(stack, p, new ItemStack(Distillation.CANISTER)));
            this.sound(SoundEvents.BUCKET_EMPTY, 0.6F, 0.8F);
            return InteractionResult.SUCCESS;
         }
      } else {
         return InteractionResult.FAIL;
      }
   }

   public boolean clearLaunch() {
      if (LaunchPad.intact(this.level(), this.home) && !(this.getY() > 350.0) && this.level().dimension().equals(Level.OVERWORLD)) {
         for (int y = this.home.getY() + 1; y < P.getMaxY(this.level()); y++) {
            if (!this.level().noCollision(this, new AABB(this.getX() - 2.55, y, this.getZ() - 2.55, this.getX() + 2.55, y + 1, this.getZ() + 2.55))) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public void tick() {
      this.tiltO = this.tilt();
      super.tick();
      this.setNoGravity(true);
      this.fallDistance = (float)(0.0);
      this.tickedAt = this.level().getGameTime();
      if (this.level().isClientSide()) {
         this.interpolacion.interpolate();
         this.animate();
      } else if (this.level() instanceof ServerLevel l) {
         if (this.isVehicle()) {
            CREWED.add(this);
         }

         ServerPlayer pilot = this.getFirstPassenger() instanceof ServerPlayer p && this.owned(p) && Spaceflight.auth(p) ? p : null;
         if (this.racing) {
            int n = this.nitro();
            if (n > 0) {
               this.entityData.set(NITRO, n == 1 ? -160 : n - 1);
            } else if (n < 0) {
               this.entityData.set(NITRO, n + 1);
            }

            this.raceFlight(pilot);
         } else {
            if (pilot == null) {
               this.held = false;
               this.returnArmed = false;
               this.returnHold = 0;
               this.skipArmed = false;
               if (!this.flying() && this.isVehicle()) {
                  this.ejectPassengers();
               }
            }

            boolean pressing = this.held && l.getGameTime() - this.lastControl <= 20L;
            if (this.loadedFlight) {
               this.loadedFlight = false;
               this.setTilt(0.0F);
               this.arriveAt(Planet.at(this.level(), this.getX()));
               if (this.inSpace()) {
                  if (pilot == null && !this.getPassengers().isEmpty()) {
                     this.state(this.away() ? 12 : 5, 0);
                  } else {
                     this.enterFreeOrbit();
                  }
               } else if (!this.flying() && !(this.getY() > 340.0)) {
                  this.state(this.away() ? 8 : 0, 0);
               } else {
                  this.state(this.away() ? 12 : 5, 0);
               }

               this.held = false;
               pressing = false;
            }

            if (pilot == null
               && this.flying()
               && (!this.inSpace() || this.phase() != 15 || !this.getPassengers().isEmpty())
               && this.phase() != 5
               && this.phase() != 6
               && this.phase() != 12
               && this.phase() != 14) {
               this.setTilt(0.0F);
               this.state(this.away() ? 12 : 5, 0);
               this.held = false;
            }

            if (this.phase() <= 2 && pilot == null) {
               this.state(0, 0);
               this.held = false;
            } else {
               int n = this.nitro();
               if (n > 0) {
                  this.entityData.set(NITRO, n == 1 ? -160 : n - 1);
               } else if (n < 0) {
                  this.entityData.set(NITRO, n + 1);
               }

               if (this.phase() != 15 && this.nitro() > 0) {
                  this.entityData.set(NITRO, -160);
               }

               int skip = this.canSkip() && pilot != null && pressing && this.skipArmed ? this.skipHold() + 1 : 0;
               this.entityData.set(SKIP_HOLD, skip);
               if (skip >= 40) {
                  OmitirViaje.pedir(this, pilot);
               } else {
                  switch (this.phase()) {
                     case 0:
                        if (pressing) {
                           if (!this.away() && !SeasonGates.open(Feature.GLEBA, pilot)) {
                              SeasonGates.tellClosed(pilot, Feature.GLEBA);
                              this.held = false;
                           } else if (!this.fueled()) {
                              P.sendOverlayMessage(pilot, Component.literal("Necesitás al menos " + tripFuel() + "% de gasolina para viajar."));
                              this.held = false;
                           } else if (!this.clearLaunch()) {
                              P.sendOverlayMessage(pilot, Component.literal("Necesitás una plataforma completa, en el mundo normal y con el cielo despejado."));
                              this.held = false;
                           } else {
                              this.state(1, 1);
                              this.sound(ShipSounds.IGNITION, 0.9F, 1.0F);
                           }
                        }
                        break;
                     case 1:
                        if (!pressing) {
                           this.state(0, 0);
                        } else {
                           int charge = this.progress() + 1;
                           if (charge >= 100) {
                              this.state(2, 60);
                           } else {
                              this.entityData.set(PROGRESS, charge);
                           }
                        }
                        break;
                     case 2:
                        int left = this.progress();
                        if (left % 20 == 0) {
                           this.sound(ShipSounds.COUNTDOWN, 0.8F, left == 20 ? 1.5F : 1.0F);
                        }

                        if (left <= 1) {
                           if (!this.clearLaunch()) {
                              this.state(0, 0);
                              P.sendOverlayMessage(pilot, Component.literal("Despegue cancelado: hay un obstáculo sobre la nave."));
                           } else if (!this.fueled()) {
                              this.state(0, 0);
                              P.sendOverlayMessage(pilot, Component.literal("Necesitás al menos " + tripFuel() + "% de gasolina para viajar."));
                           } else {
                              this.entityData.set(DESTINATION, Planet.GLEBA.ordinal());
                              this.state(3, 0);
                              this.sound(ShipSounds.LIFTOFF, 2.5F, 1.0F);
                              MutableComponent text = Component.literal("\ud83d\ude80 ")
                                 .withColor(15230309)
                                 .append(Component.literal(P.name(pilot.getGameProfile())).withColor(16719904).withStyle(ChatFormatting.BOLD))
                                 .append(Component.literal(" despegó en una nave").withColor(15230309));
                              if (this.getPassengers().size() > 1) {
                                 text.append(Component.literal(" junto a ").withColor(15230309))
                                    .append(
                                       Component.literal(((Entity)this.getPassengers().get(1)).getName().getString())
                                          .withColor(16719904)
                                          .withStyle(ChatFormatting.BOLD)
                                    );
                              }

                              l.getServer().getPlayerList().broadcastSystemMessage(text.append(Component.literal(".").withColor(15230309)), false);
                           }
                        } else {
                           this.entityData.set(PROGRESS, left - 1);
                        }
                        break;
                     case 3:
                        if (pilot == null) {
                           this.state(5, 0);
                        } else {
                           this.burn(0.012);
                           double speed = Math.min(1.0, 0.1 + this.progress() * 0.1);
                           this.entityData.set(PROGRESS, this.progress() + 1);
                           if (this.getY() >= 780.0) {
                              this.enterFreeOrbit();
                           } else {
                              this.travel(speed);
                              if (this.phase() == 3 && this.crossIntoSpace()) {
                                 return;
                              }
                           }
                        }
                        break;
                     case 4:
                     case 10:
                        this.enterFreeOrbit();
                        break;
                     case 5:
                     case 6:
                     case 12:
                     case 14:
                        if (this.inSpace()) {
                           this.spaceDescent();
                        } else {
                           this.descend();
                        }
                        break;
                     case 7:
                     case 9:
                        int nextx = this.progress() + 1;
                        this.burn(0.05);
                        if (nextx < 100) {
                           this.travelForward(0.18 + 1.1 * smooth(nextx / 100.0F));
                        } else {
                           this.setDeltaMovement(Vec3.ZERO);
                        }

                        if (nextx == 100) {
                           this.entityData.set(PROGRESS, nextx);
                           if (this.transfer(this.phase() == 9)) {
                              return;
                           }

                           for (Entity rider : this.getPassengers()) {
                              if (rider instanceof ServerPlayer player) {
                                 P.sendOverlayMessage(player, 
                                    Component.literal("Salto cancelado: no se encontró un aterrizaje seguro. La nave vuelve a su plataforma.")
                                 );
                              }
                           }

                           this.setTilt(0.0F);
                           BlockPos safe = this.away() ? this.redSite : this.home;
                           ar.hombrosafio.compat.P.teleport(this, 
                              new DimensionTransition(
                                 (ServerLevel)this.level(),
                                 new Vec3(safe.getX() + 0.5, this.getY(), safe.getZ() + 0.5),
                                 Vec3.ZERO,
                                 this.getYRot(),
                                 0.0F,
                                 DimensionTransition.DO_NOTHING
                              )
                           );
                           this.state(this.away() ? 12 : 5, 0);
                        } else if (nextx >= 200) {
                           this.enterFreeOrbit();
                           this.held = false;
                           this.returnHold = 0;
                           this.returnArmed = false;
                           this.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.55F, this.away() ? 1.15F : 0.8F);
                        } else {
                           this.entityData.set(PROGRESS, nextx);
                        }
                        break;
                     case 8:
                        this.setDeltaMovement(Vec3.ZERO);
                        if (pilot == null) {
                           this.entityData.set(PROGRESS, 0);
                        } else {
                           this.returnHold = this.returnArmed && pressing ? this.returnHold + 1 : 0;
                           this.entityData.set(PROGRESS, this.returnHold);
                           if (this.returnHold >= 40) {
                              if (!this.fueled()) {
                                 P.sendOverlayMessage(pilot, Component.literal("Necesitás al menos " + tripFuel() + "% de gasolina para regresar."));
                                 this.held = false;
                                 this.returnHold = 0;
                                 this.entityData.set(PROGRESS, 0);
                              } else {
                                 this.state(13, 0);
                                 this.held = false;
                                 this.returnArmed = false;
                              }
                           }
                        }
                        break;
                     case 11:
                        this.setDeltaMovement(Vec3.ZERO);
                        int next = this.progress() + 1;
                        this.setTilt(77.3F * (1.0F - smooth(next / 60.0F)));
                        if (next >= 60) {
                           this.setTilt(0.0F);
                           this.state(this.away() ? 12 : 5, 0);
                        } else {
                           this.entityData.set(PROGRESS, next);
                        }
                        break;
                     case 13:
                        this.setTilt(0.0F);
                        this.burn(0.012);
                        if (this.getY() >= 780.0) {
                           this.enterFreeOrbit();
                        } else {
                           this.travel(0.5);
                           if (this.phase() == 13 && this.crossIntoSpace()) {
                              return;
                           }
                        }
                        break;
                     case 15:
                        this.freeOrbit(l, pilot, pressing);
                        break;
                     default:
                        this.state(0, 0);
                  }

                  for (Entity rider : this.getPassengers()) {
                     rider.fallDistance = (float)(0.0);
                     if (rider instanceof LivingEntity living) {
                        OxygenTanks.refill(living, 80);
                     }
                  }
               }
            }
         }
      }
   }

   private void enterFreeOrbit() {
      this.state(15, 0);
      this.setDeltaMovement(Vec3.ZERO);
      this.held = false;
      this.aimArmed = false;
      this.aimHold = 0;
      this.returnHold = 0;
      this.thrust = 0;
      this.lookYaw = this.getYRot();
      this.lookPitch = this.tilt() - 90.0F;
   }

   private void freeOrbit(ServerLevel l, ServerPlayer pilot, boolean pressing) {
      if (pilot == null) {
         if (this.inSpace() && this.getPassengers().isEmpty()) {
            this.park(l);
         } else {
            this.setTilt(0.0F);
            this.state(this.away() ? 12 : 5, 0);
         }
      } else {
         this.parkIdle = 0;
         this.unforce();
         boolean fresh = l.getGameTime() - this.lastControl <= 20L;
         this.setYRot(Mth.rotLerp(0.2F, this.getYRot(), this.lookYaw));
         this.setTilt(Mth.lerp(0.2F, this.tilt(), Math.clamp(90.0F + this.lookPitch, 0.0F, 180.0F)));
         double max = Settings.NAVE_VELOCIDAD.get() / 20.0;
         double burn = Settings.NAVE_CONSUMO.get() / 1200.0;
         if (fresh && this.boost && this.nitro() == 0 && this.fuel() > 0) {
            this.entityData.set(NITRO, 80);
            this.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.6F, 0.6F);
            this.sound(ShipSounds.LIFTOFF, 0.9F, 1.4F);
         }

         boolean nitro = this.boosting() && this.fuel() > 0;
         if (this.boosting() && this.fuel() <= 0) {
            this.entityData.set(NITRO, -160);
         }

         Vec3 v = this.getDeltaMovement();
         double before = v.length();
         if (nitro) {
            this.burn(burn * 4.0);
            v = v.add(this.noseDirection().scale(max * 0.045 * 3.0));
         } else if (fresh && this.thrust > 0) {
            if (this.burn(burn)) {
               v = v.add(this.noseDirection().scale(max * 0.045));
            } else if (this.tickCount % 40 == 0) {
               P.sendOverlayMessage(pilot, 
                  Component.literal("Sin combustible: apuntá abajo y mantené CTRL para volver a casa con el piloto automático.").withColor(16747098)
               );
            }
         } else if (fresh && this.thrust < 0) {
            v = v.scale(0.86);
         }

         double top = nitro ? max * 2.5 : max;
         v = v.scale(0.99);
         if (v.length() > top) {
            v = v.normalize().scale(Math.max(top, Math.min(v.length(), before * 0.97)));
         }

         double floor = this.inSpace() ? -1.0E9 : 640.0;
         double ceiling = this.inSpace() ? 6000.0 : Math.min(P.getMaxY(this.level()) + 400, 960.0);
         if (this.getY() < floor) {
            v = new Vec3(v.x, Math.max(v.y, (floor - this.getY()) * 0.05), v.z);
         }

         if (this.getY() > ceiling) {
            v = new Vec3(v.x, Math.min(v.y, (ceiling - this.getY()) * 0.05), v.z);
         }

         BlockPos center = this.away() ? this.redSite : this.home;
         double dx = this.getX() - (center.getX() + 0.5);
         double dz = this.getZ() - (center.getZ() + 0.5);
         double r = Math.hypot(dx, dz);
         double limit = Settings.NAVE_RADIO.get();
         if (!this.inSpace() && r > limit) {
            v = v.add(-dx / r * 0.06, 0.0, -dz / r * 0.06);
            if (this.tickCount % 20 == 0) {
               P.sendOverlayMessage(pilot, Component.literal("Límite de la órbita: volvé hacia tu plataforma.").withColor(16763238));
            }
         }

         if (this.inSpace() && r > limit && this.getY() + v.y < 568.0) {
            v = new Vec3(v.x, Math.max(v.y, (568.0 - this.getY()) * 0.2), v.z);
            if (this.tickCount % 40 == 0) {
               P.sendOverlayMessage(pilot, 
                  Component.literal("Muy lejos de tu plataforma para bajar: apuntá abajo y mantené CTRL para volver con el piloto automático.")
                     .withColor(16763238)
               );
            }
         }

         this.setDeltaMovement(v);
         this.move(MoverType.SELF, v);
         if (this.inSpace() && this.getY() < 560.0) {
            this.reenter();
         } else {
            int target = this.aim();
            this.aimHold = pressing && this.aimArmed && target != 0 ? this.aimHold + 1 : 0;
            this.entityData.set(PROGRESS, this.aimHold);
            if (this.aimHold >= 40) {
               this.aimHold = 0;
               this.held = false;
               this.aimArmed = false;
               if (target == 1) {
                  this.beginJump(pilot, this.away(), Planet.GLEBA);
               } else if (target == 3) {
                  this.beginJump(pilot, false, Planet.THALASSA);
               } else {
                  this.state(this.away() ? 12 : 5, 0);
                  this.setDeltaMovement(0.0, -0.2, 0.0);
               }
            }
         }
      }
   }

   private void beginJump(ServerPlayer pilot, boolean returning, Planet to) {
      if (this.fuel() < 10) {
         P.sendOverlayMessage(pilot, Component.literal("Necesitás al menos 10% de gasolina para saltar.").withColor(16747098));
      } else if (!returning && to == Planet.THALASSA && !SeasonGates.open(Feature.THALASSA, pilot)) {
         SeasonGates.tellClosed(pilot, Feature.THALASSA);
      } else {
         this.entityData.set(DESTINATION, (returning ? Planet.EARTH : to).ordinal());
         this.state(returning ? 9 : 7, 0);
         this.held = false;
         this.returnHold = 0;
         this.returnArmed = false;
         this.sound(ShipSounds.JUMP, 1.5F, 1.0F);
      }
   }

   private static float smooth(float t) {
      t = Math.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private void travelForward(double speed) {
      Vec3 movement = this.noseDirection().scale(speed);
      this.setDeltaMovement(movement);
      this.move(MoverType.SELF, movement);
   }

   private boolean transfer(boolean returning) {
      MinecraftServer server = ((ServerLevel)this.level()).getServer();
      Planet to = returning ? Planet.EARTH : (this.destination().away() ? this.destination() : Planet.GLEBA);
      Planet from = this.planet();
      ServerLevel space = this.inSpace() ? SpaceWorld.level(server, to) : null;
      ServerLevel planetLevel = server.getLevel(to.key());
      ServerLevel target = space != null ? space : planetLevel;
      if (target != null && planetLevel != null) {
         if (!returning) {
            BlockPos landing = this.landingOn(server, to);
            if (landing == null) {
               return false;
            }

            this.redSite = landing;
         }

         BlockPos site = returning ? this.home : this.redSite;
         double angle = target.getRandom().nextDouble() * Math.PI * 2.0;
         double drift = returning ? 0.0 : 12.0 + target.getRandom().nextDouble() * 10.0;
         Spaceship ship = this.moveTo(
            target, new Vec3(site.getX() + 0.5 + Math.cos(angle) * drift, 780.0, site.getZ() + 0.5 + Math.sin(angle) * drift), to, Vec3.ZERO
         );
         if (returning && ship != null) {
            ServerLevel left = server.getLevel(from.key());
            if (left != null && from.away()) {
               GlebaLandingPlatform.get(left).release(this.getUUID());
            }
         } else if (ship == null && !returning) {
            GlebaLandingPlatform.get(planetLevel).release(this.getUUID());
         }

         return ship != null;
      } else {
         return false;
      }
   }

   private BlockPos landingOn(MinecraftServer server, Planet to) {
      return to == Planet.THALASSA ? ThalassaWorld.landing(server, this.getUUID()) : RedPlanetWorld.landing(server, this.owner, this.getUUID());
   }

   private Spaceship moveTo(ServerLevel target, Vec3 pos, Planet arrive, Vec3 velocity) {
      this.unforce();

      for (Entity rider : this.getPassengers()) {
         this.positionRider(rider);
      }

      if (!(
         ar.hombrosafio.compat.P.teleport(this, new DimensionTransition(target, pos, velocity, this.getYRot(), this.getXRot(), DimensionTransition.DO_NOTHING)) instanceof Spaceship ship
      )) {
         return null;
      } else {
         ship.loadedFlight = false;
         ship.arriveAt(arrive);
         ship.entityData.set(DESTINATION, (Integer)this.entityData.get(DESTINATION));
         ship.redSite = this.redSite;
         ship.home(this.home);
         ship.skipArmed = this.skipArmed;
         ship.held = false;
         ship.returnArmed = false;
         ship.returnHold = 0;
         ship.aimArmed = this.aimArmed;
         ship.thrust = this.thrust;
         ship.lookYaw = this.lookYaw;
         ship.lookPitch = this.lookPitch;
         ship.lastControl = this.lastControl;
         ship.setDeltaMovement(velocity);

         for (Entity rider : ship.getPassengers()) {
            ship.positionRider(rider);
         }

         return ship;
      }
   }

   private boolean crossIntoSpace() {
      if (!this.inSpace() && !(this.getY() < 600.0)) {
         Planet here = Planet.of(this.level());
         ServerLevel space = SpaceWorld.level(((ServerLevel)this.level()).getServer(), here);
         return space == null ? false : this.moveTo(space, new Vec3(this.getX(), this.getY(), this.getZ()), here, this.getDeltaMovement()) != null;
      } else {
         return false;
      }
   }

   private void reenter() {
      Planet planet = this.planet();
      ServerLevel target = ((ServerLevel)this.level()).getServer().getLevel(planet.key());
      if (target != null) {
         if (this.phase() != 5 && this.phase() != 12) {
            this.state(planet.away() ? 12 : 5, 0);
         }

         Spaceship ship = this.moveTo(target, new Vec3(this.getX(), this.getY(), this.getZ()), planet, this.getDeltaMovement());
         if (ship != null) {
            ship.state(planet.away() ? 12 : 5, 0);
         }
      }
   }

   private void spaceDescent() {
      if (this.phase() == 6) {
         this.state(5, 0);
      } else if (this.phase() == 14) {
         this.state(12, 0);
      }

      this.unforce();
      this.parkIdle = 0;
      BlockPos site = this.away() ? this.redSite : this.home;
      double hx = site.getX() + 0.5 - this.getX();
      double hz = site.getZ() + 0.5 - this.getZ();
      double across = Math.hypot(hx, hz);
      double down = Math.min(3.5, (Math.max(0.0, -this.getDeltaMovement().y) + 0.08) * 0.98);
      double side = across > 1.0 ? Math.min(across > 200.0 ? 12.0 : 3.0, across * 0.05) : 0.0;
      if (across > 200.0) {
         down = Math.clamp((this.getY() - 600.0) * 0.05, -1.0, 1.0);
      }

      Vec3 v = new Vec3(across > 1.0 ? hx / across * side : 0.0, -down, across > 1.0 ? hz / across * side : 0.0);
      this.setTilt(Mth.lerp(0.1F, this.tilt(), 0.0F));
      this.setDeltaMovement(v);
      this.setPos(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);
      if (this.getY() < 560.0) {
         this.reenter();
      }
   }

   private void park(ServerLevel l) {
      Vec3 v = this.getDeltaMovement().scale(0.85);
      if (v.lengthSqr() < 1.0E-5) {
         v = Vec3.ZERO;
      }

      this.setDeltaMovement(v);
      if (v != Vec3.ZERO) {
         this.setPos(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);
      }

      this.forceChunk(l);
      boolean near = false;

      for (ServerPlayer p : l.players()) {
         if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) < 9216.0) {
            near = true;
            break;
         }
      }

      this.parkIdle = near ? 0 : this.parkIdle + 1;
      if (this.parkIdle >= 600) {
         this.parkIdle = 0;
         this.state(this.away() ? 12 : 5, 0);
      }
   }

   private void forceChunk(ServerLevel l) {
      ChunkPos chunk = this.chunkPosition();
      if (!this.hasForced || this.forcedX != chunk.x || this.forcedZ != chunk.z || this.tickCount % 100 == 0) {
         if (this.hasForced && (this.forcedX != chunk.x || this.forcedZ != chunk.z)) {
            this.unforce();
         }

         l.setChunkForced(chunk.x, chunk.z, true);
         this.hasForced = true;
         this.forcedX = chunk.x;
         this.forcedZ = chunk.z;
      }
   }

   private void unforce() {
      if (this.hasForced && this.level() instanceof ServerLevel l) {
         this.hasForced = false;
         if (SpaceWorld.is(l)) {
            l.setChunkForced(this.forcedX, this.forcedZ, false);
         }
      }
   }

   private void descend() {
      boolean red = this.away();
      double target = (red ? this.redSite : this.home).getY() + 0.125;

      for (double[] offset : new double[][]{{0.0, 0.0}, {-1.5, -1.5}, {-1.5, 1.5}, {1.5, -1.5}, {1.5, 1.5}}) {
         Vec3 from = this.position().add(offset[0], 0.05, offset[1]);
         Vec3 to = from.add(0.0, -96.0, 0.0);
         if (this.level().hasChunkAt(BlockPos.containing(to))) {
            BlockHitResult hit = this.level().clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, this));
            if (hit.getType() != Type.MISS) {
               target = Math.max(target, hit.getLocation().y);
            }
         }
      }

      double distance = Math.max(0.0, this.getY() - target);
      double speed = Math.max(0.0, -this.getDeltaMovement().y);
      if ((this.phase() == 5 || this.phase() == 12) && distance <= speed * speed / 0.24 + 12.0) {
         this.state(red ? 14 : 6, 0);
         this.sound(ShipSounds.LANDING, 1.6F, 1.0F);
      }

      if (this.phase() != 6 && this.phase() != 14) {
         speed = Math.min(3.5, (speed + 0.08) * 0.98);
      } else {
         double allowed = Math.max(0.1, Math.sqrt(0.17 * Math.max(0.0, distance - 0.6)));
         speed = Math.min(speed + 0.04, Math.max(allowed, speed - 0.14));
      }

      double dy = -Math.min(speed, distance);
      double dx = 0.0;
      double dz = 0.0;
      BlockPos site = red ? this.redSite : this.home;
      double hx = site.getX() + 0.5 - this.getX();
      double hz = site.getZ() + 0.5 - this.getZ();
      double across = Math.hypot(hx, hz);
      if (across >= 0.08) {
         double sideways = across > 6.0 ? Math.min(3.0, Math.max(0.35, across * 0.05)) : Math.min(0.35, across * 0.035);
         dx = hx / across * Math.min(sideways, across);
         dz = hz / across * Math.min(sideways, across);
         if (across > 6.0) {
            dy = -Math.min(speed, Math.max(0.0, distance - 200.0));
         }
      }

      this.setTilt(Mth.lerp(0.1F, this.tilt(), 0.0F));
      boolean aligned = across < 0.08;
      if (!aligned && distance < 4.0) {
         dy = 0.0;
      }

      double before = this.getY();
      this.setDeltaMovement(dx, dy, dz);
      this.move(MoverType.SELF, this.getDeltaMovement());
      if (aligned && (distance <= 0.11 || Math.abs(this.getY() - before - dy) > 0.001)) {
         if (distance <= 0.11) {
            this.setPos(site.getX() + 0.5, target, site.getZ() + 0.5);
         }

         this.setTilt(0.0F);
         this.setDeltaMovement(Vec3.ZERO);
         this.state(red ? 8 : 0, 0);
         this.held = false;
         this.returnArmed = false;
      }
   }

   private void travel(double dy) {
      AABB next = this.getBoundingBox().move(0.0, dy, 0.0);
      if (!this.level().noCollision(this, next)) {
         this.setDeltaMovement(Vec3.ZERO);
         this.state(5, 0);
         this.held = false;
      } else {
         this.setDeltaMovement(0.0, dy, 0.0);
         this.move(MoverType.SELF, this.getDeltaMovement());
      }
   }

   private void sound(SoundEvent s, float volume, float pitch) {
      this.level().playSound(null, this.getX(), this.getY(), this.getZ(), s, SoundSource.NEUTRAL, volume, pitch);
   }

   public void remove(RemovalReason reason) {
      if (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION) {
         this.unforce();
      }

      if (reason.shouldDestroy() && this.level() instanceof ServerLevel l) {
         for (Planet planet : Planet.values()) {
            if (planet.away()) {
               ServerLevel away = l.getServer().getLevel(planet.key());
               if (away != null) {
                  GlebaLandingPlatform.get(away).release(this.getUUID());
               }
            }
         }
      }

      super.remove(reason);
   }

   public boolean hurt(DamageSource source, float damage) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel l)) return false;
      if (source.is(DamageTypes.GENERIC_KILL)) {
         this.ejectPassengers();
         this.discard();
         return true;
      } else {
         return false;
      }
   }

   public boolean racing() {
      return this.racing;
   }

   public void race(boolean locked) {
      if (!this.racing || this.phase() != 15) {
         this.racing = true;
         this.enterFreeOrbit();
         this.setTilt(90.0F);
         this.tiltO = 90.0F;
         this.lookYaw = this.getYRot();
         this.lookPitch = 0.0F;
      }

      this.raceLocked = locked;
      this.fuel(100);
      if (locked) {
         this.setDeltaMovement(Vec3.ZERO);
      }
   }

   public void raceNitroReady() {
      if (this.nitro() < 0) {
         this.entityData.set(NITRO, 0);
      }
   }

   public boolean shouldBeSaved() {
      return !this.racing && super.shouldBeSaved();
   }

   private void raceFlight(ServerPlayer pilot) {
      this.fuel(100);
      this.entityData.set(PROGRESS, 0);
      this.setYRot(Mth.rotLerp(0.2F, this.getYRot(), this.lookYaw));
      this.setTilt(Mth.lerp(0.2F, this.tilt(), Math.clamp(90.0F + this.lookPitch, 0.0F, 180.0F)));
      if (pilot != null && !this.raceLocked) {
         boolean fresh = this.level().getGameTime() - this.lastControl <= 20L;
         double max = Settings.NAVE_VELOCIDAD.get() / 20.0;
         if (fresh && this.boost && this.nitro() == 0) {
            this.entityData.set(NITRO, 80);
            this.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.6F, 0.6F);
            this.sound(ShipSounds.LIFTOFF, 0.9F, 1.4F);
         }

         boolean nitro = this.boosting();
         Vec3 v = this.getDeltaMovement();
         double before = v.length();
         if (nitro) {
            v = v.add(this.noseDirection().scale(max * 0.045 * 3.0));
         } else if (fresh && this.thrust > 0) {
            v = v.add(this.noseDirection().scale(max * 0.045));
         } else if (fresh && this.thrust < 0) {
            v = v.scale(0.86);
         }

         double top = nitro ? max * 2.5 : max;
         v = v.scale(0.99);
         if (v.length() > top) {
            v = v.normalize().scale(Math.max(top, Math.min(v.length(), before * 0.97)));
         }

         this.setDeltaMovement(v);
         this.move(MoverType.SELF, v);
         if (this.horizontalCollision || this.verticalCollision) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.5));
         }
      } else {
         this.setDeltaMovement(Vec3.ZERO);
         if (this.nitro() > 0) {
            this.entityData.set(NITRO, 0);
         }
      }
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out$) {
      ValueOutput out = new ValueOutput(out$, this.registryAccess());
      out.putInt("Color", this.color());
      out.putInt("Phase", this.phase());
      out.putInt("Progress", this.progress());
      out.putInt("Fuel", this.fuel());
      out.putInt("FuelVersion", 2);
      out.putLong("Home", this.home.asLong());
      out.putLong("RedSite", this.redSite.asLong());
      out.putBoolean("RedPlanet", this.redPlanet());
      out.putInt("Planet", this.planet().ordinal());
      out.putInt("Destination", this.destination().ordinal());
      out.putFloat("Tilt", this.tilt());
      if (this.owner != null) {
         out.putString("Owner", this.owner.toString());
      }

      out.putString("OwnerName", this.ownerLabel());
      if (this.hasForced) {
         out.putInt("ForcedX", this.forcedX);
         out.putInt("ForcedZ", this.forcedZ);
      }
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
      this.color(in.getIntOr("Color", 15330793));
      this.fuel(savedFuel(in.getIntOr("Fuel", in.getBooleanOr("Fueled", false) ? 1 : 0), in.getIntOr("FuelVersion", 0)));
      this.home(BlockPos.of(in.getLongOr("Home", BlockPos.containing(this.getX(), this.getY() - 0.125, this.getZ()).asLong())));
      this.redSite = BlockPos.of(in.getLongOr("RedSite", 0L));
      this.ownerName = in.getStringOr("OwnerName", "");

      try {
         this.owner = UUID.fromString(in.getStringOr("Owner", ""));
      } catch (IllegalArgumentException ex) {
         this.owner = null;
      }

      this.state(Math.clamp(in.getIntOr("Phase", 0), 0, 15), Math.clamp(in.getIntOr("Progress", 0), 0, 100000));
      boolean red = in.getBooleanOr("RedPlanet", false);
      this.arriveAt(Planet.byId(in.getIntOr("Planet", red ? 1 : 0)));
      this.entityData.set(DESTINATION, in.getIntOr("Destination", Planet.GLEBA.ordinal()));
      this.setTilt(in.getFloatOr("Tilt", 0.0F));
      this.tiltO = this.tilt();
      this.loadedFlight = true;
      Optional<Integer> fx = in.getInt("ForcedX");
      Optional<Integer> fz = in.getInt("ForcedZ");
      this.hasForced = fx.isPresent() && fz.isPresent();
      if (this.hasForced) {
         this.forcedX = (Integer)fx.get();
         this.forcedZ = (Integer)fz.get();
      }
   }
}
