package com.taintedmagic.data;

import com.google.gson.JsonParser;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.taintedmagic.TaintedMagic;
import com.taintedmagic.TMRegistry;
import com.taintedmagic.mixin.CapAccess;
import com.taintedmagic.mixin.RodAccess;
import com.taintedmagic.wand.WarpwoodCore;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Wand cap and warpwood core numbers as data maps ({@code taintedmagic:cap_rules}, {@code taintedmagic:core_rules}).
 * The bundled JSON gives the values parts are built with; a datapack entry replaces them on every reload.
 */
public final class WandProfiles {
    private static final Codec<List<ResourceKey<IAspect>>> ASPECTS = ResourceKey.codec(IAspect.REGISTRY_KEY).listOf();

    public record Rod(int capacity, int craftCost, List<ResourceKey<IAspect>> aspects) {
        static final Codec<Rod> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, Integer.MAX_VALUE / 100).fieldOf("capacity").forGetter(Rod::capacity),
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("craft_cost").forGetter(Rod::craftCost),
                ASPECTS.fieldOf("aspects").forGetter(Rod::aspects)
        ).apply(i, Rod::new));
    }

    public record Cap(float base, int craftCost, float special, List<ResourceKey<IAspect>> aspects) {
        static final Codec<Cap> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("base").forGetter(Cap::base),
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("craft_cost").forGetter(Cap::craftCost),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("special").forGetter(Cap::special),
                ASPECTS.fieldOf("aspects").forGetter(Cap::aspects)
        ).apply(i, Cap::new));
    }

    private static final DataMapType<WandRod, Rod> CORES = DataMapType.builder(TaintedMagic.id("core_rules"),
            WandRod.REGISTRY_KEY, Rod.CODEC).synced(Rod.CODEC, false).build();
    private static final DataMapType<WandCap, Cap> CAPS = DataMapType.builder(TaintedMagic.id("cap_rules"),
            WandCap.REGISTRY_KEY, Cap.CODEC).synced(Cap.CODEC, false).build();

    private static class Bundled {
        static final Map<String, Rod> CORES = read("wand_rod/core_rules", Rod.CODEC);
        static final Map<String, Cap> CAPS = read("wand_cap/cap_rules", Cap.CODEC);

        static <T> Map<String, T> read(String name, Codec<T> codec) {
            String path = "/data/taintedmagic/data_maps/thaumaturge/" + name + ".json";
            var stream = WandProfiles.class.getResourceAsStream(path);
            if (stream == null) throw new IllegalStateException("Missing " + path);
            try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                var data = JsonParser.parseReader(reader).getAsJsonObject().get("values");
                return Codec.unboundedMap(Codec.STRING, codec).parse(JsonOps.INSTANCE, data).getOrThrow();
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + path, e);
            }
        }
    }

    public static WandRod newRod(String name, boolean staff) {
        Rod profile = Bundled.CORES.get(TaintedMagic.id(name).toString());
        return new WandRod(profile.capacity(), profile.craftCost(), TaintedMagic.id("textures/models/wand_rod_warpwood.png"),
                new WarpwoodCore(), true, staff, staff, TaintedMagic.id("rod_" + name));
    }

    public static WandCap newCap(String name) {
        Cap profile = Bundled.CAPS.get(TaintedMagic.id(name).toString());
        return new WandCap(profile.base(), profile.aspects(), profile.special(), profile.craftCost(),
                TaintedMagic.id("textures/models/wand_cap_" + name + ".png"));
    }

    public static List<ResourceKey<IAspect>> recharge(ItemStack wand) {
        var rod = WandVisHelper.getParts(wand).rod();
        var registry = TMRegistry.RODS.getRegistry().get();
        Rod profile = registry.wrapAsHolder(rod).getData(CORES);
        if (profile == null) {
            var key = registry.getKey(rod);
            profile = key == null ? null : Bundled.CORES.get(key.toString());
        }
        return profile == null ? Bundled.CORES.get(TaintedMagic.id("warpwood").toString()).aspects() : profile.aspects();
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterDataMapTypesEvent event) -> {
            event.register(CORES);
            event.register(CAPS);
        });
        NeoForge.EVENT_BUS.addListener(WandProfiles::reload);
    }

    private static void reload(DataMapsUpdatedEvent event) {
        event.ifRegistry(WandRod.REGISTRY_KEY, registry -> change("wand cores", () -> {
            for (var entry : TMRegistry.RODS.getEntries()) {
                Rod profile = entry.getData(CORES);
                if (profile == null) profile = Bundled.CORES.get(entry.getId().toString());
                var part = (RodAccess) (Object) entry.get();
                part.taintedmagic$setCapacity(profile.capacity());
                part.taintedmagic$setCraftCost(profile.craftCost());
            }
        }));
        event.ifRegistry(WandCap.REGISTRY_KEY, registry -> change("wand caps", () -> {
            for (var entry : TMRegistry.CAPS.getEntries()) {
                Cap profile = entry.getData(CAPS);
                if (profile == null) profile = Bundled.CAPS.get(entry.getId().toString());
                var part = (CapAccess) (Object) entry.get();
                part.taintedmagic$setBase(profile.base());
                part.taintedmagic$setSpecial(profile.special());
                part.taintedmagic$setAspects(profile.aspects());
                part.taintedmagic$setCraftCost(profile.craftCost());
            }
        }));
    }

    /**
     * The accessor mixins are optional. One that did not apply shows up here as a failed cast, a missing method or a
     * final field, and the parts then keep the bundled numbers they were built with.
     */
    private static void change(String parts, Runnable change) {
        try {
            change.run();
        } catch (ClassCastException | LinkageError e) {
            TaintedMagic.LOG.warn("Could not reach Thaumaturge's {}, so datapack changes to their numbers are off "
                    + "and the built-in numbers are used. Everything else still works.", parts, e);
        }
    }

    private WandProfiles() {}
}
