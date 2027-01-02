package ar.hombrosafio.compat;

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
}
