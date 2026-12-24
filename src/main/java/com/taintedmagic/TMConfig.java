package com.taintedmagic;

import java.util.Locale;
import java.util.Optional;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The group switches in taintedmagic-common.toml. It is a startup config, read before anything registers, so every
 * switch holds for the whole run and a change needs a restart.
 */
public final class TMConfig {
    public static final String FILE = "taintedmagic-common.toml";
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue ARMOR;
    private static final ModConfigSpec.BooleanValue BLADES;
    private static final ModConfigSpec.BooleanValue CONSUMABLES;
    private static final ModConfigSpec.BooleanValue GOLEM;
    private static final ModConfigSpec.BooleanValue JEI;
    private static final ModConfigSpec.BooleanValue CASTERS_GAUNTLET;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Content groups. Read once when the game starts, so a change needs a restart.",
                "A switched-off group registers no items and runs none of its code. Its recipes, research and data map",
                "entries are left out too, and so is anything from another group that needs one of its items.",
                "A server and every player joining it need the same switches.",
                "Shadowmetal, the cloths, warpwood, the wand caps and cores, the Shard of Creation and the spell effects",
                "are the base of the mod and always load. The spell effects, gear numbers and tuning values are datapack",
                "JSON, so datapacks control those and they have no switch here.")
                .push("features");
        ARMOR = b.comment("Armor: Shadow and Void Fortress armor, both goggles, Voidwalker's Boots and Sash, Crimson Plating,",
                        "the fortress masks and set bonus, and the recipes for Thaumaturge's crimson cult armor.")
                .define("armor", true);
        BLADES = b.comment("Blades: Shadowmetal tools, the three Fortress Blades and their inscriptions, the Primordial Edge,",
                        "the Crystal Dagger, Thaumic Alloy and the Thaumic Disassembler, the Crimson Blade recipe and Bloodlust.")
                .define("blades", true);
        CONSUMABLES = b.comment("Consumables: Voidsent Blood (and the Voidtouched cult attire it makes) and the Magic Funguar.")
                .define("consumables", true);
        GOLEM = b.comment("Golem: the Shadowmetal golem material and the Taint Breaker seal.")
                .define("golem", true);
        b.pop();
        b.comment("Support for other mods. Each one only loads when that mod is installed.").push("compat");
        JEI = b.comment("JEI: the information pages.")
                .define("jei", true);
        CASTERS_GAUNTLET = b.comment("Caster's Gauntlet: the warpwood circuit inlay.")
                .define("casters_gauntlet", true);
        b.pop();
        SPEC = b.build();
    }

    private TMConfig() {
    }

    /** A switch, by the name the {@code taintedmagic:feature} data condition uses. */
    public enum Group {
        ARMOR("armor"),
        BLADES("blades"),
        CONSUMABLES("consumables"),
        GOLEM("golem"),
        JEI("jei"),
        CASTERS_GAUNTLET("casters_gauntlet");

        private final String key;

        Group(String key) {
            this.key = key;
        }

        public String key() {
            return this.key;
        }

        private ModConfigSpec.BooleanValue value() {
            return switch (this) {
                case ARMOR -> TMConfig.ARMOR;
                case BLADES -> TMConfig.BLADES;
                case CONSUMABLES -> TMConfig.CONSUMABLES;
                case GOLEM -> TMConfig.GOLEM;
                case JEI -> TMConfig.JEI;
                case CASTERS_GAUNTLET -> TMConfig.CASTERS_GAUNTLET;
            };
        }

        /** Whether the group is on. Falls back to the default (on) if the file has not been read. */
        public boolean on() {
            ModConfigSpec.BooleanValue value = this.value();
            try {
                return value.get();
            } catch (IllegalStateException notLoaded) {
                return value.getDefault();
            }
        }

        public static Optional<Group> byKey(String key) {
            String k = key.toLowerCase(Locale.ROOT);
            for (Group g : values()) {
                if (g.key.equals(k)) {
                    return Optional.of(g);
                }
            }
            return Optional.empty();
        }
    }
}
