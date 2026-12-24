package com.taintedmagic;

import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealType;
import com.leclowndu93150.thaumaturge.content.golem.ItemSealPlacer;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.taintedmagic.golem.TaintBreakBehavior;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Shadowmetal golem (Taint Breaker) and its seal. A Shadowmetal golem on the Taint Breaker seal clears every block
 * in {@link #CLEARS_TAINT} inside the seal's area and drops what it breaks. Other golems cannot work that seal.
 */
public final class TMGolems {
    /** Blocks the Taint Breaker clears. Data packs can add or remove entries. */
    public static final TagKey<Block> CLEARS_TAINT = TagKey.create(Registries.BLOCK, TaintedMagic.id("golem_clears_taint"));

    public static final DeferredRegister<GolemMaterial> MATERIALS = DeferredRegister.create(GolemMaterial.REGISTRY_KEY, TaintedMagic.MODID);
    public static final DeferredRegister<SealType> SEALS = DeferredRegister.create(SealType.REGISTRY_KEY, TaintedMagic.MODID);

    // Health, armor and damage stay in code: a golem material is a static registry entry whose stats are private and final,
    // and Thaumaturge has no setter, data map or JSON for them. The Taint Breaker's own numbers are tuning keys.
    public static final DeferredHolder<GolemMaterial, GolemMaterial> SHADOWMETAL = MATERIALS.register("shadowmetal",
            () -> new GolemMaterial(List.of(TaintedMagic.id("golem_shadowmetal")),
                    TaintedMagic.id("textures/block/golem_shadowmetal.png"), 0x605AA0, 18, 8, 4,
                    () -> new ItemStack(TMRegistry.SHADOWMETAL_INGOT.get()), () -> new ItemStack(TTItems.MECHANISM_COMPLEX.get()),
                    List.of(TTGolemTraits.BREAKER, TTGolemTraits.DEFT)));

    public static final DeferredItem<ItemSealPlacer> SEAL_TAINT_BREAKER = TMRegistry.tab(TMRegistry.ITEMS.register("seal_taint_breaker",
            () -> new ItemSealPlacer(TaintedMagic.id("taint_breaker"), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))));

    public static final DeferredHolder<SealType, SealType> TAINT_BREAKER = SEALS.register("taint_breaker",
            () -> SealType.builder(TaintBreakBehavior::new).area().requires(TTGolemTraits.BREAKER).placer(SEAL_TAINT_BREAKER).build());

    private TMGolems() {
    }

    static void register(IEventBus bus) {
        MATERIALS.register(bus);
        SEALS.register(bus);
    }
}
