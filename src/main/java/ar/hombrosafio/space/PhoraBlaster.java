package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.gulag.Gulag;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class PhoraBlaster extends Item {
   public static final PhoraBlaster.Spec SPEC_RIFLE = new PhoraBlaster.Spec(
      "phora_blaster",
      "RIFLE",
      30,
      3,
      38,
      750,
      3.5F,
      1.5F,
      0.3F,
      4,
      56.0,
      0.048,
      0.004,
      true,
      false,
      false,
      0.72F,
      0.42F,
      0.85F,
      0.45F,
      0.36F,
      1.0F,
      -0.69F,
      0.56F,
      0.24F,
      -0.185F,
      -0.66F,
      -0.147F,
      -0.5F
   );
   public static final PhoraBlaster.Spec SPEC_SNIPER = new PhoraBlaster.Spec(
      "phora_sniper",
      "SNIPER",
      5,
      24,
      50,
      220,
      16.0F,
      2.0F,
      0.52F,
      10,
      128.0,
      0.095,
      0.0,
      false,
      true,
      false,
      0.24F,
      0.28F,
      3.2F,
      2.2F,
      0.55F,
      1.45F,
      -0.84F,
      0.56F,
      0.26F,
      -0.2F,
      -0.64F,
      -0.168F,
      -0.46F
   );
   public static final PhoraBlaster.Spec SPEC_PISTOL = new PhoraBlaster.Spec(
      "phora_pistol",
      "PISTOL",
      15,
      4,
      24,
      450,
      5.5F,
      1.65F,
      0.22F,
      4,
      40.0,
      0.025,
      0.002,
      false,
      false,
      true,
      0.84F,
      0.55F,
      1.25F,
      0.7F,
      0.25F,
      0.72F,
      -0.36F,
      0.62F,
      0.2F,
      -0.19F,
      -0.54F,
      -0.132F,
      -0.44F
   );
   public static final float DAMAGE = SPEC_RIFLE.damage();
   public static final int MAGAZINE = SPEC_RIFLE.magazine();
   public static final int FIRE_INTERVAL = SPEC_RIFLE.fireInterval();
   public static final int RELOAD_TICKS = SPEC_RIFLE.reloadTicks();
   public static final int DURABILITY = SPEC_RIFLE.durability();
   public static final double RANGE = SPEC_RIFLE.range();
   public static final double HIP_SPREAD = SPEC_RIFLE.hipSpread();
   public static final float BEAM_WIDTH = SPEC_RIFLE.beamWidth();
   public static final int BEAM_LIFE = SPEC_RIFLE.beamLife();
   public static DataComponentType<PhoraBlaster.Magazine> MAGAZINE_DATA;
   public static SoundEvent SOUND_FIRE;
   public static SoundEvent SOUND_SNIPER_FIRE;
   public static SoundEvent SOUND_PISTOL_FIRE;
   public static SoundEvent SOUND_EMPTY;
   public static SoundEvent SOUND_RELOAD_START;
   public static SoundEvent SOUND_RELOAD_FINISH;
   public static SoundEvent SOUND_HIT;
   public static SoundEvent SOUND_HEADSHOT;
   private static final Map<UUID, Long> LAST_SHOT = new HashMap();
   private final PhoraBlaster.Spec spec;

   public static boolean isWeapon(ItemStack stack) {
      return stack.getItem() instanceof PhoraBlaster;
   }

   public static PhoraBlaster weaponOf(ItemStack stack) {
      return stack.getItem() instanceof PhoraBlaster gun ? gun : null;
   }

   public static PhoraBlaster.Spec specOf(ItemStack stack) {
      return stack.getItem() instanceof PhoraBlaster gun ? gun.spec() : SPEC_RIFLE;
   }

   public static PhoraBlaster.Magazine magazine(ItemStack stack) {
      PhoraBlaster.Magazine m = (PhoraBlaster.Magazine)stack.get(MAGAZINE_DATA);
      return m == null ? new PhoraBlaster.Magazine(specOf(stack).magazine(), 0L) : m;
   }

   public PhoraBlaster(PhoraBlaster.Spec spec, Properties properties) {
      super(properties);
      this.spec = spec;
   }

   public PhoraBlaster.Spec spec() {
      return this.spec;
   }

   public static SoundEvent fireSound(PhoraBlaster.Spec spec) {
      if (spec.scoped()) {
         return SOUND_SNIPER_FIRE;
      } else {
         return spec.pistolGrip() ? SOUND_PISTOL_FIRE : SOUND_FIRE;
      }
   }

   private static SoundEvent sound(String name) {
      ResourceLocation id = Spaceflight.id(name);
      return (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
   }

   static void register() {
      SOUND_FIRE = sound("blaster.fire");
      SOUND_SNIPER_FIRE = sound("blaster.sniper_fire");
      SOUND_PISTOL_FIRE = sound("blaster.pistol_fire");
      SOUND_EMPTY = sound("blaster.empty");
      SOUND_RELOAD_START = sound("blaster.reload_start");
      SOUND_RELOAD_FINISH = sound("blaster.reload_finish");
      SOUND_HIT = sound("blaster.hit");
      SOUND_HEADSHOT = sound("blaster.headshot");
      MAGAZINE_DATA = (DataComponentType<PhoraBlaster.Magazine>)Registry.register(
         BuiltInRegistries.DATA_COMPONENT_TYPE,
         Spaceflight.id("blaster_magazine"),
         DataComponentType.<PhoraBlaster.Magazine>builder().persistent(PhoraBlaster.Magazine.CODEC).networkSynchronized(PhoraBlaster.Magazine.STREAM).build()
      );
      PayloadTypeRegistry.playC2S().register(PhoraBlaster.Fire.TYPE, PhoraBlaster.Fire.CODEC);
      PayloadTypeRegistry.playC2S().register(PhoraBlaster.Reload.TYPE, PhoraBlaster.Reload.CODEC);
      PayloadTypeRegistry.playS2C().register(PhoraBlaster.Hit.TYPE, PhoraBlaster.Hit.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(PhoraBlaster.Fire.TYPE, (v, c) -> c.server().execute(() -> trigger(c.player(), v.aiming())));
      ServerPlayNetworking.registerGlobalReceiver(PhoraBlaster.Reload.TYPE, (v, c) -> c.server().execute(() -> reload(c.player())));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, s) -> LAST_SHOT.remove(h.player.getUUID()));
   }

   public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level l$, Entity owner, int i$, boolean b$) {
      if (!(l$ instanceof net.minecraft.server.level.ServerLevel level)) return;
      EquipmentSlot slot = b$ ? EquipmentSlot.MAINHAND : owner instanceof net.minecraft.world.entity.LivingEntity v$ && v$.getOffhandItem() == stack ? EquipmentSlot.OFFHAND : null;
      PhoraBlaster.Magazine m = magazine(stack);
      if (m.reloading() && level.getGameTime() >= m.reloadEnd()) {
         stack.set(MAGAZINE_DATA, new PhoraBlaster.Magazine(this.spec.magazine(), 0L));
         level.playSound(null, owner.blockPosition(), SOUND_RELOAD_FINISH, SoundSource.PLAYERS, 0.65F, 1.0F);
      }
   }

   public static boolean trigger(ServerPlayer p, boolean aiming) {
      ItemStack stack = p.getMainHandItem();
      PhoraBlaster gun = weaponOf(stack);
      if (gun != null && !p.isSpectator() && !Gulag.blocksBlaster(p)) {
         PhoraBlaster.Spec s = gun.spec();
         ServerLevel l = ((net.minecraft.server.level.ServerLevel)p.level());
         long now = l.getGameTime();
         Long last = (Long)LAST_SHOT.get(p.getUUID());
         if (last != null && now - last < s.fireInterval() - 1 && now >= last) {
            return false;
         } else {
            PhoraBlaster.Magazine m = magazine(stack);
            if (m.reloading()) {
               return false;
            } else if (m.ammo() <= 0) {
               l.playSound(null, p.blockPosition(), SOUND_EMPTY, SoundSource.PLAYERS, 0.7F, 1.0F);
               reload(p);
               return false;
            } else {
               Gulag.onDeathmatchShot(p);
               LAST_SHOT.put(p.getUUID(), now);
               stack.set(MAGAZINE_DATA, new PhoraBlaster.Magazine(m.ammo() - 1, 0L));
               LivingEntity victim = fire(l, p, InteractionHand.MAIN_HAND, aiming ? s.adsSpread() : s.hipSpread());
               P.hurtAndBreak(stack, 1, p, InteractionHand.MAIN_HAND);
               return victim != null;
            }
         }
      } else {
         return false;
      }
   }

   public static void reload(ServerPlayer p) {
      ItemStack stack = p.getMainHandItem();
      PhoraBlaster gun = weaponOf(stack);
      if (gun != null) {
         PhoraBlaster.Spec s = gun.spec();
         PhoraBlaster.Magazine m = magazine(stack);
         if (!m.reloading() && m.ammo() < s.magazine()) {
            ServerLevel l = ((net.minecraft.server.level.ServerLevel)p.level());
            stack.set(MAGAZINE_DATA, new PhoraBlaster.Magazine(m.ammo(), l.getGameTime() + s.reloadTicks()));
            l.playSound(null, p.blockPosition(), SOUND_RELOAD_START, SoundSource.PLAYERS, 0.65F, 1.0F);
         }
      }
   }

   public static LivingEntity fire(ServerLevel l, Player p, InteractionHand hand, double spread) {
      PhoraBlaster.Spec s = specOf(p.getItemInHand(hand));
      Vec3 eye = p.getEyePosition();
      Vec3 look = p.getLookAngle();
      if (spread > 0.0) {
         RandomSource r = p.getRandom();
         look = look.add(r.nextGaussian() * spread, r.nextGaussian() * spread, r.nextGaussian() * spread).normalize();
      }

      Vec3 to = eye.add(look.scale(s.range()));
      BlockHitResult block = l.clip(new ClipContext(eye, to, Block.COLLIDER, Fluid.NONE, p));
      if (block.getType() != Type.MISS) {
         to = block.getLocation();
      }

      EntityHitResult hit = ProjectileUtil.getEntityHitResult(
         p,
         eye,
         to,
         new AABB(eye, to).inflate(1.0),
         e -> e instanceof LivingEntity && e.isAlive() && e != p && !e.isSpectator() && e.isPickable() && !e.isPassengerOfSameVehicle(p),
         eye.distanceToSqr(to)
      );
      Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
      right = right.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
      double side = p.getMainArm() == HumanoidArm.RIGHT == (hand == InteractionHand.MAIN_HAND) ? 1.0 : -1.0;
      Vec3 muzzle = spread <= s.adsSpread() + 1.0E-6
         ? eye.add(look.scale(0.85)).add(0.0, -0.09, 0.0)
         : eye.add(look.scale(0.88)).add(right.scale(0.24 * side)).add(0.0, -0.17, 0.0);
      LivingEntity victim = null;
      if (hit != null) {
         to = hit.getLocation();
         LivingEntity target = (LivingEntity)hit.getEntity();
         boolean headshot = to.y >= target.getY() + target.getBbHeight() * 0.72;
         float dmg = headshot ? s.damage() * s.headshotMult() : s.damage();
         int prevCooldown = target.invulnerableTime;
         target.invulnerableTime = 0;
         boolean hurt = P.hurtServer(target, l, l.damageSources().playerAttack(p), dmg);
         if (!hurt) {
            target.invulnerableTime = prevCooldown;
         } else {
            victim = target;
            if (p instanceof ServerPlayer sp && ServerPlayNetworking.canSend(sp, PhoraBlaster.Hit.TYPE)) {
               ServerPlayNetworking.send(sp, new PhoraBlaster.Hit(!target.isAlive(), headshot));
            }
         }
      }

      int sparkCount = s.scoped() ? 22 : (s.pistolGrip() ? 10 : 14);
      l.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z, s.scoped() ? 6 : 3, 0.03, 0.03, 0.03, 0.05);
      l.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, sparkCount, 0.1, 0.1, 0.1, 0.2);
      l.sendParticles(ar.hombrosafio.compat.P.polvo(6283338, s.scoped() ? 1.15F : 0.85F), to.x, to.y, to.z, s.scoped() ? 12 : 8, 0.14, 0.14, 0.14, 0.04);
      l.addFreshEntity(new LaserBolt(l, muzzle, to, s.beamWidth(), s.beamLife()));
      float pitch = 0.95F + p.getRandom().nextFloat() * 0.1F;
      l.playSound(null, p.blockPosition(), fireSound(s), SoundSource.PLAYERS, s.scoped() ? 0.9F : 0.75F, pitch);
      return victim;
   }

   public record Fire(boolean aiming) implements CustomPacketPayload {
      public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PhoraBlaster.Fire> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(
         Spaceflight.id("blaster_fire")
      );
      public static final StreamCodec<RegistryFriendlyByteBuf, PhoraBlaster.Fire> CODEC = StreamCodec.composite(
         ByteBufCodecs.BOOL, PhoraBlaster.Fire::aiming, PhoraBlaster.Fire::new
      );

      public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Hit(boolean kill, boolean headshot) implements CustomPacketPayload {
      public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PhoraBlaster.Hit> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(
         Spaceflight.id("blaster_hit")
      );
      public static final StreamCodec<RegistryFriendlyByteBuf, PhoraBlaster.Hit> CODEC = StreamCodec.composite(
         ByteBufCodecs.BOOL, PhoraBlaster.Hit::kill, ByteBufCodecs.BOOL, PhoraBlaster.Hit::headshot, PhoraBlaster.Hit::new
      );

      public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Magazine(int ammo, long reloadEnd) {
      public static final Codec<PhoraBlaster.Magazine> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.INT.fieldOf("ammo").forGetter(PhoraBlaster.Magazine::ammo),
               Codec.LONG.optionalFieldOf("reload_end", 0L).forGetter(PhoraBlaster.Magazine::reloadEnd)
            )
            .apply(i, PhoraBlaster.Magazine::new)
      );
      public static final StreamCodec<RegistryFriendlyByteBuf, PhoraBlaster.Magazine> STREAM = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, PhoraBlaster.Magazine::ammo, ByteBufCodecs.VAR_LONG, PhoraBlaster.Magazine::reloadEnd, PhoraBlaster.Magazine::new
      );

      public boolean reloading() {
         return this.reloadEnd > 0L;
      }
   }

   public record Reload() implements CustomPacketPayload {
      public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PhoraBlaster.Reload> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(
         Spaceflight.id("blaster_reload")
      );
      public static final StreamCodec<RegistryFriendlyByteBuf, PhoraBlaster.Reload> CODEC = StreamCodec.unit(new PhoraBlaster.Reload());

      public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Spec(
      String id,
      String hudLabel,
      int magazine,
      int fireInterval,
      int reloadTicks,
      int durability,
      float damage,
      float headshotMult,
      float beamWidth,
      int beamLife,
      double range,
      double hipSpread,
      double adsSpread,
      boolean automatic,
      boolean scoped,
      boolean pistolGrip,
      float adsFov,
      float adsSpeed,
      float pitchKickHip,
      float pitchKickAds,
      float yawKick,
      float muzzleScale,
      float muzzleZ,
      float modelScale,
      float hipTx,
      float hipTy,
      float hipTz,
      float adsTy,
      float adsTz
   ) {
   }
}
