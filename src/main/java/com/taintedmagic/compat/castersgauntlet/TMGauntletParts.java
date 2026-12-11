package com.taintedmagic.compat.castersgauntlet;

import com.bocha.castersgauntlet.init.CastersGauntletModCreativeTabs;
import com.bocha.castersgauntlet.item.GauntletRodItem;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.taintedmagic.TaintedMagic;
import com.taintedmagic.wand.WarpwoodCore;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Warpwood circuit inlay for the Caster's Gauntlet. It holds 0.8x the warpwood wand rod (250 to 200, as Caster's
 * Gauntlet's own inlays hold 0.8x Thaumaturge's rods), costs the same 16, and runs the same warp-fed core update.
 */
final class TMGauntletParts {
    static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, TaintedMagic.MODID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TaintedMagic.MODID);

    static final DeferredHolder<WandRod, WandRod> ROD_WARPWOOD = RODS.register("gauntlet_warpwood", () -> new WandRod(200, 16,
            TaintedMagic.id("textures/models/wand_rod_warpwood.png"), new WarpwoodCore(), true, false, false,
            TaintedMagic.id("inlay_warpwood")));
    static final DeferredItem<GauntletRodItem> INLAY_WARPWOOD = ITEMS.registerItem("magic_circuit_inlay_warpwood",
            p -> new GauntletRodItem(p, ROD_WARPWOOD), p -> p.rarity(Rarity.RARE));

    private TMGauntletParts() {}

    static void register(IEventBus modBus) {
        RODS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(TMGauntletParts::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CastersGauntletModCreativeTabs.CASTERS_GAUNTLET.getKey())) {
            event.accept(INLAY_WARPWOOD);
        }
    }
}
