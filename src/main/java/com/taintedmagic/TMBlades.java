package com.taintedmagic;

import com.leclowndu93150.thaumaturge.content.equipment.GearWarp;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.taintedmagic.TMDataComponents.HitEffect;
import com.taintedmagic.TMDataComponents.MiningModes;
import com.taintedmagic.item.DisassemblerItem;
import com.taintedmagic.item.KatanaItem;
import com.taintedmagic.item.PrimordialEdgeItem;
import com.taintedmagic.item.WeaponItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import com.taintedmagic.item.WeaponItem.Kind;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredItem;

import com.taintedmagic.event.ToolEvents;
import com.taintedmagic.item.ShadowmetalHoeItem;

/**
 * The blades group (config {@code features.blades}): Shadowmetal tools, Fortress Blades, the Primordial Edge, the Crystal
 * Dagger, Thaumic Alloy, the Thaumic Disassembler and Bloodlust. This class only loads when the group is on.
 */
public final class TMBlades {
    // ---- blades and tools (phase 5) -------------------------------------------------------------------------
    // Damage baselines are chosen so totals match the original (1.7.10 sword = 4 + material, pick 2 +, axe 3 +, shovel 1 +).
    public static final DeferredItem<WeaponItem> SHADOWMETAL_SWORD = weapon("shadowmetal_sword", TMMaterials.SHADOW_TOOL, Kind.BLADE,
            p -> sword(p, TMMaterials.SHADOW_TOOL, 4.0F, -2.4F).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<WeaponItem> SHADOWMETAL_PICKAXE = weapon("shadowmetal_pickaxe", TMMaterials.SHADOW_TOOL, Kind.PICKAXE,
            p -> tool(p, TMMaterials.SHADOW_TOOL, BlockTags.MINEABLE_WITH_PICKAXE, 2.0F, -2.8F).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<AxeItem> SHADOWMETAL_AXE = TMRegistry.tab(TMRegistry.lazyItem("shadowmetal_axe",
            p -> new AxeItem(TMMaterials.SHADOW_TOOL, p),
            () -> new Item.Properties().attributes(AxeItem.createAttributes(TMMaterials.SHADOW_TOOL, 3.0F, -3.0F)).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<ShovelItem> SHADOWMETAL_SHOVEL = TMRegistry.tab(TMRegistry.lazyItem("shadowmetal_shovel",
            p -> new ShovelItem(TMMaterials.SHADOW_TOOL, p),
            () -> new Item.Properties().attributes(ShovelItem.createAttributes(TMMaterials.SHADOW_TOOL, 1.0F, -3.0F)).rarity(Rarity.UNCOMMON)));
    // Also turns farmland back into dirt.
    public static final DeferredItem<ShadowmetalHoeItem> SHADOWMETAL_HOE = TMRegistry.tab(TMRegistry.lazyItem("shadowmetal_hoe",
            p -> new ShadowmetalHoeItem(TMMaterials.SHADOW_TOOL, p), () -> new Item.Properties()
                    .attributes(HoeItem.createAttributes(TMMaterials.SHADOW_TOOL, -TMMaterials.SHADOW_TOOL.getAttackDamageBonus(), 0.0F))
                    .rarity(Rarity.UNCOMMON)));

    // Katanas never wear out (no durability). Damage is the original's attack modifier; on-hit effects are a component.
    public static final DeferredItem<KatanaItem> THAUMIUM_KATANA = katana("thaumium_katana", 14.25, 0, Rarity.UNCOMMON, List::of);
    public static final DeferredItem<KatanaItem> VOIDMETAL_KATANA = katana("voidmetal_katana", 17.55, 3, Rarity.RARE, () -> List.of(
            new HitEffect(MobEffects.WEAKNESS, 60, 0), new HitEffect(MobEffects.HUNGER, 120, 0)));
    public static final DeferredItem<KatanaItem> SHADOWMETAL_KATANA = katana("shadowmetal_katana", 20.75, 7, Rarity.EPIC, () -> List.of(
            new HitEffect(MobEffects.MOVEMENT_SLOWDOWN, 120, 2), new HitEffect(TTMobEffects.BLURRED_VISION, 120, 0)));

    public static final DeferredItem<PrimordialEdgeItem> PRIMORDIAL_EDGE = TMRegistry.tab(TMRegistry.lazyItem("primordial_edge", PrimordialEdgeItem::new,
            TMRegistry.props(p -> sword(GearWarp.with(p, 5), TMMaterials.PRIMAL, 4.0F, -2.4F).rarity(Rarity.EPIC)
                    .component(TMDataComponents.SELF_REPAIR.get(), 20)
                    .component(TMDataComponents.ON_HIT.get(), List.of(new HitEffect(MobEffects.WITHER, 5, 1),
                            new HitEffect(MobEffects.WEAKNESS, 5, 1))))));
    public static final DeferredItem<WeaponItem> CRYSTAL_DAGGER = weapon("crystal_dagger", TMMaterials.CRYSTAL, Kind.BLADE,
            p -> sword(p, TMMaterials.CRYSTAL, 4.0F, -1.8F).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> THAUMIC_ALLOY = TMRegistry.item("thaumic_alloy", p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<DisassemblerItem> THAUMIC_DISASSEMBLER = TMRegistry.tab(TMRegistry.lazyItem("thaumic_disassembler",
            DisassemblerItem::new, TMRegistry.props(p -> tool(p, TMMaterials.DISASSEMBLER, TMMaterials.MINEABLE_DISASSEMBLER, 19.0F, -2.8F)
                    .rarity(Rarity.EPIC).component(TMDataComponents.MINING_MODES.get(), new MiningModes(List.of(20F, 8F, 128F, 0F), 0)))));

    private TMBlades() {
    }

    /** Loads the class (which registers the items) and the blade events. */
    public static void init() {
        ToolEvents.register();
    }

    private static DeferredItem<WeaponItem> weapon(String name, Tier tier, Kind kind, UnaryOperator<Item.Properties> props) {
        return TMRegistry.tab(TMRegistry.lazyItem(name, p -> new WeaponItem(tier, kind, p), TMRegistry.props(props)));
    }

    /** A sword's durability, attack attributes and cobweb-cutting tool rules from a tier. */
    private static Item.Properties sword(Item.Properties p, Tier tier, float damage, float speed) {
        return p.durability(tier.getUses()).attributes(SwordItem.createAttributes(tier, damage, speed))
                .component(DataComponents.TOOL, SwordItem.createToolProperties());
    }

    /** A digging tool's durability, attack attributes and mining rules from a tier and the blocks it mines. */
    private static Item.Properties tool(Item.Properties p, Tier tier, TagKey<Block> mines, float damage, float speed) {
        return p.durability(tier.getUses()).attributes(SwordItem.createAttributes(tier, damage, speed))
                .component(DataComponents.TOOL, tier.createToolProperties(mines));
    }

    private static DeferredItem<KatanaItem> katana(String name, double damage, int warp, Rarity rarity, Supplier<List<HitEffect>> hits) {
        return TMRegistry.tab(TMRegistry.lazyItem(name, KatanaItem::new, TMRegistry.props(p -> GearWarp.with(p, warp).stacksTo(1).rarity(rarity)
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.2, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .build())
                .component(TMDataComponents.ON_HIT.get(), hits.get()))));
    }
}
