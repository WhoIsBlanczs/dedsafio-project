package ar.hombrosafio;

import ar.hombrosafio.jurasico.FruitCropBlock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Bloques y objetos de las dimensiones, con los mismos nombres que en la 26.3. */
public final class Contenido {
    public static final Map<String, Block> BLOQUES = new LinkedHashMap<>();
    public static final Map<String, Item> OBJETOS = new LinkedHashMap<>();
    public static Agua LIMBO, GLEBA;
    public static ResourceLocation id(String n) { return ResourceLocation.fromNamespaceAndPath("hombrosafio", n); }
    public static ResourceLocation viejo(String n) { return ResourceLocation.fromNamespaceAndPath("hombroafio", n); }
    public static Block bloque(String n) { Block b = BLOQUES.get(n); if (b == null) throw new IllegalStateException("Falta el bloque " + n); return b; }

    private static Block b(String n, float dureza, SoundType s, boolean objeto, Function<Properties, Block> f) {
        return pon(id(n), n, f.apply(Properties.of().strength(dureza).sound(s)), objeto);
    }
    private static Block pon(ResourceLocation i, String n, Block v, boolean objeto) {
        Registry.register(BuiltInRegistries.BLOCK, i, v); BLOQUES.put(n, v);
        if (objeto) OBJETOS.put(n, Registry.register(BuiltInRegistries.ITEM, i, new BlockItem(v, new Item.Properties())));
        return v;
    }
    private static void o(String n, Item.Properties p) { OBJETOS.put(n, Registry.register(BuiltInRegistries.ITEM, id(n), new Item(p))); }
    private static Properties planta(Properties p) { return p.noCollission().noOcclusion().replaceable().instabreak().offsetType(BlockBehaviour.OffsetType.XZ); }

