package com.taintedmagic;

import com.taintedmagic.event.ToolEvents;
import com.taintedmagic.item.DisassemblerItem;
import com.taintedmagic.item.KatanaItem;
import com.taintedmagic.item.PrimordialEdgeItem;
import com.taintedmagic.item.ShadowmetalHoeItem;
import com.taintedmagic.item.WeaponItem;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.component.Weapon;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The blades group (config {@code features.blades}): Shadowmetal tools, Fortress Blades, the Primordial Edge, the Crystal
 * Dagger, the Thaumic Disassembler and Bloodlust. This class only loads when the group is on.
 */
public final class TMBlades {
    // Damage baselines are chosen so totals match the original (1.7.10 sword = 4 + material, pick 2 +, axe 3 +, shovel 1 +).
    public static final DeferredItem<WeaponItem> SHADOWMETAL_SWORD = weapon("shadowmetal_sword",
            p -> p.sword(TMMaterials.SHADOW_TOOL, 4.0F, -2.4F).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<WeaponItem> SHADOWMETAL_PICKAXE = weapon("shadowmetal_pickaxe",
            p -> p.pickaxe(TMMaterials.SHADOW_TOOL, 2.0F, -2.8F).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<AxeItem> SHADOWMETAL_AXE = TMRegistry.tab(TMRegistry.ITEMS.registerItem("shadowmetal_axe",
            p -> new AxeItem(TMMaterials.SHADOW_TOOL, 3.0F, -3.0F, p), p -> p.rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<ShovelItem> SHADOWMETAL_SHOVEL = TMRegistry.tab(TMRegistry.ITEMS.registerItem("shadowmetal_shovel",
            p -> new ShovelItem(TMMaterials.SHADOW_TOOL, 1.0F, -3.0F, p), p -> p.rarity(Rarity.UNCOMMON)));
    // Also turns farmland back into dirt.
    public static final DeferredItem<ShadowmetalHoeItem> SHADOWMETAL_HOE = TMRegistry.tab(TMRegistry.ITEMS.registerItem("shadowmetal_hoe",
            p -> new ShadowmetalHoeItem(TMMaterials.SHADOW_TOOL, -TMMaterials.SHADOW_TOOL.attackDamageBonus(), 0.0F, p),
            p -> p.rarity(Rarity.UNCOMMON)));

    // Katanas never wear out (no durability). Damage is the original's attack modifier; on-hit effects are a component.
    public static final DeferredItem<KatanaItem> THAUMIUM_KATANA = katana("thaumium_katana", Rarity.UNCOMMON);
    public static final DeferredItem<KatanaItem> VOIDMETAL_KATANA = katana("voidmetal_katana", Rarity.RARE);
    public static final DeferredItem<KatanaItem> SHADOWMETAL_KATANA = katana("shadowmetal_katana", Rarity.EPIC);

    public static final DeferredItem<PrimordialEdgeItem> PRIMORDIAL_EDGE = TMRegistry.tab(TMRegistry.ITEMS.registerItem("primordial_edge",
            PrimordialEdgeItem::new, p -> p.sword(TMMaterials.PRIMAL, 4.0F, -2.4F).rarity(Rarity.EPIC)));
    public static final DeferredItem<WeaponItem> CRYSTAL_DAGGER = weapon("crystal_dagger",
            p -> p.sword(TMMaterials.CRYSTAL, 4.0F, -1.8F).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> THAUMIC_ALLOY = TMRegistry.item("thaumic_alloy", p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<DisassemblerItem> THAUMIC_DISASSEMBLER = TMRegistry.tab(TMRegistry.ITEMS.registerItem(
            "thaumic_disassembler", DisassemblerItem::new,
            p -> p.tool(TMMaterials.DISASSEMBLER, TMMaterials.MINEABLE_DISASSEMBLER, 19.0F, -2.8F, 0.0F).rarity(Rarity.EPIC)));

    private TMBlades() {
    }

    /** Loads the class (which registers the items) and the blade events. */
    public static void init() {
        ToolEvents.register();
    }

    private static DeferredItem<WeaponItem> weapon(String name, UnaryOperator<Item.Properties> props) {
        return TMRegistry.tab(TMRegistry.ITEMS.registerItem(name, WeaponItem::new, props));
    }

    private static DeferredItem<KatanaItem> katana(String name, Rarity rarity) {
        return TMRegistry.tab(TMRegistry.ITEMS.registerItem(name, KatanaItem::new, p -> p.stacksTo(1).rarity(rarity).enchantable(15)
                .component(DataComponents.WEAPON, new Weapon(0))));
    }
}
