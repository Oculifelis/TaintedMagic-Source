package com.taintedmagic;

import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandCap;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandRod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import com.taintedmagic.data.WandProfiles;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TMRegistry {
    private static final String MODID = TaintedMagic.MODID;

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    // Thaumaturge's cap and rod registries are static (not datapack); the assembly recipes for every pairing are
    // created from them, so registering a part here is all a new cap or rod needs.
    public static final DeferredRegister<WandCap> CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, MODID);
    public static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, MODID);

    private static final List<Supplier<? extends Item>> TAB_ITEMS = new ArrayList<>();

    // ---- wand parts -----------------------------------------------------------------------------------------
    // Cost multipliers and craft factors follow the original caps (iron 1.1, gold 1.0, thaumium 0.9, void 0.8 for scale).
    public static final DeferredHolder<WandCap, WandCap> CAP_CLOTH = cap("cloth");
    public static final DeferredHolder<WandCap, WandCap> CAP_SHADOWCLOTH = cap("shadowcloth");
    public static final DeferredHolder<WandCap, WandCap> CAP_CRIMSONCLOTH = cap("crimsoncloth");
    public static final DeferredHolder<WandCap, WandCap> CAP_SHADOWMETAL = cap("shadowmetal");

    // Warpwood: 250 vis as a wand rod and 500 as a staff core (staves hold twice their rod), glowing, warp-fed.
    public static final DeferredHolder<WandRod, WandRod> ROD_WARPWOOD = RODS.register("warpwood",
            () -> WandProfiles.newRod("warpwood", false));
    public static final DeferredHolder<WandRod, WandRod> ROD_WARPWOOD_STAFF = RODS.register("warpwood_staff",
            () -> WandProfiles.newRod("warpwood_staff", true));

    // ---- blocks ---------------------------------------------------------------------------------------------
    public static final ResourceKey<ConfiguredFeature<?, ?>> WARPWOOD_TREE = ResourceKey.create(Registries.CONFIGURED_FEATURE,
            TaintedMagic.id("warpwood_tree"));
    public static final TreeGrower WARPWOOD_GROWER = new TreeGrower("taintedmagic:warpwood", Optional.empty(), Optional.of(WARPWOOD_TREE),
            Optional.empty());

    public static final DeferredBlock<Block> SHADOW_ORE = block("shadow_ore", Block::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(3.0f, 6.0f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> SHADOWMETAL_BLOCK = block("shadowmetal_block", Block::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(5.0f, 8.0f).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops());
    public static final DeferredBlock<RotatedPillarBlock> WARPWOOD_LOG = block("warpwood_log", RotatedPillarBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 5.0F).sound(SoundType.WOOD).lightLevel(s -> 3).ignitedByLava());
    public static final DeferredBlock<RotatedPillarBlock> WARPWOOD_WOOD = block("warpwood_wood", RotatedPillarBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 5.0F).sound(SoundType.WOOD).lightLevel(s -> 3).ignitedByLava());
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_WARPWOOD_LOG = block("stripped_warpwood_log", RotatedPillarBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 5.0F).sound(SoundType.WOOD).lightLevel(s -> 3).ignitedByLava());
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_WARPWOOD_WOOD = block("stripped_warpwood_wood", RotatedPillarBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 5.0F).sound(SoundType.WOOD).lightLevel(s -> 3).ignitedByLava());
    public static final DeferredBlock<Block> WARPWOOD_PLANKS = block("warpwood_planks", Block::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava());
    public static final DeferredBlock<UntintedParticleLeavesBlock> WARPWOOD_LEAVES = block("warpwood_leaves",
            p -> new UntintedParticleLeavesBlock(0.01F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF9A4CB0), p),
            p -> p.mapColor(MapColor.COLOR_MAGENTA).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion().ignitedByLava()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SaplingBlock> WARPWOOD_SAPLING = block("warpwood_sapling", p -> new SaplingBlock(WARPWOOD_GROWER, p),
            p -> p.mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY));

    // ---- materials ------------------------------------------------------------------------------------------
    public static final DeferredItem<Item> SHADOWMETAL_INGOT = item("shadowmetal_ingot", p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SHADOW_CLOTH = item("shadow_cloth", p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> CRIMSON_CLOTH = item("crimson_cloth", p -> p.rarity(Rarity.UNCOMMON));
    // Converted to Thaumaturge's Alienis / Vitium vis crystals; kept registered for old worlds, nothing crafts them.
    public static final DeferredItem<Item> WARPED_SHARD = item("warped_shard", p -> obsolete(p, "warped_shard"));
    public static final DeferredItem<Item> FLUXED_SHARD = item("fluxed_shard", p -> obsolete(p, "fluxed_shard"));
    public static final DeferredItem<Item> CRYSTAL_BLOOD = item("crystal_blood", p -> p.rarity(Rarity.UNCOMMON));

    // ---- wand parts as items --------------------------------------------------------------------------------
    public static final DeferredItem<ItemWandCap> WAND_CAP_CLOTH = capItem("cloth", CAP_CLOTH, Rarity.COMMON);
    public static final DeferredItem<ItemWandCap> WAND_CAP_SHADOWCLOTH = capItem("shadowcloth", CAP_SHADOWCLOTH, Rarity.UNCOMMON);
    public static final DeferredItem<ItemWandCap> WAND_CAP_CRIMSONCLOTH = capItem("crimsoncloth", CAP_CRIMSONCLOTH, Rarity.UNCOMMON);
    public static final DeferredItem<ItemWandCap> WAND_CAP_SHADOWMETAL = capItem("shadowmetal", CAP_SHADOWMETAL, Rarity.RARE);
    public static final DeferredItem<ItemWandRod> WAND_ROD_WARPWOOD = tab(ITEMS.registerItem("wand_rod_warpwood",
            p -> new ItemWandRod(p, ROD_WARPWOOD), p -> p.rarity(Rarity.RARE)));
    public static final DeferredItem<ItemWandRod> STAFF_ROD_WARPWOOD = tab(ITEMS.registerItem("staff_rod_warpwood",
            p -> new ItemWandRod(p, ROD_WARPWOOD_STAFF), p -> p.rarity(Rarity.EPIC)));

    // ---- Shard of Creation (the Creation foci need it in hand to research) -------------------------------------
    public static final DeferredItem<Item> CREATION_SHARD = item("creation_shard",
            p -> p.rarity(Rarity.EPIC).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    public static ItemAttributeModifiers toolAttributes(float damage, float speed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.taintedmagic"))
            .icon(() -> new ItemStack(SHADOWMETAL_INGOT.get()))
            .displayItems((params, out) -> TAB_ITEMS.forEach(i -> out.accept(i.get())))
            .build());

    private TMRegistry() {
    }

    private static DeferredHolder<WandCap, WandCap> cap(String name) {
        return CAPS.register(name, () -> WandProfiles.newCap(name));
    }

    private static DeferredItem<ItemWandCap> capItem(String name, Supplier<WandCap> cap, Rarity rarity) {
        return tab(ITEMS.registerItem("wand_cap_" + name, p -> new ItemWandCap(p, cap), p -> p.rarity(rarity)));
    }

    static <T extends Item> DeferredItem<T> tab(DeferredItem<T> item) {
        TAB_ITEMS.add(item);
        return item;
    }

    private static Item.Properties obsolete(Item.Properties p, String name) {
        return p.component(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("tooltip.taintedmagic.obsolete." + name).withStyle(ChatFormatting.GRAY))));
    }

    static DeferredItem<Item> item(String name, UnaryOperator<Item.Properties> props) {
        return tab(ITEMS.registerItem(name, Item::new, props));
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<Block.Properties, B> factory,
                                                           UnaryOperator<Block.Properties> props) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, props);
        TAB_ITEMS.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    static void register(IEventBus bus) {
        CAPS.register(bus);
        RODS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
