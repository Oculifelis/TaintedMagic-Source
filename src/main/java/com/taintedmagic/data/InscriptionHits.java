package com.taintedmagic.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.taintedmagic.TMDataComponents.HitEffect;
import com.taintedmagic.TMDataComponents.Inscription;
import com.taintedmagic.TaintedMagic;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * What each katana inscription does on a plain hit. Read from {@code data/<ns>/tainted/inscription/<fire|taint|undead>.json}:
 * {@code {"burn_seconds": 5, "effects": [{"effect": "minecraft:wither", "ticks": 60}]}}. The effects use the same fields as
 * the {@code taintedmagic:on_hit} component. A broken file is skipped with a log line and the shipped one stays in force.
 */
public final class InscriptionHits {
    private static final String FOLDER = "tainted/inscription";

    public record Hit(float burnSeconds, List<HitEffect> effects) {
        public static final Codec<Hit> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 3600).optionalFieldOf("burn_seconds", 0F).forGetter(Hit::burnSeconds),
                HitEffect.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(Hit::effects)).apply(i, Hit::new));
        static final Hit NONE = new Hit(0, List.of());
    }

    private static volatile Map<Inscription, Hit> values = Map.of();

    private InscriptionHits() {
    }

    public static Hit of(Inscription inscription) {
        return values.getOrDefault(inscription, Hit.NONE);
    }

    /** The hits after every file has been applied over the shipped ones. */
    public static Map<Inscription, Hit> merge(Map<Identifier, JsonElement> files) {
        Map<Inscription, Hit> next = new EnumMap<>(Inscription.class);
        for (Inscription inscription : Inscription.values()) {
            next.put(inscription, shipped(inscription));
        }
        TMTuning.shippedFirst(files, Set.of("fire", "taint", "undead")).forEach((file, json) -> {
            Inscription inscription = byName(file.getPath());
            if (inscription == null) {
                TaintedMagic.LOG.error("Tainted inscription {}: no inscription is called '{}' (skipped)", file, file.getPath());
                return;
            }
            var parsed = Hit.CODEC.parse(JsonOps.INSTANCE, json);
            parsed.error().ifPresent(e -> TaintedMagic.LOG.error("Tainted inscription {}: {} (skipped)", file, e.message()));
            parsed.result().ifPresent(hit -> next.put(inscription, hit));
        });
        return next;
    }

    private static Inscription byName(String name) {
        for (Inscription inscription : Inscription.values()) {
            if (inscription.getSerializedName().equals(name)) {
                return inscription;
            }
        }
        return null;
    }

    private static Hit shipped(Inscription inscription) {
        String path = "/data/" + TaintedMagic.MODID + "/" + FOLDER + "/" + inscription.getSerializedName() + ".json";
        try (var stream = InscriptionHits.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return Hit.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))).getOrThrow();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }

    public static final class Listener extends SimpleJsonResourceReloadListener<JsonElement> {
        public Listener() {
            super(ExtraCodecs.JSON, FileToIdConverter.json(FOLDER));
        }

        @Override
        protected void apply(Map<Identifier, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
            values = merge(files);
        }
    }
}