    public static void registra() {
        // BLOQUES
        for (String n : List.of("ancestral_rock", "mossy_ancestral_rock", "fossil_rock", "pale_crystal_block", "amber_block")) b(n, 3F, SoundType.STONE, true, p -> new Block(p.requiresCorrectToolForDrops()));
        for (String n : List.of("pale_crystal_ore", "amber_ore")) b(n, 4F, SoundType.STONE, true, p -> new DropExperienceBlock(UniformInt.of(2, 5), p.requiresCorrectToolForDrops()));
        b("pale_crystal_cluster", 1.5F, SoundType.AMETHYST_CLUSTER, true, p -> new AmethystClusterBlock(10F, 3F, p.noOcclusion().requiresCorrectToolForDrops().lightLevel(s -> 7)));
        for (String n : List.of("ancestral_soil", "jurassic_grass_block")) b(n, .65F, SoundType.GRASS, true, Block::new);
        for (String n : List.of("resin_log", "pod_log", "cycad_log", "giant_root", "rope_anchor")) b(n, 2F, SoundType.WOOD, true, RotatedPillarBlock::new);
        for (String n : List.of("resin_leaves", "pod_leaves", "cycad_leaves")) b(n, .2F, SoundType.GRASS, true, p -> new Block(p.noOcclusion()));
        for (String n : List.of("jurassic_fern", "horsetail", "glow_mushroom", "ancestral_flower", "jurassic_vine")) b(n, 0F, SoundType.GRASS, true, p -> new TallGrassBlock(planta(p)));
        b("rope", .6F, SoundType.WOOL, true, p -> new Forma(p.noOcclusion(), Block.box(6, 0, 6, 10, 16, 10), false));
        b("ancestral_dung", .4F, SoundType.MUD, true, p -> new Forma(p.noOcclusion(), Block.box(1, 0, 1, 15, 10, 15), true));
        b("resin_fruit_crop", .2F, SoundType.CROP, false, p -> new FruitCropBlock(p.noCollission().noOcclusion().randomTicks(), "resin_log", "resin_fruit"));
        b("pod_fruit_crop", .2F, SoundType.CROP, false, p -> new FruitCropBlock(p.noCollission().noOcclusion().randomTicks(), "pod_log", "pod_fruit"));
        b("melon_crop", .2F, SoundType.CROP, false, p -> new FruitCropBlock(p.noCollission().noOcclusion().randomTicks(), "cycad_log", "ancient_melon"));
        b("gleba_chalk", .9F, SoundType.CALCITE, true, Block::new);
        b("gleba_skin_patch", .9F, SoundType.CALCITE, true, Block::new);
        b("gleba_stone", 1.8F, SoundType.TUFF, true, p -> new Block(p.requiresCorrectToolForDrops()));
        b("gleba_stem", 2F, SoundType.NETHER_WOOD, true, Block::new);
        b("gleba_bud", .3F, SoundType.SLIME_BLOCK, true, p -> new TransparentBlock(p.noOcclusion().isValidSpawn(Blocks::never).isRedstoneConductor((s, l, q) -> false).isSuffocating((s, l, q) -> false)));
        b("gleba_canopy", .2F, SoundType.AZALEA_LEAVES, true, p -> new Block(p.noOcclusion()));
        b("gleba_grass", 0F, SoundType.ROOTS, true, p -> new TallGrassBlock(planta(p)));
        b("gleba_landing_deck", -1F, SoundType.METAL, true, p -> new Block(p.strength(-1F, 3600000F).noLootTable().pushReaction(PushReaction.BLOCK).isValidSpawn(Blocks::never).noOcclusion().isRedstoneConductor((s, l, q) -> false).isSuffocating((s, l, q) -> false)));
        b("gleba_landing_frame", -1F, SoundType.METAL, true, p -> new Block(p.strength(-1F, 3600000F).noLootTable().pushReaction(PushReaction.BLOCK).isValidSpawn(Blocks::never)));
        b("gleba_dark_wart", .7F, SoundType.SLIME_BLOCK, true, Block::new);
        b("gleba_light_wart", .7F, SoundType.SLIME_BLOCK, true, Block::new);
        b("gleba_lung_membrane", .8F, SoundType.SLIME_BLOCK, true, Block::new);
        b("gleba_lung", 1F, SoundType.SLIME_BLOCK, true, Block::new);
        b("dilithium_ore", 2.5F, SoundType.SLIME_BLOCK, true, p -> new Block(p.requiresCorrectToolForDrops()));
        b("dilithium_torch", 0F, SoundType.SLIME_BLOCK, true, p -> new Block(p.noCollission().noOcclusion().instabreak().lightLevel(s -> 14)));
        b("gleba_claws", .4F, SoundType.SLIME_BLOCK, true, p -> new Block(p.noOcclusion()));
        b("gleba_organic_egg", .4F, SoundType.SLIME_BLOCK, true, p -> new Block(p.noOcclusion()));
        b("aquamarine_ore", 3.5F, SoundType.STONE, true, p -> new DropExperienceBlock(UniformInt.of(2, 5), p.strength(3.5F, 3F).requiresCorrectToolForDrops()));
        b("limbo_ash", .65F, SoundType.SAND, true, Block::new);
        b("limbo_exit", -1F, SoundType.EMPTY, false, p -> new Block(p.strength(-1F, 3600000F).noCollission().noOcclusion().noLootTable()));
        LIMBO = Agua.crea("limbo_water");
        GLEBA = Agua.crea("gleba_water");
        // FIN BLOQUES
        // OBJETOS
        for (String n : List.of("pale_crystal", "amber", "primitive_scale", "primitive_tooth", "primitive_claw", "primitive_filament", "primitive_plumage", "primitive_stinger", "dung_clump", "primitive_binder", "primitive_cloth", "primitive_glue", "reinforced_rope",
            "dilithium", "aquamarine", "abyssal_pearl", "glebanoid_fiber", "resin_seeds", "pod_seeds", "melon_seeds")) o(n, new Item.Properties());
        for (String n : List.of("resin_fruit", "pod_fruit", "ancient_melon")) o(n, new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(n.startsWith("anc") ? .6F : 1.2F).alwaysEdible().build()));
        cubo("limbo_water_bucket", LIMBO); cubo("gleba_water_bucket", GLEBA);
        // FIN OBJETOS
        for (String n : List.of("primitive_sequoia", "jurassic_palm", "tree_fern", "ancestral_araucaria", "amber_tree", "giant_cycad")) {
            pon(viejo(n + "_log"), n + "_log", new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG)), true);
            pon(viejo(n + "_leaves"), n + "_leaves", new Block(Properties.ofFullCopy(Blocks.OAK_LEAVES)), true);
        }
        pon(viejo("ancient_obsidian"), "ancient_obsidian", new Block(Properties.ofFullCopy(Blocks.OBSIDIAN)), true);
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("dimensiones"), FabricItemGroup.builder().title(Component.literal("Hombrosafío: dimensiones"))
            .icon(() -> new ItemStack(OBJETOS.get("pale_crystal_cluster"))).displayItems((p, s) -> OBJETOS.values().forEach(s::accept)).build());
    }
    private static void cubo(String n, Agua a) { a.cubo = Registry.register(BuiltInRegistries.ITEM, id(n), new BucketItem(a.quieta, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET))); OBJETOS.put(n, a.cubo); }

    public static final class Forma extends Block {
        private final VoxelShape f; private final boolean solida;
        public Forma(Properties p, VoxelShape f, boolean solida) { super(p); this.f = f; this.solida = solida; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, net.minecraft.core.BlockPos p, CollisionContext c) { return f; }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, net.minecraft.core.BlockPos p, CollisionContext c) { return solida ? f : Shapes.empty(); }
    }
}
