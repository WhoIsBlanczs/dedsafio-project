package ar.hombrosafio.compat;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import java.util.Optional;

import java.util.*;
import java.util.function.*;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.RandomState;

/** Puente: lo que Hombrosafío llama en la 26.3, hecho con lo que hay en la 1.21.1. */
public final class P {
    private P() {}
    // --- jugadores y entidades
    public static void sendOverlayMessage(Player p, Component c) { p.displayClientMessage(c, true); }
    public static ServerLevel nivel(ServerPlayer p) { return p.serverLevel(); }
    public static boolean hurtServer(Entity e, Level l, DamageSource s, float f) { return e.hurt(s, f); }
    public static Set<String> entityTags(Entity e) { return e.getTags(); }
    public static boolean hasClientLoaded(Object conexion) { return true; }
    public static NameAndId nameAndId(Player p) { return new NameAndId(p.getUUID(), p.getGameProfile().getName()); }
    public static LivingEntity getTargetUnchecked(Mob m) { return m.getTarget(); }
    public static void snapTo(Entity e, double x, double y, double z, float a, float b) { e.moveTo(x, y, z, a, b); }
    public static void snapTo(Entity e, double x, double y, double z) { e.moveTo(x, y, z); }
    public static void snapTo(Entity e, net.minecraft.world.phys.Vec3 v) { e.moveTo(v); }
    public static void snapTo(Entity e, net.minecraft.world.phys.Vec3 v, float a, float b) { e.moveTo(v.x, v.y, v.z, a, b); }
    public static void snapTo(Entity e, BlockPos v, float a, float b) { e.moveTo(v, a, b); }
    public static ItemEntity spawnAtLocation(Entity e, Level l, ItemStack s) { return e.spawnAtLocation(s); }
    public static ItemEntity spawnAtLocation(Entity e, Level l, ItemStack s, float y) { return e.spawnAtLocation(s, y); }
    public static ItemEntity spawnAtLocation(Entity e, Level l, ItemLike s) { return e.spawnAtLocation(s); }
    public static boolean teleportTo(Entity e, Level l, double x, double y, double z, Set<?> r, float a, float b, boolean camara) { return e.teleportTo((ServerLevel) l, x, y, z, relativos(r), a, b); }
    @SuppressWarnings("unchecked") private static Set<RelativeMovement> relativos(Set<?> r) { return (Set<RelativeMovement>) r; }
    public static boolean startRiding(Entity e, Entity v, boolean fuerza, boolean evento) { return e.startRiding(v, fuerza); }
    public static boolean isSwinging(LivingEntity e) { return e.swinging; }
    public static void setInvulnerableTime(Entity e, int t) { e.invulnerableTime = t; }
    public static void setPermanentlyInvulnerable(Entity e, boolean b) { e.setInvulnerable(b); }
    public static boolean isWithinEntityInteractionRange(Player p, Entity e, double d) { return p.canInteractWithEntity(e, d); }
    public static boolean isInvulnerableTo(Entity e, Level l, DamageSource s) { return e.isInvulnerableTo(s); }
    public static boolean doHurtTarget(Mob m, Level l, Entity e) { return m.doHurtTarget(e); }
    public static LivingEntity getLastHurtByPlayer(LivingEntity e) { return e.getKillCredit() instanceof Player p ? p : null; }
    public static boolean hasHome(Mob m) { return m.hasRestriction(); }
    public static void clearHome(Mob m) { m.clearRestriction(); }
    public static void hurtAndBreak(ItemStack s, int n, LivingEntity e, InteractionHand h) { s.hurtAndBreak(n, e, h == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND); }
    public static boolean isOnCooldown(ItemCooldowns c, ItemStack s) { return c.isOnCooldown(s.getItem()); }
    public static void addCooldown(ItemCooldowns c, ItemStack s, int t) { c.addCooldown(s.getItem(), t); }
    public static int getSelectedSlot(Inventory i) { return i.selected; }
    public static void setSelectedSlot(Inventory i, int s) { i.selected = s; }
    public static NonNullList<ItemStack> getNonEquipmentItems(Inventory i) { return i.items; }
    public static void placeItemBackInInventory(Inventory i, ItemStack s, Prediction p) { i.placeItemBackInInventory(s); }
    public static ItemEntity drop(Player p, ItemStack s, boolean b, Prediction x) { return p.drop(s, b); }
    public static ItemEntity drop(Player p, ItemStack s, boolean a, boolean b, Prediction x) { return p.drop(s, a, b); }
    public static String name(com.mojang.authlib.GameProfile g) { return g.getName(); }
    public static UUID id(com.mojang.authlib.GameProfile g) { return g.getId(); }
    public static com.mojang.authlib.properties.PropertyMap properties(com.mojang.authlib.GameProfile g) { return g.getProperties(); }
    public static <T extends Entity> T create(EntityType<T> t, Level l, EntitySpawnReason r) { return t.create(l); }
    public static <T extends Entity> EntityType<T> build(EntityType.Builder<T> b, ResourceKey<EntityType<?>> k) { return b.build(k.location().toString()); }
    public static <T extends Entity> EntityType.Builder<T> noLootTable(EntityType.Builder<T> b) { return b; }
    public static ItemEntity drop(ServerPlayer p, ItemStack s, boolean b, Prediction x) { return p.drop(s, b); }
    public static int getLastHurtByPlayerMemoryTime(LivingEntity e) { return e.getLastHurtByMobTimestamp(); }
    public static TextColor textColor(ChatFormatting f) { return TextColor.fromLegacyFormat(f); }
    public static String asString(Tag t) { return t.getAsString(); }
    public static long getOverworldClockTime(Level l) { return l.getDayTime(); }
    // --- permisos
    public static Permisos permissions(CommandSourceStack s) { return q -> s.hasPermission(q.nivel()); }
    public static Permisos permissions(Player p) { return q -> p.hasPermissions(q.nivel()); }
    public static Predicate<CommandSourceStack> hasPermission(int n) { return s -> s.hasPermission(n); }
    public static Predicate<CommandSourceStack> hasPermission(Permiso n) { return s -> s.hasPermission(n.nivel()); }
    // --- mundo
    public static int getMinY(LevelHeightAccessor l) { return l.getMinBuildHeight(); }
    public static int getMaxY(LevelHeightAccessor l) { return l.getMaxBuildHeight() - 1; }
    public static int getMinSectionY(LevelHeightAccessor l) { return l.getMinSection(); }
    public static boolean isSolidRender(BlockState s) { return s.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }
    public static boolean propagatesSkylightDown(BlockState s) { return s.propagatesSkylightDown(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }
    public static BlockState setBlockState(ChunkAccess c, BlockPos p, BlockState s) { return c.setBlockState(p, s, false); }
    public static BlockState setBlockState(ChunkAccess c, BlockPos p, BlockState s, int f) { return c.setBlockState(p, s, false); }
    public static void markUnsaved(ChunkAccess c) { c.setUnsaved(true); }
    public static RespawnData getRespawnData(Level l) { return new RespawnData(Level.OVERWORLD, l.getSharedSpawnPos(), l.getSharedSpawnAngle(), 0); }
    public static RespawnData getRespawnData(net.minecraft.server.MinecraftServer s) { return getRespawnData(s.overworld()); }
    public static void setRespawnData(net.minecraft.server.MinecraftServer s, RespawnData r) { s.overworld().setDefaultSpawnPos(r.pos(), r.yaw()); }
    public static void addTicketWithRadius(ServerChunkCache c, TicketType<ChunkPos> t, ChunkPos p, int r) { c.addRegionTicket(t, p, r, p); }
    public static void removeTicketWithRadius(ServerChunkCache c, TicketType<ChunkPos> t, ChunkPos p, int r) { c.removeRegionTicket(t, p, r, p); }
    public static <T extends ParticleOptions> int sendParticles(ServerLevel l, T t, boolean a, boolean b, double x, double y, double z, int n, double i, double j, double k, double v) { int c = 0; for (ServerPlayer p : l.players()) if (l.sendParticles(p, t, a, x, y, z, n, i, j, k, v)) c++; return c; }
    public static <T extends ParticleOptions> boolean sendParticles(ServerLevel l, ServerPlayer p, T t, boolean a, boolean b, double x, double y, double z, int n, double i, double j, double k, double v) { return l.sendParticles(p, t, a, x, y, z, n, i, j, k, v); }
    public static DustParticleOptions polvo(int c, float t) { return new DustParticleOptions(color(c), t); }
    public static DustColorTransitionOptions polvo(int a, int b, float t) { return new DustColorTransitionOptions(color(a), color(b), t); }
    private static org.joml.Vector3f color(int c) { return new org.joml.Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F); }
    public static boolean isPvpAllowed(ServerLevel l) { return l.getServer().isPvpAllowed(); }
    public static long pack(ChunkPos p) { return p.toLong(); }
    public static Direction getApproximateNearest(double x, double y, double z) { return Direction.getNearest(x, y, z); }
    public static BlockPos getConnectedBlockPos(BlockPos p, BlockState s) { return p.relative(ChestBlock.getConnectedDirection(s)); }
    // --- NBT
    public static int getIntOr(CompoundTag t, String k, int d) { return t.contains(k, 99) ? t.getInt(k) : d; }
    public static long getLongOr(CompoundTag t, String k, long d) { return t.contains(k, 99) ? t.getLong(k) : d; }
    public static float getFloatOr(CompoundTag t, String k, float d) { return t.contains(k, 99) ? t.getFloat(k) : d; }
    public static double getDoubleOr(CompoundTag t, String k, double d) { return t.contains(k, 99) ? t.getDouble(k) : d; }
    public static boolean getBooleanOr(CompoundTag t, String k, boolean d) { return t.contains(k, 99) ? t.getBoolean(k) : d; }
    public static String getStringOr(CompoundTag t, String k, String d) { return t.contains(k, 8) ? t.getString(k) : d; }
    public static CompoundTag getCompoundOrEmpty(CompoundTag t, String k) { return t.getCompound(k); }
    public static CompoundTag getCompoundOrEmpty(ListTag t, int k) { return t.getCompound(k); }
    public static ListTag getListOrEmpty(CompoundTag t, String k) { return t.get(k) instanceof ListTag l ? l : new ListTag(); }
    public static String getStringOr(ListTag t, int k, String d) { return k < t.size() && t.get(k) instanceof StringTag s ? s.getAsString() : d; }
    // --- registros y red
    public static <T> T getValue(Registry<T> r, ResourceLocation i) { return r.get(i); }
    public static <T> T getValue(Registry<T> r, ResourceKey<T> i) { return r.get(i); }
    public static ResourceLocation readIdentifier(net.minecraft.network.FriendlyByteBuf b) { return b.readResourceLocation(); }
    public static void writeIdentifier(net.minecraft.network.FriendlyByteBuf b, ResourceLocation i) { b.writeResourceLocation(i); }
    // --- objetos
    public static Item.Properties enchantable(Item.Properties p, int v) { return p; }
    public static Item.Properties useBlockDescriptionPrefix(Item.Properties p) { return p; }
    public static Item.Properties repairable(Item.Properties p, Object q) { return p; }
    public static InteractionResultHolder<ItemStack> usar(InteractionResult r, Player p, InteractionHand h) { return new InteractionResultHolder<>(r == null ? InteractionResult.PASS : r, p.getItemInHand(h)); }
    public static net.fabricmc.fabric.api.event.player.UseItemCallback usar(Usar u) { return (p, l, h) -> usar(u.interact(p, l, h), p, h); }
    public interface Usar { InteractionResult interact(Player p, Level l, InteractionHand h); }
    /** En la 26.3 "probar con la mano vacía" es un resultado propio; aquí se representa con null. */
    public static final InteractionResult MANO_VACIA = null;
    public static ItemInteractionResult bloque(InteractionResult r) { return r == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : switch (r) { case PASS -> ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; case FAIL -> ItemInteractionResult.FAIL; case CONSUME -> ItemInteractionResult.CONSUME; case CONSUME_PARTIAL -> ItemInteractionResult.CONSUME_PARTIAL; default -> ItemInteractionResult.SUCCESS; }; }
    public static <T extends SavedData26> T dato(net.minecraft.world.level.storage.DimensionDataStorage s, SavedDataType<T> t) { return s.computeIfAbsent(t.fabrica(), t.archivo()); }
    public static <T extends SavedData26> T datoSiHay(net.minecraft.world.level.storage.DimensionDataStorage s, SavedDataType<T> t) { return s.get(t.fabrica(), t.archivo()); }
    // --- colores
    private static ColorCollection<Block> bloques(String n) { return new ColorCollection<>(d -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(d.getName() + "_" + n))); }
    public static final ColorCollection<Block> CONCRETE = bloques("concrete"), DYED_TERRACOTTA = bloques("terracotta"), WOOL = bloques("wool"), CARPET = bloques("carpet"), STAINED_GLASS = bloques("stained_glass"), STAINED_GLASS_PANE = bloques("stained_glass_pane"), GLAZED_TERRACOTTA = bloques("glazed_terracotta"), CONCRETE_POWDER = bloques("concrete_powder"), BED = bloques("bed"), BANNER = bloques("banner"), DYED_CANDLE = bloques("candle");

    // --- tercera tanda ---
    public static <T extends ParticleOptions> int sendParticles(Level l, T t, double x, double y, double z, int n, double i, double j, double k, double v) { return l instanceof ServerLevel s ? s.sendParticles(t, x, y, z, n, i, j, k, v) : 0; }
    public static Input getLastClientInput(ServerPlayer p) { net.minecraft.world.phys.Vec3 m = p.getKnownMovement(), f = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, p.getYRot()); double a = m.x * f.x + m.z * f.z, b = m.x * f.z - m.z * f.x; return new Input(a > 0.03, a < -0.03, b > 0.03, b < -0.03, !p.onGround() && m.y > 0.05, p.isShiftKeyDown(), p.isSprinting()); }
    public static void setLastClientInput(ServerPlayer p, Input i) { p.setPlayerInput(0.0F, 0.0F, i.jump(), i.shift()); }
    public static boolean isLocalInstanceAuthoritative(Player p) { return p.isControlledByLocalInstance(); }
    public static boolean isOp(net.minecraft.server.players.PlayerList l, NameAndId n) { return l.isOp(n.perfil()); }
    public static int getProfilePermissions(net.minecraft.server.MinecraftServer s, NameAndId n) { return s.getProfilePermissions(n.perfil()); }
    public static java.util.List<NameAndId> perfiles(java.util.Collection<com.mojang.authlib.GameProfile> c) { return c.stream().map(NameAndId::new).toList(); }
    public static NameAndId usuario(Object o) { return o instanceof com.mojang.authlib.GameProfile g ? new NameAndId(g) : null; }
    public static boolean checkSpawnRules(Mob m, LevelAccessor l, EntitySpawnReason r) { return m.checkSpawnRules(l, r.viejo()); }
    public static long pack(int x, int z) { return ChunkPos.asLong(x, z); }
    public static void kill(Entity e, Level l) { e.kill(); }
    public static void setId(Object o) { }
    public static <T> T getDataOrDefault(software.bernie.geckolib.animation.AnimationState<?> e, software.bernie.geckolib.constant.dataticket.DataTicket<T> t, T d) { T v = e.getData(t); return v == null ? d : v; }
    public static ItemStack createBook(net.minecraft.world.item.enchantment.EnchantmentInstance i) { return net.minecraft.world.item.EnchantedBookItem.createForEnchantment(i); }
    public static void setColor(net.minecraft.world.scores.PlayerTeam t, Optional<ChatFormatting> c) { t.setColor(c.orElse(ChatFormatting.RESET)); }
    public static void saveAllItems(ValueOutput o, NonNullList<ItemStack> l) { net.minecraft.world.ContainerHelper.saveAllItems(o.tag(), l, o.lookup()); }
    public static void loadAllItems(ValueInput i, NonNullList<ItemStack> l) { net.minecraft.world.ContainerHelper.loadAllItems(i.tag(), l, i.lookup()); }
    public static void knockback(LivingEntity e, double f, double x, double z, DamageSource s, float d) { e.knockback(f, x, z); }
    public static FoodProperties comida(FoodProperties f, float seg, MobEffectInstance... ef) { return new FoodProperties(f.nutrition(), f.saturation(), f.canAlwaysEat(), seg, Optional.empty(), java.util.Arrays.stream(ef).map(x -> new FoodProperties.PossibleEffect(x, 1.0F)).toList()); }
    public static CustomData datosBloque(net.minecraft.world.level.block.entity.BlockEntityType<?> t, CompoundTag n) { n.putString("id", net.minecraft.world.level.block.entity.BlockEntityType.getKey(t).toString()); return CustomData.of(n); }
    public static TicketType<ChunkPos> boleto(ResourceLocation i, long t) { return TicketType.create(i.toString(), java.util.Comparator.comparingLong(ChunkPos::toLong), (int) t); }
    public static ServerPlayer teleport(ServerPlayer p, net.minecraft.world.level.portal.DimensionTransition t) { return p.changeDimension(t) instanceof ServerPlayer q ? q : null; }
    public static Entity teleport(Entity p, net.minecraft.world.level.portal.DimensionTransition t) { return p.changeDimension(t); }
    public static ParticleOptions destello() { return net.minecraft.core.particles.ParticleTypes.FLASH; }
    public static int spawnProtectionRadius(net.minecraft.server.MinecraftServer s) { return s.getSpawnProtectionRadius(); }
    public static void readInventoryFromTag(net.minecraft.world.entity.npc.InventoryCarrier c, ValueInput i) { c.readInventoryFromTag(i.tag(), i.lookup()); }
    public static void writeInventoryToTag(net.minecraft.world.entity.npc.InventoryCarrier c, ValueOutput o) { c.writeInventoryToTag(o.tag(), o.lookup()); }
    public static float soltar(Mob m, EquipmentSlot s) { return m.getEquipmentDropChance(s); }
    public static boolean perla(DamageSource s) { return s.is(net.minecraft.world.damagesource.DamageTypes.FALL) && s.getDirectEntity() instanceof net.minecraft.world.entity.projectile.ThrownEnderpearl || s.is(net.minecraft.world.damagesource.DamageTypes.FALL) && s.getEntity() instanceof net.minecraft.world.entity.projectile.ThrownEnderpearl; }
    public static <T> software.bernie.geckolib.constant.dataticket.DataTicket<T> create(String n, Class<T> c) { return new software.bernie.geckolib.constant.dataticket.DataTicket<>(n, c); }
    public static ResourceLocation identifier(ResourceKey<?> k) { return k.location(); }
}
