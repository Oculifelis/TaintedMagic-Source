package com.taintedmagic.data;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.taintedmagic.TaintedMagic;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

public final class MaterialProfiles {
    static final ResourceKey<Registry<Armor>> ARMOR = ResourceKey.createRegistryKey(TaintedMagic.id("armor_material"));
    static final ResourceKey<Registry<MiningTool>> TOOLS = ResourceKey.createRegistryKey(TaintedMagic.id("tool_material"));

    public record Armor(int durability, Map<ArmorType, Integer> defense, int enchantability, float toughness, float knockback,
                        ResourceKey<SoundEvent> sound, TagKey<Item> repair, ResourceKey<EquipmentAsset> asset) {
        static final Codec<Armor> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, Integer.MAX_VALUE / 16).fieldOf("durability").forGetter(Armor::durability),
                Codec.unboundedMap(ArmorType.CODEC, Codec.intRange(0, Integer.MAX_VALUE)).fieldOf("defense").forGetter(Armor::defense),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("enchantability").forGetter(Armor::enchantability),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("toughness").forGetter(Armor::toughness),
                Codec.floatRange(0, 1).fieldOf("knockback_resistance").forGetter(Armor::knockback),
                ResourceKey.codec(Registries.SOUND_EVENT).fieldOf("equip_sound").forGetter(Armor::sound),
                TagKey.hashedCodec(Registries.ITEM).fieldOf("repair").forGetter(Armor::repair),
                ResourceKey.codec(EquipmentAssets.ROOT_ID).fieldOf("asset").forGetter(Armor::asset)
        ).apply(i, Armor::new));

        ArmorMaterial material() {
            return new ArmorMaterial(durability, defense, enchantability, BuiltInRegistries.SOUND_EVENT.getOrThrow(sound),
                    toughness, knockback, repair, asset);
        }
    }

    public record MiningTool(int durability, float speed, float bonus, int enchantability, TagKey<Block> incorrect, TagKey<Item> repair) {
        static final Codec<MiningTool> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("durability").forGetter(MiningTool::durability),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("speed").forGetter(MiningTool::speed),
                Codec.FLOAT.fieldOf("attack_bonus").forGetter(MiningTool::bonus),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("enchantability").forGetter(MiningTool::enchantability),
                TagKey.hashedCodec(Registries.BLOCK).fieldOf("incorrect_for_drops").forGetter(MiningTool::incorrect),
                TagKey.hashedCodec(Registries.ITEM).fieldOf("repair").forGetter(MiningTool::repair)
        ).apply(i, MiningTool::new));

        ToolMaterial material() {
            return new ToolMaterial(incorrect, durability, speed, bonus, enchantability, repair);
        }
    }

    public static ArmorMaterial initialArmor(String name) {
        return bundled("armor_material", name, Armor.CODEC).material();
    }

    public static ToolMaterial initialTool(String name) {
        return bundled("tool_material", name, MiningTool.CODEC).material();
    }

    private static <T> T bundled(String folder, String name, Codec<T> codec) {
        String path = "/data/taintedmagic/taintedmagic/" + folder + "/" + name + ".json";
        var stream = MaterialProfiles.class.getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Missing " + path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return codec.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }

    private MaterialProfiles() {}
}
