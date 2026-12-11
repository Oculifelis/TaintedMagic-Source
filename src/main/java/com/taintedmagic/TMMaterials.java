package com.taintedmagic;

import com.taintedmagic.data.MaterialProfiles;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * Armour materials. Defence follows the original (helm/chest/legs/boots); the original's durability factors were
 * effectively unbreakable at 1.7.10 scale, so they are scaled to stay well above diamond. Repair items are item tags.
 */
public final class TMMaterials {
    public static final ResourceKey<EquipmentAsset> ASSET_SHADOW_FORTRESS = asset("shadow_fortress");
    public static final ResourceKey<EquipmentAsset> ASSET_VOID_FORTRESS = asset("void_fortress");
    public static final ResourceKey<EquipmentAsset> ASSET_WARPED_GOGGLES = asset("warped_goggles");
    public static final ResourceKey<EquipmentAsset> ASSET_VOID_GOGGLES = asset("void_goggles");
    public static final ResourceKey<EquipmentAsset> ASSET_VOIDWALKER = asset("voidwalker");

    public static final ArmorMaterial SHADOW_FORTRESS = MaterialProfiles.initialArmor("shadow_fortress");
    public static final ArmorMaterial VOID_FORTRESS = MaterialProfiles.initialArmor("void_fortress");
    public static final ArmorMaterial WARPED_GOGGLES = MaterialProfiles.initialArmor("warped_goggles");
    public static final ArmorMaterial VOID_GOGGLES = MaterialProfiles.initialArmor("void_goggles");
    public static final ArmorMaterial VOIDWALKER = MaterialProfiles.initialArmor("voidwalker");

    // Tool materials. Damage bonuses are the original's; speeds above diamond as in 1.7.10.
    public static final ToolMaterial SHADOW_TOOL = MaterialProfiles.initialTool("shadowmetal");
    public static final ToolMaterial PRIMAL = MaterialProfiles.initialTool("primal");
    public static final ToolMaterial CRYSTAL = MaterialProfiles.initialTool("crystal");
    public static final ToolMaterial DISASSEMBLER = MaterialProfiles.initialTool("disassembler");
    /** Everything a pick, axe, shovel or hoe mines; the Disassembler mines all of it. */
    public static final TagKey<Block> MINEABLE_DISASSEMBLER = TagKey.create(Registries.BLOCK, TaintedMagic.id("mineable/disassembler"));

    private TMMaterials() {
    }

    private static ResourceKey<EquipmentAsset> asset(String name) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, TaintedMagic.id(name));
    }
}
