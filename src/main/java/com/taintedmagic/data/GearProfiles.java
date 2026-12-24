package com.taintedmagic.data;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.taintedmagic.TaintedMagic;
import com.taintedmagic.TMRegistry;
import com.taintedmagic.TMDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

public final class GearProfiles {
    private static final ResourceKey<Registry<Profile>> GEAR = ResourceKey.createRegistryKey(TaintedMagic.id("gear_defaults"));

    private record ArmorPiece(ResourceKey<MaterialProfiles.Armor> material, ArmorType slot, ItemAttributeModifiers extra) {
        static final Codec<ArmorPiece> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(MaterialProfiles.ARMOR).fieldOf("material").forGetter(ArmorPiece::material),
                ArmorType.CODEC.fieldOf("slot").forGetter(ArmorPiece::slot),
                ItemAttributeModifiers.CODEC.optionalFieldOf("extra_attributes", ItemAttributeModifiers.EMPTY).forGetter(ArmorPiece::extra)
        ).apply(i, ArmorPiece::new));

        void apply(DataComponentMap.Builder items, HolderLookup.Provider context) {
            var profile = context.lookupOrThrow(MaterialProfiles.ARMOR).getOrThrow(material).value();
            var armor = profile.material();
            // Looked up before the first change, so a missing tag leaves the item as it was.
            var repair = context.lookupOrThrow(Registries.ITEM).getOrThrow(profile.repair());
            items.set(DataComponents.MAX_DAMAGE, slot.getDurability(profile.durability()));
            items.set(DataComponents.ENCHANTABLE, new Enchantable(profile.enchantability()));
            items.set(DataComponents.REPAIRABLE, new Repairable(repair));
            items.set(DataComponents.EQUIPPABLE, Equippable.builder(slot.getSlot()).setEquipSound(armor.equipSound()).setAsset(profile.asset()).build());

            var entries = new ArrayList<>(armor.createAttributes(slot).modifiers());
            entries.addAll(extra.modifiers());
            var previous = items.get(DataComponents.ATTRIBUTE_MODIFIERS);
            var armorId = Identifier.withDefaultNamespace("armor." + slot.getName());
            if (previous != null) {
                for (var entry : previous.modifiers()) {
                    if (!entry.modifier().id().equals(armorId) && entries.stream().noneMatch(e -> e.matches(entry.attribute(), entry.modifier().id()))) {
                        entries.add(entry);
                    }
                }
            }
            items.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(entries));
        }
    }

    private record ToolPart(ResourceKey<MaterialProfiles.MiningTool> material, float attack, float attackSpeed,
                            boolean addMaterialBonus, Optional<TagKey<Block>> mines) {
        static final Codec<ToolPart> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(MaterialProfiles.TOOLS).fieldOf("material").forGetter(ToolPart::material),
                Codec.FLOAT.fieldOf("attack").forGetter(ToolPart::attack),
                Codec.FLOAT.fieldOf("attack_speed").forGetter(ToolPart::attackSpeed),
                Codec.BOOL.optionalFieldOf("add_material_bonus", true).forGetter(ToolPart::addMaterialBonus),
                TagKey.hashedCodec(Registries.BLOCK).optionalFieldOf("mines").forGetter(ToolPart::mines)
        ).apply(i, ToolPart::new));

        void apply(DataComponentMap.Builder items, HolderLookup.Provider context) {
            var profile = context.lookupOrThrow(MaterialProfiles.TOOLS).getOrThrow(material).value();
            var repair = context.lookupOrThrow(Registries.ITEM).getOrThrow(profile.repair());
            var blocks = context.lookupOrThrow(Registries.BLOCK);
            var mining = mines.map(tag -> new Tool(List.of(Tool.Rule.deniesDrops(blocks.getOrThrow(profile.incorrect())),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(tag), profile.speed())), 1.0F, 1, true));
            items.set(DataComponents.MAX_DAMAGE, profile.durability());
            items.set(DataComponents.ENCHANTABLE, new Enchantable(profile.enchantability()));
            items.set(DataComponents.REPAIRABLE, new Repairable(repair));
            var modifiers = TMRegistry.toolAttributes(attack + (addMaterialBonus ? profile.bonus() : 0.0F), attackSpeed);
            var previous = items.get(DataComponents.ATTRIBUTE_MODIFIERS);
            if (previous != null) {
                var merged = new ArrayList<>(modifiers.modifiers());
                previous.modifiers().stream().filter(entry -> modifiers.modifiers().stream()
                        .noneMatch(e -> e.matches(entry.attribute(), entry.modifier().id()))).forEach(merged::add);
                items.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(merged));
            } else {
                items.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
            }
            mining.ifPresent(rules -> items.set(DataComponents.TOOL, rules));
        }
    }

    private record Profile(Optional<ArmorPiece> armor, Optional<ToolPart> tool, DataComponentMap components,
                           Optional<ResourceKey<IAspect>> repairAspect) {
        static final Codec<Profile> CODEC = RecordCodecBuilder.create(i -> i.group(
                ArmorPiece.CODEC.optionalFieldOf("armor").forGetter(Profile::armor),
                ToolPart.CODEC.optionalFieldOf("tool").forGetter(Profile::tool),
                DataComponentMap.CODEC.optionalFieldOf("components", DataComponentMap.EMPTY).forGetter(Profile::components),
                ResourceKey.codec(IAspect.REGISTRY_KEY).optionalFieldOf("repair_aspect").forGetter(Profile::repairAspect)
        ).apply(i, Profile::new));

        void apply(DataComponentMap.Builder items, HolderLookup.Provider context) {
            armor.ifPresent(piece -> piece.apply(items, context));
            tool.ifPresent(part -> part.apply(items, context));
            items.addAll(components);
            var modes = items.get(TMDataComponents.MINING_MODES.get());
            var mining = items.get(DataComponents.TOOL);
            if (modes != null && mining != null) items.set(DataComponents.TOOL, modes.apply(mining));
        }
    }

    private static Optional<Profile> entry(HolderLookup.Provider context, Item item) {
        var key = ResourceKey.create(GEAR, BuiltInRegistries.ITEM.getKey(item));
        return context.lookup(GEAR).flatMap(reg -> reg.get(key)).map(holder -> holder.value());
    }

    public static Optional<ResourceKey<IAspect>> repairAspect(HolderLookup.Provider context, ItemStack stack) {
        return entry(context, stack.getItem()).flatMap(Profile::repairAspect);
    }

    public static void register(IEventBus bus) {
        bus.addListener((DataPackRegistryEvent.NewRegistry event) -> {
            event.dataPackRegistry(MaterialProfiles.ARMOR, MaterialProfiles.Armor.CODEC, MaterialProfiles.Armor.CODEC);
            event.dataPackRegistry(MaterialProfiles.TOOLS, MaterialProfiles.MiningTool.CODEC, MaterialProfiles.MiningTool.CODEC);
            event.dataPackRegistry(GEAR, Profile.CODEC, Profile.CODEC);
        });
        bus.addListener((ModifyDefaultComponentsEvent event) -> event.modifyMatching(
                (item, components) -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(TaintedMagic.MODID),
                (items, context, item) -> entry(context, item).ifPresent(profile -> {
                    try {
                        profile.apply(items, context);
                    } catch (RuntimeException broken) {
                        // A pack entry naming a material, sound or tag that does not exist: keep the built-in stats.
                        TaintedMagic.LOG.error("Tainted gear defaults for {}: {} (skipped)", BuiltInRegistries.ITEM.getKey(item), broken.toString());
                    }
                })));
    }

    private GearProfiles() {}
}
