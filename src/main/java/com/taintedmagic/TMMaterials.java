package com.taintedmagic;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Armour materials. Defence follows the original (helm/chest/legs/boots); the original's durability factors were
 * effectively unbreakable at 1.7.10 scale, so they are scaled to stay well above diamond. Repair items are item tags.
 * Each material's layer name points at {@code textures/models/armor/<name>_layer_1.png} (and {@code _layer_2} for legs).
 */
public final class TMMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, TaintedMagic.MODID);

    // The values are built up front so item properties can read them before the armour material registry fills.
    private static final Map<String, ArmorMaterial> VALUES = new java.util.HashMap<>();

    /** Durability factors, multiplied by the vanilla per-slot base (helmet 11, chest 16, legs 15, boots 13). */
    public static final int SHADOW_FORTRESS_DURABILITY = 60;
    public static final int VOID_FORTRESS_DURABILITY = 40;
    public static final int WARPED_GOGGLES_DURABILITY = 45;
    public static final int VOID_GOGGLES_DURABILITY = 23;
    public static final int VOIDWALKER_DURABILITY = 40;

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SHADOW_FORTRESS = armor("shadow_fortress", defense(4, 10, 6, 0), 30,
            SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.1F, "repairs_shadow_fortress");
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> VOID_FORTRESS = armor("void_fortress", defense(4, 8, 6, 0), 20,
            SoundEvents.ARMOR_EQUIP_NETHERITE, 2.5F, 0.0F, "repairs_void_fortress");
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> WARPED_GOGGLES = armor("warped_goggles", defense(2, 0, 0, 0), 25,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F, "repairs_warped_goggles");
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> VOID_GOGGLES = armor("void_goggles", defense(3, 0, 0, 0), 25,
            SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.0F, "repairs_void_fortress");
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> VOIDWALKER = armor("voidwalker", defense(0, 0, 0, 4), 25,
            SoundEvents.ARMOR_EQUIP_LEATHER, 2.0F, 0.0F, "repairs_void_fortress");

    // Tool materials. Damage bonuses are the original's; speeds above diamond as in 1.7.10.
    public static final Tier SHADOW_TOOL = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2200, 17.0F, 6.0F, 30,
            () -> Ingredient.of(repair("repairs_shadowmetal")));
    public static final Tier PRIMAL = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 512, 16.0F, 14.5F, 28,
            () -> Ingredient.of(repair("repairs_void_fortress")));
    public static final Tier CRYSTAL = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 2000, 16.0F, 2.0F, 30,
            () -> Ingredient.of(repair("repairs_crystal_dagger")));
    public static final Tier DISASSEMBLER = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 3000, 20.0F, 0.0F, 20,
            () -> Ingredient.of(repair("repairs_disassembler")));
    /** Everything a pick, axe, shovel or hoe mines; the Disassembler mines all of it. */
    public static final TagKey<Block> MINEABLE_DISASSEMBLER = TagKey.create(Registries.BLOCK, TaintedMagic.id("mineable/disassembler"));

    private TMMaterials() {
    }

    static void register(IEventBus bus) {
        ARMOR_MATERIALS.register(bus);
    }

    /** The armour, toughness and knockback modifiers a vanilla armour piece of this material carries. */
    public static ItemAttributeModifiers armorAttributes(Holder<ArmorMaterial> material, ArmorItem.Type type) {
        ArmorMaterial m = VALUES.get(material.unwrapKey().orElseThrow().location().getPath());
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(type.getSlot());
        ResourceLocation id = ResourceLocation.withDefaultNamespace("armor." + type.getName());
        ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, m.getDefense(type), AttributeModifier.Operation.ADD_VALUE), group)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, m.toughness(), AttributeModifier.Operation.ADD_VALUE), group);
        if (m.knockbackResistance() > 0) {
            b.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, m.knockbackResistance(), AttributeModifier.Operation.ADD_VALUE), group);
        }
        return b.build();
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> armor(String name, Map<ArmorItem.Type, Integer> defense, int enchant,
                                                                      Holder<SoundEvent> sound, float toughness, float knockback, String repair) {
        ArmorMaterial value = new ArmorMaterial(defense, enchant, sound, () -> Ingredient.of(repair(repair)),
                List.of(new ArmorMaterial.Layer(TaintedMagic.id(name))), toughness, knockback);
        VALUES.put(name, value);
        return ARMOR_MATERIALS.register(name, () -> value);
    }

    private static Map<ArmorItem.Type, Integer> defense(int helmet, int chest, int legs, int boots) {
        return Map.of(ArmorItem.Type.HELMET, helmet, ArmorItem.Type.CHESTPLATE, chest, ArmorItem.Type.LEGGINGS, legs,
                ArmorItem.Type.BOOTS, boots, ArmorItem.Type.BODY, chest);
    }

    private static TagKey<Item> repair(String name) {
        return TagKey.create(Registries.ITEM, TaintedMagic.id(name));
    }
}
